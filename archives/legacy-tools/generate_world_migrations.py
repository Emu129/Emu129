#!/usr/bin/env python3
"""Génère une fois les migrations de contenu de la base monde (hors du dépôt).

Entrées :
  --source   base SQLite monde de l'ancienne version du serveur (déjà alignée sur les cartes du client)
  --lang     dossier des scripts lang décompilés par JPEXS (maps_fr, npc_fr, monsters_fr, dialog_fr)
  --out      dossier db/world du module infrastructure

Rien de ce script ne va dans le dépôt : seuls les fichiers SQL produits y entrent.
"""
import argparse
import glob
import os
import re
import sqlite3

ROWS_PER_INSERT = 200
MAPS_PER_FILE = 1000
# SQLite refuse une requête de plus d'un million de caractères : environ 5 000 par carte.
MAPS_PER_INSERT = 20


# ---------------------------------------------------------------- lecture des fichiers lang

def lang_lines(lang_dir, prefix):
    paths = sorted(glob.glob(os.path.join(lang_dir, prefix + "*", "scripts", "frame_1", "*.as")))
    if not paths:
        raise SystemExit("lang introuvable : " + prefix)
    for path in paths:
        with open(path, encoding="utf-8") as handle:
            for line in handle:
                yield line.rstrip("\n")


def unescape(text):
    return re.sub(r"\\(.)", lambda m: {"n": "\n", "t": "\t", "r": ""}.get(m.group(1), m.group(1)), text)


STRING = r'"((?:[^"\\]|\\.)*)"'


def string_entries(lines, table):
    pattern = re.compile(r"^" + re.escape(table) + r"\[(-?\d+)\] = " + STRING + ";$")
    result = {}
    for line in lines:
        match = pattern.match(line)
        if match:
            result[int(match.group(1))] = unescape(match.group(2))
    return result


def object_entries(lines, table):
    pattern = re.compile(r"^" + re.escape(table) + r"\[(-?\d+)\] = (\{.*\});$")
    result = {}
    for line in lines:
        match = pattern.match(line)
        if match:
            body = match.group(2)
            name = re.search(r"\bn:" + STRING, body)
            fields = {key: int(value) for key, value in re.findall(r"\b(\w+):(-?\d+)\b", body)}
            fields["n"] = unescape(name.group(1)) if name else None
            result[int(match.group(1))] = fields
    return result


# ---------------------------------------------------------------- écriture SQL

def literal(value):
    if value is None:
        return "NULL"
    if isinstance(value, bool):
        return "TRUE" if value else "FALSE"
    if isinstance(value, int):
        return str(value)
    return "'" + str(value).replace("'", "''") + "'"


def inserts(table, columns, rows, per_insert=ROWS_PER_INSERT):
    out = []
    for start in range(0, len(rows), per_insert):
        chunk = rows[start:start + per_insert]
        values = ",\n".join("    (" + ", ".join(literal(v) for v in row) + ")" for row in chunk)
        out.append("INSERT INTO " + table + " (" + ", ".join(columns) + ") VALUES\n" + values + ";\n")
    return "\n".join(out)


def write(out_dir, name, header, body):
    path = os.path.join(out_dir, name)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(header.strip() + "\n\n" + body)
    print(name, os.path.getsize(path) // 1024, "Ko")


# ---------------------------------------------------------------- conversions

def nullable_color(value):
    return None if value is None or value == -1 else value


def hex_color(text):
    text = (text or "").strip()
    return None if text in ("", "-1") else int(text, 16)


def accessory(text):
    text = (text or "").strip()
    return None if text in ("", "0") else int(text, 16)


def nearest_grade(grades, level):
    """Grade dont le niveau est le plus proche ; à égalité, le plus faible."""
    return min(grades, key=lambda g: (abs(g[1] - level), g[0]))[0]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", required=True)
    parser.add_argument("--lang", required=True)
    parser.add_argument("--out", required=True)
    args = parser.parse_args()
    db = sqlite3.connect(args.source)
    os.makedirs(args.out, exist_ok=True)

    maps_lang = list(lang_lines(args.lang, "maps_fr"))
    super_areas = string_entries(maps_lang, "MA.sua")
    areas = object_entries(maps_lang, "MA.a")
    sub_areas = object_entries(maps_lang, "MA.sa")
    npc_names = object_entries(list(lang_lines(args.lang, "npc_fr")), "N.d")
    monster_names = object_entries(list(lang_lines(args.lang, "monsters_fr")), "M")
    dialog_lang = list(lang_lines(args.lang, "dialog_fr"))
    question_texts = string_entries(dialog_lang, "D.q")
    answer_texts = string_entries(dialog_lang, "D.a")

    # ------------------------------------------------ découpage du monde
    map_rows = db.execute("SELECT id, version, encryption_key, width, height, x, y, sub_area_id, cell_data "
                          "FROM maps ORDER BY id").fetchall()
    map_ids = {row[0] for row in map_rows}
    used_sub_areas = {row[7] for row in map_rows}
    for sub_area_id in used_sub_areas:
        if sub_area_id not in sub_areas:
            sub_areas[sub_area_id] = {"n": "Sous-zone " + str(sub_area_id), "a": 0}
    used_areas = {sub_areas[s]["a"] for s in sub_areas}
    for area_id in used_areas:
        if area_id not in areas:
            areas[area_id] = {"n": "Zone " + str(area_id), "sua": 0}
    for area in areas.values():
        super_areas.setdefault(area["sua"], "Super-zone " + str(area["sua"]))

    write(args.out, "V2__insert_world_divisions.sql",
          "-- Super-zones, zones et sous-zones, avec leurs noms en français.",
          inserts("super_areas", ["id", "name"], sorted(super_areas.items()))
          + "\n" + inserts("areas", ["id", "super_area_id", "name"],
                           [(i, a["sua"], a["n"]) for i, a in sorted(areas.items())])
          + "\n" + inserts("sub_areas", ["id", "area_id", "name"],
                           [(i, s["a"], s["n"]) for i, s in sorted(sub_areas.items())]))

    # ------------------------------------------------ cartes
    # Quelques cartes n'ont pas de dimensions : on les déduit du nombre de cellules (w*h + (w-1)*(h-1)).
    sizes = {(r[3], r[4]) for r in map_rows if r[3] > 0 and r[4] > 0}
    by_count = {w * h + (w - 1) * (h - 1): (w, h) for w, h in sizes}
    fixed = []
    for r in map_rows:
        if r[3] <= 0 or r[4] <= 0:
            w, h = by_count[len(r[8]) // 10]
            r = (r[0], r[1], r[2], w, h) + tuple(r[5:])
        fixed.append(r)
    map_rows = fixed
    for part, start in enumerate(range(0, len(map_rows), MAPS_PER_FILE), start=1):
        chunk = map_rows[start:start + MAPS_PER_FILE]
        rows = [(r[0], r[7], r[5], r[6], r[3], r[4], r[1], r[2] or None, r[8]) for r in chunk]
        write(args.out, "V3_%d__insert_maps_part_%d.sql" % (part, part),
              "-- Cartes %d à %d : position, sous-zone, version du fichier client, clé et cellules."
              % (chunk[0][0], chunk[-1][0]),
              inserts("maps", ["id", "sub_area_id", "x", "y", "width", "height", "version", "cipher_key",
                               "cells"], rows, MAPS_PER_INSERT))

    exits = [r for r in db.execute("SELECT map_id, cell_id, target_map_id, target_cell_id FROM map_teleporters "
                                   "ORDER BY map_id, cell_id").fetchall()
             if r[0] in map_ids and r[2] in map_ids]
    waypoints = [r for r in db.execute("SELECT map_id, cell_id FROM zaaps ORDER BY map_id").fetchall()
                 if r[0] in map_ids]
    write(args.out, "V4__insert_map_exits_and_waypoints.sql",
          "-- Sorties de carte (bords, portes, escaliers) et zaaps.",
          inserts("map_exits", ["map_id", "cell_id", "target_map_id", "target_cell_id"], exits)
          + "\n" + inserts("waypoints", ["map_id", "arrival_cell_id"], waypoints))

    # ------------------------------------------------ dialogues et PNJ
    questions = {}
    for qid, params, answers in db.execute("SELECT id, parameters, answers FROM npc_questions ORDER BY id"):
        questions[qid] = ([p for p in params.split(";") if p], [int(a) for a in answers.split(";") if a])
    effects = {}
    for answer_id, position, kind, target, cell in db.execute(
            "SELECT answer_id, position, kind, target_id, target_cell FROM npc_answer_actions "
            "WHERE kind <> 'NOT_SUPPORTED' ORDER BY answer_id, position"):
        effects.setdefault(answer_id, []).append((kind, target, cell))
    templates = db.execute("SELECT id, gfx_id, scale_x, scale_y, gender, primary_color, secondary_color, "
                           "tertiary_color, accessories, extra_clip, custom_artwork, initial_question_id "
                           "FROM npc_templates ORDER BY id").fetchall()

    # Toute question citée et connue du client existe, même sans réponse.
    wanted = {t[11] for t in templates if t[11] > 0}
    wanted |= {target for actions in effects.values() for kind, target, _ in actions if kind == "QUESTION"}
    for qid in wanted:
        if qid not in questions and qid in question_texts:
            questions[qid] = ([], [])
    answer_ids = sorted({a for _, answers in questions.values() for a in answers})

    question_rows = [(q, question_texts.get(q)) for q in sorted(questions)]
    parameter_rows, choice_rows = [], []
    for qid in sorted(questions):
        params, answers = questions[qid]
        position = 0
        for param in params:
            name = {"[name]": "PLAYER_NAME", "[bankCost]": "BANK_COST"}.get(param)
            if name:
                parameter_rows.append((qid, position, name))
                position += 1
        for position, answer in enumerate(answers):
            choice_rows.append((qid, position, answer))
    effect_rows = []
    for answer_id in answer_ids:
        position = 0
        for kind, target, cell in effects.get(answer_id, []):
            if kind == "QUESTION" and target in questions:
                effect_rows.append((answer_id, position, "ASK_QUESTION", target, None, None))
            elif kind == "TELEPORT" and target in map_ids:
                effect_rows.append((answer_id, position, "TELEPORT", None, target, cell))
            elif kind == "END":
                effect_rows.append((answer_id, position, "CLOSE", None, None, None))
            else:
                continue
            position += 1

    template_rows = []
    for t in templates:
        slots = (t[8].split(",") + ["", "", "", "", ""])[:5]
        greeting = t[11] if t[11] in questions else None
        name = (npc_names.get(t[0]) or {}).get("n") or "PNJ " + str(t[0])
        template_rows.append((t[0], name, t[1], t[2], t[3], t[4], nullable_color(t[5]), nullable_color(t[6]),
                              nullable_color(t[7]), *[accessory(s) for s in slots],
                              None if t[9] == -1 else t[9], t[10] or None, greeting))
    template_ids = {t[0] for t in templates}
    placements = [r for r in db.execute("SELECT map_id, cell_id, template_id, orientation FROM npc_spawns "
                                        "ORDER BY map_id, cell_id").fetchall()
                  if r[0] in map_ids and r[2] in template_ids]

    write(args.out, "V5__insert_npcs_and_dialogs.sql",
          "-- Dialogues (textes repris du client, pour s'y retrouver), puis les PNJ et leurs places.",
          inserts("dialog_questions", ["id", "text"], question_rows)
          + "\n" + inserts("dialog_answers", ["id", "text"], [(a, answer_texts.get(a)) for a in answer_ids])
          + "\n" + inserts("dialog_question_parameters", ["question_id", "position", "parameter"], parameter_rows)
          + "\n" + inserts("dialog_question_answers", ["question_id", "position", "answer_id"], choice_rows)
          + "\n" + inserts("dialog_answer_effects", ["answer_id", "position", "effect", "next_question_id",
                                                     "map_id", "cell_id"], effect_rows)
          + "\n" + inserts("npc_templates", ["id", "name", "gfx_id", "scale_x", "scale_y", "gender",
                                             "color_1", "color_2", "color_3", "weapon_gfx", "hat_gfx",
                                             "cape_gfx", "pet_gfx", "shield_gfx", "extra_clip",
                                             "custom_artwork", "greeting_question_id"], template_rows)
          + "\n" + inserts("npc_placements", ["map_id", "cell_id", "template_id", "orientation"], placements))

    # ------------------------------------------------ monstres
    monsters = db.execute("SELECT id, name, gfx_id, colors FROM monsters ORDER BY id").fetchall()
    grades = {}
    for monster_id, grade, level in db.execute("SELECT monster_id, grade, level FROM monster_grades "
                                               "ORDER BY monster_id, grade"):
        grades.setdefault(monster_id, []).append((grade + 1 if min_grade0(db) else grade, level))
    monster_rows = []
    for m in monsters:
        colors = (m[3].split(",") + ["", "", ""])[:3]
        name = (monster_names.get(m[0]) or {}).get("n") or m[1]
        monster_rows.append((m[0], name, m[2], *[hex_color(c) for c in colors]))
    grade_rows = [(mid, g, lvl) for mid in sorted(grades) for g, lvl in grades[mid]]
    spawn_rows = [r for r in db.execute("SELECT map_id, group_count, max_group_size FROM map_monster_rules "
                                        "ORDER BY map_id").fetchall() if r[0] in map_ids]
    spawn_maps = {r[0] for r in spawn_rows}
    candidate_rows = []
    positions = {}
    for map_id, _, monster_id, level in db.execute("SELECT map_id, position, monster_id, level "
                                                   "FROM map_monster_pool ORDER BY map_id, position"):
        if map_id in spawn_maps and monster_id in grades:
            position = positions.get(map_id, 0)
            positions[map_id] = position + 1
            candidate_rows.append((map_id, position, monster_id, nearest_grade(grades[monster_id], level)))
    group_rows, member_rows, group_ids = [], [], {}
    for map_id, cell_id, position, monster_id, min_level, max_level in db.execute(
            "SELECT map_id, cell_id, position, monster_id, min_level, max_level FROM fixed_monster_group_members "
            "ORDER BY map_id, cell_id, position"):
        if map_id not in map_ids or monster_id not in grades:
            continue
        key = (map_id, cell_id)
        if key not in group_ids:
            group_ids[key] = len(group_ids) + 1
            group_rows.append((group_ids[key], map_id, cell_id))
        low = nearest_grade(grades[monster_id], min_level)
        high = max(low, nearest_grade(grades[monster_id], max_level))
        member_rows.append((group_ids[key], sum(1 for m in member_rows if m[0] == group_ids[key]),
                            monster_id, low, high))

    write(args.out, "V6__insert_monsters.sql",
          "-- Espèces de monstres et leurs grades, puis ce que chaque carte fait apparaître.",
          inserts("monsters", ["id", "name", "gfx_id", "color_1", "color_2", "color_3"], monster_rows)
          + "\n" + inserts("monster_grades", ["monster_id", "grade", "level"], grade_rows)
          + "\n" + inserts("map_monster_spawns", ["map_id", "group_count", "max_group_size"], spawn_rows)
          + "\n" + inserts("map_monster_candidates", ["map_id", "position", "monster_id", "grade"],
                           candidate_rows)
          + "\n" + inserts("fixed_monster_groups", ["id", "map_id", "cell_id"], group_rows)
          + "\n" + inserts("fixed_monster_group_members", ["group_id", "position", "monster_id", "min_grade",
                                                           "max_grade"], member_rows))

    write(args.out, "V7__insert_experience_levels.sql",
          "-- Expérience minimale de chaque niveau de personnage.",
          inserts("experience_levels", ["level", "character_experience"],
                  db.execute("SELECT level, character_experience FROM experience_levels ORDER BY level").fetchall()))


_MIN_GRADE = None


def min_grade0(db):
    """Les grades de la source commencent-ils à 0 ? On les ramène alors de 1 à 5."""
    global _MIN_GRADE
    if _MIN_GRADE is None:
        _MIN_GRADE = db.execute("SELECT MIN(grade) FROM monster_grades").fetchone()[0] == 0
    return _MIN_GRADE


if __name__ == "__main__":
    main()
