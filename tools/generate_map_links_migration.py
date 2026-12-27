#!/usr/bin/env python3
"""Génère V82 (passages entre cartes, portes, salles de donjon, cartes réparées) pour EMU129-171.

Les décisions sont dans tools/map_links/*.csv, une ligne par passage avec sa raison. Aucune source publique ne donne ces
passages : ils sont lus sur les images du client (escaliers, portes, bords de carte) ou déduits des cartes voisines.

Raisons de exits.csv :
  house_layout            pièces d'une maison, d'après les maisons identiques déjà reliées
  read_on_picture         porte, échelle, grotte ou escalier visible sur les deux cartes
  hidden_corner           carte sans soleil d'entrée : passage dans un coin écarté de la carte de mêmes coordonnées
  in_front_of_closed_sun  la case du soleil est un mur ou une grille : le passage est juste devant
  neighbour_map           bord de carte : la carte voisine, ou la plus proche dans cette direction
  maze_wraps_around       labyrinthe refermé sur lui-même ; maze_turns_back : l'issue ramène en arrière
  jump_between_islets     îlots séparés d'une même carte ; jump_inside_map : dalles et trous d'une même carte
  public_source           passage présent chez StarLoco et absent d'ici ; return_path : son retour
  twin_sun                soleil voisin d'un soleil déjà relié ; dungeon_way_out : abandon, retour à l'entrée
  world_border            aucune carte au-delà ; missing_floor : étage absent du client

unreachable_maps.csv liste les cartes volontairement laissées de côté : le test MapReachabilityTest la relit.

Usage : python3 -I tools/generate_map_links_migration.py <world.db migrée jusqu'à V80> <V82.sql>
"""
import csv
import sqlite3
import sys
from pathlib import Path

DATA = Path(__file__).resolve().parent / 'map_links'
ROWS_PER_INSERT = 500
# Questions des gardiens de sortie, textes du client (lang/text/dialog_fr.txt).
WAY_OUT_QUESTIONS = [
    (3253, "Je t'ai suivi discrètement durant ton périple, et je suis impressionné par ta bravoure.", 2864),
    (5489, "Je t' ai vu affronter Ougah. Tu pourrais presque prétendre à devenir un de mes disciples si seulement tu "
           "savais un peu mieux t'habiller.", 7635),
]
WAY_OUT_GREETINGS = [(10110, 789, 3253), (11942, 1036, 5489)]
WAY_OUT_PASSAGES = [
    (8715, 3279, 0, 2946, 'FREE', None, 8716, 366),
    (8719, 3280, 0, 2933, 'FREE', None, 10154, 335),
    (9120, 3279, 0, 2946, 'FREE', None, 9121, 69),
    (9123, 3280, 0, 2933, 'FREE', None, 9125, 56),
    (9881, 3213, 0, 2839, 'FREE', None, 9538, 186),
    (9052, 6755, 0, 6155, 'FREE', None, 8979, 236),
    (9052, 6755, 1, 6154, 'FREE', None, 8979, 236),
    (9052, 6755, 2, 6153, 'FREE', None, 8979, 236),
    (9052, 6755, 3, 6152, 'FREE', None, 8979, 236),
    (10110, 3253, 0, 2864, 'FREE', None, 7858, 312),
    (11942, 5489, 0, 7635, 'FREE', None, 11927, 344),
]
# Donjon des Rats de Brâkmar : la première salle était sautée.
BLACK_RAT_DUNGEON, BLACK_RAT_GATE, BLACK_RAT_FIRST_ROOM = 25, 6738, (10176, 407)
CROW_BOSS_ROOM = 9724


def read(name):
    with open(DATA / f'{name}.csv', encoding='utf-8', newline='') as source:
        rows = csv.reader(source)
        next(rows)
        return [tuple(int(value) if value.lstrip('-').isdigit() else value for value in row) for row in rows]


def literal(value):
    if value is None:
        return 'NULL'
    return str(value) if isinstance(value, int) else "'" + value.replace("'", "''") + "'"


def insert(table, columns, rows):
    return '\n'.join(
        f'INSERT INTO {table} ({columns}) VALUES\n' + ',\n'.join(
            '    (' + ', '.join(map(literal, row)) + ')' for row in rows[start:start + ROWS_PER_INSERT]) + ';'
        for start in range(0, len(rows), ROWS_PER_INSERT))


def main(world_db, output):
    world = sqlite3.connect(world_db)
    known = {(m, c): (t, d) for m, c, t, d in world.execute('SELECT * FROM map_exits')}
    exits = read('exits')
    added = [row[:4] for row in exits if row[:2] not in known]
    corrected = [row[:4] for row in exits if row[:2] in known]
    rooms = read('dungeon_rooms')
    groups = read('monster_groups')
    parts = ['-- EMU129-171 : chaque soleil mène quelque part, chaque carte est accessible.\n'
             '-- Généré par tools/generate_map_links_migration.py ; la raison de chaque passage est dans\n'
             '-- tools/map_links/exits.csv.\n']

    parts.append('-- Cartes dont la clef ne correspondait pas au fichier du client : sol en damier.')
    parts += [f"UPDATE maps SET cipher_key = '{key}', cells = '{cells}' WHERE id = {map_id};"
              for map_id, key, cells in repaired()]
    parts.append('\n-- Passages qui menaient dans la mauvaise pièce.')
    parts += [f'UPDATE map_exits SET target_map_id = {target}, target_cell_id = {arrival} '
              f'WHERE map_id = {map_id} AND cell_id = {cell};' for map_id, cell, target, arrival in corrected]
    parts.append('\n-- Passages manquants.')
    parts.append(insert('map_exits', 'map_id, cell_id, target_map_id, target_cell_id', added))
    parts.append('\n-- Portes de maison sans intérieur, ou qui donnaient dans la pièce du haut.')
    parts += [f'UPDATE house_doors SET inside_map_id = {inside}, inside_cell_id = {arrival} '
              f'WHERE map_id = {map_id} AND cell_id = {cell};'
              for map_id, cell, inside, arrival in read('house_doors')]
    parts.append('\n-- Salles de donjon : suites manquantes.')
    parts.append(f"DELETE FROM dungeon_rooms WHERE map_id IN ({', '.join(map(str, sorted({r[0] for r in rooms})))});")
    parts.append(insert('dungeon_rooms', 'map_id, position, target_map_id, target_cell_id', rooms))
    parts.append(f'UPDATE dungeons SET first_room_map_id = {BLACK_RAT_FIRST_ROOM[0]}, '
                 f'first_room_cell_id = {BLACK_RAT_FIRST_ROOM[1]} WHERE id = {BLACK_RAT_DUNGEON};')
    parts.append(f'UPDATE dialog_passages SET target_map_id = {BLACK_RAT_FIRST_ROOM[0]}, '
                 f'target_cell_id = {BLACK_RAT_FIRST_ROOM[1]} WHERE map_id = {BLACK_RAT_GATE};')
    parts.append('\n-- Gardiens de sortie des salles rouvertes.')
    parts.append(insert('dialog_questions', 'id, text', [question[:2] for question in WAY_OUT_QUESTIONS]))
    parts.append(insert('dialog_question_answers', 'question_id, position, answer_id',
                        [(question, 0, answer) for question, _, answer in WAY_OUT_QUESTIONS]))
    parts.append(insert('npc_map_greetings', 'map_id, npc_template_id, question_id', WAY_OUT_GREETINGS))
    parts.append(insert('dialog_passages', 'map_id, question_id, position, answer_id, toll, key_item_id, target_map_id, '
                                           'target_cell_id', WAY_OUT_PASSAGES))
    parts.append('\n-- Monstres des salles rouvertes ; le Maître Corbac attend dans la dernière salle de son donjon.')
    parts.append('DELETE FROM fixed_monster_group_members WHERE group_id IN '
                 f'(SELECT id FROM fixed_monster_groups WHERE map_id = {CROW_BOSS_ROOM});')
    parts.append(f'DELETE FROM fixed_monster_groups WHERE map_id = {CROW_BOSS_ROOM};')
    parts.append(insert('fixed_monster_groups', 'id, map_id, cell_id', sorted({row[:3] for row in groups})))
    parts.append(insert('fixed_monster_group_members', 'group_id, position, monster_id, min_grade, max_grade',
                        [(row[0], *row[3:]) for row in groups]))
    Path(output).write_text('\n'.join(parts) + '\n', encoding='utf-8')


def repaired():
    with open(DATA / 'repaired_maps.csv', encoding='utf-8', newline='') as source:
        return [(row['map_id'], row['cipher_key'], row['cells']) for row in csv.DictReader(source)]


if __name__ == '__main__':
    main(*sys.argv[1:3])
