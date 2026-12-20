#!/usr/bin/env python3
"""Génère la migration monde qui complète les dialogues et les placements des PNJ (EMU129-7).

Sources :
  - export du client 1.29.1 (donnees-client) : textes des questions et des réponses, PNJ et leurs actions ;
  - base publique StarLoco (game.sql) : ce que le client ne contient pas, à savoir l'enchaînement des dialogues
    (npc_questions.responses, npc_reponses_actions), la question d'accueil des PNJ (npc_template.initQuestion)
    et leurs placements (npcs) ;
  - base monde déjà migrée (SQLite) : ce qui est déjà en base.

Ce que fait la migration :
  - donne une question d'accueil aux PNJ « Parler » qui n'en ont pas ;
  - parcourt les dialogues depuis chaque question d'accueil et ajoute les réponses et les questions qui manquent,
    quand le client en a le texte et que tous les effets de la réponse sont gérés par le serveur (question
    suivante, fin du dialogue, téléportation, coffre, objets ou kamas donnés) ;
  - place les PNJ qui n'ont aucun placement : sur la cellule de StarLoco si l'on peut y marcher, sinon sur la
    cellule praticable libre la plus proche (trois cases au plus).

Les questions soumises à condition (npc_questions.cond) et celles dont les paramètres ne sont pas gérés sont
laissées de côté. Une réponse qui ferait autre chose (quête, sort, métier, combat…) n'est pas ajoutée : le
client n'affiche que les réponses que le serveur envoie.

Usage :
  python3 -I generate_dialog_migrations.py <game.sql> <donnees-client> <world.db> <sortie.sql> <rapport.md>
"""
import csv
import os
import re
import sqlite3
import sys
from collections import Counter, defaultdict, deque

ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"
PARAMETERS = {"[name]": "PLAYER_NAME", "[bankCost]": "BANK_COST"}
TALK = "3"
MAX_PLACEMENT_DISTANCE = 3
# Ids ajoutés au fichier lang par un serveur privé : absents du client officiel.
PRIVATE_IDS = 15000

# Effets StarLoco (npc_reponses_actions.type) qui n'ont pas d'équivalent dans le schéma, regroupés pour le
# rapport de couverture.
QUEST_TYPES = {40, 41, 42, 43}
SERVICE_TYPES = {-11, -10, -9, -8, -6, -5, -4, -3, -2, -1, 0, 2, 4, 5, 6, 7, 8, 9, 10, 11, 13, 14, 15, 16, 17,
                 18, 19, 20, 21, 22, 23, 26, 28, 29, 35, 38, 70, 100, 102, 103, 104, 105, 116, 170, 171, 172,
                 200, 219, 220, 221, 222, 223, 224, 225, 226, 227, 229, 230, 231}


def sql_rows(text, table):
    """Lignes d'une table d'un export MySQL (une instruction INSERT par ligne)."""
    rows = []
    for match in re.finditer(r"INSERT INTO `%s` VALUES \((.*?)\);\n" % table, text):
        body, values, current, quoted, index = match.group(1), [], "", False, 0
        while index < len(body):
            char = body[index]
            if quoted:
                if char == "\\":
                    current += body[index + 1]
                    index += 2
                    continue
                if char == "'":
                    quoted = False
                else:
                    current += char
            elif char == "'":
                quoted = True
            elif char == ",":
                values.append(current.strip())
                current = ""
            else:
                current += char
            index += 1
        values.append(current.strip())
        rows.append(values)
    return rows


def tsv(path):
    with open(path, encoding="utf-8") as handle:
        return list(csv.DictReader(handle, delimiter="\t", quoting=csv.QUOTE_NONE))


def client_texts(path):
    return {int(r["id"]): r["texte"].replace(" ⏎ ", "\n") for r in tsv(path) if int(r["id"]) < PRIVATE_IDS}


def integer(value):
    value = (value or "").strip()
    return int(value) if re.fullmatch(r"-?\d+", value) else None


def quote(value):
    if value is None:
        return "NULL"
    if isinstance(value, str):
        return "'" + value.replace("'", "''") + "'"
    return str(value)


def walkable_cells(cells):
    result = set()
    for offset in range(0, len(cells) - 9, 10):
        movement = max(0, ALPHABET.find(cells[offset + 2]))
        if (movement & 56) >> 3:
            result.add(offset // 10)
    return result


def coordinates(cell, width):
    line = cell // (width * 2 - 1)
    column = (cell - line * (width * 2 - 1)) % width
    y = line - column
    return (cell - (width - 1) * y) // width, y


class StarLoco:
    def __init__(self, path):
        text = open(path, encoding="utf-8", errors="replace").read()
        self.questions = {}
        for row in sql_rows(text, "npc_questions"):
            answers = [integer(a) for a in row[1].split(";") if integer(a) is not None]
            self.questions[int(row[0])] = {"answers": answers, "params": row[2], "cond": row[3].strip()}
        self.actions = defaultdict(list)
        for row in sql_rows(text, "npc_reponses_actions"):
            self.actions[int(row[0])].append((int(row[1]), row[2].strip()))
        self.greetings = {int(r[0]): integer(r[12].split("|")[0]) for r in sql_rows(text, "npc_template")}
        self.placements = [tuple(int(v) for v in r[:4]) for r in sql_rows(text, "npcs")]


class World:
    def __init__(self, path):
        db = sqlite3.connect("file:%s?mode=ro" % path, uri=True)
        self.questions = {r[0] for r in db.execute("SELECT id FROM dialog_questions")}
        self.answers = {r[0] for r in db.execute("SELECT id FROM dialog_answers")}
        self.links = defaultdict(list)
        for question, answer in db.execute(
                "SELECT question_id, answer_id FROM dialog_question_answers ORDER BY question_id, position"):
            self.links[question].append(answer)
        acting = ["dialog_answer_effects", "dialog_answer_rewards", "dialog_answer_experience",
                  "dialog_answer_jobs", "dialog_answer_quests", "dialog_answer_services"]
        self.answers_with_actions = set()
        for table in acting:
            self.answers_with_actions |= {r[0] for r in db.execute("SELECT DISTINCT answer_id FROM " + table)}
        self.npcs = {r[0]: r[1] for r in db.execute("SELECT id, greeting_question_id FROM npc_templates")}
        self.quest_greeters = {r[0] for r in db.execute("SELECT DISTINCT npc_template_id FROM npc_quest_greetings")}
        self.placed = {r[0] for r in db.execute("SELECT DISTINCT template_id FROM npc_placements")}
        self.taken = {(r[0], r[1]) for r in db.execute("SELECT map_id, cell_id FROM npc_placements")}
        self.maps = {}
        for map_id, width, cells in db.execute("SELECT id, width, cells FROM maps"):
            self.maps[map_id] = (width, walkable_cells(cells))
        self.blocked = defaultdict(set)
        for table in ("map_exits", "waypoints", "house_doors", "mount_parks"):
            columns = {r[1] for r in db.execute("PRAGMA table_info(%s)" % table)}
            if {"map_id", "cell_id"} <= columns:
                for map_id, cell in db.execute("SELECT map_id, cell_id FROM %s" % table):
                    self.blocked[map_id].add(cell)
        self.items = {r[0] for r in db.execute("SELECT id FROM item_templates")}


class Generator:
    def __init__(self, sl, world, questions_text, answers_text, client_npcs):
        self.sl, self.world = sl, world
        self.questions_text, self.answers_text = questions_text, answers_text
        self.client_npcs = client_npcs
        self.new_questions = {}       # id -> paramètres
        self.new_answers = set()
        self.new_links = defaultdict(list)
        self.new_actions = {}         # réponse -> liste d'actions
        self.greetings = {}
        self.placements = []
        self.skipped_answers = defaultdict(set)   # raison -> réponses
        self.skipped_questions = defaultdict(set)

    # ------------------------------------------------------------------ questions et réponses
    def question_usable(self, question):
        """Vrai si la question est en base ou peut y être ajoutée."""
        if question in self.world.questions or question in self.new_questions:
            return True
        if question not in self.questions_text:
            self.skipped_questions["texte absent du client"].add(question)
            return False
        info = self.sl.questions.get(question)
        if info is None:
            self.skipped_questions["inconnue de StarLoco"].add(question)
            return False
        if info["cond"]:
            self.skipped_questions["soumise à condition"].add(question)
            return False
        parameters = [p for p in info["params"].split(";") if p]
        if any(p not in PARAMETERS for p in parameters):
            self.skipped_questions["paramètre non géré"].add(question)
            return False
        self.new_questions[question] = [PARAMETERS[p] for p in parameters]
        return True

    def answer_actions(self, answer):
        """Actions de la réponse dans le schéma, ou (None, raison) si un effet n'est pas géré."""
        actions = []
        for kind, args in self.sl.actions.get(answer, []):
            if kind == 1 and args == "DV":
                actions.append(("CLOSE",))
            elif kind == 1 and integer(args) is not None:
                if not self.question_usable(integer(args)):
                    return None, "question suivante absente"
                actions.append(("ASK", integer(args)))
            elif kind == 0 and re.fullmatch(r"\d+,\d+", args):
                map_id, cell = (int(v) for v in args.split(","))
                if map_id not in self.world.maps:
                    return None, "carte de téléportation absente"
                actions.append(("TELEPORT", map_id, cell))
            elif kind == -1:
                actions.append(("BANK",))
            elif kind == 4 and integer(args) is not None and integer(args) > 0:
                actions.append(("KAMAS", integer(args)))
            elif kind == 5 and re.fullmatch(r"\d+,\d+(,\d+)?", args):
                item, quantity = (int(v) for v in args.split(",")[:2])
                if item not in self.world.items or quantity <= 0:
                    return None, "objet donné absent"
                actions.append(("ITEM", item, quantity))
            elif kind in QUEST_TYPES:
                return None, "quête"
            elif kind in SERVICE_TYPES:
                return None, "service non géré (type %d)" % kind
            else:
                return None, "effet non géré (type %d)" % kind
        if not actions:
            return None, "aucun effet connu"
        return actions, None

    def visit(self, roots):
        queue, seen = deque(roots), set()
        while queue:
            question = queue.popleft()
            if question in seen:
                continue
            seen.add(question)
            existing = self.world.links.get(question, []) + self.new_links.get(question, [])
            for answer in existing:
                for action in self.new_actions.get(answer, []):
                    if action[0] == "ASK":
                        queue.append(action[1])
            info = self.sl.questions.get(question)
            if info is None:
                continue
            for answer in info["answers"]:
                if answer in existing:
                    continue
                if answer not in self.answers_text:
                    self.skipped_answers["texte absent du client"].add(answer)
                    continue
                if answer in self.world.answers_with_actions:
                    # Réponse déjà branchée ailleurs : on la propose aussi ici, avec ses effets en base.
                    self.new_links[question].append(answer)
                    continue
                actions, reason = self.answer_actions(answer)
                if actions is None:
                    self.skipped_answers[reason].add(answer)
                    continue
                if answer not in self.world.answers:
                    self.new_answers.add(answer)
                self.new_actions[answer] = actions
                self.new_links[question].append(answer)
                existing = existing + [answer]
                for action in actions:
                    if action[0] == "ASK":
                        queue.append(action[1])
        return seen

    # ------------------------------------------------------------------ PNJ
    def complete_greetings(self):
        for npc, greeting in sorted(self.world.npcs.items()):
            client = self.client_npcs.get(npc)
            if greeting is not None or client is None or TALK not in client["actions"].split(","):
                continue
            candidate = self.sl.greetings.get(npc)
            if candidate and candidate > 0 and self.question_usable(candidate):
                self.greetings[npc] = candidate

    def complete_placements(self):
        unplaced = {npc for npc in self.world.npcs if npc in self.client_npcs and npc not in self.world.placed}
        taken = set(self.world.taken)
        self.unplaced_reasons = {}
        by_npc = defaultdict(list)
        for map_id, npc, cell, orientation in self.sl.placements:
            if npc in unplaced:
                by_npc[npc].append((map_id, cell, orientation))
        for npc in sorted(unplaced):
            reason = "aucun placement connu"
            for map_id, cell, orientation in by_npc.get(npc, []):
                if map_id not in self.world.maps:
                    reason = "carte absente de la base (%d)" % map_id
                    continue
                width, walkable = self.world.maps[map_id]
                free = [c for c in walkable if (map_id, c) not in taken and c not in self.world.blocked[map_id]]
                if not free:
                    reason = "aucune cellule libre (carte %d)" % map_id
                    continue
                x, y = coordinates(cell, width)

                def distance(other):
                    ox, oy = coordinates(other, width)
                    return abs(ox - x) + abs(oy - y)

                best = min(free, key=lambda c: (distance(c), c))
                if distance(best) > MAX_PLACEMENT_DISTANCE:
                    reason = "pas de cellule praticable proche (carte %d, cellule %d)" % (map_id, cell)
                    continue
                self.placements.append((map_id, best, npc, orientation % 8, cell))
                taken.add((map_id, best))
                reason = None
                break
            if reason:
                self.unplaced_reasons[npc] = reason


def write_migration(gen, output):
    lines = ["-- EMU129-7 : dialogues et placements des PNJ complétés (tools/generate_dialog_migrations.py).",
             "-- Textes du client 1.29.1, enchaînements et placements de la base publique StarLoco.", ""]
    if gen.new_questions:
        lines.append("INSERT INTO dialog_questions (id, text) VALUES")
        lines.append(",\n".join("    (%d, %s)" % (q, quote(gen.questions_text[q])) for q in sorted(gen.new_questions)) + ";")
        lines.append("")
    parameters = [(q, i, p) for q in sorted(gen.new_questions) for i, p in enumerate(gen.new_questions[q])]
    if parameters:
        lines.append("INSERT INTO dialog_question_parameters (question_id, position, parameter) VALUES")
        lines.append(",\n".join("    (%d, %d, %s)" % (q, i, quote(p)) for q, i, p in parameters) + ";")
        lines.append("")
    if gen.new_answers:
        lines.append("INSERT INTO dialog_answers (id, text) VALUES")
        lines.append(",\n".join("    (%d, %s)" % (a, quote(gen.answers_text[a])) for a in sorted(gen.new_answers)) + ";")
        lines.append("")
    effects, rewards, services = [], [], []
    for answer in sorted(gen.new_actions):
        for action in gen.new_actions[answer]:
            if action[0] == "ASK":
                effects.append("    (%d, %d, 'ASK_QUESTION', %d, NULL, NULL)" % (answer, len(effects_of(effects, answer)), action[1]))
            elif action[0] == "CLOSE":
                effects.append("    (%d, %d, 'CLOSE', NULL, NULL, NULL)" % (answer, len(effects_of(effects, answer))))
            elif action[0] == "TELEPORT":
                effects.append("    (%d, %d, 'TELEPORT', NULL, %d, %d)" % (answer, len(effects_of(effects, answer)), action[1], action[2]))
            elif action[0] == "BANK":
                services.append("    (%d, 'OPEN_BANK')" % answer)
            elif action[0] == "KAMAS":
                rewards.append("    (%d, %d, NULL, NULL, %d)" % (answer, len(effects_of(rewards, answer)), action[1]))
            elif action[0] == "ITEM":
                rewards.append("    (%d, %d, %d, %d, NULL)" % (answer, len(effects_of(rewards, answer)), action[1], action[2]))
    if effects:
        lines.append("INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES")
        lines.append(",\n".join(effects) + ";")
        lines.append("")
    if rewards:
        lines.append("INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity, kamas) VALUES")
        lines.append(",\n".join(rewards) + ";")
        lines.append("")
    if services:
        lines.append("INSERT INTO dialog_answer_services (answer_id, service) VALUES")
        lines.append(",\n".join(services) + ";")
        lines.append("")
    links = []
    for question in sorted(gen.new_links):
        start = len(gen.world.links.get(question, []))
        for offset, answer in enumerate(gen.new_links[question]):
            links.append("    (%d, %d, %d)" % (question, start + offset, answer))
    if links:
        lines.append("INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES")
        lines.append(",\n".join(links) + ";")
        lines.append("")
    for npc, question in sorted(gen.greetings.items()):
        lines.append("UPDATE npc_templates SET greeting_question_id = %d WHERE id = %d;" % (question, npc))
    if gen.greetings:
        lines.append("")
    if gen.placements:
        lines.append("-- Placements : cellule de StarLoco, ou la cellule praticable libre la plus proche.")
        lines.append("INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES")
        lines.append(",\n".join("    (%d, %d, %d, %d)" % p[:4] for p in gen.placements) + ";")
        lines.append("")
    with open(output, "w", encoding="utf-8") as handle:
        handle.write("\n".join(lines))


def effects_of(rows, answer):
    prefix = "    (%d, " % answer
    return [r for r in rows if r.startswith(prefix)]


def classify(gen, question):
    """Classement d'une question du client absente de la base : quête, service, décor ou sans source."""
    info = gen.sl.questions.get(question)
    if info is None:
        return "sans source"
    kinds = {k for a in info["answers"] for k, _ in gen.sl.actions.get(a, [])}
    if kinds & QUEST_TYPES or info["cond"].startswith("Q"):
        return "quête"
    if kinds - {1}:
        return "service"
    return "décor"


def write_report(gen, reached, client_npcs, output):
    world = gen.world
    in_base = world.questions | set(gen.new_questions)
    missing = sorted(set(gen.questions_text) - in_base)
    owners = defaultdict(set)
    for question, info in gen.sl.questions.items():
        for answer in info["answers"]:
            owners[answer].add(question)
    asked = {a[1] for acts in gen.new_actions.values() for a in acts if a[0] == "ASK"}
    for question, info in gen.sl.questions.items():
        for answer in info["answers"]:
            for kind, args in gen.sl.actions.get(answer, []):
                if kind == 1 and integer(args) is not None:
                    asked.add(integer(args))
    greeted = {g for g in gen.sl.greetings.values() if g}
    orphan = [q for q in missing if q not in asked and q not in greeted]
    lines = ["# EMU129-7 — Couverture des dialogues et des PNJ", "",
             "Généré par `tools/generate_dialog_migrations.py`.", "",
             "## Ajouts de la migration", "",
             "| | Nombre |", "|---|---|",
             "| Questions ajoutées | %d |" % len(gen.new_questions),
             "| Réponses ajoutées | %d |" % len(gen.new_answers),
             "| Réponses branchées sur une question | %d |" % sum(len(v) for v in gen.new_links.values()),
             "| Questions d'accueil données | %d |" % len(gen.greetings),
             "| PNJ placés | %d (dont %d déplacés sur une cellule voisine) |" % (
                 len(gen.placements), sum(1 for p in gen.placements if p[1] != p[4])),
             "", "## Questions du client toujours absentes (%d sur %d)" % (len(missing), len(gen.questions_text)), "",
             "| Classe | Nombre |", "|---|---|"]
    counts = Counter(classify(gen, q) for q in missing)
    for name, count in counts.most_common():
        lines.append("| %s | %d |" % (name, count))
    lines += ["", "Parmi elles, %d ne sont ni une question d'accueil ni la suite d'aucune réponse dans StarLoco : "
              "aucune source publique ne dit quel PNJ les pose." % len(orphan), "",
              "## Réponses écartées, par raison", "", "| Raison | Nombre |", "|---|---|"]
    for reason, answers in sorted(gen.skipped_answers.items(), key=lambda kv: -len(kv[1])):
        lines.append("| %s | %d |" % (reason, len(answers)))
    lines += ["", "## Questions écartées, par raison", "", "| Raison | Nombre |", "|---|---|"]
    for reason, questions in sorted(gen.skipped_questions.items(), key=lambda kv: -len(kv[1])):
        lines.append("| %s | %d |" % (reason, len(questions)))
    talk = [n for n, r in client_npcs.items() if TALK in r["actions"].split(",")]
    no_greeting = [n for n in talk if n in world.npcs and world.npcs[n] is None and n not in gen.greetings
                   and n not in world.quest_greeters]
    absent = [n for n in client_npcs if n not in world.npcs]
    lines += ["", "## PNJ", "",
              "- PNJ du client : %d ; en base : %d ; absents (aucune apparence connue) : %d." % (
                  len(client_npcs), len(set(client_npcs) & set(world.npcs)), len(absent)),
              "- PNJ « Parler » en base toujours sans question d'accueil : %d." % len(no_greeting), "",
              "### PNJ en base toujours sans placement", "", "| PNJ | Nom | Raison |", "|---|---|---|"]
    for npc, reason in sorted(gen.unplaced_reasons.items()):
        lines.append("| %d | %s | %s |" % (npc, client_npcs[npc]["nom"], reason))
    lines += ["", "### PNJ placés par la migration", "", "| PNJ | Nom | Carte | Cellule | Cellule StarLoco |",
              "|---|---|---|---|---|"]
    for map_id, cell, npc, _, original in gen.placements:
        lines.append("| %d | %s | %d | %d | %d |" % (npc, client_npcs[npc]["nom"], map_id, cell, original))
    lines += ["", "### PNJ « Parler » toujours sans question d'accueil", "", "| PNJ | Nom |", "|---|---|"]
    for npc in sorted(no_greeting):
        lines.append("| %d | %s |" % (npc, client_npcs[npc]["nom"]))
    with open(output, "w", encoding="utf-8") as handle:
        handle.write("\n".join(lines) + "\n")


def main(game_sql, client_dir, world_db, output, report):
    sl = StarLoco(game_sql)
    world = World(world_db)
    questions_text = client_texts(os.path.join(client_dir, "questions_client.tsv"))
    answers_text = client_texts(os.path.join(client_dir, "reponses_client.tsv"))
    client_npcs = {int(r["id"]): r for r in tsv(os.path.join(client_dir, "pnj_client.tsv")) if int(r["id"]) < PRIVATE_IDS}
    gen = Generator(sl, world, questions_text, answers_text, client_npcs)
    gen.complete_greetings()
    roots = [g for g in world.npcs.values() if g is not None] + list(gen.greetings.values())
    reached = gen.visit(roots)
    gen.complete_placements()
    write_migration(gen, output)
    write_report(gen, reached, client_npcs, report)
    print("questions +%d, réponses +%d, liens +%d, accueils +%d, placements +%d" % (
        len(gen.new_questions), len(gen.new_answers), sum(len(v) for v in gen.new_links.values()),
        len(gen.greetings), len(gen.placements)))


if __name__ == "__main__":
    if len(sys.argv) != 6:
        sys.exit(__doc__)
    main(*sys.argv[1:])
