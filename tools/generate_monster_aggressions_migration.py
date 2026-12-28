#!/usr/bin/env python3
"""Génère la migration des monstres agressifs (EMU129-182).

Sources : la base monde déjà migrée (SQLite) et la base publique StarLoco (game.sql, colonne aggroDistance). StarLoco ne
rend le Mineur Sombre agressif que dans les sous-sols et les mines (MonsterGroup.changeAgro).

Usage : python3 -I generate_monster_aggressions_migration.py <world.db> <StarLoco-Game> <out.sql>
"""
import re
import sqlite3
import sys

WORLD_DB, STARLOCO, OUT = sys.argv[1:4]
AGGRO_DISTANCE = -3
# Monstre : sous-zones où il attaque (Souterrain, Le marécage, Exploitation minière d'Astrub).
RESTRICTED = {118: [29, 31, 96]}
VALUE = re.compile(r"'(?:[^'\\]|\\.|'')*'|[^,\s][^,]*")

known = {row[0]: row[1].strip() for row in sqlite3.connect(WORLD_DB).execute('SELECT id, name FROM monsters')}
rows = []
for line in open(f'{STARLOCO}/game.sql', encoding='utf-8', errors='replace'):
    if line.startswith('INSERT INTO `monsters` VALUES'):
        values = VALUE.findall(line[line.index('(') + 1:line.rindex(')')])
        monster, distance = int(values[0]), int(values[AGGRO_DISTANCE])
        if distance > 0 and monster in known:
            rows += [(monster, area, distance) for area in RESTRICTED.get(monster, [None])]
rows.sort(key=lambda row: (row[0], row[1] or 0))

with open(OUT, 'w', encoding='utf-8') as out:
    out.write("""-- Monstres agressifs (EMU129-182), d'après la base publique StarLoco.
-- Généré par tools/generate_monster_aggressions_migration.py.

-- Distance en cases (somme des écarts, comme la portée des sorts) à laquelle un monstre attaque un joueur. Sans
-- sous-zone, il est agressif partout.
CREATE TABLE monster_aggressions (
    monster_id  INTEGER NOT NULL REFERENCES monsters (id),
    sub_area_id INTEGER REFERENCES sub_areas (id),
    distance    INTEGER NOT NULL CHECK (distance > 0),
    UNIQUE (monster_id, sub_area_id)
);

INSERT INTO monster_aggressions (monster_id, sub_area_id, distance) VALUES
""")
    for index, (monster, area, distance) in enumerate(rows):
        end = ',' if index < len(rows) - 1 else ';'
        out.write(f"    ({monster}, {area or 'NULL'}, {distance}){end} -- {known[monster]}\n")
