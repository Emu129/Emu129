#!/usr/bin/env python3
"""Génère V86 (pièces et prix des maisons) pour EMU129-21.

Sources : la base monde déjà migrée (SQLite, jusqu'à V85) et houses_fr du client, qui dit à quelle maison appartient
chaque carte. Aucune source publique ne donne les prix d'origine : ils suivent le nombre de pièces.

Usage : python3 -I generate_houses_migration.py <world.db> <lang/text> <out.sql>
"""
import collections
import re
import sqlite3
import sys

WORLD_DB, LANG, OUT = sys.argv[1:4]
# Prix d'une maison abandonnée selon ses pièces ; au-delà de quatre, BIGGEST_PRICE.
PRICES = {1: 100_000, 2: 250_000, 3: 500_000, 4: 1_000_000}
BIGGEST_PRICE = 2_000_000
ROWS_PER_LINE = 8

HEADER = """-- Maisons (EMU129-21), générées par tools/generate_houses_migration.py.
--
-- house_maps : les pièces de chaque maison, dites par le client.
-- houses.price : prix d'une maison abandonnée, selon son nombre de pièces ; 0 : elle ne se vend pas, parce que tout le
-- monde doit pouvoir y passer ({kept} maisons : un PNJ, des monstres ou un objectif de quête s'y trouvent, ou elle mène
-- ailleurs).
CREATE TABLE houses (
    id    INTEGER PRIMARY KEY,
    price BIGINT NOT NULL CHECK (price >= 0)
);

CREATE TABLE house_maps (
    map_id   INTEGER PRIMARY KEY REFERENCES maps (id),
    house_id INTEGER NOT NULL REFERENCES houses (id)
);

CREATE INDEX idx_house_maps_house ON house_maps (house_id);

"""

# SQLite ne change pas un CHECK : la table est recréée.
POTION = """
-- La Potion de Foyer ramène dans sa maison : RETURN_HOME (0, 0). SQLite ne change pas un CHECK : la table est recréée.
CREATE TABLE new_item_use_actions (
    template_id  INTEGER     NOT NULL REFERENCES item_templates (id),
    position     INTEGER     NOT NULL,
    action       VARCHAR(20) NOT NULL CHECK (action IN ('TELEPORT', 'LEARN_SPELL', 'GIVE_ITEM', 'FIREWORK',
                                                        'FORGET_SPELL', 'FORGET_JOB', 'RETURN_HOME')),
    first_value  INTEGER     NOT NULL,
    second_value INTEGER     NOT NULL,
    PRIMARY KEY (template_id, position)
);
INSERT INTO new_item_use_actions SELECT template_id, position, action, first_value, second_value FROM item_use_actions;
DROP TABLE item_use_actions;
ALTER TABLE new_item_use_actions RENAME TO item_use_actions;

INSERT INTO item_use_actions (template_id, position, action, first_value, second_value) VALUES
    (2542, 1, 'RETURN_HOME', 0, 0);
"""


def public_houses(world, house_of):
    """Les maisons où tout le monde doit pouvoir passer."""
    found = {house_of[map_id] for (map_id,) in world.execute(
        'SELECT map_id FROM npc_placements UNION SELECT map_id FROM quest_objective_maps '
        'UNION SELECT map_id FROM map_monster_spawns UNION SELECT map_id FROM fixed_monster_groups')
        if map_id in house_of}
    doors = collections.defaultdict(set)
    for map_id, house in world.execute('SELECT map_id, house_id FROM house_doors'):
        doors[house].add(map_id)
    for source, target in world.execute('SELECT map_id, target_map_id FROM map_exits'):
        house = house_of.get(source)
        if house is not None and house_of.get(target) != house and target not in doors[house]:
            found.add(house)
            if target in house_of:
                found.add(house_of[target])
    return found


def insert(table, columns, rows):
    lines = [', '.join(f'({a}, {b})' for a, b in rows[start:start + ROWS_PER_LINE])
             for start in range(0, len(rows), ROWS_PER_LINE)]
    return f'INSERT INTO {table} ({columns}) VALUES\n    ' + ',\n    '.join(lines) + ';\n'


def main():
    with open(f'{LANG}/houses_fr.txt', encoding='utf-8') as source:
        text = source.read()
    house_of = {int(map_id): int(house) for map_id, house in re.findall(r'^H\.m\[(\d+)\] = (\d+);', text, re.M)}
    world = sqlite3.connect(WORLD_DB)
    kept = public_houses(world, house_of)
    prices = {house: 0 if house in kept else PRICES.get(rooms, BIGGEST_PRICE)
              for house, rooms in collections.Counter(house_of.values()).items()}
    with open(OUT, 'w', encoding='utf-8') as out:
        out.write(HEADER.format(kept=len(kept)))
        out.write(insert('houses', 'id, price', sorted(prices.items())))
        out.write('\n')
        out.write(insert('house_maps', 'map_id, house_id', sorted(house_of.items())))
        out.write(POTION)
    print(len(prices), 'houses,', len(kept), 'kept for everyone:', sorted(kept))


if __name__ == '__main__':
    main()
