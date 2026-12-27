#!/usr/bin/env python3
"""Génère V72 (PNJ manquants, dialogues, réponses payantes et maîtres de métier) pour EMU129-166.

Sources : la base monde déjà migrée (SQLite, jusqu'à V71), la base publique StarLoco (game.sql, scripts Lua et leurs
dialogues rejoués par crawl_lua_npc_dialogs.py) et les textes français du client.

Usage : python3 -I generate_npc_completion_migration.py <world.db> <StarLoco-Game> <crawl.json> <lang/text> <db/world>
"""
import glob
import json
import re
import sqlite3
import sys
from collections import Counter, defaultdict

BASE64 = {c: i for i, c in enumerate('abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_')}
WORLD_DB, STARLOCO, CRAWL, LANG, OUT = sys.argv[1:6]
conn = sqlite3.connect(WORLD_DB)
q = lambda sql, *args: conn.execute(sql, args).fetchall()

# Réponses que StarLoco propose par erreur à des questions sans rapport.
STRAY_ANSWERS = {7, 37, *range(98, 102), *range(128, 136), 171, 205, 206}
# Zone Duty Free et Temporis : déjà aménagées, ou étrangères à la version 1.29.
FOREIGN_NPCS = {1216, 1218, 1224, 1269, 1277, 1282, 1283}

CLOSE = ('CLOSE', None, None, None)
ask = lambda question: ('ASK_QUESTION', question, None, None)
go = lambda map_id, cell: ('TELEPORT', None, map_id, cell)
JOB_LEARNED, DRAGON_PIG_KEYS = 335, (7511, 8320)
TURTLE_SHELLS, MASKS, PAINTS = (1010, 1011, 1012, 1013), (1014, 1015, 1016, 1017), (1006, 1007, 1008, 1009)


class Answer:
    """Réponse décrite à la main d'après le code public : prix, dons, métier, sort, puis suite du dialogue."""

    def __init__(self, *effects, kamas=0, takes=(), shows=(), unless=None, refused=None, gives=(), job=None,
                 spell=None):
        self.effects = effects
        self.kamas, self.unless, self.refused = kamas, unless, refused
        self.items = [(*item, 1) for item in takes] + [(*item, 0) for item in shows]
        self.gives, self.job, self.spell = gives, job, spell

    @property
    def costs(self):
        return bool(self.kamas or self.items or self.unless)


each = lambda items, quantity=1: [(item, quantity) for item in items]
once = lambda item, *effects, **more: Answer(*effects, unless=item, gives=[(item, 1)], **more)
jelly = lambda flavours, quantity, map_id: Answer(go(map_id, 422), takes=each(flavours, quantity))
JELLIES = (2430, 2431, 2432, 2433)

HAND_WRITTEN = {
    # Métiers : l'épreuve éventuelle, puis le métier et ce que le maître dit ensuite.
    346: Answer(ask(JOB_LEARNED), job=17), 347: Answer(ask(JOB_LEARNED), job=11),
    348: Answer(ask(JOB_LEARNED), job=20), 349: Answer(ask(JOB_LEARNED), job=14),
    385: Answer(ask(JOB_LEARNED), job=31), 358: Answer(ask(JOB_LEARNED), job=25),
    849: Answer(ask(1179), job=56), 851: Answer(ask(1182), job=56), 853: Answer(ask(1185), job=58),
    # Aucune source ne dit qui forme les tailleurs : Alit Elfminate et Paro Cabanne s'en chargent.
    1129: Answer(ask(JOB_LEARNED), job=27),
    357: Answer(ask(432)),
    1986: Answer(ask(2393), job=13), 1988: Answer(ask(2393), job=18), 1990: Answer(ask(2393), job=19),
    1999: Answer(ask(2390), job=11), 2001: Answer(ask(2390), job=17), 2003: Answer(ask(2390), job=20),
    2005: Answer(ask(2390), job=14), 2007: Answer(ask(2390), job=31),
    2008: Answer(ask(2387)), 2010: Answer(ask(2388), job=16), 2015: Answer(ask(2396)), 2017: Answer(ask(2397), job=2),
    2036: Answer(ask(2402), job=24), 2044: Answer(ask(2405)), 2046: Answer(ask(2406), job=15),
    # Forgemages d'Hel Munster.
    2909: Answer(CLOSE, job=62), 2910: Answer(CLOSE, job=64), 2911: Answer(CLOSE, job=63), 2912: Answer(CLOSE, job=47),
    2914: Answer(CLOSE, job=48), 2915: Answer(CLOSE, job=43), 2916: Answer(CLOSE, job=45), 2918: Answer(CLOSE, job=46),
    2919: Answer(CLOSE, job=50), 2920: Answer(CLOSE, job=44), 2921: Answer(CLOSE, job=49),
    # Bricoleur : vingt planches de frêne et quinze d'érable.
    2771: Answer(ask(3151)), 2774: Answer(ask(3151)),
    2773: Answer(ask(3153), job=65, takes=[(459, 20), (7657, 15)]),
    # Alchimiste : de formateur en formateur, un parchemin à la main.
    528: once(1469, ask(621)),
    530: Answer(CLOSE, takes=[(1469, 1)], gives=[(1470, 1)]), 531: Answer(CLOSE, takes=[(1470, 1)], gives=[(1471, 1)]),
    532: Answer(CLOSE, takes=[(1471, 1)], gives=[(1472, 1)]),
    534: Answer(ask(631), takes=[(1472, 1)], gives=[(1473, 1)], job=26),
    # Pêcheur : la liste d'appâts du formateur, les appâts du poissonnier.
    2024: once(2106, ask(1170)), 2047: Answer(CLOSE, takes=[(2106, 1)], gives=[(2107, 1)]),
    2037: Answer(ask(1171), takes=[(2107, 1)], job=36, refused=1172), 843: Answer(CLOSE), 844: Answer(CLOSE),
    # Contremaître d'Incarnam : le métier et l'outil.
    3189: once(8539, ask(3603), job=2), 3190: once(8540, ask(3603), job=28),
    3191: once(8541, ask(3603), job=36), 3192: once(8542, ask(3603), job=26),
    # Île des Wabbits.
    387: Answer(go(833, 141), kamas=500),
    397: Answer(ask(342), takes=each((757, 368, 369)), unless=960, gives=[(960, 1)]),
    391: once(962, CLOSE), 392: once(961, CLOSE), 393: once(963, CLOSE),
    402: Answer(go(1783, 114), shows=each((969, 970, 971))),
    414: Answer(go(1781, 227), takes=each((969, 970, 971)), gives=[(972, 1)]),
    # Île de Moon : la corde, le modèle, le radeau, le masque, le chaudron.
    514: Answer(CLOSE, kamas=5000, takes=[(363, 5)], gives=[(998, 1)]),
    505: Answer(CLOSE, kamas=200, gives=[(1004, 1)]),
    504: Answer(CLOSE, kamas=1000, gives=[(1089, 1)]),
    499: Answer(go(1701, 247), gives=[(6716, 1)], takes=[(998, 1), (999, 1), (1000, 6), (1001, 2), (1002, 1), (1003, 1),
                                                       (1004, 4), (1018, 10)]),
    3807: Answer(go(437, 411), takes=each((1089, 1019, 1021)), gives=each((1020, 1022))),
    488: Answer(CLOSE, takes=each(PAINTS), gives=[(1086, 1)]),
    487: Answer(ask(577), takes=each((*MASKS, 1086)), gives=[(1088, 1)], refused=578),
    492: Answer(ask(584), takes=each(TURTLE_SHELLS), refused=585),
    3933: Answer(go(1766, 332), takes=each(TURTLE_SHELLS), refused=585),
    493: Answer(go(1765, 226), shows=[(1088, 1)]),
    # Donjons et passages gardés.
    197: Answer(go(310, 332), takes=[(382, 1)]),
    1217: jelly((2430,), 10, 6831), 1219: jelly((2431,), 10, 6832), 1221: jelly((2432,), 10, 6833),
    1223: jelly((2433,), 10, 6834), 1215: jelly(JELLIES, 10, 6835), 1216: jelly(JELLIES, 15, 6836),
    2761: Answer(CLOSE, takes=each((7887, 7888, 7889, 7890)), gives=[(8073, 1)]),
    2856: Answer(go(8541, 336), takes=each(DRAGON_PIG_KEYS)),
    2928: Answer(go(8721, 395)), 2933: Answer(go(9125, 56)), 2934: Answer(go(10155, 210)), 2946: Answer(go(9121, 69)),
    4614: Answer(go(11953, 390), takes=[(9460, 1)]), 4615: Answer(go(11943, 390), takes=[(9459, 1)]),
    # Voyages payants.
    2865: Answer(go(9541, 407), kamas=100), 2866: Answer(go(9520, 282), kamas=200),
    3049: Answer(go(10256, 211), kamas=50), 3113: Answer(go(1100, 237)), 4012: Answer(go(11866, 344)),
    3622: Answer(go(10417, 369)), 3623: Answer(go(10437, 250)), 3628: Answer(go(10836, 356)),
    3630: Answer(go(9402, 287), kamas=100),
    # Achats et dons.
    805: Answer(ask(1141), kamas=5), 807: Answer(CLOSE, kamas=5), 1166: Answer(ask(1533), kamas=100),
    1240: Answer(CLOSE, kamas=1000, gives=[(2239, 1)]), 1302: once(6653, CLOSE, kamas=10),
    2121: Answer(CLOSE, takes=[(6885, 1)], gives=[(6887, 1)]), 7464: Answer(go(12231, 314)),
    # Sorts.
    336: Answer(CLOSE, takes=[(973, 1)], spell=370), 3758: Answer(CLOSE, spell=366),
    2757: Answer(ask(3132), takes=each((7903, 7904), 50), spell=414),
    2769: Answer(CLOSE, takes=each((8064, 8075, 8076, 8077), 10), spell=364),
}
# La base StarLoco range ces questions autrement que le client : leurs réponses exactes.
# Le repaire des Gelées Royales, enfin accessible, n'avait aucune sortie : son bord sud ramène sur la péninsule, dont il
# est le reflet, comme le même bord de la carte 1278.
NEW_EXITS = [(6840, 458, 1304, 38)]
# Réponses que StarLoco n'attache à aucune question, faute de texte ou selon ce que porte le joueur.
EXTRA_ANSWERS = {3151: [2773], 1183: [2047], 1857: [1129], 1245: [1129]}
EXACT_ANSWERS = {2387: [2010, 2009], 2396: [2017, 2016]}


def dump(table):
    prefix, found = f'INSERT INTO `{table}` VALUES (', []
    for line in open(f'{STARLOCO}/game.sql', encoding='utf-8', errors='replace'):
        if not line.startswith(prefix):
            continue
        body, values, current, quoted, k = line[len(prefix):], [], '', False, 0
        while k < len(body):
            char = body[k]
            if quoted and char == '\\':
                current += body[k + 1]
                k += 2
                continue
            if char == "'":
                quoted = not quoted
            elif not quoted and char in ',)':
                values.append(current.strip())
                current = ''
                if char == ')':
                    break
            else:
                current += char
            k += 1
        found.append(values)
    return found


def sql(value):
    if value is None:
        return 'NULL'
    return str(value) if not isinstance(value, str) else "'" + value.replace("'", "''") + "'"


def insert(table, columns, rows):
    rows = sorted(set(rows), key=lambda row: [(v is None, str(type(v)), v) for v in row])
    return [f'INSERT INTO {table} ({columns}) VALUES\n' + ',\n'.join(
        '    (' + ', '.join(map(sql, row)) + ')' for row in rows[start:start + 500]) + '\nON CONFLICT DO NOTHING;'
            for start in range(0, len(rows), 500)]


def client_texts(kind):
    text = open(f'{LANG}/dialog_fr.txt', encoding='utf-8').read()
    return {int(k): json.loads(f'"{v}"') for k, v in re.findall(rf'D\.{kind}\[(\d+)\] = "(.*?)";\n', text)}


numbers = lambda text: [int(v) for v in re.findall(r'-?\d+', text or '')]
question_text, answer_text = client_texts('q'), client_texts('a')
npc_names = {int(k): json.loads(f'"{v}"') for k, v in
             re.findall(r'N\.d\[(\d+)\] = \{.*?n: "(.*?)"[,}]', open(f'{LANG}/npc_fr.txt', encoding='utf-8').read())}

# ---------------------------------------------------------------- base actuelle
items = {row[0] for row in q('SELECT id FROM item_templates')}
templates = dict(q('SELECT id, greeting_question_id FROM npc_templates'))
known_questions = {row[0] for row in q('SELECT id FROM dialog_questions')}
known_answers = {row[0] for row in q('SELECT id FROM dialog_answers')}
answers_of = defaultdict(list)
next_rank = defaultdict(int)
for question, answer, rank in q('SELECT question_id, answer_id, position FROM dialog_question_answers ORDER BY 1, 3'):
    answers_of[question].append(answer)
    next_rank[question] = rank + 1
map_greetings = {(m, n): g for m, n, g in q('SELECT map_id, npc_template_id, question_id FROM npc_map_greetings')}
places = defaultdict(set)
taken = set()
for map_id, cell, npc in q('SELECT map_id, cell_id, template_id FROM npc_placements'):
    places[map_id].add(npc)
    taken.add((map_id, cell))
handled = set()
for table in ('effects', 'services', 'rewards', 'jobs', 'quests', 'fights', 'experience', 'spells'):
    handled |= {row[0] for row in q(f'SELECT answer_id FROM dialog_answer_{table}')}
handled |= {row[0] for row in q('SELECT answer_id FROM dialog_passages')}

walk, width = {}, {}
for map_id, map_width, cells in q('SELECT id, width, cells FROM maps'):
    width[map_id] = map_width
    walk[map_id] = [(BASE64[cells[k + 2]] & 56) >> 3 if BASE64[cells[k]] & 32 else 0 for k in range(0, len(cells), 10)]
exits = set(q('SELECT map_id, cell_id FROM map_exits'))


def position(map_id, cell):
    row, rest = divmod(cell, 2 * width[map_id] - 1)
    return (rest - width[map_id] + 0.5, row + 0.5) if rest >= width[map_id] else (rest, row)


def free_cell(map_id, wanted):
    """La cellule voulue, ou la plus proche où un PNJ ne bouche ni passage ni autre PNJ ; vide si elle est loin."""
    target = position(map_id, wanted)

    def distance(cell):
        x, y = position(map_id, cell)
        return (2 * (x - target[0])) ** 2 + (y - target[1]) ** 2, cell
    usable = [c for c, kind in enumerate(walk[map_id]) if kind > 1 and (map_id, c) not in taken | exits]
    best = min(usable, key=distance, default=None)
    return best if best is not None and distance(best)[0] <= 36 else None


def arrival(map_id, cell):
    return map_id in walk and cell < len(walk[map_id]) and walk[map_id][cell] > 1


# ---------------------------------------------------------------- PNJ décrits seulement en Lua
new_templates, new_sales = [], []
lua_places = []
for path in sorted(glob.glob(f'{STARLOCO}/scripts/data/npcs/**/*.lua', recursive=True)):
    if '/dutyfree/' in path:
        continue
    script = open(path, encoding='utf-8', errors='replace').read()
    definitions = re.findall(r'Npc\((\d+),\s*(\d+)\)', script)
    if len(definitions) != 1:
        continue
    npc, gfx = map(int, definitions[0])
    if npc in templates or npc in FOREIGN_NPCS or npc not in npc_names:
        continue
    field = lambda name: numbers((re.search(name + r'\s*=\s*\{([^}]*)\}', script) or [0, ''])[1])
    colors = (field('colors') + [-1] * 3)[:3]
    accessories = (field('accessories') + [0] * 5)[:5]
    gender = int((re.search(r'gender\s*=\s*(\d)', script) or [0, 0])[1])
    new_templates.append((npc, npc_names[npc], gfx, 100, 100, gender, *(c if c >= 0 else None for c in colors),
                          *(a or None for a in accessories), None))
    sold = dict.fromkeys(int(v) for v in re.findall(r'\{item\s*=\s*(\d+)', script))
    new_sales += [(npc, rank, item) for rank, item in enumerate(i for i in sold if i in items)]
for path in sorted(glob.glob(f'{STARLOCO}/scripts/data/maps/**/*.lua', recursive=True)):
    if '/dutyfree/' in path or '/pvp/' in path:
        continue
    script = open(path, encoding='utf-8', errors='replace').read()
    block = re.search(r'map\.npcs = \{(.*?)\n\}', script, re.S)
    map_id = re.match(r'(\d+)', path.rsplit('/', 1)[1])
    if block and map_id:
        lua_places += [(int(map_id[1]), int(n), int(c), int(o)) for n, c, o in
                       re.findall(r'\[(\d+)\]\s*=\s*\{(\d+),\s*(\d+)', block[1])]

# ---------------------------------------------------------------- placements
all_templates = {**templates, **{row[0]: None for row in new_templates}}
new_places = []
sql_places = [tuple(int(v) for v in row[:4]) for row in dump('npcs')]
for map_id, npc, cell, orientation in lua_places + sql_places:
    if npc not in all_templates or npc in FOREIGN_NPCS or map_id not in walk or npc in places[map_id]:
        continue
    cell = free_cell(map_id, cell)
    if cell is None:
        continue
    taken.add((map_id, cell))
    places[map_id].add(npc)
    new_places.append((map_id, cell, npc, orientation % 8))
homes = defaultdict(set)
for map_id, present in places.items():
    for npc in present:
        homes[npc].add(map_id)

# ---------------------------------------------------------------- questions et réponses
starloco_answers = {int(row[0]): numbers(row[1].replace(';', ' ')) for row in dump('npc_questions')}
lua_answers, lua_effects, lua_greetings = {}, defaultdict(set), {}
for npc, by_map in json.load(open(CRAWL)).items():
    for map_id, by_answer in by_map.items():
        for answer, lines in (by_answer or {}).items():
            effects = []
            for line in lines:
                kind, *values = line.split('|')
                if kind == 'ask' and values[0].isdigit():
                    question = int(values[0])
                    offered = [int(float(v)) for v in values[1].split(',') if v]
                    lua_answers.setdefault(question, []).extend(a for a in offered
                                                                if a not in lua_answers.get(question, []))
                    effects.append(ask(question))
                    if answer == '0':
                        lua_greetings.setdefault(int(npc), {})[int(map_id)] = question
                elif kind == 'compassTo':
                    effects.append(('COMPASS', None, int(numbers(values[0])[0]), None))
                elif kind == 'teleport' and len(numbers(values[0])) >= 2:
                    effects.append(go(*numbers(values[0])[:2]))
                elif kind == 'endDialog':
                    effects.append(CLOSE)
                else:
                    effects.append(('UNKNOWN', None, None, None))
            if answer != '0' and effects:
                lua_effects[int(answer)].add(tuple(effects))

# Une réponse sur dix fois trop petite a perdu son dernier chiffre dans la base publique : on le retrouve quand une seule
# réponse du client, proposée nulle part ailleurs, convient ; sinon la réponse est écartée.
offered_somewhere = {a for wanted in (*answers_of.values(), *starloco_answers.values()) for a in wanted}


def restore(question, answer):
    if question < 1000 or answer * 8 >= question:
        return answer
    fitting = [a for a in range(answer * 10, answer * 10 + 10) if a in answer_text and a not in offered_somewhere]
    return fitting[0] if len(fitting) == 1 else None


for source in (starloco_answers, lua_answers):
    for question, offered in source.items():
        source[question] = [a for a in (restore(question, a) for a in offered) if a is not None]

new_question_answers = {}
for question in sorted(question_text):
    current = answers_of[question]
    if question in EXACT_ANSWERS:
        wanted = EXACT_ANSWERS[question]
    else:
        wanted = [a for a in dict.fromkeys(lua_answers.get(question) or starloco_answers.get(question, []))
                  if a in answer_text and a not in STRAY_ANSWERS]
        extra = [a for a in starloco_answers.get(question, [])
                 if a in answer_text and a not in STRAY_ANSWERS and a not in wanted]
        # Les réponses de métier ou payantes manquent aux scripts Lua quand le joueur bouchon n'y a pas droit.
        wanted += [a for a in extra if a in HAND_WRITTEN or not lua_answers.get(question)]
    wanted += [a for a in EXTRA_ANSWERS.get(question, []) if a not in wanted]
    missing = [a for a in wanted if a not in current]
    if missing and (not current or set(current) <= set(wanted) or question in EXACT_ANSWERS
                    or any(a in HAND_WRITTEN for a in missing)):
        if current and question not in EXACT_ANSWERS and not set(current) <= set(wanted):
            missing = [a for a in missing if a in HAND_WRITTEN]
        new_question_answers[question] = missing

# ---------------------------------------------------------------- effets des réponses
starloco_effects = defaultdict(list)
for row in dump('npc_reponses_actions'):
    starloco_effects[int(row[0])].append((int(row[1]), row[2]))
effects, compasses, rewards, costs, cost_items, jobs, spells = [], [], [], [], [], [], []
replaced, unsupported = [], Counter()


def simple_effects(answer):
    """Question suivante, boussole et téléportation gratuite ; vide si la base publique en dit plus qu'on ne sait faire."""
    found = []
    for kind, argument in starloco_effects[answer]:
        if argument in ('', 'DV') and kind != 1:
            continue
        if kind == 1:
            found.append(CLOSE if argument == 'DV' else ask(int(argument)) if argument.isdigit() else None)
        elif kind in (0, 2) and len(numbers(argument)) >= 2:
            found.append(go(*numbers(argument)[:2]))
        elif kind == 53:
            found.append(('COMPASS', None, numbers(argument)[0], None))
        else:
            unsupported[kind] += 1
            return []
    return [] if None in found else found


def valid(effect):
    kind, question, map_id, cell = effect
    return kind == 'CLOSE' or kind == 'ASK_QUESTION' and question in question_text \
        or kind == 'TELEPORT' and arrival(map_id, cell) or kind == 'COMPASS' and map_id in walk


def continue_with(answer, wanted):
    if not wanted or not all(map(valid, wanted)):
        return False
    compasses.extend((answer, e[2]) for e in wanted if e[0] == 'COMPASS')
    # Une téléportation ou une question clôt la réponse : elle passe devant une simple fermeture.
    last = [e for e in wanted if e[0] in ('ASK_QUESTION', 'TELEPORT')][:1] or [CLOSE]
    effects.append((answer, 0, *last[0]))
    return True


for answer in sorted(answer_text):
    if answer in HAND_WRITTEN:
        hand = HAND_WRITTEN[answer]
        if not all(map(valid, hand.effects)):
            raise SystemExit(f'Answer {answer} leads nowhere')
        if answer in handled:
            replaced.append(answer)
        continue_with(answer, hand.effects)
        if hand.costs:
            costs.append((answer, hand.kamas, hand.unless, hand.refused))
            cost_items += [(answer, *item) for item in hand.items]
        rewards += [(answer, rank, item, quantity, None) for rank, (item, quantity) in enumerate(hand.gives)]
        jobs += [(answer, hand.job)] if hand.job else []
        spells += [(answer, hand.spell)] if hand.spell else []
        continue
    lua = lua_effects.get(answer, set())
    pointed = {e[2] for steps in lua for e in steps if e[0] == 'COMPASS' and valid(e)}
    if answer not in handled and len(pointed) != 1:
        continue_with(answer, simple_effects(answer)) or not starloco_effects[answer] and len(lua) == 1 \
            and continue_with(answer, next(iter(lua)))
    elif len(pointed) == 1:
        compasses.append((answer, *pointed))
        if answer not in handled:
            effects.append((answer, 0, *CLOSE))

# ---------------------------------------------------------------- accueils
greetings, new_map_greetings = [], []
for row in dump('npc_template'):
    npc, by_map = int(row[0]), {}
    if npc not in all_templates:
        continue
    fallback = None
    for part in row[12].split('|'):
        if ',' in part:
            where, question = numbers(part)[:2]
            by_map[where] = question
        elif part.isdigit():
            fallback = int(part)
    fallback = by_map.pop(-1, fallback)
    default = all_templates[npc]
    if default is None and fallback in question_text:
        default = fallback
        greetings.append((npc, default))
    for map_id in homes[npc]:
        question = by_map.get(map_id, fallback if by_map else None)
        if question in question_text and (map_id, npc) not in map_greetings and question != default:
            new_map_greetings.append((map_id, npc, question))
greeted = {npc for npc, _ in greetings} | {npc for _, npc, _ in new_map_greetings}
for npc, by_map in lua_greetings.items():
    if npc in all_templates and all_templates[npc] is None and npc not in greeted \
            and not any(key[1] == npc for key in map_greetings):
        question = Counter(by_map.values()).most_common(1)[0][0]
        if question in question_text:
            greetings.append((npc, question))

# ---------------------------------------------------------------- textes
used_questions = set(new_question_answers) | {e[3] for e in effects if e[3]} | {g[1] for g in greetings} \
    | {g[2] for g in new_map_greetings} | {c[3] for c in costs if c[3]}
used_answers = {a for wanted in new_question_answers.values() for a in wanted} \
    | {row[0] for rows in (effects, compasses, costs, jobs, spells) for row in rows}

out = ['''-- PNJ manquants, suite des dialogues, réponses payantes et maîtres de métier (EMU129-166).
-- Fichier généré par tools/generate_npc_completion_migration.py : ne pas modifier à la main.

-- Prix d'une réponse : kamas et objets pris ou seulement montrés. Le joueur qui possède déjà l'objet « unless_owned »
-- est refusé, comme celui qui n'a pas de quoi payer ; le PNJ répond alors la question de refus, s'il en a une.
CREATE TABLE dialog_answer_costs (
    answer_id            INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    kamas                BIGINT  NOT NULL DEFAULT 0 CHECK (kamas >= 0),
    unless_owned_item_id INTEGER REFERENCES item_templates (id),
    refused_question_id  INTEGER REFERENCES dialog_questions (id)
);

CREATE TABLE dialog_answer_cost_items (
    answer_id        INTEGER NOT NULL REFERENCES dialog_answer_costs (answer_id),
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),
    quantity         INTEGER NOT NULL CHECK (quantity > 0),
    consumed         INTEGER NOT NULL CHECK (consumed IN (0, 1)),
    PRIMARY KEY (answer_id, item_template_id)
);

-- Lieu que la boussole du joueur montre après la réponse.
CREATE TABLE dialog_answer_compasses (
    answer_id INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    map_id    INTEGER NOT NULL REFERENCES maps (id)
);''']
out += insert('dialog_questions', 'id, text', [(i, question_text[i]) for i in used_questions - known_questions])
out += insert('dialog_answers', 'id, text', [(i, answer_text[i]) for i in used_answers - known_answers])
if replaced:
    listed = ', '.join(map(str, replaced))
    out.append('-- Réponses décrites trop simplement jusqu\'ici : elles ne coûtaient rien ou apprenaient le mauvais métier.\n'
               + '\n'.join(f'DELETE FROM dialog_answer_{table} WHERE answer_id IN ({listed});'
                           for table in ('effects', 'jobs', 'rewards', 'spells')))
exact = ', '.join(map(str, EXACT_ANSWERS))
out.append(f'DELETE FROM dialog_question_answers WHERE question_id IN ({exact});')
out += insert('dialog_question_answers', 'question_id, position, answer_id',
              [(question, rank + (0 if question in EXACT_ANSWERS else next_rank[question]), answer)
               for question, missing in new_question_answers.items()
               for rank, answer in enumerate(EXACT_ANSWERS.get(question, missing))])
out += insert('dialog_answer_effects', 'answer_id, position, effect, next_question_id, map_id, cell_id', effects)
out += insert('dialog_answer_compasses', 'answer_id, map_id', compasses)
out += insert('dialog_answer_costs', 'answer_id, kamas, unless_owned_item_id, refused_question_id', costs)
out += insert('dialog_answer_cost_items', 'answer_id, item_template_id, quantity, consumed', cost_items)
out += insert('dialog_answer_rewards', 'answer_id, position, item_template_id, quantity, kamas', rewards)
out += insert('dialog_answer_jobs', 'answer_id, job_id', jobs)
out += insert('dialog_answer_spells', 'answer_id, spell_id', spells)
out += insert('npc_templates', 'id, name, gfx_id, scale_x, scale_y, gender, color_1, color_2, color_3, weapon_gfx, hat_gfx, '
              'cape_gfx, pet_gfx, shield_gfx, greeting_question_id', new_templates)
out += insert('npc_sales', 'npc_template_id, position, item_template_id', new_sales)
out += insert('npc_placements', 'map_id, cell_id, template_id, orientation', new_places)
out += insert('map_exits', 'map_id, cell_id, target_map_id, target_cell_id', NEW_EXITS)
out += [f'UPDATE npc_templates SET greeting_question_id = {question} WHERE id = {npc} AND greeting_question_id IS NULL;'
        for npc, question in sorted(set(greetings))]
out += insert('npc_map_greetings', 'map_id, npc_template_id, question_id', new_map_greetings)
open(f'{OUT}/V72__complete_npcs.sql', 'w', encoding='utf-8').write('\n\n'.join(out) + '\n')

print(len(new_templates), 'PNJ créés,', len(new_places), 'placés,', len(greetings), 'accueils,', len(new_map_greetings),
      'accueils par carte,', len(new_question_answers), 'questions complétées,', len(effects), 'effets,', len(compasses),
      'boussoles,', len(costs), 'prix,', len(jobs), 'métiers ; remplacées :', replaced)
print('actions non reprises :', dict(unsupported))
if '-v' in sys.argv:
    print([(row[0], row[1]) for row in new_templates])
    print([(m, n, all_templates[n] and 1) for m, c, n, o in new_places])
    print(greetings)
