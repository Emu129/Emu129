#!/usr/bin/env python3
"""Génère V73 (viandes, objets de quête et derniers butins absents) pour EMU129-167.

Sources : la base monde déjà migrée (SQLite, jusqu'à V72), la table des butins de la base publique StarLoco et
les textes français du client.

Usage : python3 -I generate_special_drops_migration.py <world.db> <StarLoco-Game> <lang/text> <dossier db/world>
"""
import json
import re
import sqlite3
import sys
from collections import Counter

WORLD_DB, STARLOCO, LANG, OUT = sys.argv[1:5]
conn = sqlite3.connect(WORLD_DB)
q = lambda sql, *args: conn.execute(sql, args).fetchall()

# Le Dofus Ocre se gagne par sa quête ; le Coffre Malveillant laisserait un diamant à chaque combat.
IGNORED_ITEMS, IGNORED_MONSTERS = {7754}, {177}
ROW = re.compile(r"('(?:[^'\\]|\\.|'')*'|[^,]+),?\s*")


def dump(table):
    prefix = f'INSERT INTO `{table}` VALUES ('
    for line in open(f'{STARLOCO}/game.sql', encoding='utf-8', errors='replace'):
        if line.startswith(prefix):
            yield [value.strip().strip("'") for value in ROW.findall(line[len(prefix):].rstrip().rstrip(';').rstrip(')'))]


monsters = dict(q('SELECT id, name FROM monsters'))
items = {row[0] for row in q('SELECT id FROM item_templates')}
quests = {row[0] for row in q('SELECT id FROM quests')}
maps = {row[0] for row in q('SELECT id FROM maps')}
known = set(q("SELECT monster_id, item_template_id FROM monster_drops WHERE availability = 'PERMANENT'"))

drops, drop_maps, kinds = {}, set(), Counter()
for row in dump('drops'):
    monster, item, percent, threshold = int(row[1]), int(row[3]), float(row[8]), int(row[9])
    kind, _, argument = row[10].partition(':')
    if monster not in monsters or monster in IGNORED_MONSTERS or item not in items or item in IGNORED_ITEMS \
            or percent <= 0 or (monster, item) in known:
        continue
    condition, value, places = 'NONE', None, []
    if kind == '1':
        condition, value = 'HUNTER_LEVEL', max(1, int(row[11]))
    elif kind in ('2', '7'):
        places = [int(v) for v in argument.split(',') if int(v) in maps]
        condition = 'FIRST_COPY' if kind == '7' else 'NONE'
        if not places:
            continue
    elif kind == '4':
        condition, value = 'ONGOING_QUEST', int(argument)
        if value not in quests:
            continue
    elif kind == '5':
        condition = 'FIRST_COPY'
    elif kind == '6':
        condition, value = 'CARRIED_ITEM', int(argument)
        places = [7388]
    if (monster, item) in drops:
        continue
    drops[monster, item] = (percent, threshold, condition, value)
    drop_maps |= {(monster, item, place) for place in places}
    kinds[condition] += 1

out = ['''-- Viandes des chasseurs, objets de quête et derniers butins absents (EMU129-167).
-- Fichier généré par tools/generate_special_drops_migration.py : ne pas modifier à la main.
-- Mêmes règles que V24 : taux du plus haut grade, un exemplaire au plus par combat.

-- Ce qu'il faut au joueur : niveau de chasseur et arme de chasse, quête en cours, objet sur lui, ou ne pas l'avoir déjà.
ALTER TABLE monster_drops ADD COLUMN drop_condition VARCHAR(20) NOT NULL DEFAULT 'NONE'
    CHECK (drop_condition IN ('NONE', 'HUNTER_LEVEL', 'ONGOING_QUEST', 'CARRIED_ITEM', 'FIRST_COPY'));
ALTER TABLE monster_drops ADD COLUMN condition_value INTEGER;

-- Butins qui ne tombent que sur ces cartes ; les autres tombent partout.
CREATE TABLE monster_drop_maps (
    monster_id       INTEGER NOT NULL,
    item_template_id INTEGER NOT NULL,
    map_id           INTEGER NOT NULL REFERENCES maps (id),
    PRIMARY KEY (monster_id, item_template_id, map_id),
    FOREIGN KEY (monster_id, item_template_id) REFERENCES monster_drops (monster_id, item_template_id)
);''']
rows = sorted((monster, item, *drop) for (monster, item), drop in drops.items())
out.append('''INSERT INTO monster_drops
    (monster_id, item_template_id, percent, threshold, max_per_fight, drop_condition, condition_value) VALUES
''' + ',\n'.join(f"    ({m}, {i}, {percent:g}, {threshold}, 1, '{condition}', {'NULL' if value is None else value})"
                 for m, i, percent, threshold, condition, value in rows) + '''
ON CONFLICT (monster_id, item_template_id) DO UPDATE SET percent = excluded.percent, threshold = excluded.threshold,
    availability = 'PERMANENT', drop_condition = excluded.drop_condition, condition_value = excluded.condition_value
WHERE monster_drops.availability = 'ALL_ITEMS';''')
out.append('INSERT INTO monster_drop_maps (monster_id, item_template_id, map_id) VALUES\n'
           + ',\n'.join(f'    ({m}, {i}, {place})' for m, i, place in sorted(drop_maps)) + ';')
hunter = json.loads('"' + re.search(r'D\.q\[2364\] = "(.*?)";\n',
                                    open(f'{LANG}/dialog_fr.txt', encoding='utf-8').read())[1] + '"').replace("'", "''")
out.append(f"INSERT INTO dialog_questions (id, text) VALUES\n    (2364, '{hunter}')\nON CONFLICT DO NOTHING;")
out.append('''-- Le métier de Chasseur : Unterix confie une marque, on rapporte la cuisse du bouftou vaincu devant lui.
DELETE FROM dialog_answer_effects WHERE answer_id IN (1965, 1966, 1967, 1968);
INSERT INTO dialog_answer_costs (answer_id, kamas, unless_owned_item_id, refused_question_id) VALUES
    (1965, 0, 2039, 2362),
    (1966, 0, NULL, NULL),
    (1967, 0, NULL, 2361),
    (1968, 0, NULL, 2361);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (1966, 2039, 1, 0),
    (1967, 2039, 1, 0),
    (1968, 2039, 1, 1),
    (1968, 2041, 1, 1);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity, kamas) VALUES
    (1965, 0, 2039, 1, NULL);
INSERT INTO dialog_answer_fights (answer_id, monster_id, grade) VALUES
    (1966, 101, 4),
    (1967, 101, 4);
INSERT INTO dialog_answer_jobs (answer_id, job_id) VALUES
    (1968, 41);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (1965, 0, 'ASK_QUESTION', 2362, NULL, NULL),
    (1968, 0, 'ASK_QUESTION', 2364, NULL, NULL);''')
open(f'{OUT}/V73__add_special_drops.sql', 'w', encoding='utf-8').write('\n\n'.join(out) + '\n')
print(len(rows), 'butins', dict(kinds), len(drop_maps), 'cartes')
