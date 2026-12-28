"""Portes du labyrinthe du Dragon Cochon.

    python3 tools/generate_maze_doors_migration.py <base monde> <migration.sql>

Les portes se lisent sur les cartes (leur place dans la salle donne leur côté) ; chacune cache une sortie de carte, et la
base la doublait d'une sortie en deçà de la porte, qui la contournait : ces doublons sont retirés.
"""
import sqlite3
import sys

ALPHABET = 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_'
SIDES = ('TOP', 'RIGHT', 'BOTTOM', 'LEFT')
DOOR = 6560
ROOMS = range(9371, 9396)
WIDTH = 15


def cells_of(data):
    values = [[ALPHABET.index(letter) for letter in data[start:start + 10]] for start in range(0, len(data), 10)]
    return [((v[2] & 56) >> 3, ((v[0] & 2) << 12) + ((v[7] & 1) << 12) + (v[8] << 6) + v[9]) for v in values]


def neighbours(cell, count):
    row_pair = 2 * WIDTH - 1
    column = cell % row_pair
    steps = []
    if column != 0:
        steps += [WIDTH - 1, -WIDTH]
    if column != WIDTH - 1:
        steps += [WIDTH, 1 - WIDTH]
    return [cell + step for step in steps if 0 <= cell + step < count]


def position(cell):
    """Coordonnées à l'écran de la cellule : colonne et rangée, en demi-cellules."""
    row_pair = 2 * WIDTH - 1
    column = cell % row_pair
    half = column >= WIDTH
    return (2 * (column - WIDTH) + 1 if half else 2 * column), 2 * (cell // row_pair) + half


def inside(cells, doors):
    """La salle : la plus grande étendue praticable une fois les portes fermées."""
    blocked = set(doors)
    best = set()
    seen = set()
    for start, (movement, _) in enumerate(cells):
        if movement == 0 or start in blocked or start in seen:
            continue
        area, border = {start}, [start]
        while border:
            for cell in neighbours(border.pop(), len(cells)):
                if cells[cell][0] and cell not in blocked and cell not in area:
                    area.add(cell)
                    border.append(cell)
        seen |= area
        if len(area) > len(best):
            best = area
    return best


def sides_by_place(doors):
    """Les quatre portes d'une salle du Dragon Cochon ont le même dessin : leur place donne leur côté."""
    by_row = sorted(doors, key=lambda cell: position(cell)[1])
    middle = sorted(by_row[1:3], key=lambda cell: position(cell)[0])
    return {by_row[0]: 'TOP', by_row[3]: 'BOTTOM', middle[0]: 'LEFT', middle[1]: 'RIGHT'}


def main(database, migration):
    world = sqlite3.connect(database)
    rows, removed = [], []
    for room in ROOMS:
        cells = cells_of(world.execute('SELECT cells FROM maps WHERE id = ?', (room,)).fetchone()[0])
        exits = dict(world.execute('SELECT cell_id, target_map_id FROM map_exits WHERE map_id = ?', (room,)))
        doors = sides_by_place([cell for cell, (_, drawing) in enumerate(cells) if drawing == DOOR])
        room_cells = inside(cells, doors)
        behind = set()
        for door, side in doors.items():
            x, y = position(door)
            exit_cell = min((cell for cell in exits if cell not in room_cells),
                            key=lambda cell: abs(position(cell)[0] - x) + abs(position(cell)[1] - y))
            behind.add(exit_cell)
            rows.append((room, side, door, exit_cell))
        targets = {exits[cell] for cell in behind}
        removed += [(room, cell) for cell in exits if cell in room_cells and exits[cell] in targets]
    with open(migration, 'w', encoding='utf-8') as sql:
        sql.write('''-- Portes du labyrinthe du Dragon Cochon : leur côté dans la salle et la sortie qu'elles cachent
-- (tools/generate_maze_doors_migration.py).
CREATE TABLE maze_doors (
    map_id       INTEGER     NOT NULL REFERENCES maps (id),
    side         VARCHAR(10) NOT NULL CHECK (side IN ('TOP', 'RIGHT', 'BOTTOM', 'LEFT')),
    door_cell_id INTEGER     NOT NULL,
    exit_cell_id INTEGER     NOT NULL,
    PRIMARY KEY (map_id, side),
    FOREIGN KEY (map_id, exit_cell_id) REFERENCES map_exits (map_id, cell_id)
);
INSERT INTO maze_doors (map_id, side, door_cell_id, exit_cell_id) VALUES
''')
        sql.write(',\n'.join(f"    ({room}, '{side}', {door}, {exit_cell})" for room, side, door, exit_cell in rows))
        sql.write(';\n\n-- Les sorties en deçà des portes, qui les contournaient.\n')
        sql.write('DELETE FROM map_exits WHERE (map_id, cell_id) IN (VALUES\n')
        sql.write(',\n'.join(f'    ({room}, {cell})' for room, cell in removed))
        sql.write(');\n')
    print('Le reste de la migration (gardiens des reliques, raccourci de Lorkos) est écrit à la main.')


if __name__ == '__main__':
    main(*sys.argv[1:])
