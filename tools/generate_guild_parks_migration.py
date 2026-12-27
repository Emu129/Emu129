#!/usr/bin/env python3
"""Génère la migration des enclos de guilde (EMU129-26).

Sources : la base monde déjà migrée (SQLite), qui dit sur quelles cartes un enclos est dessiné, et la table
world_base_mountparks de StarLoco pour la case d'entrée, la taille et la case de départ des montures.

Usage : python3 -I generate_guild_parks_migration.py <world.db> <lang/text> <02-login.sql> <out.sql>
"""
import re
import sqlite3
import sys

WORLD_DB, LANG, SOURCE, OUT = sys.argv[1:5]
PARK_TYPE = 120
PADDOCK = 5
ROWS_PER_LINE = 4
ALPHABET = 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_'
VALUES = {character: value for value, character in enumerate(ALPHABET)}

HEADER = """-- Enclos de guilde (EMU129-26), générés par tools/generate_guild_parks_migration.py.
--
-- mount_parks.price : prix d'un enclos sans propriétaire ; 0 : il est public et ne se vend pas.
-- size : montures en liberté qu'il accepte, et objets d'élevage qu'une guilde peut y poser.
ALTER TABLE mount_parks ADD COLUMN price BIGINT NOT NULL DEFAULT 0 CHECK (price >= 0);

"""

POTIONS = """
-- Les potions de guilde ouvrent l'onglet des maisons ou des enclos, d'où l'on se téléporte : OPEN_GUILD_HOUSES et
-- OPEN_GUILD_PARKS (0, 0). SQLite ne change pas un CHECK : la table est recréée.
CREATE TABLE new_item_use_actions (
    template_id  INTEGER     NOT NULL REFERENCES item_templates (id),
    position     INTEGER     NOT NULL,
    action       VARCHAR(20) NOT NULL CHECK (action IN ('TELEPORT', 'LEARN_SPELL', 'GIVE_ITEM', 'FIREWORK',
                                                        'FORGET_SPELL', 'FORGET_JOB', 'RETURN_HOME', 'CHANGE_LOOK',
                                                        'OPEN_GUILD_HOUSES', 'OPEN_GUILD_PARKS')),
    first_value  INTEGER     NOT NULL,
    second_value INTEGER     NOT NULL,
    PRIMARY KEY (template_id, position)
);
INSERT INTO new_item_use_actions SELECT template_id, position, action, first_value, second_value FROM item_use_actions;
DROP TABLE item_use_actions;
ALTER TABLE new_item_use_actions RENAME TO item_use_actions;

INSERT INTO item_use_actions (template_id, position, action, first_value, second_value) VALUES
    (8883, 1, 'OPEN_GUILD_HOUSES', 0, 0),
    (9035, 1, 'OPEN_GUILD_PARKS', 0, 0);
"""


def decode(cells):
    """Pour chaque case : son type de déplacement et son objet interactif (-1 sans)."""
    decoded = []
    for start in range(0, len(cells) - 9, 10):
        value = [VALUES[character] for character in cells[start:start + 10]]
        drawing = ((value[0] & 2) << 12) + ((value[7] & 1) << 12) + (value[8] << 6) + value[9]
        decoded.append(((value[2] & 56) >> 3, drawing if value[7] & 2 else -1))
    return decoded


def position(cell, width):
    """Coordonnées d'une case dans le losange."""
    row = cell // (width * 2 - 1)
    column = cell - row * (width * 2 - 1)
    y = row - column % width
    return (cell - (width - 1) * y) // width, y


def nearest_paddock(cells, gate, width):
    x, y = position(gate, width)
    return min((cell for cell, (movement, _) in enumerate(cells) if movement == PADDOCK),
               key=lambda cell: (sum((a - b) ** 2 for a, b in zip(position(cell, width), (x, y))), cell))


def price_of(size):
    return 590_000 + 195_000 * (size - 2)


def main():
    with open(f'{LANG}/interactiveobjects_fr.txt', encoding='utf-8') as source:
        gates = {int(gfx) for gfx in re.findall(rf'IO\.g\[(\d+)\] = {PARK_TYPE};', source.read())}
    with open(SOURCE, encoding='utf-8', errors='replace') as source:
        known = {int(row[0]): tuple(map(int, row[1:])) for row in re.findall(
            r'INTO `world_base_mountparks` VALUES \((\d+), (\d+), (\d+), \d+, \d+, (\d+),', source.read())}
    world = sqlite3.connect(WORLD_DB)
    public = {map_id for (map_id,) in world.execute('SELECT map_id FROM mount_parks')}
    rows = []
    for map_id, width, raw in world.execute('SELECT id, width, cells FROM maps ORDER BY id'):
        cells = decode(raw)
        if map_id in public or not any(drawing in gates for _, drawing in cells):
            continue
        entrance, size, spawn = known[map_id]
        if cells[spawn][0] != PADDOCK:
            spawn = nearest_paddock(cells, entrance, width)
        rows.append(f'({map_id}, {entrance}, {size}, {spawn}, {price_of(size)})')
    lines = [', '.join(rows[start:start + ROWS_PER_LINE]) for start in range(0, len(rows), ROWS_PER_LINE)]
    with open(OUT, 'w', encoding='utf-8') as out:
        out.write(HEADER)
        out.write('INSERT INTO mount_parks (map_id, cell_id, size, spawn_cell_id, price) VALUES\n    '
                  + ',\n    '.join(lines) + ';\n')
        out.write(POTIONS)
    print(len(rows), 'guild parks')


if __name__ == '__main__':
    main()
