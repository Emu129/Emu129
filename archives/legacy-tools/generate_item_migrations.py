#!/usr/bin/env python3
"""Génère la migration V9 de la base monde : types et modèles d'objets, effets, récompenses des dialogues.

Les noms, types, niveaux, poids et prix viennent des fichiers lang du client (.swf, lus sans outil externe) ;
les effets et les récompenses viennent du dump SQL. Les sources ne sont jamais modifiées.

Exemple (depuis WSL) :
  python3 generate_item_migrations.py --dump ".../Database.sql" --lang ".../lang/lang/swf" \
      --world ".../server/run/data/world.db" --output ".../resources/db/world"
"""
import argparse
import collections
import re
import sqlite3
import struct
import sys
import zlib
from pathlib import Path

ROWS_PER_INSERT = 200
MAX_FILE_SIZE = 5_000_000
INT_MAX = 2**31 - 1
HEADER = "-- Types et modèles d'objets avec leurs effets, puis ce que donnent les réponses de dialogue."


# --- Lecture des .swf de lang ---------------------------------------------------------------

def swf_tags(data):
    """Parcourt les balises d'un .swf, compressé ou non."""
    if data[:3] == b"CWS":
        data = b"FWS" + data[3:8] + zlib.decompress(data[8:])
    if data[:3] != b"FWS":
        raise ValueError("ce n'est pas un .swf lisible")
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


def push_values(data, pool, registers):
    """Décode les valeurs d'une instruction ActionPush."""
    pos = 0
    while pos < len(data):
        kind = data[pos]
        pos += 1
        if kind == 0:
            end = data.index(b"\0", pos)
            yield data[pos:end].decode("utf-8")
            pos = end + 1
        elif kind == 1:
            yield struct.unpack_from("<f", data, pos)[0]
            pos += 4
        elif kind in (2, 3):
            yield None
        elif kind == 4:
            yield registers.get(data[pos])
            pos += 1
        elif kind == 5:
            yield bool(data[pos])
            pos += 1
        elif kind == 6:
            # Les deux moitiés d'un double sont inversées dans ce format.
            yield struct.unpack("<d", data[pos + 4:pos + 8] + data[pos:pos + 4])[0]
            pos += 8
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
            raise ValueError(f"type de valeur inconnu : {kind}")


def lang_entries(path, table):
    """Rend {id: champs} pour les affectations « I.<table>[id] = {...} » d'un fichier lang."""
    entries = {}
    for code, body in swf_tags(Path(path).read_bytes()):
        if code != 12:  # DoAction
            continue
        stack, pool, registers, pos = [], [], {}, 0
        while pos < len(body) and body[pos] != 0:
            op = body[pos]
            pos += 1
            data = b""
            if op >= 0x80:
                length, = struct.unpack_from("<H", body, pos)
                data = body[pos + 2:pos + 2 + length]
                pos += 2 + length
            if op == 0x88:  # table des chaînes
                pool = [s.decode("utf-8") for s in data[2:].split(b"\0")[:-1]]
            elif op == 0x96:  # empiler
                stack.extend(push_values(data, pool, registers))
            elif op == 0x1C:  # lire une variable
                stack.append(("ref", stack.pop()))
            elif op == 0x4E:  # lire un membre
                key, owner = stack.pop(), stack.pop()
                stack.append(("ref", f"{owner[1]}.{key}"))
            elif op == 0x4F:  # écrire un membre
                value, key, owner = stack.pop(), stack.pop(), stack.pop()
                if owner == ("ref", f"I.{table}") and isinstance(value, dict):
                    entries[int(key)] = value
            elif op in (0x1D, 0x3C):  # écrire une variable
                stack.pop(), stack.pop()
            elif op == 0x43:  # créer un objet
                fields = {}
                for _ in range(int(stack.pop())):
                    value, key = stack.pop(), stack.pop()
                    fields[key] = value
                stack.append(fields)
            elif op == 0x42:  # créer un tableau
                stack.append([stack.pop() for _ in range(int(stack.pop()))])
            elif op == 0x40:  # new X(...)
                stack.pop()
                for _ in range(int(stack.pop())):
                    stack.pop()
                stack.append(("new", None))
            elif op == 0x17:  # dépiler
                if stack:
                    stack.pop()
            elif op == 0x87:  # garder dans un registre
                registers[data[0]] = stack[-1]
            elif op == 0x52:  # appel de méthode, en fin de fichier seulement
                stack.pop(), stack.pop()
                for _ in range(int(stack.pop())):
                    stack.pop()
                stack.append(None)
            else:
                raise ValueError(f"instruction non gérée : {op:#x}")
    return entries


# --- Lecture du dump SQL --------------------------------------------------------------------

SQL_VALUE = re.compile(r"'((?:[^'\\]|\\.|'')*)'|(NULL)|(-?\d+(?:\.\d+)?)")
ESCAPES = {"n": "\n", "r": "\r", "t": "\t", "0": "\0"}


def unescape(text):
    text = text.replace("''", "'")
    return re.sub(r"\\(.)", lambda m: ESCAPES.get(m[1], m[1]), text)


def dump_rows(path, *tables):
    """Rend {table: lignes} ; le dump a un INSERT par ligne de texte."""
    rows = {table: [] for table in tables}
    with open(path, encoding="utf-8") as dump:
        for line in dump:
            match = re.match(r"INSERT INTO `(\w+)` VALUES ", line)
            if match and match[1] in rows:
                rows[match[1]].append([
                    unescape(m[1]) if m[1] is not None else m[3]
                    for m in SQL_VALUE.finditer(line, match.end())])
    return rows


# --- Construction des tables ----------------------------------------------------------------

def parse_effect(entry):
    """« effet#a#b#c#dés » en hexadécimal -> (effet, min, max), ou None si ce n'est pas chiffré."""
    parts = entry.split("#")
    try:
        effect, low, high = (int(part, 16) for part in parts[:3])
    except ValueError:
        return None
    if high == 0:
        high = low
    if low > high:
        low, high = high, low
    if max(abs(effect), abs(low), abs(high)) > INT_MAX:
        return None
    return effect, low, high


def build(args, stats):
    lang_file, = Path(args.lang).glob("items_fr_*.swf")
    lang_types = lang_entries(lang_file, "t")
    lang_items = lang_entries(lang_file, "u")
    dump = dump_rows(args.dump, "item_template", "npc_reponses_actions")
    with sqlite3.connect(f"{Path(args.world).resolve().as_uri()}?mode=ro&immutable=1", uri=True) as world:
        answers = {row[0] for row in world.execute("SELECT id FROM dialog_answers")}

    types = [(i, t["t"], t["n"]) for i, t in sorted(lang_types.items())]
    effects_by_item = {int(row[0]): row[4] for row in dump["item_template"]}
    kept = sorted(lang_items.keys() & effects_by_item.keys())
    stats["objets du client absents du dump"] = len(lang_items) - len(kept)
    stats["objets du dump absents du client"] = len(effects_by_item) - len(kept)

    items, effects = [], []
    for item_id in kept:
        item = lang_items[item_id]
        if item["t"] not in lang_types:
            sys.exit(f"objet {item_id} : type {item['t']} inconnu")
        items.append((item_id, item["t"], item["n"], item["l"], item["w"], item.get("p") or 0))
        position = 0
        for entry in filter(None, effects_by_item[item_id].split(",")):
            effect = parse_effect(entry)
            if effect is None:
                stats["effets ignorés"] += 1
                stats.setdefault("exemples d'effets ignorés", []).append((item_id, entry))
                continue
            effects.append((item_id, position, *effect))
            position += 1

    # Une réponse qui coûte quelque chose (kamas ou objet) ne donne rien : le coût n'est pas géré,
    # et donner sans faire payer serait pire que ne rien donner.
    costly = {int(answer) for answer, kind, value in dump["npc_reponses_actions"]
              if kind in ("4", "5") and int(value.split(",")[0 if kind == "4" else 1]) < 0}
    stats["réponses payantes, sans aucun effet"] = len(costly & answers)

    rewards, positions, known, seen = [], collections.Counter(), set(kept), set()
    for answer, kind, value in dump["npc_reponses_actions"]:
        if kind not in ("4", "5"):
            continue
        answer = int(answer)
        if answer not in answers:
            stats["récompenses ignorées : réponse absente"] += 1
            continue
        if answer in costly:
            stats["récompenses ignorées : réponse payante"] += 1
            continue
        numbers = [int(part) for part in value.split(",")]
        if kind == "4":
            amount, reward = numbers[0], (None, None, numbers[0])
        else:
            amount, reward = numbers[1], (numbers[0], numbers[1], None)
        if amount == 0:
            stats["récompenses ignorées : quantité nulle"] += 1
        elif kind == "5" and numbers[0] not in known:
            stats["récompenses ignorées : objet inconnu"] += 1
        elif (answer, reward) in seen:  # le dump répète ses lignes : ne donner qu'une fois
            stats["récompenses ignorées : ligne répétée"] += 1
        else:
            seen.add((answer, reward))
            rewards.append((answer, positions[answer], *reward))
            positions[answer] += 1
    rewards.sort(key=lambda r: r[:2])

    return [
        ("item_types", "id, super_type_id, name", types),
        ("item_templates", "id, type_id, name, level, weight, price", items),
        ("item_template_effects", "template_id, position, effect_id, min_value, max_value", effects),
        ("dialog_answer_rewards", "answer_id, position, item_template_id, quantity, kamas", rewards),
    ]


# --- Écriture -------------------------------------------------------------------------------

def literal(value):
    if value is None:
        return "NULL"
    if isinstance(value, str):
        return "'" + value.replace("'", "''") + "'"
    if int(value) != value:
        raise ValueError(f"nombre entier attendu : {value}")
    return str(int(value))


def statements(table, columns, rows):
    for start in range(0, len(rows), ROWS_PER_INSERT):
        lines = ("    (" + ", ".join(map(literal, row)) + ")" for row in rows[start:start + ROWS_PER_INSERT])
        yield f"INSERT INTO {table} ({columns}) VALUES\n" + ",\n".join(lines) + ";\n"


def write(output, tables):
    """Écrit un seul fichier V9, ou plusieurs V9_n si le total dépasse la taille voulue."""
    parts, size = [[]], 0
    for table in tables:
        for statement in statements(*table):
            length = len(statement.encode("utf-8")) + 1
            if size and size + length > MAX_FILE_SIZE:
                parts.append([])
                size = 0
            parts[-1].append(statement)
            size += length
    for number, part in enumerate(parts, 1):
        name = "V9__insert_items.sql" if len(parts) == 1 else f"V9_{number}__insert_items_part_{number}.sql"
        path = Path(output) / name
        path.write_text(HEADER + "\n\n" + "\n".join(part), encoding="utf-8", newline="\n")
        yield path


def main():
    parser = argparse.ArgumentParser(description="Génère la migration des objets.")
    parser.add_argument("--dump", required=True, help="dump SQL qui contient item_template")
    parser.add_argument("--lang", required=True, help="dossier des fichiers lang .swf")
    parser.add_argument("--world", required=True, help="world.db, pour connaître les réponses de dialogue")
    parser.add_argument("--output", required=True, help="dossier où écrire la migration")
    args = parser.parse_args()
    stats = collections.Counter()
    tables = build(args, stats)
    for path in write(args.output, tables):
        print(f"écrit : {path} ({path.stat().st_size} octets)")
    for table, _, rows in tables:
        print(f"{table} : {len(rows)} lignes")
        for row in rows[:3]:
            print("   ", row)
    for name, value in stats.items():
        print(f"{name} : {value[:8] if isinstance(value, list) else value}")


if __name__ == "__main__":
    main()
