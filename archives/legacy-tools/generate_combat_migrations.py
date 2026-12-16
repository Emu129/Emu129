#!/usr/bin/env python3
"""Génère une fois les migrations de contenu « combat » de la base monde (hors du dépôt).

Entrées :
  --lang     dossier des .swf de lang du client (spells_fr_*.swf), lus sans outil externe
  --dump     dump SQL d'un ancien serveur : grades des monstres (vie, PA, PM, caractéristiques, sorts…)
  --world    base monde SQLite déjà migrée jusqu'à V13 (grades existants des monstres)
  --reader   generate_item_migrations.py, dont on reprend la lecture des .swf
  --out      dossier db/world du module infrastructure

Sorts : tout vient du client 1.29.1 (S[id].lN = effets, effets critiques, PA, portée, taux, zones…).
Monstres : le client donne les résistances de chaque grade, et pour quelques-uns la vie, les PA et les PM ;
le dump donne, grade par grade dans l'ordre, ce que le client ne connaît pas ; ses niveaux de
grades sont ceux déjà en base (vérifié). Rien de ce script ne va dans le dépôt : seuls les SQL produits y entrent.
"""
import argparse
import glob
import importlib.util
import os
import re
import sqlite3

ROWS_PER_INSERT = 200
ZONE_SIZES = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"
SPELL_REF = re.compile(r"(\d+)@(\d+)")
TOKEN = re.compile(r"'((?:[^'\\]|\\.)*)'|(NULL)|(-?[\d.]+)")


def load_reader(path):
    spec = importlib.util.spec_from_file_location("reader", path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def lang_table(reader, swf, table):
    """Le lecteur ne garde que « I.<table>[id] = … » ; les sorts et les monstres sont écrits « S[id] = … »."""
    source = open(reader.__file__, encoding="utf-8").read().replace(
        'if owner == ("ref", f"I.{table}") and isinstance(value, dict):',
        'if owner in (("ref", f"I.{table}"), ("ref", table)) and isinstance(value, dict):')
    namespace = {"__name__": "reader_patched"}
    exec(compile(source, reader.__file__, "exec"), namespace)
    return namespace["lang_entries"](swf, table)


def dump_rows(path, table):
    prefix = "INSERT INTO `%s` VALUES (" % table
    with open(path, encoding="latin-1") as handle:
        for line in handle:
            if line.startswith(prefix):
                body = line[len(prefix):].rstrip().rstrip(";").rstrip(")")
                values = []
                for match in TOKEN.finditer(body):
                    if match.group(1) is not None:
                        values.append(re.sub(r"\\(.)", r"\1", match.group(1)))
                    elif match.group(2):
                        values.append(None)
                    else:
                        values.append(match.group(3))
                yield values


def literal(value):
    if value is None:
        return "NULL"
    if isinstance(value, bool):
        return "TRUE" if value else "FALSE"
    if isinstance(value, (int, float)):
        return str(int(value))
    return "'" + str(value).replace("'", "''") + "'"


def inserts(table, columns, rows):
    out = []
    for start in range(0, len(rows), ROWS_PER_INSERT):
        chunk = rows[start:start + ROWS_PER_INSERT]
        out.append("INSERT INTO %s (%s) VALUES\n%s;\n" % (
            table, ", ".join(columns),
            ",\n".join("    (" + ", ".join(literal(v) for v in row) + ")" for row in chunk)))
    return "\n".join(out)


def write(folder, name, header, body):
    with open(os.path.join(folder, name), "w", encoding="utf-8", newline="\n") as handle:
        handle.write(header + "\n\n" + body)


def number(value):
    return None if value is None else int(value)


# ---------------------------------------------------------------- sorts

def spell_rows(spells, known_ids):
    new_spells, levels, effects, states = [], [], [], []
    for spell_id in sorted(spells):
        spell = spells[spell_id]
        if spell_id not in known_ids:
            new_spells.append((spell_id, (spell.get("n") or "").strip() or "Sort %d" % spell_id))
        for grade in range(1, 7):
            data = spell.get("l%d" % grade)
            if data is None:
                continue
            (normal, critical, ap, range_min, range_max, critical_hit, critical_failure, line_only,
             line_of_sight, free_cell, boost_range, _class_id, per_turn, per_target, cooldown, zones,
             required_states, forbidden_states, required_level, failure_ends_turn) = data
            levels.append((spell_id, grade, number(required_level), number(ap), number(range_min),
                           number(range_max), number(critical_hit), number(critical_failure), bool(line_only),
                           bool(line_of_sight), bool(free_cell), bool(boost_range), number(per_turn),
                           number(per_target), number(cooldown), bool(failure_ends_turn)))
            all_effects = [(False, e) for e in (normal or [])] + [(True, e) for e in (critical or [])]
            zones = zones or ""
            positions = {False: 0, True: 0}
            for index, (is_critical, effect) in enumerate(all_effects):
                effect = list(effect) + [None] * (7 - len(effect))
                shape = zones[2 * index] if len(zones) >= 2 * index + 2 else "P"
                size = ZONE_SIZES.index(zones[2 * index + 1]) if len(zones) >= 2 * index + 2 else 0
                effects.append((spell_id, grade, is_critical, positions[is_critical], number(effect[0]),
                                number(effect[1]), number(effect[2]), number(effect[3]), number(effect[4]) or 0,
                                number(effect[5]) or 0, effect[6] or None, shape, size))
                positions[is_critical] += 1
            for required, ids in ((True, required_states or []), (False, forbidden_states or [])):
                for state in sorted(set(int(i) for i in ids)):
                    states.append((spell_id, grade, number(state), required))
    return new_spells, levels, effects, states


# ---------------------------------------------------------------- monstres

def integer(text):
    """Le dump traîne parfois des restes de fin de ligne (« 700rn ») : on garde le nombre du début."""
    match = re.match(r"\s*(-?\d+)", text)
    if not match:
        raise ValueError("pas un nombre : %r" % text)
    return int(match.group(1))


def per_grade(field, count, parse):
    parts = (field or "").split("|")
    values = []
    for index in range(count):
        part = parts[index] if index < len(parts) and parts[index] not in ("", None) else None
        values.append(parse(part) if part is not None else (values[-1] if values else None))
    return values


def monster_rows(dump, grades, spells, lang_monsters):
    max_levels = {sid: max(g for g in range(1, 7) if spells[sid].get("l%d" % g) is not None) for sid in spells}
    monster_updates, grade_updates, grade_spells, skipped, differing = [], [], [], [], []
    for row in dump_rows(dump, "monsters"):
        monster_id = int(row[0])
        if monster_id not in grades:
            continue
        levels = grades[monster_id]
        count = len(levels)
        dump_grades = [g for g in row[4].split("|") if g]
        dump_levels = [int(g.split("@")[0]) for g in dump_grades[:count]]
        if dump_levels != [levels[g] for g in sorted(levels)]:
            raise SystemExit("grades différents pour le monstre %d" % monster_id)
        resistances = [[integer(v) for v in g.split("@")[1].split(";")] for g in dump_grades[:count]]
        stats = per_grade(row[6], count, lambda p: [integer(v) for v in p.split(",")])
        lives = per_grade(row[8], count, integer)
        points = per_grade(row[9], count, lambda p: [integer(v) for v in p.split(";")])
        inits = per_grade(row[10], count, integer)
        exps = per_grade(row[13], count, integer)
        spell_lists = (row[7] or "").split("|")
        monster_updates.append((int(row[3]), int(row[11]), int(row[12]), monster_id))
        for index, grade in enumerate(sorted(levels)):
            strength, wisdom, intelligence, chance, agility = stats[index]
            official = (lang_monsters.get(monster_id) or {}).get("g%d" % grade) or {}
            if official.get("l") == levels[grade] and len(official.get("r") or []) == 7:
                if [int(v) for v in official["r"]] != resistances[index]:
                    differing.append(monster_id)
                resistances[index] = [int(v) for v in official["r"]]
            elif len(resistances[index]) != 7:
                print("résistances incomplètes, complétées par 0 :", monster_id, grade, resistances[index])
            neutral, earth, fire, water, air, dodge_ap, dodge_mp = (resistances[index] + [0] * 7)[:7]
            life, ap, mp = lives[index], points[index][0], points[index][1]
            if official.get("l") == levels[grade] and "lp" in official:
                life, ap, mp = int(official["lp"]), int(official.get("ap", ap)), int(official.get("mp", mp))
            grade_updates.append((life, ap, mp, inits[index], exps[index],
                                  strength, wisdom, intelligence, chance, agility, neutral, earth, fire, water,
                                  air, dodge_ap, dodge_mp, monster_id, grade))
            refs = spell_lists[index] if index < len(spell_lists) else ""
            seen = set()
            for entry in refs.split(";"):
                match = SPELL_REF.fullmatch(entry)
                if not match:
                    continue
                spell_id, spell_level = int(match.group(1)), int(match.group(2))
                if spell_id not in spells:
                    skipped.append((monster_id, grade, spell_id))
                    continue
                if spell_id in seen:
                    continue
                seen.add(spell_id)
                grade_spells.append((monster_id, grade, len(seen) - 1, spell_id,
                                     min(spell_level, max_levels[spell_id])))
    print("grades dont les résistances du client remplacent celles du dump :", len(differing))
    return monster_updates, grade_updates, grade_spells, skipped


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--lang", required=True)
    parser.add_argument("--dump", required=True)
    parser.add_argument("--world", required=True)
    parser.add_argument("--reader", required=True)
    parser.add_argument("--out", required=True)
    args = parser.parse_args()

    reader = load_reader(args.reader)
    spells_swf = sorted(glob.glob(os.path.join(args.lang, "spells_fr_*.swf")))[-1]
    spells = lang_table(reader, spells_swf, "S")
    monsters_swf = sorted(glob.glob(os.path.join(args.lang, "monsters_fr_*.swf")))[-1]
    world = sqlite3.connect(args.world)
    known_ids = {row[0] for row in world.execute("SELECT id FROM spells")}
    grades = {}
    for monster_id, grade, level in world.execute("SELECT monster_id, grade, level FROM monster_grades"):
        grades.setdefault(monster_id, {})[grade] = level

    new_spells, levels, effects, states = spell_rows(spells, known_ids)
    write(args.out, "V15__insert_spell_levels.sql",
          "-- Tous les sorts du client 1.29.1, de classe ou de monstre, niveau par niveau : coût, portée, taux de\n"
          "-- coups critiques et d'échecs, limites de lancer, effets normaux et critiques avec leur zone.",
          inserts("spells", ["id", "name"], new_spells)
          + "\n" + inserts("spell_levels", ["spell_id", "grade", "required_level", "action_points", "min_range",
                                            "max_range", "critical_hit_rate", "critical_failure_rate",
                                            "line_only", "line_of_sight", "free_cell", "boostable_range",
                                            "max_casts_per_turn", "max_casts_per_target", "cooldown",
                                            "critical_failure_ends_turn"], levels)
          + "\n" + inserts("spell_effects", ["spell_id", "grade", "critical", "position", "effect_id", "param_1",
                                             "param_2", "param_3", "duration", "chance", "dice", "zone_shape",
                                             "zone_size"], effects)
          + "\n" + inserts("spell_level_states", ["spell_id", "grade", "state_id", "required"], states))

    monster_updates, grade_updates, grade_spells, skipped = monster_rows(args.dump, grades, spells,
                                                                      lang_table(reader, monsters_swf, "M"))
    body = "".join("UPDATE monsters SET alignment = %d, min_kamas = %d, max_kamas = %d WHERE id = %d;\n" % row
                   for row in monster_updates)
    body += "\n" + "".join(
        ("UPDATE monster_grades SET life = %d, action_points = %d, movement_points = %d, initiative = %d, "
         "experience = %d, strength = %d, wisdom = %d, intelligence = %d, chance = %d, agility = %d, "
         "resist_neutral = %d, resist_earth = %d, resist_fire = %d, resist_water = %d, resist_air = %d, "
         "dodge_action_points = %d, dodge_movement_points = %d WHERE monster_id = %d AND grade = %d;\n") % row
        for row in grade_updates)
    body += "\n" + inserts("monster_grade_spells", ["monster_id", "grade", "position", "spell_id", "spell_level"],
                           grade_spells)
    write(args.out, "V16__insert_monster_grade_stats.sql",
          "-- Ce que vaut chaque grade de monstre au combat : vie, PA, PM, initiative, expérience donnée,\n"
          "-- caractéristiques, résistances (en %) et esquives, puis ses sorts avec leur niveau.",
          body)
    print("sorts ajoutés", len(new_spells), "niveaux", len(levels), "effets", len(effects), "états", len(states))
    print("monstres", len(monster_updates), "grades", len(grade_updates), "sorts de monstres", len(grade_spells),
          "sorts inconnus ignorés", len(skipped))


if __name__ == "__main__":
    main()
