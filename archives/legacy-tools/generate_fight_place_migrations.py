#!/usr/bin/env python3
"""Génère une fois la migration des cellules de placement des combats (hors du dépôt).

Entrées :
  --dump   export SQL d'une ancienne base 1.29 contenant la table `maps` et sa colonne `places`
  --world  dossier db/world du module infrastructure (pour lire les cartes déjà importées)
  --out    fichier de migration à écrire

Seules les cellules marchables d'après les cartes déjà importées sont gardées ; une carte n'est retenue que si
chaque équipe en garde au moins trois.
"""
import argparse
import glob
import os
import re

ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"
ROWS_PER_INSERT = 200
MIN_CELLS_PER_TEAM = 3


def walkable_cells(cells):
    result = set()
    for index in range(len(cells) // 10):
        value = ALPHABET.find(cells[index * 10 + 2])
        if value >= 0 and (value & 56) >> 3 != 0:
            result.add(index)
    return result


def imported_maps(world_dir):
    maps = {}
    row = re.compile(r"\((\d+), -?\d+, -?\d+, -?\d+, \d+, \d+, '[^']*', (?:'[^']*'|NULL), '([^']*)'\)")
    for path in sorted(glob.glob(os.path.join(world_dir, "V3_*__insert_maps_part_*.sql"))):
        with open(path, encoding="utf-8") as handle:
            for match in row.finditer(handle.read()):
                maps[int(match.group(1))] = walkable_cells(match.group(2))
    return maps


def dump_places(dump):
    places = {}
    start = re.compile(r"INSERT INTO `maps` VALUES \('(\d+)', '[^']*', '-?\d+', '-?\d+', '([^']*)'")
    with open(dump, encoding="latin-1") as handle:
        for line in handle:
            match = start.match(line)
            if match:
                places[int(match.group(1))] = match.group(2)
    return places


def decode(team):
    if len(team) % 2:
        return None
    cells = []
    for i in range(0, len(team), 2):
        high, low = ALPHABET.find(team[i]), ALPHABET.find(team[i + 1])
        if high < 0 or low < 0:
            return None
        cells.append(high * 64 + low)
    return cells


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--dump", required=True)
    parser.add_argument("--world", required=True)
    parser.add_argument("--out", required=True)
    args = parser.parse_args()
    maps = imported_maps(args.world)
    rows, skipped = [], 0
    for map_id, encoded in sorted(dump_places(args.dump).items()):
        if map_id not in maps or "|" not in encoded:
            continue
        teams = [decode(team) for team in encoded.split("|")[:2]]
        if any(t is None for t in teams):
            skipped += 1
            continue
        # Certaines anciennes données posent des cellules sur des obstacles : on ne garde que les marchables.
        teams = [[cell for cell in t if cell in maps[map_id]] for t in teams]
        teams[1] = [cell for cell in teams[1] if cell not in teams[0]]
        if any(len(t) < MIN_CELLS_PER_TEAM for t in teams):
            skipped += 1
            continue
        rows.append((map_id, ",".join(map(str, teams[0])), ",".join(map(str, teams[1]))))
    with open(args.out, "w", encoding="utf-8", newline="\n") as out:
        out.write("-- Cellules de placement des combats : deux équipes, numéros de cellules séparés par des virgules.\n"
                  "-- Une carte absente d'ici reçoit des cellules choisies par le serveur autour des combattants.\n\n"
                  "CREATE TABLE map_fight_places (\n"
                  "    map_id      INTEGER NOT NULL PRIMARY KEY REFERENCES maps (id),\n"
                  "    first_team  TEXT    NOT NULL,\n"
                  "    second_team TEXT    NOT NULL\n"
                  ");\n")
        for i in range(0, len(rows), ROWS_PER_INSERT):
            chunk = rows[i:i + ROWS_PER_INSERT]
            out.write("\nINSERT INTO map_fight_places (map_id, first_team, second_team) VALUES\n")
            out.write(",\n".join("    ({}, '{}', '{}')".format(*r) for r in chunk) + ";\n")
    print(len(maps), "cartes importées,", len(rows), "avec des places,", skipped, "écartées")


if __name__ == "__main__":
    main()
