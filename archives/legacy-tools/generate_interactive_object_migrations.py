#!/usr/bin/env python3
"""Génère la migration des objets interactifs de la base monde, à partir des fichiers lang du client.

  - interactiveobjects_fr_*.swf : types d'objets (IO.d : nom, genre, compétences proposées) et le type de
    chaque dessin posé sur les cartes (IO.g : numéro du dessin -> type) ;
  - skills_fr_*.swf : compétences (SK : type d'objet, métier, objet récolté) ;
  - houses_fr_*.swf : portes des maisons (H.d : carte -> cellule de la porte -> maison) et cartes
    intérieures de chaque maison (H.m : carte -> maison).

Le client ne dit pas où l'on arrive en entrant dans une maison. On le retrouve grâce aux sorties déjà en
base : une carte intérieure de la maison dont une sortie ramène sur la carte de la porte. On arrive sur une
cellule praticable voisine de cette sortie (pas sur la sortie elle-même, qui ferait ressortir aussitôt).
Les maisons dont aucune carte intérieure n'a de sortie connue restent fermées (intérieur NULL) : le client
affiche quand même leur porte.

Exemple :
  python3 generate_interactive_object_migrations.py --lang ".../lang/swf" \
      --world ".../resources/db/world" --output ".../resources/db/world/V28__create_interactive_objects.sql"
"""
import argparse
import glob
import math
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import generate_npc_client_fixes as lang  # noqa: E402

ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"
CELL_LENGTH = 10
MAX_NEIGHBOUR_DISTANCE = 1.2


def one(pattern, directory):
    found = sorted(glob.glob(str(Path(directory) / pattern)))
    if not found:
        raise SystemExit(f"introuvable : {pattern} dans {directory}")
    return found[-1]


def sql_text(value):
    return "'" + str(value).replace("'", "''") + "'"


def world_maps(world):
    """{id: (largeur, cellules)} des cartes insérées par les migrations de la base monde."""
    maps = {}
    row = re.compile(r"^\s*\((\d+), -?\d+, -?\d+, -?\d+, (\d+), \d+, '[^']*', (?:'[^']*'|NULL), '([^']*)'\)",
                     re.M)
    for name in sorted(glob.glob(str(Path(world) / "V*.sql"))):
        for found in row.finditer(Path(name).read_text(encoding="utf-8")):
            maps[int(found.group(1))] = (int(found.group(2)), found.group(3))
    return maps


def world_exits(world):
    exits = {}
    row = re.compile(r"\((\d+), (\d+), (\d+), (\d+)\)")
    for name in sorted(glob.glob(str(Path(world) / "V*.sql"))):
        text = Path(name).read_text(encoding="utf-8")
        for statement in re.findall(r"INSERT INTO map_exits[^;]*;", text, re.S):
            for found in row.finditer(statement):
                map_id, cell, target_map, target_cell = map(int, found.groups())
                exits[(map_id, cell)] = (target_map, target_cell)
    return exits


def walkable(cells, cell):
    data = cells[cell * CELL_LENGTH:(cell + 1) * CELL_LENGTH]
    if len(data) < CELL_LENGTH:
        return False
    return ((max(0, ALPHABET.find(data[2])) & 56) >> 3) != 0


def screen(width, cell):
    row_pair, column = divmod(cell, 2 * width - 1)
    shifted = column >= width
    return (column - width + 0.5 if shifted else column, row_pair * 2 + (1 if shifted else 0))


def arrival_next_to(map_id, exit_cell, maps, exits):
    """Une cellule praticable voisine de la sortie, qui n'est pas elle-même une sortie ; sinon la sortie."""
    width, cells = maps[map_id]
    origin = screen(width, exit_cell)
    candidates = []
    for cell in range(len(cells) // CELL_LENGTH):
        if cell == exit_cell or (map_id, cell) in exits or not walkable(cells, cell):
            continue
        distance = math.dist(origin, screen(width, cell))
        if distance <= MAX_NEIGHBOUR_DISTANCE:
            candidates.append((distance, cell))
    return min(candidates)[1] if candidates else exit_cell


def house_doors(houses, maps, exits):
    interiors = {}
    for map_id, house in houses["H.m"].items():
        if map_id in maps:
            interiors.setdefault(house, []).append(map_id)
    doors, closed = [], 0
    for door_map, cells in sorted(houses["H.d"].items()):
        if door_map not in maps:
            continue
        for key, house in sorted(cells.items(), key=lambda item: int(item[0][1:])):
            door_cell = int(key[1:])
            ways_out = sorted((abs(target[1] - door_cell), source)
                              for source, target in exits.items()
                              if source[0] in interiors.get(house, []) and target[0] == door_map)
            if not ways_out:
                closed += 1
                doors.append((door_map, door_cell, house, "NULL", "NULL"))
                continue
            inside_map, exit_cell = ways_out[0][1]
            doors.append((door_map, door_cell, house, inside_map,
                          arrival_next_to(inside_map, exit_cell, maps, exits)))
    return doors, closed


def build(lang_directory, world):
    objects = lang.lang_tables(one("interactiveobjects_fr_*.swf", lang_directory))
    skills = lang.lang_tables(one("skills_fr_*.swf", lang_directory))["SK"]
    houses = lang.lang_tables(one("houses_fr_*.swf", lang_directory))
    types, graphics = objects["IO.d"], objects["IO.g"]
    maps, exits = world_maps(world), world_exits(world)
    doors, closed = house_doors(houses, maps, exits)

    out = ["-- Objets interactifs posés sur les cartes (puits, ressources, portes, zaaps…), d'après les fichiers",
           "-- lang du client (interactiveobjects, skills, houses). Généré par",
           "-- archives/legacy-tools/generate_interactive_object_migrations.py.",
           "",
           "-- Types d'objets. kind : genre donné par le client (1 ressource, 2 atelier, 3 zaap, 4 source,",
           "-- 5 porte de maison, 6 coffre, 7 marmite, 10 zaapi, 12 liste des artisans, 13 enclos, 14 levier,",
           "-- 15 statue de classe).",
           "CREATE TABLE interactive_object_types (",
           "    id   INTEGER      NOT NULL PRIMARY KEY,",
           "    kind INTEGER      NOT NULL,",
           "    name VARCHAR(100) NOT NULL",
           ");",
           "",
           "-- Le type de chaque dessin d'objet interactif (numéro lu dans les cellules de la carte).",
           "CREATE TABLE interactive_object_graphics (",
           "    gfx_id  INTEGER NOT NULL PRIMARY KEY,",
           "    type_id INTEGER NOT NULL REFERENCES interactive_object_types (id)",
           ");",
           "",
           "-- Compétences : ce qu'on peut faire d'un type d'objet. job_id 1 : sans métier ; sinon le métier",
           "-- nécessaire. item_template_id : ce que la récolte rapporte, s'il y a lieu.",
           "CREATE TABLE skills (",
           "    id               INTEGER      NOT NULL PRIMARY KEY,",
           "    type_id          INTEGER      NOT NULL REFERENCES interactive_object_types (id),",
           "    job_id           INTEGER      NOT NULL,",
           "    item_template_id INTEGER,",
           "    name             VARCHAR(100) NOT NULL",
           ");",
           "",
           "-- Portes des maisons : où l'on arrive en entrant (cellule voisine de la sortie qui ramène dehors) ;",
           "-- intérieur NULL quand aucune carte de la maison n'est reliée au reste du monde.",
           "CREATE TABLE house_doors (",
           "    map_id         INTEGER NOT NULL REFERENCES maps (id),",
           "    cell_id        INTEGER NOT NULL,",
           "    house_id       INTEGER NOT NULL,",
           "    inside_map_id  INTEGER REFERENCES maps (id),",
           "    inside_cell_id INTEGER,",
           "    PRIMARY KEY (map_id, cell_id)",
           ");",
           ""]

    def insert(header, rows):
        out.append(header)
        out.append(",\n".join("    (" + ", ".join(row) + ")" for row in rows) + ";")
        out.append("")

    insert("INSERT INTO interactive_object_types (id, kind, name) VALUES",
           [(str(i), str(int(t["t"])), sql_text(t["n"])) for i, t in sorted(types.items())])
    insert("INSERT INTO interactive_object_graphics (gfx_id, type_id) VALUES",
           [(str(gfx), str(int(type_id))) for gfx, type_id in sorted(graphics.items()) if int(type_id) in types])
    kept = [(i, s) for i, s in sorted(skills.items()) if int(s.get("io", -1)) in types]
    insert("INSERT INTO skills (id, type_id, job_id, item_template_id, name) VALUES",
           [(str(i), str(int(s["io"])), str(int(s.get("j", 1))),
             str(int(s["i"])) if s.get("i") else "NULL", sql_text(s["d"])) for i, s in kept])
    insert("INSERT INTO house_doors (map_id, cell_id, house_id, inside_map_id, inside_cell_id) VALUES",
           [tuple(map(str, door)) for door in doors])
    print(f"{len(types)} types, {len(graphics)} dessins, {len(kept)} compétences, {len(doors)} portes "
          f"(dont {closed} sans intérieur connu)", file=sys.stderr)
    return "\n".join(out)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--lang", required=True, help="dossier lang/swf du client")
    parser.add_argument("--world", required=True, help="dossier des migrations de la base monde")
    parser.add_argument("--output", required=True, help="fichier de migration à écrire")
    args = parser.parse_args()
    Path(args.output).write_text(build(args.lang, args.world), encoding="utf-8")


if __name__ == "__main__":
    main()
