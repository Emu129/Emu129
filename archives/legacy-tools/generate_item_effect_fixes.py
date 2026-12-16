#!/usr/bin/env python3
"""Génère la migration qui corrige les effets des modèles d'objets (table item_template_effects de V9).

Les effets de V9 viennent d'un dump où la valeur 125 a été remplacée par 110 : l'effet 125 (vitalité) y devient
l'effet 110 (vie), et un maximum de 125 y devient 110. On compare chaque objet avec StarLoco
(github.com/StarLoco/StarLoco-Game, fichier game.sql, table item_template) et on ne corrige que ce qui est sûr :

  1. vitalité et valeurs 125 : dans une ligne d'effet, chaque champ qui vaut 110 chez nous et 125 chez StarLoco,
     tous les autres champs de la ligne étant identiques, passe à 125 ;
  2. lignes de dégâts en double : une arme qui a deux lignes de dégâts identiques reprend l'élément que donne
     StarLoco pour la ligne en trop (mêmes valeurs, seul l'élément diffère) ;
  3. objets sans aucun effet : on reprend ceux de StarLoco, en ne gardant que les effets que le client 1.29.1
     connaît (effects_fr_*.swf) et pas ceux qui décrivent l'état d'un exemplaire (date d'échange, points de vie
     d'un familier, tours restants).

Les effets 112 et 121 (dommages, affichés pareil par le client) sont tenus pour égaux. Tout le reste
(valeurs différentes, effets en plus chez StarLoco, qui est un émulateur 1.39) est laissé tel quel
et listé dans le bilan (--report) pour être tranché à part. Les sources ne sont jamais modifiées.

Exemple (depuis WSL) :
  python3 generate_item_effect_fixes.py --migrations ".../resources/db/world" --version 21 \
      --starloco ".../StarLoco-Game/game.sql" --lang ".../lang/lang/swf" --report bilan_effets_objets.tsv
"""
import argparse
import collections
import re
import sqlite3
import struct
import sys
import zlib
from pathlib import Path

DAMAGE_EFFECTS = range(91, 101)        # vols de vie et dommages des cinq éléments
INSTANCE_EFFECTS = {740, 800, 811, 983}  # état d'un exemplaire, pas du modèle
ROWS_PER_INSERT = 200


# --- Lecture des .swf de lang (même lecteur que generate_item_migrations.py) -----------------

def swf_tags(data):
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
    """Rend {id: champs} pour les affectations « <table>[id] = {...} » (ou « I.<table>[id] ») d'un fichier lang."""
    entries = {}
    for code, body in swf_tags(Path(path).read_bytes()):
        if code != 12:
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
            if op == 0x88:
                pool = [s.decode("utf-8") for s in data[2:].split(b"\0")[:-1]]
            elif op == 0x96:
                stack.extend(push_values(data, pool, registers))
            elif op == 0x1C:
                stack.append(("ref", stack.pop()))
            elif op == 0x4E:
                key, owner = stack.pop(), stack.pop()
                stack.append(("ref", f"{owner[1]}.{key}"))
            elif op == 0x4F:
                value, key, owner = stack.pop(), stack.pop(), stack.pop()
                if owner in (("ref", table), ("ref", f"I.{table}")) and isinstance(value, dict):
                    entries[int(key)] = value
            elif op in (0x1D, 0x3C):
                stack.pop(), stack.pop()
            elif op == 0x43:
                fields = {}
                for _ in range(int(stack.pop())):
                    value, key = stack.pop(), stack.pop()
                    fields[key] = value
                stack.append(fields)
            elif op == 0x42:
                stack.append([stack.pop() for _ in range(int(stack.pop()))])
            elif op == 0x40:
                stack.pop()
                for _ in range(int(stack.pop())):
                    stack.pop()
                stack.append(("new", None))
            elif op == 0x17:
                if stack:
                    stack.pop()
            elif op == 0x87:
                registers[data[0]] = stack[-1]
            elif op == 0x52:
                stack.pop(), stack.pop()
                for _ in range(int(stack.pop())):
                    stack.pop()
                stack.append(None)
            else:
                raise ValueError(f"instruction non gérée : {op:#x}")
    return entries


# --- Sources ----------------------------------------------------------------------------------

def current_effects(migrations, version):
    """Rejoue les migrations de la base monde antérieures à `version` et rend (modèles, effets actuels)."""
    def key(path):
        match = re.match(r"V(\d+)(?:_(\d+))?__", path.name)
        return (int(match[1]), int(match[2] or 0)) if match else None
    files = sorted((p for p in Path(migrations).glob("V*__*.sql") if key(p) and key(p)[0] < version), key=key)
    db = sqlite3.connect(":memory:")
    for path in files:
        db.executescript(path.read_text(encoding="utf-8"))
    templates = {row[0]: row[1:] for row in db.execute(
        "SELECT t.id, t.name, ty.super_type_id FROM item_templates t JOIN item_types ty ON ty.id = t.type_id")}
    effects = collections.defaultdict(list)
    for template, effect, low, high in db.execute(
            "SELECT template_id, effect_id, min_value, max_value FROM item_template_effects "
            "ORDER BY template_id, position"):
        effects[template].append((effect, low, high))
    return templates, effects


SQL_VALUE = re.compile(r"'((?:[^'\\]|\\.)*)'|(-?\d+)")


def starloco_effects(path):
    """Rend {modèle: [(effet, min, max)]} depuis la table item_template de game.sql."""
    result = {}
    with open(path, encoding="utf-8", errors="replace") as dump:
        for line in dump:
            if not line.startswith("INSERT INTO `item_template` VALUES"):
                continue
            values = [m[1] if m[2] is None else m[2] for m in SQL_VALUE.finditer(line, line.index("(") + 1)]
            effects = []
            for entry in filter(None, values[4].split(",")):
                parts = (entry.split("#") + ["", "", ""])[:3]
                try:
                    effect, low, high = (int(part or "0", 16) for part in parts)
                except ValueError:
                    effects.append(None)  # effet illisible : l'objet ne sert pas de modèle
                    continue
                if high == 0:
                    high = low
                effects.append((effect, min(low, high), max(low, high)))
            result[int(values[0])] = effects
    return result


# --- Corrections ------------------------------------------------------------------------------

def fix_125(ours, reference):
    """Règle 1 : champs à 110 chez nous et 125 dans la référence, le reste de la ligne identique."""
    fixed = list(ours)
    for i, (mine, theirs) in enumerate(zip(ours, reference)):
        if theirs is None or mine == theirs:
            continue
        if all(a == b or (a == 110 and b == 125) for a, b in zip(mine, theirs)):
            fixed[i] = theirs
    return fixed


def fix_duplicated_damage(ours, reference):
    """Règle 2 : deux lignes de dégâts identiques, dont l'une a un autre élément dans la référence."""
    fixed = list(ours)
    counts = collections.Counter(ours)
    for i, (mine, theirs) in enumerate(zip(ours, reference)):
        if (theirs is not None and mine[0] in DAMAGE_EFFECTS and theirs[0] in DAMAGE_EFFECTS
                and counts[mine] > 1 and mine[1:] == theirs[1:] and mine[0] != theirs[0]
                and theirs not in fixed):
            fixed[i] = theirs
            counts[mine] -= 1
    return fixed


def build(args, stats):
    templates, ours = current_effects(args.migrations, args.version)
    reference = starloco_effects(args.starloco)
    lang_file, = Path(args.lang).glob("effects_fr_*.swf")
    known = set(lang_entries(lang_file, "E"))

    changes, report = {}, []
    for template in sorted(templates):
        name, super_type = templates[template]
        mine, theirs = ours.get(template, []), reference.get(template)
        if theirs is None:
            stats["modèles absents de StarLoco"] += 1
            continue
        if mine == theirs:
            continue
        rules = []
        fixed = fix_125(mine, theirs)
        if fixed != mine:
            rules.append("vitalité/125")
        step = fix_duplicated_damage(fixed, theirs)
        if step != fixed:
            rules.append("dégâts en double")
            fixed = step
        if not mine and None not in theirs:
            fill = [e for e in theirs if e[0] in known and e[0] not in INSTANCE_EFFECTS]
            if fill:
                rules.append("effets manquants")
                fixed = fill
        for rule in rules:
            stats[f"objets corrigés : {rule}"] += 1
        if fixed != mine:
            changes[template] = fixed
        if same_for_client(fixed) != same_for_client(theirs):
            stats["écarts laissés tels quels"] += 1
            report.append((template, name, super_type, " ".join(map(fmt, fixed)),
                           " ".join(map(fmt, theirs)), ", ".join(rules) or "-"))
    return templates, changes, report


def same_for_client(effects):
    """Forme comparable : 121 s'affiche et compte comme 112 (dommages), les effets d'exemplaire ne comptent pas."""
    return [(112 if e and e[0] == 121 else e and e[0], *(e[1:] if e else ())) for e in effects
            if e is None or e[0] not in INSTANCE_EFFECTS]


def fmt(effect):
    if effect is None:
        return "?"
    e, low, high = effect
    return f"{e}:{low}" if low == high else f"{e}:{low}-{high}"


def write(output, version, templates, changes):
    lines = [
        "-- Corrige les effets des modèles d'objets chargés par V9 : la vitalité (125) y était devenue de la vie (110)",
        "-- et les valeurs 125 étaient tombées à 110 ; quelques armes avaient deux fois la même ligne de dégâts ;",
        "-- certains objets n'avaient aucun effet. Référence : StarLoco (github.com/StarLoco/StarLoco-Game, game.sql),",
        "-- limitée aux effets que le client 1.29.1 connaît. Généré par outils/generate_item_effect_fixes.py.",
        "-- Les objets déjà tirés dans les sauvegardes gardent leurs effets.",
        "",
    ]
    ids = sorted(changes)
    for start in range(0, len(ids), ROWS_PER_INSERT):
        chunk = ", ".join(map(str, ids[start:start + ROWS_PER_INSERT]))
        lines.append(f"DELETE FROM item_template_effects WHERE template_id IN ({chunk});")
    lines.append("")
    rows = [(t, p, *e) for t in ids for p, e in enumerate(changes[t])]
    for start in range(0, len(rows), ROWS_PER_INSERT):
        lines.append("INSERT INTO item_template_effects (template_id, position, effect_id, min_value, max_value) VALUES")
        chunk = rows[start:start + ROWS_PER_INSERT]
        lines.extend("    (" + ", ".join(map(str, row)) + ")" + ("," if i < len(chunk) - 1 else ";")
                     for i, row in enumerate(chunk))
        lines.append("")
    path = Path(output) / f"V{version}__fix_item_effects.sql"
    path.write_text("\n".join(lines), encoding="utf-8", newline="\n")
    return path


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--migrations", required=True, help="dossier db/world du dépôt")
    parser.add_argument("--version", type=int, required=True, help="numéro de la migration à écrire")
    parser.add_argument("--starloco", required=True, help="game.sql de StarLoco-Game")
    parser.add_argument("--lang", required=True, help="dossier des .swf de lang du client")
    parser.add_argument("--output", help="dossier où écrire la migration (par défaut --migrations)")
    parser.add_argument("--report", help="fichier .tsv des écarts laissés tels quels")
    args = parser.parse_args()
    stats = collections.Counter()
    templates, changes, report = build(args, stats)
    path = write(args.output or args.migrations, args.version, templates, changes)
    print(f"écrit : {path} ({len(changes)} objets)")
    if args.report:
        with open(args.report, "w", encoding="utf-8", newline="\n") as out:
            out.write("modele\tnom\tfamille\teffets_apres_correction\teffets_starloco\tcorrections\n")
            for row in report:
                out.write("\t".join(map(str, row)) + "\n")
        print(f"bilan : {args.report} ({len(report)} objets)")
    for name, value in sorted(stats.items()):
        print(f"  {name} : {value}")


if __name__ == "__main__":
    sys.exit(main())
