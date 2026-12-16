#!/usr/bin/env python3
"""Génère la migration V20 de la base monde : PNJ complétés à partir de sources publiques.

Le client 1.29.1 donne le nom, les actions et les textes des PNJ, mais ni leur apparence, ni leur place,
ni leur étal, ni l'enchaînement de leurs dialogues. Ce script les reprend de la base publiée par le projet
StarLoco (github.com/StarLoco/StarLoco-Game, fichier game.sql, émulateur 1.39), en ne gardant que ce qui
est cohérent avec le client et avec la base :
  - apparences des PNJ du client absents de la base ;
  - placements des PNJ du client qui n'en ont aucun, sur une carte de la base, sur une cellule où l'on
    peut marcher et qui n'est pas déjà prise ;
  - étals des marchands du client qui n'en ont pas (objets présents dans la base uniquement) ;
  - question d'accueil des PNJ « Parler » qui n'en ont pas, avec les réponses et les questions qui
    suivent, quand le client en a le texte. Les réponses ne gardent que les effets connus du schéma
    (question suivante, téléportation, fin du dialogue) ; une réponse qui ferait autre chose (objets,
    kamas, quêtes…) est ajoutée sans effet, comme celles qui existent déjà.

Les textes viennent toujours du client (export de npc_fr_494 et dialog_fr_507), jamais de StarLoco.
Les questions soumises à condition sont laissées de côté : le schéma ne sait pas les exprimer.

Entrées :
  --starloco  base SQLite tirée de game.sql (tables npc_template, npcs, npc_questions,
              npc_reponses_actions)
  --client    dossier de l'export du client (pnj_client.tsv, questions_client.tsv, reponses_client.tsv)
  --world     dossier db/world du dépôt
  --output    dossier où écrire la migration
"""
import argparse
import csv
import glob
import os
import re
import sqlite3
from collections import defaultdict

MIGRATION = "V20__complete_npcs_from_public_sources.sql"
ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"
TALK, SALE_ACTIONS = "3", {"1", "5", "6"}
PARAMETERS = {"[name]": "PLAYER_NAME", "[bankCost]": "BANK_COST"}


def world_database(world):
    def version(path):
        match = re.match(r"V(\d+)(?:_(\d+))?__", os.path.basename(path))
        return int(match.group(1)), int(match.group(2) or 0)

    db = sqlite3.connect(":memory:")
    db.execute("PRAGMA foreign_keys = ON")
    for path in sorted(glob.glob(os.path.join(world, "V*.sql")), key=version):
        if os.path.basename(path) != MIGRATION:
            db.executescript(open(path, encoding="utf-8").read())
    return db


def tsv(path):
    with open(path, encoding="utf-8") as handle:
        return list(csv.DictReader(handle, delimiter="\t", quoting=csv.QUOTE_NONE))


def client_texts(path):
    return {int(r["id"]): r["texte"].replace(" ⏎ ", "\n") for r in tsv(path)}


def walkable_cells(cells):
    result = set()
    for offset in range(0, len(cells) - 9, 10):
        movement = max(0, ALPHABET.find(cells[offset + 2]))
        if (movement & 56) >> 3:
            result.add(offset // 10)
    return result


def gfx(value):
    value = value.strip()
    if not value or value in ("0", "-1"):
        return None
    number = int(value.split("~")[0], 16)
    return number or None


def colour(value):
    return None if value in (None, -1) else value


def sql(value):
    if value is None:
        return "NULL"
    if isinstance(value, str):
        return "'" + value.replace("'", "''") + "'"
    return str(value)


def insert(table, columns, rows, comment):
    if not rows:
        return ""
    lines = ",\n".join("    (" + ", ".join(sql(v) for v in row) + ")" for row in rows)
    return f"-- {comment}\nINSERT INTO {table} ({', '.join(columns)}) VALUES\n{lines};\n\n"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--starloco", required=True)
    parser.add_argument("--client", required=True)
    parser.add_argument("--world", required=True)
    parser.add_argument("--output", required=True)
    parser.add_argument("--report")
    args = parser.parse_args()

    db = world_database(args.world)
    sl = sqlite3.connect(args.starloco)
    client = {int(r["id"]): r for r in tsv(os.path.join(args.client, "pnj_client.tsv"))}
    questions_text = client_texts(os.path.join(args.client, "questions_client.tsv"))
    answers_text = client_texts(os.path.join(args.client, "reponses_client.tsv"))
    report = defaultdict(list)

    templates = {r[0] for r in db.execute("SELECT id FROM npc_templates")}
    maps = {r[0]: walkable_cells(r[1]) for r in db.execute("SELECT id, cells FROM maps")}
    taken = {(r[0], r[1]) for r in db.execute("SELECT map_id, cell_id FROM npc_placements")}
    placed = {r[0] for r in db.execute("SELECT DISTINCT template_id FROM npc_placements")}
    with_sales = {r[0] for r in db.execute("SELECT DISTINCT npc_template_id FROM npc_sales")}
    items = {r[0] for r in db.execute("SELECT id FROM item_templates")}
    greeted = {r[0] for r in db.execute("SELECT id FROM npc_templates WHERE greeting_question_id IS NOT NULL")}
    known_questions = {r[0] for r in db.execute("SELECT id FROM dialog_questions")}
    known_answers = {r[0] for r in db.execute("SELECT id FROM dialog_answers")}
    sl_templates = {r[0]: r for r in sl.execute(
        "SELECT id, gfxID, scaleX, scaleY, sex, color1, color2, color3, accessories, extraClip, customArtWork,"
        " initQuestion, ventes FROM npc_template")}

    # ------------------------------------------------------------- apparences des PNJ absents
    new_templates = []
    for npc_id in sorted(client):
        if npc_id in templates:
            continue
        row = sl_templates.get(npc_id)
        if row is None:
            report["sans_source"].append(npc_id)
            continue
        _, gfx_id, scale_x, scale_y, sex, c1, c2, c3, accessories, extra, artwork, _, _ = row
        parts = (accessories.split(",") + ["0"] * 5)[:5]
        new_templates.append([npc_id, client[npc_id]["nom"].strip(), gfx_id, scale_x, scale_y, 1 if sex else 0,
                              colour(c1), colour(c2), colour(c3), *[gfx(p) for p in parts],
                              None if extra in (-1, None) else extra, artwork or None])
    templates |= {r[0] for r in new_templates}

    # ------------------------------------------------------------- placements
    placements = []
    for map_id, npc_id, cell_id, orientation, _ in sl.execute("SELECT * FROM npcs ORDER BY mapid, cellid"):
        if npc_id not in client or npc_id not in templates or npc_id in placed:
            continue
        if map_id not in maps:
            report["carte_absente"].append((npc_id, map_id, cell_id))
        elif cell_id not in maps[map_id]:
            report["cellule_bloquee"].append((npc_id, map_id, cell_id))
        elif (map_id, cell_id) in taken:
            report["cellule_prise"].append((npc_id, map_id, cell_id))
        elif not 0 <= orientation <= 7:
            report["orientation"].append((npc_id, map_id, cell_id, orientation))
        else:
            taken.add((map_id, cell_id))
            placements.append([map_id, cell_id, npc_id, orientation])

    # ------------------------------------------------------------- étals
    sales = []
    for npc_id in sorted(client):
        if npc_id not in templates or npc_id in with_sales:
            continue
        if not SALE_ACTIONS & set(client[npc_id]["actions"].split(",")):
            continue
        row = sl_templates.get(npc_id)
        wanted = [int(v) for v in (row[12] if row else "").replace(";", ",").split(",") if v.strip().isdigit() and int(v) > 0]
        kept = []
        for item in wanted:
            if item in items and item not in kept:
                kept.append(item)
            elif item not in items:
                report["objet_absent"].append((npc_id, item))
        if not kept:
            report["marchand_sans_source"].append(npc_id)
        sales += [[npc_id, position, item] for position, item in enumerate(kept)]

    # ------------------------------------------------------------- accueils et dialogues
    sl_questions = {r[0]: r for r in sl.execute("SELECT ID, responses, params, cond FROM npc_questions")}
    sl_actions = defaultdict(list)
    for answer_id, kind, arguments in sl.execute("SELECT ID, type, args FROM npc_reponses_actions ORDER BY rowid"):
        sl_actions[answer_id].append((kind, str(arguments).strip()))

    new_questions, new_parameters, new_links, new_answers, new_effects = {}, [], [], {}, []

    def usable_question(question_id):
        if question_id in known_questions or question_id in new_questions:
            return True
        row = sl_questions.get(question_id)
        return (question_id in questions_text and row is not None and not row[3]
                and all(p in PARAMETERS for p in filter(None, row[2].split(","))))

    def effects_of(answer_id):
        effects = []
        for kind, arguments in sl_actions.get(answer_id, []):
            if kind == 1 and arguments == "DV":
                effects.append(("CLOSE", None, None, None))
            elif kind == 1 and arguments.isdigit() and usable_question(int(arguments)):
                effects.append(("ASK_QUESTION", int(arguments), None, None))
            elif kind == 0 and re.fullmatch(r"\d+,\d+", arguments) and int(arguments.split(",")[0]) in maps:
                target, cell = map(int, arguments.split(","))
                effects.append(("TELEPORT", None, target, cell))
            else:
                return None
        return effects

    def add_question(question_id):
        if question_id in known_questions or question_id in new_questions:
            return
        new_questions[question_id] = questions_text[question_id]
        _, responses, parameters, _ = sl_questions[question_id]
        for position, name in enumerate(filter(None, parameters.split(","))):
            new_parameters.append([question_id, position, PARAMETERS[name]])
        position = 0
        for answer in filter(None, responses.split(";")):
            answer_id = int(answer)
            if answer_id not in answers_text and answer_id not in known_answers:
                report["reponse_sans_texte"].append((question_id, answer_id))
                continue
            new_links.append([question_id, position, answer_id])
            position += 1
            if answer_id in known_answers or answer_id in new_answers:
                continue
            new_answers[answer_id] = answers_text[answer_id]
            effects = effects_of(answer_id)
            if effects is None:
                report["reponse_sans_effet"].append(answer_id)
                continue
            for index, (effect, next_question, target, cell) in enumerate(effects):
                new_effects.append([answer_id, index, effect, next_question, target, cell])
                if next_question is not None:
                    add_question(next_question)

    greetings = []
    for npc_id in sorted(client):
        if npc_id not in templates or npc_id in greeted or TALK not in client[npc_id]["actions"].split(","):
            continue
        row = sl_templates.get(npc_id)
        value = str(row[11]).strip() if row else ""
        if not value.isdigit() or int(value) <= 0:
            report["accueil_sans_source"].append(npc_id)
            continue
        question_id = int(value)
        if not usable_question(question_id):
            report["accueil_inutilisable"].append((npc_id, question_id))
            continue
        add_question(question_id)
        greetings.append((npc_id, question_id))

    # ------------------------------------------------------------- écriture
    out = ["-- PNJ complétés à partir de sources publiques. Le client 1.29.1 n'a ni l'apparence, ni la place, ni\n"
           "-- l'étal, ni l'enchaînement des dialogues des PNJ : ils sont repris de la base publiée par le projet\n"
           "-- StarLoco (github.com/StarLoco/StarLoco-Game), en ne gardant que les PNJ du client, les cartes et les\n"
           "-- objets de la base et des cellules libres où l'on peut marcher. Les textes sont ceux du client.\n\n"]
    out.append(insert("npc_templates", ["id", "name", "gfx_id", "scale_x", "scale_y", "gender", "color_1", "color_2",
                                        "color_3", "weapon_gfx", "hat_gfx", "cape_gfx", "pet_gfx", "shield_gfx",
                                        "extra_clip", "custom_artwork"], new_templates,
                      "Apparence des PNJ du client absents de la base."))
    out.append(insert("dialog_questions", ["id", "text"], sorted(new_questions.items()),
                      "Questions d'accueil et questions qui suivent, avec le texte du client."))
    out.append(insert("dialog_question_parameters", ["question_id", "position", "parameter"], new_parameters,
                      "Paramètres des questions."))
    out.append(insert("dialog_answers", ["id", "text"], sorted(new_answers.items()),
                      "Réponses proposées, avec le texte du client."))
    out.append(insert("dialog_question_answers", ["question_id", "position", "answer_id"], new_links,
                      "Réponses proposées par chaque question, dans l'ordre."))
    out.append(insert("dialog_answer_effects", ["answer_id", "position", "effect", "next_question_id", "map_id",
                                                "cell_id"], new_effects, "Effets des réponses."))
    if greetings:
        out.append("-- Questions d'accueil des PNJ « Parler » qui n'en avaient pas.\n")
        out += [f"UPDATE npc_templates SET greeting_question_id = {q} WHERE id = {n};\n" for n, q in greetings]
        out.append("\n")
    out.append(insert("npc_placements", ["map_id", "cell_id", "template_id", "orientation"], placements,
                      "Placements des PNJ du client qui n'en avaient aucun."))
    out.append(insert("npc_sales", ["npc_template_id", "position", "item_template_id"], sales,
                      "Étals des marchands du client qui n'en avaient pas."))
    with open(os.path.join(args.output, MIGRATION), "w", encoding="utf-8") as handle:
        handle.write("".join(out).rstrip("\n") + "\n")

    summary = {"apparences": len(new_templates), "placements": len(placements),
               "pnj_places": len({p[2] for p in placements}), "etals": len({s[0] for s in sales}),
               "objets_en_vente": len(sales), "accueils": len(greetings), "questions": len(new_questions),
               "reponses": len(new_answers), "effets": len(new_effects)}
    print(summary)
    for key, values in report.items():
        print(key, len(values))
    if args.report:
        with open(args.report, "w", encoding="utf-8") as handle:
            for key, values in report.items():
                handle.write(f"{key}\t{len(values)}\t{values}\n")


if __name__ == "__main__":
    main()
