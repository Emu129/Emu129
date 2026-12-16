#!/usr/bin/env python3
"""Génère la migration V18 de la base monde : PNJ et dialogues remis en accord avec le client.

Le client (npc_fr_*.swf et dialog_fr_*.swf) connaît le nom et les actions proposées de chaque PNJ
(Parler, Acheter/Vendre…) ainsi que le texte de chaque question et de chaque réponse. La migration :
  - retire les PNJ, questions et réponses que le client ne connaît pas (il n'aurait rien à afficher) ;
  - retire les effets de réponse répétés à l'identique ;
  - retire l'étal des PNJ à qui le client ne propose pas « Acheter/Vendre » ;
  - donne une question d'accueil aux PNJ « Parler » qui n'en ont pas, quand une seule question jamais
    posée se présente sous leur nom (« je suis <nom> »).

Les migrations V1, V5, V8 à V11 sont rejouées dans une base SQLite en mémoire ; elles ne sont pas modifiées.
Les identifiants de 15000 et plus du fichier lang sont ignorés : ils ont été ajoutés au client par un
serveur privé et n'existent pas dans le client officiel.

Exemple :
  python3 generate_npc_client_fixes.py --lang ".../lang/lang/swf" \
      --world ".../resources/db/world" --output ".../resources/db/world"
"""
import argparse
import re
import sqlite3
import sys
from collections import Counter, defaultdict
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import generate_item_migrations as items  # noqa: E402

MIGRATION = "V18__fix_npcs_from_client.sql"
SOURCES = ["V1__create_world_schema.sql", "V5__insert_npcs_and_dialogs.sql", "V8__create_items_schema.sql",
           "V9__insert_items.sql", "V10__create_npc_sales_schema.sql", "V11__insert_npc_sales.sql"]
CUSTOM_IDS = 15000
TALK, BUY_SELL = 3, 1
NOT_A_GREETING = {1}  # le percepteur a son propre dialogue


def lang_tables(path):
    """Rend {« N.d » : {id: valeur}, …} pour toutes les affectations « X.y[id] = … » d'un fichier lang."""
    tables = defaultdict(dict)
    # lang_entries ne garde que les objets d'une table « I.* » : on relit le fichier avec la même machine
    # à pile, en gardant toutes les écritures de membres.
    source = Path(items.__file__).read_text(encoding="utf-8")
    source = source.replace('if owner == ("ref", f"I.{table}") and isinstance(value, dict):',
                            'WRITES.append((owner, key, value))\n                if False:')
    namespace = {"__name__": "lang_reader", "WRITES": []}
    exec(compile(source, items.__file__, "exec"), namespace)
    namespace["lang_entries"](path, "")
    for owner, key, value in namespace["WRITES"]:
        if isinstance(owner, tuple) and re.fullmatch(r"-?\d+(\.0)?", str(key)) and int(float(key)) < CUSTOM_IDS:
            tables[owner[1]][int(float(key))] = value
    return tables


def world_database(world):
    db = sqlite3.connect(":memory:")
    for name in SOURCES:
        db.executescript((Path(world) / name).read_text(encoding="utf-8"))
    return db


def ids(values):
    return ", ".join(str(v) for v in sorted(values))


def in_list(column, values, per_line=20):
    values = sorted(values)
    chunks = [", ".join(map(str, values[i:i + per_line])) for i in range(0, len(values), per_line)]
    return f"{column} IN (" + ",\n    ".join(chunks) + ")"


def build(npc_lang, dialog_lang, db):
    npcs, questions, answers = npc_lang["N.d"], dialog_lang["D.q"], dialog_lang["D.a"]
    one = lambda sql: {row[0] for row in db.execute(sql)}  # noqa: E731
    templates = {row[0]: row[1] for row in db.execute("SELECT id, greeting_question_id FROM npc_templates")}
    known_questions = one("SELECT id FROM dialog_questions")
    known_answers = one("SELECT id FROM dialog_answers")

    gone_npcs = {t for t in templates if t not in npcs}
    gone_questions = {q for q in known_questions if not questions.get(q)}
    gone_answers = {a for a in known_answers if not answers.get(a)}
    sql, report = [], []

    def section(title, statements):
        if statements:
            sql.append(f"-- {title}\n" + "\n".join(statements))

    # 1. Contenu inconnu du client.
    statements = []
    if gone_npcs:
        where = in_list("template_id", gone_npcs)
        statements += [f"DELETE FROM npc_placements WHERE {where};",
                       f"DELETE FROM npc_sales WHERE {in_list('npc_template_id', gone_npcs)};",
                       f"DELETE FROM npc_templates WHERE {in_list('id', gone_npcs)};"]
    if gone_questions:
        statements += [f"UPDATE npc_templates SET greeting_question_id = NULL WHERE "
                       f"{in_list('greeting_question_id', gone_questions)};",
                       f"DELETE FROM dialog_answer_effects WHERE {in_list('next_question_id', gone_questions)};",
                       f"DELETE FROM dialog_question_answers WHERE {in_list('question_id', gone_questions)};",
                       f"DELETE FROM dialog_question_parameters WHERE {in_list('question_id', gone_questions)};"]
    if gone_answers:
        where = in_list("answer_id", gone_answers)
        statements += [f"DELETE FROM dialog_question_answers WHERE {where};",
                       f"DELETE FROM dialog_answer_effects WHERE {where};",
                       f"DELETE FROM dialog_answer_rewards WHERE {where};",
                       f"DELETE FROM dialog_answers WHERE {in_list('id', gone_answers)};"]
    if gone_questions:
        statements.append(f"DELETE FROM dialog_questions WHERE {in_list('id', gone_questions)};")
    section("PNJ, questions et réponses absents du client : le client n'aurait aucun texte à afficher.", statements)
    report.append(f"PNJ retirés : {ids(gone_npcs)}")
    report.append(f"questions retirées : {ids(gone_questions)}")
    report.append(f"réponses retirées : {len(gone_answers)}")

    # 2. Effets répétés : on garde la première occurrence et on renumérote dans l'ordre.
    effects = defaultdict(list)
    for row in db.execute("SELECT answer_id, position, effect, next_question_id, map_id, cell_id "
                          "FROM dialog_answer_effects ORDER BY answer_id, position"):
        if row[0] not in gone_answers and row[3] not in gone_questions:
            effects[row[0]].append(row)
    deletions, moves = [], []
    for answer, rows in sorted(effects.items()):
        seen, kept = set(), []
        for row in rows:
            if row[2:] in seen:
                deletions.append((answer, row[1]))
            else:
                seen.add(row[2:])
                kept.append(row)
        for position, row in enumerate(kept):
            if row[1] != position:
                moves.append((answer, row[1], position))
    statements = [f"DELETE FROM dialog_answer_effects WHERE answer_id = {a} AND position = {p};" for a, p in deletions]
    statements += [f"UPDATE dialog_answer_effects SET position = {new} WHERE answer_id = {a} AND position = {old};"
                   for a, old, new in moves]
    section("Effets de réponse répétés à l'identique : un seul suffit.", statements)
    report.append(f"effets répétés retirés : {len(deletions)} sur {len({a for a, _ in deletions})} réponses")

    # 3. Étals que le client ne permet pas d'ouvrir.
    sellers = one("SELECT DISTINCT npc_template_id FROM npc_sales") - gone_npcs
    no_shop = {t for t in sellers if BUY_SELL not in npcs[t].get("a", [])}
    if no_shop:
        section("Étals de PNJ à qui le client ne propose pas « Acheter/Vendre ».",
                [f"DELETE FROM npc_sales WHERE {in_list('npc_template_id', no_shop)};"])
    report.append(f"étals retirés : {ids(no_shop)}")

    # 4. Questions d'accueil retrouvées par le nom du PNJ.
    asked = one("SELECT next_question_id FROM dialog_answer_effects WHERE next_question_id IS NOT NULL")
    greetings = {g for g in templates.values() if g}
    orphans = [q for q, text in questions.items() if text and q not in asked and q not in greetings]
    links, new_questions = [], []
    for template, greeting in sorted(templates.items()):
        npc = npcs.get(template)
        if greeting or not npc or template in NOT_A_GREETING or TALK not in npc.get("a", []) or len(npc["n"]) < 5:
            continue
        pattern = re.compile(r"(suis|appelle|nom est)\s+(le |la )?" + re.escape(npc["n"]) + r"\b", re.I)
        found = [q for q in orphans if pattern.search(questions[q])]
        if len(found) == 1:
            links.append((template, found[0]))
            if found[0] not in known_questions:
                new_questions.append((found[0], questions[found[0]].replace("\r", "")))
    statements = list(items.statements("dialog_questions", "id, text", sorted(new_questions)))
    statements += [f"UPDATE npc_templates SET greeting_question_id = {q} WHERE id = {t};" for t, q in links]
    section("Questions d'accueil : PNJ « Parler » sans accueil, dont une seule question jamais posée "
            "se présente sous leur nom.", statements)
    report.append(f"accueils reliés : {len(links)} ({len(new_questions)} questions ajoutées)")
    return sql, report


HEADER = """-- PNJ et dialogues remis en accord avec le client : le client connaît le nom et les actions de chaque PNJ
-- ainsi que le texte des questions et des réponses. Les placements, les liens entre réponses et questions
-- et les étals ne sont pas dans le client : ils restent ceux de V5 et V11, sauf ce qui est retiré ici."""


def main():
    parser = argparse.ArgumentParser(description="Génère la migration de correction des PNJ depuis le client.")
    parser.add_argument("--lang", required=True, help="dossier des fichiers lang .swf")
    parser.add_argument("--world", required=True, help="dossier db/world des migrations")
    parser.add_argument("--output", required=True, help="dossier où écrire la migration")
    args = parser.parse_args()

    npc_file, = Path(args.lang).glob("npc_fr_*.swf")
    dialog_file, = Path(args.lang).glob("dialog_fr_*.swf")
    sql, report = build(lang_tables(npc_file), lang_tables(dialog_file), world_database(args.world))
    path = Path(args.output) / MIGRATION
    path.write_text(HEADER + "\n\n" + "\n\n".join(sql) + "\n", encoding="utf-8", newline="\n")
    print(f"écrit : {path}")
    for line in report:
        print("  " + line)


if __name__ == "__main__":
    main()
