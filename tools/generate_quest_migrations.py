#!/usr/bin/env python3
"""Génère la migration monde des quêtes 1.29 (EMU129-6).

Sources :
  - fichier lang du client (quests_fr.txt) : noms, étapes et récompenses (Q.s[].r), objectifs (Q.o : type et
    paramètres) ;
  - base publique StarLoco (game.sql) : ce que le client ne contient pas, à savoir l'ordre des étapes d'une
    quête (quest.steps), l'étape de chaque objectif (quest_objective.quest_step), les réponses de dialogue qui
    donnent une quête (npc_reponses_actions de type 40) et les questions d'accueil qui dépendent d'une quête
    (npc_questions.cond « QE!quête » ou « QT!quête », avec la question ifFalse sinon) ;
  - base monde déjà migrée (SQLite) : PNJ, objets, monstres, sorts, questions et réponses connus.

Usage :
  python3 -I generate_quest_migrations.py <game.sql> <quests_fr.txt> <world.db> <sortie.sql> <couverture.md>

Les quêtes 183 et 184 (déjà en base, V46) sont laissées telles quelles. Une quête dont un objectif vise un PNJ,
un objet ou un monstre absent de la base est écartée (listée dans le rapport de couverture).
"""
import json
import re
import sqlite3
import sys
from collections import defaultdict

ALREADY_IN_BASE = {183, 184}
# Quêtes dont les objectifs dépendent de la classe du personnage : pas encore gérées par le moteur.
PER_BREED = {172}
# Types d'objectif que le serveur remplit tout seul : aller voir, montrer, rapporter, vaincre en un combat,
# vaincre, retourner voir.
AUTOMATIC_TYPES = {1, 2, 3, 6, 7, 9}


def sql_rows(text, table):
    rows = []
    for match in re.finditer(r"INSERT INTO `%s` VALUES \((.*?)\);\n" % table, text):
        body, values, current, quoted, index = match.group(1), [], '', False, 0
        while index < len(body):
            char = body[index]
            if quoted:
                if char == '\\':
                    current += body[index + 1]
                    index += 2
                    continue
                if char == "'":
                    quoted = False
                else:
                    current += char
            elif char == "'":
                quoted = True
            elif char == ',':
                values.append(current.strip())
                current = ''
            else:
                current += char
            index += 1
        values.append(current.strip())
        rows.append(values)
    return rows


def lang_quests(path):
    text = open(path, encoding='utf-8').read()
    data = {'q': {}, 's': {}, 'o': {}}
    for kind, key, value in re.findall(r'Q\.([qso])\[(\d+)\] = (.*?);\n', text):
        if kind != 'q':
            value = re.sub(r'([{,]\s*)([a-z])\s*:', r'\1"\2":', value)
        data[kind][int(key)] = json.loads(value)
    return data


def npcs_offering_answers(world, migration):
    """Pour chaque réponse, les PNJ placés dont un accueil mène à une question qui la propose (V47 appliquée)."""
    base = sqlite3.connect(':memory:')
    world.backup(base)
    base.executescript(migration)
    asks = {}
    for answer, question in base.execute(
            'SELECT answer_id, next_question_id FROM dialog_answer_effects WHERE next_question_id IS NOT NULL'):
        asks.setdefault(answer, set()).add(question)
    answers = {}
    for question, answer in base.execute('SELECT question_id, answer_id FROM dialog_question_answers'):
        answers.setdefault(question, set()).add(answer)
    placed = {row[0] for row in base.execute('SELECT DISTINCT template_id FROM npc_placements')}
    roots = list(base.execute('SELECT id, greeting_question_id FROM npc_templates WHERE greeting_question_id > 0'))
    roots += list(base.execute("SELECT npc_template_id, question_id FROM npc_quest_greetings WHERE situation = 'AVAILABLE'"))
    offered = {}
    for npc, root in roots:
        if npc not in placed:
            continue
        seen, stack = set(), [root]
        while stack:
            question = stack.pop()
            if question in seen:
                continue
            seen.add(question)
            for answer in answers.get(question, ()):
                offered.setdefault(answer, set()).add(npc)
                stack.extend(asks.get(answer, ()))
    return offered


def quote(text):
    return "'" + text.replace("'", "''") + "'"


def main(game_sql, lang_path, world_db, output, coverage):
    source = open(game_sql, encoding='utf-8', errors='replace').read()
    lang = lang_quests(lang_path)
    world = sqlite3.connect(world_db)
    npcs = {row[0] for row in world.execute('SELECT id FROM npc_templates')}
    items = {row[0] for row in world.execute('SELECT id FROM item_templates')}
    monsters = {row[0] for row in world.execute('SELECT id FROM monsters')}
    spells = {row[0] for row in world.execute('SELECT id FROM spells')}
    questions = {row[0] for row in world.execute('SELECT id FROM dialog_questions')}
    answers = {row[0] for row in world.execute('SELECT id FROM dialog_answers')}
    question_answers = defaultdict(list)
    for question_id, answer_id in world.execute(
            'SELECT question_id, answer_id FROM dialog_question_answers ORDER BY question_id, position'):
        question_answers[question_id].append(answer_id)
    greeters = defaultdict(list)
    for npc_id, question_id in world.execute('SELECT id, greeting_question_id FROM npc_templates'):
        if question_id is not None:
            greeters[question_id].append(npc_id)

    objectives_of_step = defaultdict(list)
    for row in sql_rows(source, 'quest_objective'):
        for step in row[4].split(';'):
            if step:
                objectives_of_step[int(step)].append(int(row[0]))

    lines = ['-- Quêtes 1.29 importées (EMU129-6), générées par tools/generate_quest_migrations.py.',
             '-- Noms, étapes, objectifs et récompenses : fichier lang du client (quests_fr) ; ordre des étapes,',
             '-- étape de chaque objectif, réponses qui donnent une quête et accueils selon la quête : base publique',
             '-- StarLoco. Ne pas modifier à la main : relancer le générateur.', '']
    report = []
    imported = {}
    for row in sql_rows(source, 'quest'):
        quest_id = int(row[0])
        if quest_id in ALREADY_IN_BASE:
            continue
        name = lang['q'].get(quest_id)
        steps = [int(step) for step in row[3].split(';') if step]
        order = [int(objective) for objective in row[2].split(';') if objective]
        problems = []
        if name is None:
            problems.append('absente du client')
        built_steps = []
        for position, step_id in enumerate(steps):
            step = lang['s'].get(step_id)
            if step is None:
                problems.append('étape %d absente du client' % step_id)
                continue
            ids = sorted(objectives_of_step.get(step_id, []),
                         key=lambda objective: order.index(objective) if objective in order else 10_000 + objective)
            if not ids:
                problems.append('étape %d sans objectif' % step_id)
            built = []
            for objective_id in ids:
                objective = lang['o'].get(objective_id)
                if objective is None:
                    problems.append('objectif %d absent du client' % objective_id)
                    continue
                kind, params = objective['t'], objective['p']
                npc = item = monster = None
                quantity = 1
                if kind in (1, 9) and params:
                    npc = params[0]
                elif kind in (2, 3):
                    npc, item, quantity = params[0], params[1], params[2]
                elif kind in (6, 7):
                    monster, quantity = params[0], (params[1] if len(params) > 1 else 1)
                elif kind == 12:
                    npc, monster, quantity = params[0], params[1], params[2]
                if npc is not None and npc not in npcs:
                    problems.append('PNJ %s absent' % npc)
                if item is not None and item not in items:
                    problems.append('objet %s absent' % item)
                if monster is not None and monster not in monsters:
                    problems.append('monstre %s absent' % monster)
                built.append((objective_id, kind, npc, item, monster, max(1, int(quantity or 1))))
            reward = step.get('r') or []
            experience = int(reward[0] or 0) if len(reward) > 0 else 0
            kamas = int(reward[1] or 0) if len(reward) > 1 else 0
            reward_items = [(int(i), int(q)) for i, q in (reward[2] or [])] if len(reward) > 2 else []
            reward_spells = [int(s) for s in (reward[5] or [])] if len(reward) > 5 else []
            missing = [i for i, _ in reward_items if i not in items] + [s for s in reward_spells if s not in spells]
            if missing:
                problems.append('récompense absente %s' % missing)
            built_steps.append((step_id, position, step['n'], experience, kamas, reward_items, reward_spells, built))
        if quest_id in PER_BREED:
            problems.append('objectifs par classe : pas encore géré')
        if problems:
            report.append((quest_id, name or '?', 'écartée : ' + ', '.join(sorted(set(problems)))))
            continue
        imported[quest_id] = (name, built_steps)

    for quest_id, (name, built_steps) in sorted(imported.items()):
        lines.append('-- %d %s' % (quest_id, name))
        lines.append('INSERT INTO quests (id, name) VALUES (%d, %s);' % (quest_id, quote(name)))
        for step_id, position, step_name, experience, kamas, reward_items, reward_spells, built in built_steps:
            lines.append('INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES '
                         '(%d, %d, %d, %s, %d, %d);' % (step_id, quest_id, position, quote(step_name), experience,
                                                       kamas))
            for index, (item, quantity) in enumerate(reward_items):
                lines.append('INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) '
                             'VALUES (%d, %d, %d, %d);' % (step_id, index, item, quantity))
            for spell in sorted(set(reward_spells)):
                lines.append('INSERT INTO quest_step_reward_spells (step_id, spell_id) VALUES (%d, %d);'
                             % (step_id, spell))
            for index, (objective_id, kind, npc, item, monster, quantity) in enumerate(built):
                lines.append('INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, '
                             'item_template_id, monster_id, quantity) VALUES (%d, %d, %d, %d, %s, %s, %s, %d);'
                             % (objective_id, step_id, index, kind, npc if npc is not None else 'NULL',
                                item if item is not None else 'NULL', monster if monster is not None else 'NULL',
                                quantity))
        lines.append('')

    # Réponses qui donnent une quête. L'import des dialogues avait laissé de côté beaucoup de ces réponses : elles
    # sont rajoutées (texte du client) à la question qui les propose, avec la question qui les suit.
    dialog_text = open(lang_path.replace('quests_fr', 'dialog_fr'), encoding='utf-8').read()
    answer_texts = {int(k): json.loads('"' + v + '"') for k, v in re.findall(r'D\.a\[(\d+)\] = "(.*?)";\n',
                                                                            dialog_text)}
    sl_questions = {int(row[0]): [int(a) for a in row[1].split(';') if a.strip().isdigit()]
                    for row in sql_rows(source, 'npc_questions')}
    sl_actions = defaultdict(list)
    for row in sql_rows(source, 'npc_reponses_actions'):
        sl_actions[int(row[0])].append((row[1], row[2]))
    starts = defaultdict(set)
    lines.append('-- Réponses de dialogue qui donnent une quête (StarLoco : npc_reponses_actions de type 40).')
    for answer_id in sorted(sl_actions):
        for kind, argument in sl_actions[answer_id]:
            if kind != '40' or not argument.strip().isdigit() or int(argument) not in imported:
                continue
            quest_id = int(argument)
            asking = [q for q, offered in sl_questions.items() if answer_id in offered and q in questions]
            if answer_id not in answers:
                if answer_id not in answer_texts or not asking:
                    continue
                lines.append('INSERT INTO dialog_answers (id, text) VALUES (%d, %s);'
                             % (answer_id, quote(answer_texts[answer_id])))
                next_questions = [int(a) for k, a in sl_actions[answer_id] if k == '1' and a.strip().isdigit()
                                  and int(a) in questions]
                if next_questions:
                    lines.append("INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, "
                                 "map_id, cell_id) VALUES (%d, 0, 'ASK_QUESTION', %d, NULL, NULL);"
                                 % (answer_id, next_questions[0]))
                else:
                    lines.append("INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, "
                                 "map_id, cell_id) VALUES (%d, 0, 'CLOSE', NULL, NULL, NULL);" % answer_id)
                answers.add(answer_id)
            for question_id in asking:
                if answer_id not in question_answers[question_id]:
                    lines.append('INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES '
                                 '(%d, %d, %d);' % (question_id, len(question_answers[question_id]), answer_id))
                    question_answers[question_id].append(answer_id)
            starts[quest_id].add(answer_id)
            lines.append("INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) "
                         "VALUES (%d, 0, 'START_QUEST', %d, NULL);" % (answer_id, quest_id))
    lines.append('')

    # Accueils selon la quête : la question n'est posée que si la quête n'est pas commencée, ifFalse sinon.
    greetings = defaultdict(set)
    lines.append('-- Accueils selon la quête (StarLoco : npc_questions.cond QE!quête / QT!quête et ifFalse).')
    for row in sql_rows(source, 'npc_questions'):
        match = re.fullmatch(r'Q[ET]!(\d+)', row[3].strip())
        if not match or not row[4].strip().isdigit():
            continue
        question_id, quest_id, otherwise = int(row[0]), int(match.group(1)), int(row[4])
        if quest_id not in imported or question_id not in questions or otherwise not in questions:
            continue
        for npc_id in greeters.get(question_id, []):
            lines.append("INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, "
                         "question_id) VALUES (%d, 0, %d, 'AVAILABLE', %d), (%d, 1, %d, 'ONGOING', %d), "
                         "(%d, 2, %d, 'FINISHED', %d);" % (npc_id, quest_id, question_id, npc_id, quest_id,
                                                           otherwise, npc_id, quest_id, otherwise))
            greetings[quest_id].add(npc_id)
    lines.append('')

    # Accueils déduits : la question qui donne la quête n'est posée par aucun dialogue accessible (scripts StarLoco
    # en lua). Si le PNJ du premier objectif est placé et que son accueil habituel est voisin de cette question
    # (même bloc de dialogues), il pose cette question tant que la quête n'est pas commencée.
    givers = npcs_offering_answers(world, '\n'.join(lines))
    greeting_of = {npc: question for question, npc_ids in greeters.items() for npc in npc_ids}
    placed = {row[0] for row in world.execute('SELECT DISTINCT template_id FROM npc_placements')}
    deduced = defaultdict(int)
    lines.append('-- Accueils déduits (question de départ voisine de l\'accueil du PNJ du premier objectif).')
    for quest_id in sorted(starts):
        if any(givers.get(answer) for answer in starts[quest_id]):
            continue
        first = [objective for objective in imported[quest_id][1][0][7] if objective[1] in (1, 2, 3, 9)]
        if not first or first[0][2] not in placed or first[0][2] not in greeting_of:
            continue
        npc_id = first[0][2]
        asking = sorted(question for question, answer_ids in question_answers.items()
                        if any(answer in answer_ids for answer in starts[quest_id]))
        near = [question for question in asking if abs(question - greeting_of[npc_id]) <= 10]
        if not near:
            continue
        lines.append("INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, "
                     "question_id) VALUES (%d, %d, %d, 'AVAILABLE', %d);"
                     % (npc_id, 10 + deduced[npc_id], quest_id, near[0]))
        deduced[npc_id] += 1
        greetings[quest_id].add(npc_id)
    lines.append('')
    open(output, 'w', encoding='utf-8').write('\n'.join(lines))

    # Couverture : une quête n'est donnée que si sa réponse de départ s'atteint depuis l'accueil d'un PNJ placé.
    givers = npcs_offering_answers(world, '\n'.join(lines))
    playable = []
    for quest_id, (name, built_steps) in sorted(imported.items()):
        kinds = {objective[1] for step in built_steps for objective in step[7]}
        automatic = kinds <= AUTOMATIC_TYPES
        started = bool(starts.get(quest_id))
        given_by = sorted({npc for answer in starts.get(quest_id, ()) for npc in givers.get(answer, ())})
        reachable = bool(given_by)
        status = ('jouable (PNJ %s)' % ', '.join(map(str, given_by)) if automatic and reachable else
                  'objectifs automatiques, sans PNJ donneur (console QUEST)' if automatic else
                  'objectifs à relier aux dialogues (%s)' % ', '.join('type %d' % k for k in sorted(kinds - AUTOMATIC_TYPES)))
        if started and not reachable:
            status += ' ; réponse de départ hors des dialogues accessibles'
        if automatic and reachable:
            playable.append(quest_id)
        report.append((quest_id, name, status))
    with open(coverage, 'w', encoding='utf-8') as out:
        out.write('# Couverture des quêtes 1.29 (EMU129-6)\n\n')
        out.write('- Quêtes du client : %d\n' % len(lang['q']))
        out.write('- Importées : %d (+ 183 et 184 de V46)\n' % len(imported))
        out.write('- Avec une réponse de départ : %d\n' % len(starts))
        out.write('- Jouables de bout en bout (donnée par un PNJ, objectifs remplis par le serveur) : %d\n'
                  % len(playable))
        out.write('- Écartées : %d\n\n' % sum(1 for r in report if r[2].startswith('écartée')))
        out.write('| Quête | Nom | État |\n| --- | --- | --- |\n')
        for quest_id, name, status in sorted(report):
            out.write('| %d | %s | %s |\n' % (quest_id, name.replace('|', '/'), status))
    print('imported', len(imported), 'starts', len(starts), 'greetings', len(greetings), 'playable', len(playable))


if __name__ == '__main__':
    main(*sys.argv[1:6])
