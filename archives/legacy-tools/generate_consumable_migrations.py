#!/usr/bin/env python3
"""Génère la migration des consommables : ce que les cartes interdisent (capacités) et les actions des objets
que leurs effets ne décrivent pas.

1. Capacités des cartes : chaque .swf de carte du client 1.29.1 porte un entier « capabilities », lu par le client
   (MapsServersManager) : bit 0 pas de défi, bit 1 pas d'agression, bit 2 pas de sauvegarde de position,
   bit 3 pas de téléportation (potion de rappel, potions de cité…). Seules les cartes de la base qui ont au moins
   un bit levé sont écrites.
2. Actions d'utilisation : le client ne dit pas où mène une potion de cité, quel sort apprend un parchemin de sort,
   ce que contient un cadeau ni quelle fée d'artifice part. On les reprend de StarLoco (game.sql, tables
   objectsactions et animations) pour les objets utilisables du client (« u » ou « ut » dans items_fr) :
     - type 0 « carte,cellule » : TELEPORT ;
     - type 6 « sort » : LEARN_SPELL ;
     - type 26 « modèle,quantité;… » : GIVE_ITEM ;
     - type 5 « animation » : FIREWORK (fichier du client clips/spells et taille de l'effet).
   Une action dont la carte, le sort ou l'objet n'existe pas dans la base est écartée.

Les sources ne sont jamais modifiées.

Exemple :
  python3 generate_consumable_migrations.py --migrations ../../emu-infrastructure/src/main/resources/db/world \
      --client-maps ".../Emu129-client/client/data/maps" --lang ../../lang/text \
      --starloco ".../StarLoco-Game/game.sql" --version 33
"""
import argparse
import os
import re
import struct
import sys
import zlib
from pathlib import Path

ROWS_PER_INSERT = 500
HEADER = """\
-- Consommables. Généré par archives/legacy-tools/generate_consumable_migrations.py.
--
-- map_capabilities : ce que le client 1.29.1 interdit sur la carte (entier « capabilities » de son .swf) :
-- 1 pas de défi, 2 pas d'agression, 4 pas de sauvegarde de position, 8 pas de téléportation (potion de rappel,
-- potions de cité). Les cartes absentes n'interdisent rien.
--
-- item_use_actions : ce que fait un objet utilisable quand ses effets ne le disent pas (repris de StarLoco) :
-- TELEPORT (carte, cellule), LEARN_SPELL (sort, 0), GIVE_ITEM (modèle, quantité), FIREWORK (fichier de
-- clips/spells du client, taille de l'effet).
"""


# --- .swf des cartes ------------------------------------------------------------------------

def swf_tags(data):
    if data[:3] == b"CWS":
        data = b"FWS" + data[3:8] + zlib.decompress(data[8:])
    bits = data[8] >> 3
    pos = 8 + (5 + 4 * bits + 7) // 8 + 4
    while pos < len(data):
        header, = struct.unpack_from("<H", data, pos)
        pos += 2
        code, length = header >> 6, header & 63
        if length == 63:
            length, = struct.unpack_from("<I", data, pos)
            pos += 4
        yield code, data[pos:pos + length]
        pos += length


def actions(body):
    pos = 0
    while pos < len(body):
        op = body[pos]
        pos += 1
        if op == 0:
            return
        if op >= 0x80:
            length, = struct.unpack_from("<H", body, pos)
            pos += 2
            yield op, body[pos:pos + length]
            pos += length
        else:
            yield op, b""


def push_values(data, pool):
    pos = 0
    while pos < len(data):
        kind = data[pos]
        pos += 1
        if kind == 0:
            end = data.index(b"\0", pos)
            yield data[pos:end].decode("latin-1")
            pos = end + 1
        elif kind == 1:
            yield struct.unpack_from("<f", data, pos)[0]
            pos += 4
        elif kind in (2, 3):
            yield None
        elif kind == 4:
            pos += 1
            yield None
        elif kind == 5:
            yield bool(data[pos])
            pos += 1
        elif kind == 6:
            pos += 8
            yield None
        elif kind == 7:
            yield struct.unpack_from("<i", data, pos)[0]
            pos += 4
        elif kind == 8:
            yield pool[data[pos]]
            pos += 1
        elif kind == 9:
            yield pool[struct.unpack_from("<H", data, pos)[0]]
            pos += 2
        else:
            raise ValueError(f"type de valeur inconnu {kind}")


def map_variables(path):
    """Variables posées par le script de la carte (id, width, capabilities…)."""
    variables = {}
    for code, body in swf_tags(path.read_bytes()):
        if code not in (12, 59):
            continue
        if code == 59:
            body = body[2:]
        pool, stack = [], []
        for op, data in actions(body):
            if op == 0x88:
                count, = struct.unpack_from("<H", data, 0)
                pool = [value.decode("latin-1") for value in data[2:].split(b"\0")[:count]]
            elif op == 0x96:
                stack.extend(push_values(data, pool))
            elif op == 0x1D and len(stack) >= 2:
                value = stack.pop()
                variables[stack.pop()] = value
    return variables


def client_capabilities(folder):
    result = {}
    for name in sorted(os.listdir(folder)):
        match = re.fullmatch(r"(\d+)_\d+X?\.swf", name)
        if match:
            capabilities = map_variables(Path(folder) / name).get("capabilities")
            if isinstance(capabilities, (int, float)) and capabilities:
                result[int(match[1])] = int(capabilities)
    return result


# --- Base actuelle ---------------------------------------------------------------------------

def ids_inserted(migrations, table):
    ids = set()
    pattern = re.compile(rf"INSERT INTO {table} \(([^)]*)\) VALUES")
    for path in sorted(Path(migrations).glob("V*.sql")):
        text = path.read_text(encoding="utf-8")
        for block in re.split(r";\s*\n", text):
            header = pattern.search(block)
            if header:
                ids.update(int(value) for value in re.findall(r"^\s*\((\d+),", block[header.end():], re.M))
    return ids


# --- Lang et StarLoco -----------------------------------------------------------------------

def usable_items(lang):
    usable = set()
    for line in (Path(lang) / "items_fr.txt").read_text(encoding="utf-8").splitlines():
        match = re.match(r"I\.u\[(\d+)\] = \{(.*)\};$", line)
        if match and re.search(r"\b(u|ut): true", match[2]):
            usable.add(int(match[1]))
    return usable


def starloco_tables(path):
    text = Path(path).read_text(encoding="utf-8", errors="replace")
    object_actions = {int(template): (kind, args) for template, kind, args in re.findall(
        r"INSERT INTO `objectsactions` VALUES \((\d+), '([^']*)', '((?:[^'\\]|\\.)*)'\)", text)}
    animations = {int(guid): (int(gfx), int(level)) for guid, gfx, level in re.findall(
        r"INSERT INTO `animations` VALUES \((\d+), (\d+), '(?:[^'\\]|\\.)*', -?\d+, -?\d+, (\d+)\)", text)}
    return object_actions, animations


def use_actions(usable, object_actions, animations, templates, maps, spells):
    rows = []
    skipped = 0
    for template in sorted(usable & templates):
        if template not in object_actions:
            continue
        kind, args = object_actions[template]
        found = []
        if kind == "0":
            match = re.fullmatch(r"(\d+),(\d+)", args)
            if match and int(match[1]) in maps:
                found.append(("TELEPORT", int(match[1]), int(match[2])))
        elif kind == "6":
            if args.isdigit() and int(args) in spells:
                found.append(("LEARN_SPELL", int(args), 0))
        elif kind == "26":
            for part in args.split(";"):
                match = re.fullmatch(r"(\d+),(\d+)", part.strip())
                if match and int(match[1]) in templates and int(match[2]) > 0:
                    found.append(("GIVE_ITEM", int(match[1]), int(match[2])))
        elif kind == "5":
            if args.isdigit() and int(args) in animations:
                gfx, level = animations[int(args)]
                found.append(("FIREWORK", gfx, level))
        else:
            continue
        if not found:
            skipped += 1
        for position, (action, first, second) in enumerate(found, start=1):
            rows.append((template, position, action, first, second))
    return rows, skipped


def inserts(table, columns, rows):
    out = []
    for start in range(0, len(rows), ROWS_PER_INSERT):
        chunk = rows[start:start + ROWS_PER_INSERT]
        values = ",\n".join("    (" + ", ".join(f"'{v}'" if isinstance(v, str) else str(v) for v in row) + ")"
                            for row in chunk)
        out.append(f"INSERT INTO {table} ({', '.join(columns)}) VALUES\n{values};\n")
    return "\n".join(out)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--migrations", required=True)
    parser.add_argument("--client-maps", required=True)
    parser.add_argument("--lang", required=True, help="dossier lang/text du dépôt")
    parser.add_argument("--starloco", required=True, help="game.sql de StarLoco-Game")
    parser.add_argument("--version", required=True)
    arguments = parser.parse_args()

    maps = ids_inserted(arguments.migrations, "maps")
    templates = ids_inserted(arguments.migrations, "item_templates")
    spells = ids_inserted(arguments.migrations, "spells") & ids_inserted(arguments.migrations, "spell_levels")
    capabilities = {map_id: value for map_id, value in client_capabilities(arguments.client_maps).items()
                    if map_id in maps}
    object_actions, animations = starloco_tables(arguments.starloco)
    rows, skipped = use_actions(usable_items(arguments.lang), object_actions, animations, templates, maps, spells)

    sql = HEADER + """
CREATE TABLE map_capabilities (
    map_id       INTEGER NOT NULL PRIMARY KEY REFERENCES maps (id),
    capabilities INTEGER NOT NULL CHECK (capabilities > 0)
);

CREATE TABLE item_use_actions (
    template_id  INTEGER     NOT NULL REFERENCES item_templates (id),
    position     INTEGER     NOT NULL,
    action       VARCHAR(20) NOT NULL CHECK (action IN ('TELEPORT', 'LEARN_SPELL', 'GIVE_ITEM', 'FIREWORK')),
    first_value  INTEGER     NOT NULL,
    second_value INTEGER     NOT NULL,
    PRIMARY KEY (template_id, position)
);

""" + inserts("map_capabilities", ["map_id", "capabilities"], sorted(capabilities.items())) + "\n" + inserts(
        "item_use_actions", ["template_id", "position", "action", "first_value", "second_value"], rows)
    output = Path(arguments.migrations) / f"V{arguments.version}__add_consumables.sql"
    output.write_text(sql, encoding="utf-8")
    counts = {}
    for row in rows:
        counts[row[2]] = counts.get(row[2], 0) + 1
    print(f"{output.name}: {len(capabilities)} cartes avec capacités, actions {counts}, "
          f"{skipped} objets écartés", file=sys.stderr)


if __name__ == "__main__":
    main()
