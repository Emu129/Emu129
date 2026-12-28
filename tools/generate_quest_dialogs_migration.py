#!/usr/bin/env python3
"""Génère les migrations des dialogues de quêtes : V75 (groupe world), V83 (cities), V85 (orders),
V88 (advanced_bonta), V90 (advanced_brakmar), V91 (dopples)
, V92 (souls)
et V93 (resets).

Les scripts de quête sont écrits à la main dans tools/quest_dialogs, d'après les textes du client et les quelques
scripts publics StarLoco. Le générateur ajoute les questions et réponses manquantes, place les PNJ, puis vérifie que
chaque quête peut aller de son premier dialogue à sa fin.

Usage : python3 generate_quest_dialogs_migration.py <groupe> <world.db migré juste avant> <lang/text> <sortie.sql>
"""
import json
import re
import sqlite3
import sys
from collections import defaultdict

from quest_dialogs import load, script

BASE64 = {c: i for i, c in enumerate('abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_')}
GROUP, WORLD_DB, LANG, OUT = sys.argv[1:5]
TITLE, SCHEMA = load(GROUP)
# Copie en mémoire : la vérification finale y rejoue la migration sans toucher au fichier.
conn = sqlite3.connect(':memory:')
sqlite3.connect(WORLD_DB).backup(conn)
q = lambda sql, *args: conn.execute(sql, args).fetchall()
has_column = lambda table, column: any(row[1] == column for row in q(f'PRAGMA table_info({table})'))
conn.executescript(SCHEMA)
conn.execute('PRAGMA foreign_keys = ON')
TALK, SHOW, BRING, MAP, AREA, ONE_FIGHT, DEFEAT, RETURN, ESCORT = 1, 2, 3, 4, 5, 6, 7, 9, 10
MILITIAMAN, CAPTURE_CHANCE = 296, 705
NESTED_LIST = r'\[(?:[^\[\]]|\[(?:[^\[\]]|\[[^\[\]]*\])*\])*\]'
SOULS, KRALAMOURE_SOUL = 12, 9720
lines, problems = [], []


def client_texts(kind):
    text = open(f'{LANG}/dialog_fr.txt', encoding='utf-8').read()
    return {int(k): json.loads(f'"{v}"') for k, v in re.findall(rf'D\.{kind}\[(\d+)\] = "(.*?)";\n', text)}


def client_records(file, table, ids):
    """Champs simples (textes et nombres) de ces lignes d'une table du client, et ses récompenses de quête."""
    text, found = open(f'{LANG}/{file}_fr.txt', encoding='utf-8').read(), {}
    for wanted in ids:
        record = re.search(rf'^{re.escape(table)}\[{wanted}\] = (.*);$', text, re.M).group(1)
        fields = dict(re.findall(rf'(?:[{{ ])(\w+): ("(?:\\.|[^"\\])*"|{NESTED_LIST}|[-\w]+)', record))
        found[wanted] = json.loads(record) if record.startswith('"') else {
            name: json.loads(value) for name, value in fields.items()}
    return found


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
names = dict(q('SELECT id, name FROM npc_templates')) | {found[0]: found[1] for found in script.new_npcs}
with_effects = {row[0] for row in q('SELECT answer_id FROM dialog_answer_effects')}
with_effects |= {row[0] for row in q('SELECT answer_id FROM dialog_passages')}
taken = set(q('SELECT map_id, cell_id FROM npc_placements')) | set(q('SELECT map_id, cell_id FROM map_exits'))
taken |= set(q('SELECT map_id, cell_id FROM fixed_monster_groups'))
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

guardians = []
for map_id, cell, monster in script.guardians:
    cell = cell if cell is not None else free_cell(map_id)
    taken.add((map_id, cell))
    guardians.append((map_id, cell, monster))

for effect in script.effects.values():
    if effect['go'] and effect['go'][1] is None:
        effect['go'] = (effect['go'][0], free_cell(effect['go'][0]))

# ---------------------------------------------------------------- questions et réponses
greeted = {question for entries in script.greetings.values() for _, _, _, question, _ in entries}
asked = greeted | set(script.answers) | {found['then'] for found in script.effects.values() if found['then']}
asked |= {found['refused'] for found in script.effects.values() if found['refused']}
asked |= {target for targets in script.redirects.values() for _, target in targets}
asked |= set(script.base_questions.values()) | {found[4] for found in script.new_npcs if found[4]}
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

lines += [f'-- {TITLE}, générés par tools/generate_quest_dialogs_migration.py {GROUP}.',
          '-- Ne pas modifier à la main : relancer le générateur.', '']
if SCHEMA:
    lines.append(SCHEMA)
quest_names = client_records('quests', 'Q.q', [quest for quest, _ in script.client_quests])
for quest, steps in script.client_quests:
    script.new_quests.append((quest, quest_names[quest]))
    for rank, (step, record) in enumerate(client_records('quests', 'Q.s', steps).items()):
        script.new_steps.append((step, quest, rank, record['n'].strip(), record['r'][0] or 0, record['r'][1] or 0))
        script.step_items[step] += tuple(tuple(share) for share in record['r'][2] or ())
        script.new_objectives.extend((objective, step, order, 0, None, None, None, 1)
                                     for order, objective in enumerate(steps[step]))
quest_rows, step_rows, objective_rows = script.new_quests, script.new_steps, script.new_objectives
insert('item_templates', 'id, type_id, name, level, weight, price',
       [(i, record['t'], record['n'].strip(), record.get('l', 1), record.get('w', 0), record.get('p', 0))
        for i, record in client_records('items', 'I.u', sorted(set(script.new_items))).items()])
insert('dialog_questions', 'id, text', [(i, question_text[i]) for i in sorted(asked - known_questions)
                                        if i in question_text])
insert('dialog_answers', 'id, text', [(i, answer_text[i]) for i in sorted((offered | set(script.effects)) - known_answers)
                                      if i in answer_text])
insert('npc_templates', 'id, name, gfx_id, scale_x, scale_y, gender, greeting_question_id',
       [(npc, name, gfx, 100, 100, gender, greeting) for npc, name, gfx, gender, greeting in script.new_npcs])
insert('quests', 'id, name', quest_rows)
insert('quest_steps', 'id, quest_id, position, name, experience, kamas', step_rows)
insert('quest_objectives', 'id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity',
       objective_rows)
for npc, question in sorted(script.base_questions.items()):
    lines.append(f'UPDATE npc_templates SET greeting_question_id = {question} WHERE id = {npc};')
named = {row[0] for row in q('SELECT question_id FROM dialog_question_parameters')}
if GROUP != 'world':
    insert('dialog_question_parameters', 'question_id, position, parameter',
           [(i, 0, 'PLAYER_NAME') for i in sorted(asked - named) if '#1' in question_text.get(i, '')])
delete('dialog_question_answers', 'question_id', set(final_answers))
insert('dialog_question_answers', 'question_id, position, answer_id',
       [(question, rank, answer) for question, replies in sorted(final_answers.items())
        for rank, answer in enumerate(replies)])
plain = {answer: dict(script.PLAIN) for answer in offered - with_effects - set(script.effects)}
effects = {**script.effects, **plain}
for table in ('cost_items', 'costs', 'effects', 'rewards', 'quests', 'fights', 'experience', 'jobs'):
    delete(f'dialog_answer_{table}', 'answer_id', set(effects))
for table in ('compasses', 'alignments', 'quest_steps', 'order_exits', 'matching_fights', 'looks'):
    if has_column(f'dialog_answer_{table}', 'answer_id'):
        delete(f'dialog_answer_{table}', 'answer_id',
               set(effects) & {row[0] for row in q(f'SELECT answer_id FROM dialog_answer_{table}')})
rows = sorted(effects.items())
insert('dialog_answer_effects', 'answer_id, position, effect, next_question_id, map_id, cell_id',
       [(a, 0) + (('ASK_QUESTION', e['then'], None, None) if e['then'] else ('TELEPORT', None) + e['go'] if e['go']
                  else ('CLOSE', None, None, None)) for a, e in rows])
own_currency = has_column('dialog_answer_costs', 'own_currency')
insert('dialog_answer_costs', 'answer_id, kamas, unless_owned_item_id, refused_question_id'
       + (', own_currency' if own_currency else ''),
       [(a, e['kamas'], e['unless'], e['refused']) + ((e['own'],) if own_currency else ()) for a, e in rows
        if e['kamas'] or e['take'] or e['unless'] or e['own']])
from_level = has_column('dialog_answer_cost_items', 'from_level')
insert('dialog_answer_cost_items', 'answer_id, item_template_id, quantity, consumed' + (', from_level' if from_level else ''),
       [(a, item, count, 1) + (((*level, 1)[:1]) if from_level else ()) for a, e in rows for item, count, *level in e['take']])
insert('dialog_answer_rewards', 'answer_id, position, item_template_id, quantity, kamas',
       [(a, rank, item, count, None) for a, e in rows for rank, (item, count) in enumerate(e['give'])]
       + [(a, len(e['give']), None, None, e['earn']) for a, e in rows if e['earn']])
insert('dialog_answer_quests', 'answer_id, position, action, quest_id, objective_id',
       [(a, 0, 'START_QUEST', e['start'], None) for a, e in rows if isinstance(e['start'], int)]
       + [(a, rank, 'START_NEXT_QUEST', quest, None) for a, e in rows if isinstance(e['start'], list)
          for rank, quest in enumerate(e['start'])]
       + [(a, rank, 'COMPLETE_OBJECTIVE', None, objective) for a, e in rows
          for rank, objective in enumerate(e['complete'], 1)])
insert('dialog_answer_fights', 'answer_id, position, monster_id, grade',
       [(a, rank) + monster for a, e in rows for rank, monster in enumerate(e['fight'])])
insert('dialog_answer_matching_fights', 'answer_id, monster_id', [(a, e['matching']) for a, e in rows if e['matching']])
insert('dialog_answer_soul_deliveries', 'answer_id, npc_template_id', [(a, e['souls']) for a, e in rows if e['souls']])
insert('dialog_answer_services', 'answer_id, service', [(a, e['service']) for a, e in rows if e['service']])
insert('dialog_answer_looks', 'answer_id, gfx_id', [(a, e['look']) for a, e in rows if e['look']])
insert('dialog_answer_breed_spells', 'answer_id, breed_id, spell_id',
       [(a, breed, spell) for a, spells in sorted(script.breed_spells.items()) for breed, spell in sorted(spells.items())])
insert('npc_currencies', 'npc_template_id, item_template_id', sorted(script.currencies.items()))

if script.answer_conditions:
    delete('dialog_answer_conditions', 'answer_id', set(script.answer_conditions))
    insert('dialog_answer_conditions', 'answer_id, expression', sorted(script.answer_conditions.items()))
if script.redirects:
    delete('dialog_question_redirects', 'question_id', set(script.redirects))
    insert('dialog_question_redirects', 'question_id, position, expression, target_question_id',
           [(question, rank) + target for question, targets in sorted(script.redirects.items())
            for rank, target in enumerate(targets)])
insert('dialog_answer_alignments', 'answer_id, alignment, level', [(a,) + e['raise_to'] for a, e in rows if e['raise_to']])
insert('dialog_answer_quest_steps', 'answer_id, step_id', [(a, e['move_to']) for a, e in rows if e['move_to']])
insert('dialog_answer_order_exits', 'answer_id', [(a,) for a, e in rows if e['leave_order']])
insert('dialog_answer_compasses', 'answer_id, map_id', [(a, e['compass']) for a, e in rows if e['compass']])
insert('quest_alignment_levels', 'quest_id, alignment, level',
       [(quest,) + found for quest, found in sorted(script.city_levels.items())])

insert('quest_specializations', 'quest_id, specialization_id', sorted(script.trials.items()))

# ---------------------------------------------------------------- accueils
conditions = [name for name in script.GREETING_CONDITIONS if has_column('npc_quest_greetings', name)]
scripted = {quest for entries in script.greetings.values() for _, quest, _, _, _ in entries}
greeting_rows = []


def mingled(known, added):
    """À situation égale, les anciens accueils passent devant ; leur ordre entre eux ne change pas."""
    ranks = {'VISITED': script.VISITED, 'ONGOING': script.STEP, 'AVAILABLE': script.OFFER, 'FINISHED': script.FINISHED}
    ranked, rank = [], script.DONE
    for entry in known:
        done = entry[2] == 'VISITED' and entry[4].get('finished_quest_id')
        rank = max(rank, script.DONE if done else ranks.get(entry[2], script.VISITED))
        ranked.append((rank,) + entry[1:])
    return sorted(ranked + added, key=lambda entry: entry[0])


for npc, entries in sorted(script.greetings.items()):
    kept = [(script.STEP, quest, situation, question, dict(zip(conditions, rest)))
            for quest, situation, question, *rest in q(
                f"SELECT quest_id, situation, question_id, {', '.join(conditions)} FROM npc_quest_greetings "
                'WHERE npc_template_id = ? ORDER BY position', npc) if quest not in scripted]
    ordered = mingled(kept, entries) if npc in script.mingling else sorted(entries, key=lambda entry: entry[0]) + kept
    greeting_rows += [(npc, rank, quest, situation, question) + tuple(found.get(name) for name in conditions)
                      for rank, (_, quest, situation, question, found) in enumerate(ordered)]
delete('npc_quest_greetings', 'npc_template_id', set(script.greetings))
delete('npc_quest_greetings', 'quest_id', scripted)
for npc, map_id in script.withdrawals:
    lines.append(f'DELETE FROM npc_placements WHERE template_id = {npc} AND map_id = {map_id};')
insert('npc_placements', 'map_id, cell_id, template_id, orientation', placements)
first_group = q('SELECT MAX(id) + 1 FROM fixed_monster_groups')[0][0]
insert('fixed_monster_groups', 'id, map_id, cell_id',
       [(first_group + rank, map_id, cell) for rank, (map_id, cell, _) in enumerate(guardians)])
insert('fixed_monster_group_members', 'group_id, position, monster_id, min_grade, max_grade',
       [(first_group + rank, 0, monster, 1, q('SELECT MAX(grade) FROM monster_grades WHERE monster_id = ?', monster)[0][0])
        for rank, (_, _, monster) in enumerate(guardians)])
insert('npc_quest_greetings', 'npc_template_id, position, quest_id, situation, question_id, ' + ', '.join(conditions),
       greeting_rows)

# ---------------------------------------------------------------- objectifs et récompenses
for objective, columns in sorted(script.objective_changes.items()):
    lines.append(f"UPDATE quest_objectives SET {', '.join(f'{name} = {value}' for name, value in columns.items())} "
                 f'WHERE id = {objective};')
for step, kamas in sorted(script.step_kamas.items()):
    lines.append(f'UPDATE quest_steps SET kamas = {kamas} WHERE id = {step};')
for step in script.final_steps:
    lines.append(f'UPDATE quest_steps SET ends_quest = 1 WHERE id = {step};')
insert('quest_repeats', 'quest_id, hours', sorted(script.repeats.items()))
if script.quest_jobs:
    insert('quest_jobs', 'quest_id, job_id', sorted(script.quest_jobs.items()))
insert('quest_step_level_rewards', 'step_id, min_level, experience, kamas',
       [(step,) + share for step, shares in sorted(script.level_rewards.items()) for share in shares])
delete('quest_objective_maps', 'objective_id', set(script.objective_maps))
insert('quest_objective_maps', 'objective_id, map_id',
       [(objective, map_id) for objective, maps in sorted(script.objective_maps.items()) for map_id in sorted(set(maps))])
rank_of = dict(q('SELECT step_id, MAX(position) + 1 FROM quest_step_reward_items GROUP BY step_id'))
insert('quest_step_reward_items', 'step_id, position, item_template_id, quantity',
       [(step, rank_of.get(step, 0) + rank, item, count) for step, items in sorted(script.step_items.items())
        for rank, (item, count) in enumerate(items)])
known_drops = {(monster, item) for monster, item in q('SELECT monster_id, item_template_id FROM monster_drops')}
insert('monster_drops', 'monster_id, item_template_id, percent, threshold, max_per_fight, availability, drop_condition, '
       'condition_value', [(monster, item, percent, 0, 1, 'PERMANENT', 'ONGOING_QUEST' if quest else 'NONE', quest)
                           for monster, item, quest, percent in script.drops if (monster, item) not in known_drops])

insert('open_workshop_recipes', 'skill_id, item_template_id', [found[:2] for found in script.open_recipes])
insert('skill_recipes', 'skill_id, item_template_id', [found[:2] for found in script.recipes])
insert('recipe_ingredients', 'item_template_id, ingredient_template_id, quantity',
       [(item, ingredient, count) for _, item, ingredients in script.open_recipes + script.recipes
        for ingredient, count in ingredients.items()])

rank_of = dict(q('SELECT npc_template_id, MAX(position) + 1 FROM npc_barters GROUP BY npc_template_id'))
offers = []
for npc, item, quantity, cost in script.barters:
    offers.append((npc, rank_of.get(npc, 0), item, quantity, cost))
    rank_of[npc] = offers[-1][1] + 1
insert('npc_barters', 'npc_template_id, position, item_template_id, quantity', [offer[:4] for offer in offers])
insert('npc_barter_costs', 'npc_template_id, position, item_template_id, quantity',
       [(npc, rank) + share for npc, rank, _, _, cost in offers for share in cost])

sold = set(q('SELECT npc_template_id, item_template_id FROM npc_sales'))
rank_of = dict(q('SELECT npc_template_id, MAX(position) + 1 FROM npc_sales GROUP BY npc_template_id'))
for npc, item in script.sales:
    if (npc, item) not in sold:
        insert('npc_sales', 'npc_template_id, position, item_template_id', [(npc, rank_of.get(npc, 0), item)])
        rank_of[npc] = rank_of.get(npc, 0) + 1

for stone, (chance, power) in sorted(script.soul_powers.items()):
    lines.append(f'UPDATE item_template_effects SET min_value = {chance}, max_value = {chance + power} '
                 f'WHERE template_id = {stone} AND effect_id = {CAPTURE_CHANCE};')
if script.uncapturable:
    lines.append(f"UPDATE monsters SET capturable = FALSE WHERE id IN ({', '.join(map(str, sorted(script.uncapturable)))});")

for monster, rows in sorted(script.graded.items()):
    known = dict(q('SELECT 0, MAX(grade) FROM monster_grades WHERE monster_id = ?', monster))[0]
    for grade, columns in enumerate(rows[:known], 1):
        lines.append(f"UPDATE monster_grades SET {', '.join(f'{name} = {value}' for name, value in columns.items())} "
                     f'WHERE monster_id = {monster} AND grade = {grade};')
    for grade, columns in enumerate(rows[known:], known + 1):
        insert('monster_grades', 'monster_id, grade, ' + ', '.join(columns), [(monster, grade, *columns.values())])
        lines.append('INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)\n'
                     f'SELECT monster_id, {grade}, position, spell_id, spell_level FROM monster_grade_spells '
                     f'WHERE monster_id = {monster} AND grade = {known};')

# Le niveau fait le reste : huit points d'action, un coup au corps à corps et un à distance, comme les miliciens.
for monster, life in script.fighters:
    lines.append(f'UPDATE monster_grades SET life = level * {life}, action_points = 8, movement_points = 4, '
                 f'initiative = level * 5, strength = level * 2, wisdom = level, intelligence = level * 2 '
                 f'WHERE monster_id = {monster};')
    lines.append('INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)\n'
                 f'SELECT {monster}, g.grade, s.position, s.spell_id, s.spell_level FROM monster_grades g '
                 f'JOIN monster_grade_spells s ON s.monster_id = {MILITIAMAN} AND s.grade = g.grade '
                 f'WHERE g.monster_id = {monster};')

open(OUT, 'w', encoding='utf-8').write('\n'.join(lines) + '\n')

# ---------------------------------------------------------------- chaque quête va-t-elle à son terme ?
conn.executescript(open(OUT, encoding='utf-8').read().replace(SCHEMA, ''))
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
if q("SELECT 1 FROM sqlite_master WHERE name = 'dialog_answer_matching_fights'"):
    fought |= {row[0] for row in q('SELECT monster_id FROM dialog_answer_matching_fights')}
sources = gifts | {row[0] for row in q('SELECT item_template_id FROM npc_sales')}
sources |= {item for monster, item in q('SELECT monster_id, item_template_id FROM monster_drops') if monster in fought}
sources |= {row[0] for row in q(script.CRAFTED)}
sources |= {found[1] for found in script.open_recipes}
if has_column('quest_objectives', 'found_item_id'):
    sources |= {row[0] for row in q('SELECT found_item_id FROM quest_objectives')}

reachable = {row[0] for row in q('SELECT greeting_question_id FROM npc_templates t WHERE greeting_question_id IS NOT NULL '
                                 'AND EXISTS (SELECT 1 FROM npc_placements p WHERE p.template_id = t.id)')}
reachable |= {row[0] for row in q('SELECT question_id FROM npc_quest_greetings g WHERE EXISTS '
                                  '(SELECT 1 FROM npc_placements p WHERE p.template_id = g.npc_template_id)')}
reachable |= {row[0] for row in q('SELECT question_id FROM npc_map_greetings')}
replies_of, following, given = defaultdict(set), dict(q(
    'SELECT answer_id, next_question_id FROM dialog_answer_effects WHERE next_question_id IS NOT NULL')), set()
for question, answer in q('SELECT question_id, answer_id FROM dialog_question_answers'):
    replies_of[question].add(answer)
elsewhere = defaultdict(set)
for question, target in q('SELECT question_id, target_question_id FROM dialog_question_redirects') if GROUP != 'world' else ():
    elsewhere[question].add(target)
reachable |= {target for question in reachable for target in elsewhere[question]}
waiting = list(reachable)
while waiting:
    for answer in replies_of[waiting.pop()]:
        given.add(answer)
        after = following.get(answer)
        if after and after not in reachable:
            reachable.add(after)
            waiting.append(after)
if script.soul_powers:
    sources.add(KRALAMOURE_SOUL)  # sa pierre se remplit en le battant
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
        elif kind in (MAP, AREA) or kind == ESCORT and item:
            if item and item not in sources:
                problems.append(f'{what} : objet {item} introuvable')
            if not q('SELECT 1 FROM quest_objective_maps WHERE objective_id = ?', objective):
                problems.append(f'{what} : aucune carte')
        elif kind == SOULS:
            if not q('SELECT answer_id FROM dialog_answer_soul_deliveries WHERE npc_template_id = ?', npc):
                problems.append(f"{what} : aucune réponse ne lui donne d'âmes")
        elif kind in (ONE_FIGHT, DEFEAT) or monster:
            if monster not in fought:
                problems.append(f'{what} : monstre {monster} introuvable')
        else:
            problems.append(f'{what} : rien ne le remplit')
for item in sorted({item for e in effects.values() for item, *_ in e['take']} - sources - script.shop_items):
    problems.append(f'objet {item} demandé par une réponse, introuvable')
for npc in sorted(set(script.greetings) - standing):
    problems.append(f'{names.get(npc)} ({npc}) n\'est sur aucune carte')
print(f'{len(scripted)} quêtes, {len(placements)} PNJ placés, {len(asked)} questions, {len(effects)} réponses')
print('\n'.join(problems))
sys.exit(bool(problems))
