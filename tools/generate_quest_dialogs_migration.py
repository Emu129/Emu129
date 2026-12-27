#!/usr/bin/env python3
"""Génère V75 (dialogues des quêtes hors Incarnam) pour EMU129-117.

Les scripts de quête sont écrits à la main dans tools/quest_dialogs, d'après les textes du client et les quelques
scripts publics StarLoco. Le générateur ajoute les questions et réponses manquantes, place les PNJ, puis vérifie que
chaque quête peut aller de son premier dialogue à sa fin.

Usage : python3 generate_quest_dialogs_migration.py <world.db migré jusqu'à V74> <lang/text> <sortie.sql>
"""
import json
import re
import sqlite3
import sys
from collections import defaultdict

from quest_dialogs import MODULES, script

BASE64 = {c: i for i, c in enumerate('abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_')}
WORLD_DB, LANG, OUT = sys.argv[1:4]
# Copie en mémoire : la vérification finale y rejoue la migration sans toucher au fichier.
conn = sqlite3.connect(':memory:')
sqlite3.connect(WORLD_DB).backup(conn)
q = lambda sql, *args: conn.execute(sql, args).fetchall()
TALK, SHOW, BRING, MAP, AREA, ONE_FIGHT, DEFEAT, RETURN = 1, 2, 3, 4, 5, 6, 7, 9
lines, problems = [], []


def client_texts(kind):
    text = open(f'{LANG}/dialog_fr.txt', encoding='utf-8').read()
    return {int(k): json.loads(f'"{v}"') for k, v in re.findall(rf'D\.{kind}\[(\d+)\] = "(.*?)";\n', text)}


def sql(value):
    if value is None:
        return 'NULL'
    return str(value) if not isinstance(value, str) else "'" + value.replace("'", "''") + "'"


def insert(table, columns, rows):
    rows = list(rows)
    for start in range(0, len(rows), 500):
        lines.append(f'INSERT INTO {table} ({columns}) VALUES\n' + ',\n'.join(
            '    (' + ', '.join(map(sql, row)) + ')' for row in rows[start:start + 500]) + ';')


def delete(table, column, ids):
    if ids:
        lines.append(f"DELETE FROM {table} WHERE {column} IN ({', '.join(map(str, sorted(ids)))});")


# ---------------------------------------------------------------- base actuelle
question_text, answer_text = client_texts('q'), client_texts('a')
old_answers = defaultdict(list)
for question, answer in q('SELECT question_id, answer_id FROM dialog_question_answers ORDER BY question_id, position'):
    old_answers[question].append(answer)
known_questions = {row[0] for row in q('SELECT id FROM dialog_questions')}
known_answers = {row[0] for row in q('SELECT id FROM dialog_answers')}
known_npcs = dict(q('SELECT id, greeting_question_id FROM npc_templates'))
names = dict(q('SELECT id, name FROM npc_templates'))
with_effects = {row[0] for row in q('SELECT answer_id FROM dialog_answer_effects')}
with_effects |= {row[0] for row in q('SELECT answer_id FROM dialog_passages')}
taken = set(q('SELECT map_id, cell_id FROM npc_placements')) | set(q('SELECT map_id, cell_id FROM map_exits'))
placed = defaultdict(set)
for npc, map_id in q('SELECT template_id, map_id FROM npc_placements'):
    placed[npc].add(map_id)


# ---------------------------------------------------------------- PNJ placés
def free_cell(map_id):
    """Une cellule libre près du centre de la carte, loin de ses sorties."""
    width, cells = q('SELECT width, cells FROM maps WHERE id = ?', map_id)[0]
    walk = [(BASE64[cells[k + 2]] & 56) >> 3 if BASE64[cells[k]] & 32 else 0 for k in range(0, len(cells), 10)]

    def position(cell):
        row, rest = divmod(cell, 2 * width - 1)
        return (rest - width + 0.5, row + 0.5) if rest >= width else (rest, row)
    centre = position(len(walk) // 2)
    usable = [cell for cell, kind in enumerate(walk) if kind > 1 and (map_id, cell) not in taken]
    return min(usable, key=lambda cell: (sum((a - b) ** 2 for a, b in zip(position(cell), centre)), cell))


placements = []
for map_id, cell, npc, orientation in script.placements:
    if map_id in placed[npc]:
        continue
    cell = cell if cell is not None else free_cell(map_id)
    if (map_id, cell) in taken:
        problems.append(f'cellule {cell} de la carte {map_id} prise')
    taken.add((map_id, cell))
    placed[npc].add(map_id)
    placements.append((map_id, cell, npc, orientation))

for effect in script.effects.values():
    if effect['go'] and effect['go'][1] is None:
        effect['go'] = (effect['go'][0], free_cell(effect['go'][0]))

# ---------------------------------------------------------------- questions et réponses
greeted = {question for entries in script.greetings.values() for _, _, _, question, _ in entries}
asked = greeted | set(script.answers) | {found['then'] for found in script.effects.values() if found['then']}
asked |= {found['refused'] for found in script.effects.values() if found['refused']}
final_answers = {}
for question, (replies, only) in script.answers.items():
    kept = [] if only else [answer for answer in old_answers[question]
                            if answer in with_effects or answer in script.effects]
    final_answers[question] = list(dict.fromkeys(list(replies) + kept))
offered = {answer for replies in final_answers.values() for answer in replies}
offered_anywhere = offered | {answer for question, replies in old_answers.items() if question not in final_answers
                              for answer in replies}
for answer in sorted(set(script.effects) - offered_anywhere):
    problems.append(f'réponse {answer} jamais proposée')
for question in sorted(asked):
    if question not in question_text:
        problems.append(f'question {question} sans texte')
for answer in sorted(offered - set(answer_text)):
    problems.append(f'réponse {answer} sans texte')
for question, replies in old_answers.items():
    for answer in set(replies) & set(script.effects):
        if question not in final_answers:
            print(f'à vérifier : la réponse {answer} sert aussi à la question {question}')

lines += ['-- Dialogues des quêtes hors Incarnam (EMU129-117), générés par tools/generate_quest_dialogs_migration.py.',
          '-- Ne pas modifier à la main : relancer le générateur.', '']
quest_rows, step_rows, objective_rows = script.new_quests, script.new_steps, script.new_objectives
insert('quests', 'id, name', quest_rows)
insert('quest_steps', 'id, quest_id, position, name, experience, kamas', step_rows)
insert('quest_objectives', 'id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity',
       objective_rows)
insert('dialog_questions', 'id, text', [(i, question_text[i]) for i in sorted(asked - known_questions)
                                        if i in question_text])
insert('dialog_answers', 'id, text', [(i, answer_text[i]) for i in sorted((offered | set(script.effects)) - known_answers)
                                      if i in answer_text])
delete('dialog_question_answers', 'question_id', set(final_answers))
insert('dialog_question_answers', 'question_id, position, answer_id',
       [(question, rank, answer) for question, replies in sorted(final_answers.items())
        for rank, answer in enumerate(replies)])
plain = {answer: dict(script.PLAIN) for answer in offered - with_effects - set(script.effects)}
effects = {**script.effects, **plain}
for table in ('cost_items', 'costs', 'effects', 'rewards', 'quests', 'fights', 'experience', 'jobs'):
    delete(f'dialog_answer_{table}', 'answer_id', set(effects))
rows = sorted(effects.items())
insert('dialog_answer_effects', 'answer_id, position, effect, next_question_id, map_id, cell_id',
       [(a, 0) + (('ASK_QUESTION', e['then'], None, None) if e['then'] else ('TELEPORT', None) + e['go'] if e['go']
                  else ('CLOSE', None, None, None)) for a, e in rows])
insert('dialog_answer_costs', 'answer_id, kamas, unless_owned_item_id, refused_question_id',
       [(a, e['kamas'], e['unless'], e['refused']) for a, e in rows if e['kamas'] or e['take'] or e['unless']])
insert('dialog_answer_cost_items', 'answer_id, item_template_id, quantity, consumed',
       [(a, item, count, 1) for a, e in rows for item, count in e['take']])
insert('dialog_answer_rewards', 'answer_id, position, item_template_id, quantity, kamas',
       [(a, rank, item, count, None) for a, e in rows for rank, (item, count) in enumerate(e['give'])]
       + [(a, len(e['give']), None, None, e['earn']) for a, e in rows if e['earn']])
insert('dialog_answer_quests', 'answer_id, position, action, quest_id, objective_id',
       [(a, 0, 'START_QUEST', e['start'], None) for a, e in rows if e['start']]
       + [(a, rank, 'COMPLETE_OBJECTIVE', None, objective) for a, e in rows
          for rank, objective in enumerate(e['complete'], 1)])
insert('dialog_answer_fights', 'answer_id, position, monster_id, grade',
       [(a, rank) + monster for a, e in rows for rank, monster in enumerate(e['fight'])])

# ---------------------------------------------------------------- accueils
conditions = script.GREETING_CONDITIONS
scripted = {quest for entries in script.greetings.values() for _, quest, _, _, _ in entries}
greeting_rows = []
for npc, entries in sorted(script.greetings.items()):
    kept = [(script.STEP, quest, situation, question, dict(zip(conditions, rest)))
            for quest, situation, question, *rest in q(
                f"SELECT quest_id, situation, question_id, {', '.join(conditions)} FROM npc_quest_greetings "
                'WHERE npc_template_id = ? ORDER BY position', npc) if quest not in scripted]
    ordered = sorted(entries, key=lambda entry: entry[0]) + kept
    greeting_rows += [(npc, rank, quest, situation, question) + tuple(found.get(name) for name in conditions)
                      for rank, (_, quest, situation, question, found) in enumerate(ordered)]
delete('npc_quest_greetings', 'npc_template_id', set(script.greetings))
delete('npc_quest_greetings', 'quest_id', scripted)
insert('npc_placements', 'map_id, cell_id, template_id, orientation', placements)
insert('npc_quest_greetings', 'npc_template_id, position, quest_id, situation, question_id, ' + ', '.join(conditions),
       greeting_rows)

# ---------------------------------------------------------------- objectifs et récompenses
for objective, columns in sorted(script.objective_changes.items()):
    lines.append(f"UPDATE quest_objectives SET {', '.join(f'{name} = {value}' for name, value in columns.items())} "
                 f'WHERE id = {objective};')
delete('quest_objective_maps', 'objective_id', set(script.objective_maps))
insert('quest_objective_maps', 'objective_id, map_id',
       [(objective, map_id) for objective, maps in sorted(script.objective_maps.items()) for map_id in sorted(set(maps))])
rank_of = dict(q('SELECT step_id, MAX(position) + 1 FROM quest_step_reward_items GROUP BY step_id'))
insert('quest_step_reward_items', 'step_id, position, item_template_id, quantity',
       [(step, rank_of.get(step, 0) + rank, item, count) for step, items in sorted(script.step_items.items())
        for rank, (item, count) in enumerate(items)])
known_drops = {(monster, item) for monster, item in q('SELECT monster_id, item_template_id FROM monster_drops')}
insert('monster_drops', 'monster_id, item_template_id, percent, threshold, max_per_fight, availability, drop_condition, '
       'condition_value', [(monster, item, 100, 0, 1, 'PERMANENT', 'ONGOING_QUEST', quest)
                           for monster, item, quest in script.drops if (monster, item) not in known_drops])

sold = set(q('SELECT npc_template_id, item_template_id FROM npc_sales'))
rank_of = dict(q('SELECT npc_template_id, MAX(position) + 1 FROM npc_sales GROUP BY npc_template_id'))
for npc, item in script.sales:
    if (npc, item) not in sold:
        insert('npc_sales', 'npc_template_id, position, item_template_id', [(npc, rank_of.get(npc, 0), item)])
        rank_of[npc] = rank_of.get(npc, 0) + 1

open(OUT, 'w', encoding='utf-8').write('\n'.join(lines) + '\n')

# ---------------------------------------------------------------- chaque quête va-t-elle à son terme ?
conn.executescript(open(OUT, encoding='utf-8').read())
if conn.execute('PRAGMA foreign_key_check').fetchall():
    problems.append(f"clefs étrangères : {conn.execute('PRAGMA foreign_key_check').fetchall()[:5]}")
starts = defaultdict(set)
for answer, quest in q("SELECT answer_id, quest_id FROM dialog_answer_quests WHERE quest_id IS NOT NULL"):
    starts[quest].add(answer)
by_dialog = {row[0] for row in q('SELECT objective_id FROM dialog_answer_quests WHERE objective_id IS NOT NULL')}
standing = {row[0] for row in q('SELECT template_id FROM npc_placements')}
gifts = {row[0] for row in q('SELECT item_template_id FROM dialog_answer_rewards UNION '
                             'SELECT item_template_id FROM quest_step_reward_items')}
fought = {row[0] for row in q('SELECT monster_id FROM dialog_answer_fights UNION '
                              'SELECT monster_id FROM fixed_monster_group_members UNION '
                              'SELECT monster_id FROM map_monster_candidates')}
sources = gifts | {row[0] for row in q('SELECT item_template_id FROM npc_sales')}
sources |= {item for monster, item in q('SELECT monster_id, item_template_id FROM monster_drops') if monster in fought}
sources |= {row[0] for row in q(script.CRAFTED)}

reachable = {row[0] for row in q('SELECT greeting_question_id FROM npc_templates t WHERE greeting_question_id IS NOT NULL '
                                 'AND EXISTS (SELECT 1 FROM npc_placements p WHERE p.template_id = t.id)')}
reachable |= {row[0] for row in q('SELECT question_id FROM npc_quest_greetings g WHERE EXISTS '
                                  '(SELECT 1 FROM npc_placements p WHERE p.template_id = g.npc_template_id)')}
reachable |= {row[0] for row in q('SELECT question_id FROM npc_map_greetings')}
replies_of, following, given = defaultdict(set), dict(q(
    'SELECT answer_id, next_question_id FROM dialog_answer_effects WHERE next_question_id IS NOT NULL')), set()
for question, answer in q('SELECT question_id, answer_id FROM dialog_question_answers'):
    replies_of[question].add(answer)
waiting = list(reachable)
while waiting:
    for answer in replies_of[waiting.pop()]:
        given.add(answer)
        after = following.get(answer)
        if after and after not in reachable:
            reachable.add(after)
            waiting.append(after)
completed_by = defaultdict(set)
for answer, objective in q('SELECT answer_id, objective_id FROM dialog_answer_quests WHERE objective_id IS NOT NULL'):
    completed_by[objective].add(answer)
for quest in sorted(scripted):
    if not starts[quest] & given:
        problems.append(f'quête {quest} : ne commence jamais')
    for objective, kind, npc, item, monster in q(
            'SELECT o.id, o.type, o.npc_template_id, o.item_template_id, o.monster_id FROM quest_objectives o '
            'JOIN quest_steps s ON s.id = o.step_id WHERE s.quest_id = ?', quest):
        what = f'quête {quest}, objectif {objective} (type {kind})'
        if objective in by_dialog:
            if not completed_by[objective] & given:
                problems.append(f'{what} : la réponse qui le remplit est hors d\'atteinte')
        elif kind in (TALK, SHOW, BRING, RETURN):
            if npc not in standing:
                problems.append(f'{what} : {names.get(npc)} ({npc}) n\'est sur aucune carte')
            if item and item not in sources:
                problems.append(f'{what} : objet {item} introuvable')
        elif kind in (MAP, AREA):
            if not q('SELECT 1 FROM quest_objective_maps WHERE objective_id = ?', objective):
                problems.append(f'{what} : aucune carte')
        elif kind in (ONE_FIGHT, DEFEAT):
            if monster not in fought:
                problems.append(f'{what} : monstre {monster} introuvable')
        else:
            problems.append(f'{what} : rien ne le remplit')
for item in sorted({item for e in effects.values() for item, _ in e['take']} - sources):
    problems.append(f'objet {item} demandé par une réponse, introuvable')
for npc in sorted(set(script.greetings) - standing):
    problems.append(f'{names.get(npc)} ({npc}) n\'est sur aucune carte')
print(f'{len(scripted)} quêtes, {len(placements)} PNJ placés, {len(asked)} questions, {len(effects)} réponses')
print('\n'.join(problems))
sys.exit(bool(problems))
