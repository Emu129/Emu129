#!/usr/bin/env python3
"""Génère une fois la migration de contenu « progression » de la base monde (hors du dépôt).

Entrées :
  --classes  dossier frame_1 du script lang classes_fr décompilé par JPEXS
  --spells   dossier frame_1 du script lang spells_fr décompilé par JPEXS
  --out      dossier db/world du module infrastructure

Le client 1.29.1 décrit pour chaque classe ses 21 sorts dans l'ordre (les trois premiers sont connus dès
le niveau 1) et le coût de chaque caractéristique par palier ; pour chaque niveau de sort, le niveau de
personnage requis (avant-dernier champ du niveau).

Rien de ce script ne va dans le dépôt : seul le fichier SQL produit y entre.
"""
import argparse
import ast
import glob
import os
import re

CHARACTERISTICS = {10: "STRENGTH", 11: "VITALITY", 12: "WISDOM", 13: "CHANCE", 14: "AGILITY", 15: "INTELLIGENCE"}
ROWS_PER_INSERT = 200


def js_value(text):
    text = re.sub(r"\bnull\b", "None", text)
    text = re.sub(r"\btrue\b", "True", text)
    text = re.sub(r"\bfalse\b", "False", text)
    return ast.literal_eval(text)


def bracket(body, start):
    depth, index, in_string = 0, start, False
    while True:
        char = body[index]
        if in_string:
            if char == "\\":
                index += 2
                continue
            if char == '"':
                in_string = False
        elif char == '"':
            in_string = True
        elif char == "[":
            depth += 1
        elif char == "]":
            depth -= 1
            if depth == 0:
                return body[start:index + 1]
        index += 1


def lines(folder):
    for path in sorted(glob.glob(os.path.join(folder, "*.as"))):
        with open(path, encoding="utf-8") as handle:
            yield from handle


def read_classes(folder):
    classes = {}
    for line in lines(folder):
        match = re.match(r"^G\[(\d+)\] = \{", line)
        if not match:
            continue
        spells = js_value(bracket(line, line.index(",s:[") + 3))
        costs = {}
        for characteristic_id, name in CHARACTERISTICS.items():
            key = ",b%d:[" % characteristic_id
            costs[name] = js_value(bracket(line, line.index(key) + len(key) - 1))
        classes[int(match.group(1))] = (spells, costs)
    return classes


def read_spells(folder):
    spells = {}
    for line in lines(folder):
        match = re.match(r'^S\[(\d+)\] = \{n:"((?:[^"\\]|\\.)*)"', line)
        if not match:
            continue
        required = []
        for grade in range(1, 7):
            key = "l%d:[" % grade
            position = line.find(key)
            if position < 0:
                break
            required.append(js_value(bracket(line, position + len(key) - 1))[-2])
        spells[int(match.group(1))] = (re.sub(r"\\(.)", r"\1", match.group(2)), required)
    return spells


def literal(value):
    return str(value) if isinstance(value, int) else "'" + str(value).replace("'", "''") + "'"


def inserts(table, columns, rows):
    out = []
    for start in range(0, len(rows), ROWS_PER_INSERT):
        chunk = rows[start:start + ROWS_PER_INSERT]
        out.append("INSERT INTO %s (%s) VALUES\n%s;\n" % (table, ", ".join(columns), ",\n".join(
            "    (" + ", ".join(literal(value) for value in row) + ")" for row in chunk)))
    return "\n".join(out)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--classes", required=True)
    parser.add_argument("--spells", required=True)
    parser.add_argument("--out", required=True)
    parser.add_argument("--version", default="V13")
    arguments = parser.parse_args()

    classes = read_classes(arguments.classes)
    spells = read_spells(arguments.spells)
    used = sorted({spell for class_spells, _ in classes.values() for spell in class_spells})

    spell_rows = [(spell, spells[spell][0]) for spell in used]
    level_rows = [(spell, grade + 1, required) for spell in used
                  for grade, required in enumerate(spells[spell][1])]
    breed_rows = [(breed, position + 1, spell) for breed in sorted(classes)
                  for position, spell in enumerate(classes[breed][0])]
    cost_rows = []
    for breed in sorted(classes):
        for name, tiers in classes[breed][1].items():
            for tier in tiers:
                cost_rows.append((breed, name, tier[0], tier[1], tier[2] if len(tier) > 2 else 1))

    body = "\n".join([
        "-- Sorts des classes et coût des caractéristiques, d'après les fichiers lang du client 1.29.1.\n",
        inserts("spells", ["id", "name"], spell_rows),
        inserts("spell_levels", ["spell_id", "grade", "required_level"], level_rows),
        inserts("breed_spells", ["breed_id", "position", "spell_id"], breed_rows),
        inserts("breed_characteristic_costs", ["breed_id", "characteristic", "from_value", "cost", "gain"],
                cost_rows),
    ])
    path = os.path.join(arguments.out, arguments.version + "__insert_breed_progression.sql")
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(body)
    print(path, len(spell_rows), "sorts,", len(cost_rows), "paliers")


if __name__ == "__main__":
    main()
