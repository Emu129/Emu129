#!/usr/bin/env python3
"""Génère les migrations des cartes du client 1.29.1 absentes de la base monde.

La base monde n'a qu'une partie des cartes du client (surtout pas les intérieurs de maisons et de
boutiques). Pour chaque carte du client absente de la base :
  - version : celle du fichier du client (data/maps/<id>_<version>X.swf, la plus récente l'emporte) ;
  - cellules : déchiffrées depuis ce même fichier, jamais reprises telles quelles d'une autre source ;
  - clé : celle de la base publiée par le projet StarLoco (github.com/StarLoco/StarLoco-Game, game.sql),
    gardée seulement si elle ouvre le fichier du client ; sinon elle est retrouvée à partir du fichier
    avec l'algorithme du serveur (MapKeyRecovery, via outils/RecoverMapKeys.java) ;
  - position et sous-zone : celles du client (maps_fr), à défaut celles de StarLoco ;
  - dimensions : celles de StarLoco si elles correspondent au nombre de cellules, sinon déduites de ce nombre.
Les sous-zones du client qui manquent à la base sont ajoutées avec leur nom du client.

Viennent ensuite, repris de StarLoco quand ils touchent une nouvelle carte :
  - les sorties (cellules de téléportation sans condition, vers une carte de la base) ;
  - les cellules de placement des combats (cellules où l'on peut marcher, au moins trois par équipe) ;
  - les placements des PNJ du client qui n'en ont encore aucun (cellule libre où l'on peut marcher) ;
  - les téléportations des réponses de dialogue restées sans effet faute de carte.

Entrées :
  --client-cells  sortie de extract_client_map_cells.py (id, version, cellules chiffrées)
  --lang          maps_fr_<n>.swf du client
  --starloco      game.sql de StarLoco-Game
  --client-npcs   dossier de l'export des PNJ du client (pnj_client.tsv)
  --world         dossier db/world du dépôt
  --domain        dossier des classes compilées de emu-domain (pour retrouver les clés manquantes)
  --version       numéro de migration à utiliser (ex. 21)
  --output        dossier où écrire les migrations
"""
import argparse
import csv
import glob
import os
import re
import sqlite3
import struct
import subprocess
import sys
import tempfile
import zlib
from collections import defaultdict
from urllib.parse import unquote_to_bytes

ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"
ALPHABET_SET = set(ALPHABET)
MAPS_PER_FILE = 1000
MAPS_PER_INSERT = 20
ROWS_PER_INSERT = 200
MIN_CELLS_PER_TEAM = 3
csv.field_size_limit(1 << 30)


# ---------------------------------------------------------------- chiffrement des cartes (comme MapCipher)

def unescape(text):
    return unquote_to_bytes(text).decode("latin-1")


def decode_key(hex_key):
    return unescape(bytes.fromhex(hex_key).decode("latin-1"))


def decrypt(encrypted_hex, hex_key):
    key = decode_key(hex_key)
    shift = sum(ord(c) % 16 for c in key) % 16 * 2
    data = bytes.fromhex(encrypted_hex)
    return unescape("".join(chr(b ^ ord(key[(i + shift) % len(key)])) for i, b in enumerate(data)))


def is_cell_data(cells):
    return bool(cells) and len(cells) % 10 == 0 and set(cells) <= ALPHABET_SET


def walkable_cells(cells):
    result = set()
    for index in range(len(cells) // 10):
        value = ALPHABET.find(cells[index * 10 + 2])
        if value >= 0 and (value & 56) >> 3:
            result.add(index)
    return result


def cell_count(width, height):
    return width * height + (width - 1) * (height - 1)


# ---------------------------------------------------------------- lang du client (SWF AVM1)

def swf_tags(path):
    data = open(path, "rb").read()
    if data[:3] == b"CWS":
        data = data[:8] + zlib.decompress(data[8:])
    pos = 8 + (5 + 4 * (data[8] >> 3) + 7) // 8 + 4
    while pos < len(data):
        code_length = struct.unpack_from("<H", data, pos)[0]
        pos += 2
        code, length = code_length >> 6, code_length & 0x3F
        if length == 0x3F:
            length = struct.unpack_from("<I", data, pos)[0]
            pos += 4
        yield code, data[pos:pos + length]
        pos += length
        if code == 0:
            break


def lang_assignments(path):
    """Rejoue les DoAction du fichier lang : rend les affectations (table, clé, valeur)."""
    out = []
    for code, body in swf_tags(path):
        if code == 12:
            _run_actions(body, out)
        elif code == 59:
            _run_actions(body[2:], out)
    return out


def _run_actions(actions, out):
    pool, stack, registers, pos = [], [], {}, 0

    def c_string(body, p):
        end = body.index(b"\0", p)
        return body[p:end].decode("utf-8", "replace"), end + 1

    def path(value):
        if isinstance(value, tuple) and value[0] == "var":
            return (value[1],)
        if isinstance(value, tuple) and value[0] == "member":
            return path(value[1]) + (value[2],)
        return ("?",)

    while pos < len(actions):
        op = actions[pos]
        pos += 1
        if op == 0:
            break
        body = b""
        if op >= 0x80:
            length = struct.unpack_from("<H", actions, pos)[0]
            body = actions[pos + 2:pos + 2 + length]
            pos += 2 + length
        if op == 0x88:  # ConstantPool
            p, pool = 2, []
            for _ in range(struct.unpack_from("<H", body, 0)[0]):
                text, p = c_string(body, p)
                pool.append(text)
        elif op == 0x96:  # Push
            p = 0
            while p < len(body):
                kind = body[p]
                p += 1
                if kind == 0:
                    text, p = c_string(body, p)
                    stack.append(text)
                elif kind == 1:
                    stack.append(struct.unpack_from("<f", body, p)[0])
                    p += 4
                elif kind in (2, 3):
                    stack.append(None)
                elif kind == 4:
                    stack.append(registers.get(body[p]))
                    p += 1
                elif kind == 5:
                    stack.append(bool(body[p]))
                    p += 1
                elif kind == 6:
                    raw = body[p:p + 8]
                    stack.append(struct.unpack("<d", raw[4:] + raw[:4])[0])
                    p += 8
                elif kind == 7:
                    stack.append(struct.unpack_from("<i", body, p)[0])
                    p += 4
                elif kind == 8:
                    stack.append(pool[body[p]])
                    p += 1
                elif kind == 9:
                    stack.append(pool[struct.unpack_from("<H", body, p)[0]])
                    p += 2
        elif op == 0x87:  # StoreRegister
            registers[body[0]] = stack[-1]
        elif op == 0x17:  # Pop
            stack.pop()
        elif op == 0x4C:  # PushDuplicate
            stack.append(stack[-1])
        elif op == 0x1C:  # GetVariable
            stack.append(("var", stack.pop()))
        elif op == 0x4E:  # GetMember
            name = stack.pop()
            stack.append(("member", stack.pop(), name))
        elif op == 0x43:  # InitObject
            obj = {}
            for _ in range(int(stack.pop())):
                value = stack.pop()
                obj[stack.pop()] = value
            stack.append(obj)
        elif op == 0x42:  # InitArray
            stack.append([stack.pop() for _ in range(int(stack.pop()))])
        elif op == 0x4F:  # SetMember
            value, key, obj = stack.pop(), stack.pop(), stack.pop()
            out.append((path(obj), key, value))
        elif op == 0x1D:  # SetVariable
            value, key = stack.pop(), stack.pop()
            out.append(((), key, value))
        elif op == 0x40:  # NewObject
            stack.pop()
            for _ in range(int(stack.pop())):
                stack.pop()
            stack.append({})


# ---------------------------------------------------------------- export SQL de StarLoco (MySQL)

def mysql_rows(text, table):
    rows = []
    for match in re.finditer(r"INSERT INTO `" + table + r"` VALUES ", text):
        i = match.end()
        while True:
            while text[i] in " ,\r\n":
                i += 1
            if text[i] == ";":
                break
            i += 1
            row = []
            while True:
                while text[i] == " ":
                    i += 1
                if text[i] == "'":
                    i += 1
                    parts = []
                    while True:
                        c = text[i]
                        if c == "\\":
                            parts.append({"n": "\n", "r": "\r", "t": "\t", "0": "\0"}.get(text[i + 1], text[i + 1]))
                            i += 2
                        elif c == "'" and text[i + 1] == "'":
                            parts.append("'")
                            i += 2
                        elif c == "'":
                            i += 1
                            break
                        else:
                            parts.append(c)
                            i += 1
                    row.append("".join(parts))
                else:
                    token = re.compile(r"[^,)]*").match(text, i)
                    i = token.end()
                    value = token.group(0).strip()
                    row.append(None if value.upper() == "NULL" else int(value) if re.fullmatch(r"-?\d+", value)
                               else value)
                while text[i] == " ":
                    i += 1
                i += 1
                if text[i - 1] == ")":
                    break
            rows.append(row)
    return rows


# ---------------------------------------------------------------- base monde

def world_database(world, excluded_prefix):
    def version(path):
        match = re.match(r"V(\d+)(?:_(\d+))?__", os.path.basename(path))
        return int(match.group(1)), int(match.group(2) or 0)

    db = sqlite3.connect(":memory:")
    db.execute("PRAGMA foreign_keys = ON")
    for path in sorted(glob.glob(os.path.join(world, "V*.sql")), key=version):
        if not os.path.basename(path).startswith(excluded_prefix):
            db.executescript(open(path, encoding="utf-8").read())
    return db


def sql(value):
    if value is None:
        return "NULL"
    if isinstance(value, str):
        return "'" + value.replace("'", "''") + "'"
    return str(value)


def inserts(table, columns, rows, comment, per_insert=ROWS_PER_INSERT):
    if not rows:
        return ""
    out = [f"-- {comment}\n"]
    for start in range(0, len(rows), per_insert):
        values = ",\n".join("    (" + ", ".join(sql(v) for v in row) + ")" for row in rows[start:start + per_insert])
        out.append(f"INSERT INTO {table} ({', '.join(columns)}) VALUES\n{values};\n\n")
    return "".join(out)


def decode_places(text):
    teams = []
    for part in (text or "").split("|")[:2]:
        cells = []
        for i in range(0, len(part) - 1, 2):
            a, b = ALPHABET.find(part[i]), ALPHABET.find(part[i + 1])
            if a >= 0 and b >= 0:
                cells.append(a * 64 + b)
        teams.append(cells)
    return teams if len(teams) == 2 else [[], []]


def main():
    parser = argparse.ArgumentParser()
    for name in ("client-cells", "lang", "starloco", "client-npcs", "world", "domain", "version", "output"):
        parser.add_argument("--" + name, required=True)
    parser.add_argument("--report")
    args = parser.parse_args()
    prefix = f"V{args.version}_"
    report = defaultdict(list)

    db = world_database(args.world, prefix)
    known_maps = {r[0] for r in db.execute("SELECT id FROM maps")}
    known_sub_areas = {r[0] for r in db.execute("SELECT id FROM sub_areas")}
    known_areas = {r[0] for r in db.execute("SELECT id FROM areas")}

    lang = lang_assignments(args.lang)
    lang_maps = {int(k): v for p, k, v in lang if p == ("MA", "m")}
    lang_sub_areas = {int(k): v for p, k, v in lang if p == ("MA", "sa")}

    text = open(args.starloco, encoding="utf-8", errors="replace").read()
    sl_maps = {r[0]: r for r in mysql_rows(text, "maps")}
    sl_cells = mysql_rows(text, "scripted_cells")
    sl_npcs = mysql_rows(text, "npcs")
    sl_actions = defaultdict(list)
    for row in mysql_rows(text, "npc_reponses_actions"):
        sl_actions[row[0]].append((row[1], str(row[2]).strip()))
    del text

    # ------------------------------------------------------------ cartes
    client = {}
    with open(args.client_cells, encoding="ascii") as handle:
        for row in csv.DictReader(handle, delimiter="\t"):
            if int(row["id"]) not in known_maps:
                client[int(row["id"])] = (row["version"], row["chiffre"])

    opened, to_recover = {}, []
    for map_id, (version, encrypted) in sorted(client.items()):
        source = sl_maps.get(map_id)
        key = (source[5] or "").lower() if source else ""
        cells = None
        if key:
            try:
                cells = decrypt(encrypted, key)
            except (ValueError, IndexError):
                cells = None
        if cells is not None and is_cell_data(cells):
            opened[map_id] = (key, cells)
        else:
            to_recover.append(map_id)

    if to_recover:
        with tempfile.TemporaryDirectory() as work:
            known_cells = os.path.join(work, "connues.txt")
            with open(known_cells, "w", encoding="ascii") as handle:
                for (cells,) in db.execute("SELECT cells FROM maps"):
                    handle.write(cells + "\n")
                for _, cells in opened.values():
                    handle.write(cells + "\n")
            wanted = os.path.join(work, "entree.tsv")
            with open(wanted, "w", encoding="ascii") as handle:
                for map_id in to_recover:
                    handle.write(f"{map_id}\t{client[map_id][1]}\n")
            found = os.path.join(work, "sortie.tsv")
            tool = os.path.join(os.path.dirname(os.path.abspath(__file__)), "RecoverMapKeys.java")
            subprocess.run(["java", "-cp", args.domain, tool, known_cells, wanted, found], check=True)
            with open(found, encoding="latin-1") as handle:
                for line in handle:
                    map_id, key, cells = line.rstrip("\n").split("\t")
                    opened[int(map_id)] = (key, cells)
                    report["cle_retrouvee"].append(int(map_id))
    for map_id in to_recover:
        if map_id not in opened:
            report["carte_illisible"].append(map_id)

    new_maps, new_sub_areas = [], {}
    for map_id in sorted(opened):
        key, cells = opened[map_id]
        version = client[map_id][0]
        source = sl_maps.get(map_id)
        count = len(cells) // 10
        width, height = (source[2], source[3]) if source else (0, 0)
        if width <= 0 or height <= 0 or cell_count(width, height) != count:
            sizes = [(w, h) for w in range(1, 41) for h in range(1, 61) if cell_count(w, h) == count]
            preferred = [s for s in sizes if s in ((15, 17), (19, 22), (17, 19))] or sizes
            if not preferred:
                report["dimensions_inconnues"].append(map_id)
                continue
            report["dimensions_deduites"].append((map_id, (width, height), preferred[0]))
            width, height = preferred[0]
        if map_id in lang_maps:
            entry = lang_maps[map_id]
            x, y, sub_area = int(entry["x"]), int(entry["y"]), int(entry["sa"])
        elif source:
            x, y, sub_area = (int(v) for v in source[9].split(","))
            report["position_starloco"].append(map_id)
        else:
            report["sans_position"].append(map_id)
            continue
        if sub_area not in known_sub_areas and sub_area not in new_sub_areas:
            entry = lang_sub_areas.get(sub_area)
            if entry is None or int(entry["a"]) not in known_areas:
                report["sous_zone_inconnue"].append((map_id, sub_area))
                continue
            new_sub_areas[sub_area] = (sub_area, int(entry["a"]), entry["n"])
        new_maps.append((map_id, sub_area, x, y, width, height, version, key, cells))

    added = {m[0]: walkable_cells(m[8]) for m in new_maps}
    cell_totals = {m[0]: len(m[8]) // 10 for m in new_maps}
    all_maps = known_maps | set(added)
    for map_id, cells in db.execute("SELECT id, cells FROM maps"):
        cell_totals[map_id] = len(cells) // 10
    walkable = dict(added)
    for map_id, cells in db.execute("SELECT id, cells FROM maps"):
        walkable[map_id] = walkable_cells(cells)

    # ------------------------------------------------------------ sorties
    existing_exits = {(r[0], r[1]) for r in db.execute("SELECT map_id, cell_id FROM map_exits")}
    exits = []
    for map_id, cell_id, action, event, arguments, condition in sl_cells:
        if action != 0 or event != 1:
            continue
        match = re.fullmatch(r"(\d+),(\d+)", str(arguments).strip())
        if not match:
            continue
        target, target_cell = int(match.group(1)), int(match.group(2))
        if map_id not in added and target not in added:
            continue
        if str(condition).strip() not in ("", "-1"):
            report["sortie_conditionnelle"].append((map_id, cell_id))
        elif map_id not in all_maps or target not in all_maps:
            report["sortie_vers_carte_absente"].append((map_id, cell_id, target))
        elif (map_id, cell_id) in existing_exits:
            report["sortie_deja_en_base"].append((map_id, cell_id))
        elif not (0 <= cell_id < cell_totals[map_id] and 0 <= target_cell < cell_totals[target]):
            report["sortie_hors_carte"].append((map_id, cell_id, target, target_cell))
        else:
            existing_exits.add((map_id, cell_id))
            exits.append((map_id, cell_id, target, target_cell))
    exits.sort()

    # ------------------------------------------------------------ placements de combat
    fight_places = []
    for map_id in sorted(added):
        source = sl_maps.get(map_id)
        first, second = decode_places(source[4] if source else "")
        first = [c for c in dict.fromkeys(first) if c in added[map_id]]
        second = [c for c in dict.fromkeys(second) if c in added[map_id] and c not in first]
        if len(first) >= MIN_CELLS_PER_TEAM and len(second) >= MIN_CELLS_PER_TEAM:
            fight_places.append((map_id, ",".join(map(str, first)), ",".join(map(str, second))))

    # ------------------------------------------------------------ PNJ
    with open(os.path.join(args.client_npcs, "pnj_client.tsv"), encoding="utf-8") as handle:
        client_npcs = {int(r["id"]) for r in csv.DictReader(handle, delimiter="\t", quoting=csv.QUOTE_NONE)}
    templates = {r[0] for r in db.execute("SELECT id FROM npc_templates")}
    placed = {r[0] for r in db.execute("SELECT DISTINCT template_id FROM npc_placements")}
    taken = {(r[0], r[1]) for r in db.execute("SELECT map_id, cell_id FROM npc_placements")}
    placements = []
    for map_id, npc_id, cell_id, orientation, *_ in sorted(sl_npcs, key=lambda r: (r[0], r[2])):
        if map_id not in added or npc_id not in client_npcs or npc_id in placed:
            continue
        if npc_id not in templates:
            report["pnj_sans_apparence"].append((npc_id, map_id))
        elif cell_id not in added[map_id]:
            report["pnj_cellule_bloquee"].append((npc_id, map_id, cell_id))
        elif (map_id, cell_id) in taken:
            report["pnj_cellule_prise"].append((npc_id, map_id, cell_id))
        elif not 0 <= orientation <= 7:
            report["pnj_orientation"].append((npc_id, map_id, orientation))
        else:
            taken.add((map_id, cell_id))
            placements.append((map_id, cell_id, npc_id, orientation))

    # ------------------------------------------------------------ téléportations des dialogues
    with_effects = {r[0] for r in db.execute("SELECT DISTINCT answer_id FROM dialog_answer_effects")}
    questions = {r[0] for r in db.execute("SELECT id FROM dialog_questions")}
    teleports = []
    for (answer_id,) in db.execute("SELECT id FROM dialog_answers ORDER BY id"):
        if answer_id in with_effects:
            continue
        effects, uses_new_map = [], False
        for kind, arguments in sl_actions.get(answer_id, []):
            if kind == 1 and arguments == "DV":
                effects.append(("CLOSE", None, None, None))
            elif kind == 1 and arguments.isdigit() and int(arguments) in questions:
                effects.append(("ASK_QUESTION", int(arguments), None, None))
            elif kind == 0 and re.fullmatch(r"\d+,\d+", arguments) and int(arguments.split(",")[0]) in all_maps:
                target, cell = map(int, arguments.split(","))
                uses_new_map |= target in added
                effects.append(("TELEPORT", None, target, cell))
            else:
                effects = None
                break
        if effects and uses_new_map:
            teleports += [(answer_id, i, *effect) for i, effect in enumerate(effects)]

    # ------------------------------------------------------------ écriture
    os.makedirs(args.output, exist_ok=True)
    for old in glob.glob(os.path.join(args.output, prefix + "*")):
        os.remove(old)
    header = ("-- Cartes du client 1.29.1 absentes de la base : version et cellules du fichier du client,\n"
              "-- position et sous-zone du client. La clé vient de la base publiée par le projet StarLoco\n"
              "-- (github.com/StarLoco/StarLoco-Game) quand elle ouvre le fichier du client, sinon elle est\n"
              "-- retrouvée à partir du fichier, comme le fait le serveur au démarrage.\n")
    parts = list(range(0, len(new_maps), MAPS_PER_FILE))
    for part, start in enumerate(parts, start=1):
        chunk = new_maps[start:start + MAPS_PER_FILE]
        body = header + f"-- Cartes {chunk[0][0]} à {chunk[-1][0]}.\n\n"
        if part == 1:
            body += inserts("sub_areas", ["id", "area_id", "name"], sorted(new_sub_areas.values()),
                            "Sous-zones du client qui manquaient à la base, avec leur nom du client.")
        body += inserts("maps", ["id", "sub_area_id", "x", "y", "width", "height", "version", "cipher_key",
                                 "cells"], chunk, "Cartes.", MAPS_PER_INSERT)
        name = f"V{args.version}_{part}__insert_missing_maps_part_{part}.sql"
        with open(os.path.join(args.output, name), "w", encoding="utf-8", newline="\n") as handle:
            handle.write(body.rstrip("\n") + "\n")
    links = ("-- Ce qui dépend des cartes ajoutées, repris de la base publiée par le projet StarLoco\n"
             "-- (github.com/StarLoco/StarLoco-Game) : sorties sans condition, cellules de placement des combats\n"
             "-- (où l'on peut marcher, au moins trois par équipe), PNJ du client qui n'avaient pas de place\n"
             "-- (cellule libre où l'on peut marcher) et téléportations de dialogue vers ces cartes.\n\n")
    links += inserts("map_exits", ["map_id", "cell_id", "target_map_id", "target_cell_id"], exits,
                     "Sorties (portes, escaliers, bords) qui partent d'une carte ajoutée ou y mènent.")
    links += inserts("map_fight_places", ["map_id", "first_team", "second_team"], fight_places,
                     "Cellules de placement des combats des cartes ajoutées.")
    links += inserts("npc_placements", ["map_id", "cell_id", "template_id", "orientation"], placements,
                     "PNJ du client qui n'avaient pas de place faute de carte.")
    links += inserts("dialog_answer_effects", ["answer_id", "position", "effect", "next_question_id", "map_id",
                                               "cell_id"], teleports,
                     "Réponses de dialogue restées sans effet faute de carte : leur téléportation.")
    name = f"V{args.version}_{len(parts) + 1}__link_missing_maps.sql"
    with open(os.path.join(args.output, name), "w", encoding="utf-8", newline="\n") as handle:
        handle.write(links.rstrip("\n") + "\n")

    print({"cartes": len(new_maps), "sous_zones": len(new_sub_areas), "sorties": len(exits),
           "placements_combat": len(fight_places), "pnj_places": len(placements),
           "reponses_teleport": len({t[0] for t in teleports})})
    for key, values in report.items():
        print(key, len(values))
    if args.report:
        with open(args.report, "w", encoding="utf-8") as handle:
            for key, values in report.items():
                handle.write(f"{key}\t{len(values)}\t{values}\n")


if __name__ == "__main__":
    main()
