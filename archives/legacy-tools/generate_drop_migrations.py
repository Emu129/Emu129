#!/usr/bin/env python3
"""Génère une fois la migration des objets laissés par les monstres (hors du dépôt).

Entrées :
  --drops   lignes « INSERT INTO `drops` VALUES ('mob', 'objet', 'seuil', 'max', 'taux'); » d'un ancien dump
  --world   dossier db/world du module infrastructure (monstres de V6, objets de V9)
  --out     fichier SQL à écrire

Ne garde que les monstres et les objets connus de la base monde ; un couple monstre/objet en double
garde le plus fort taux. Rien de ce script ne va dans le dépôt : seul le SQL produit y entre.
"""
import argparse
import re

ROWS_PER_INSERT = 200
DROP = re.compile(r"VALUES \('(\d+)', '(\d+)', '(\d+)', '(\d+)', '(\d+(?:\.\d+)?)'\)")


def ids(path, table):
    text = open(path, encoding="utf-8").read()
    found = set()
    for block in re.findall(r"INSERT INTO " + table + r" \([^)]*\) VALUES(.*?);\n", text, re.S):
        found.update(int(m) for m in re.findall(r"^\s*\((\d+),", block, re.M))
    return found


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--drops", required=True)
    parser.add_argument("--world", required=True)
    parser.add_argument("--out", required=True)
    args = parser.parse_args()
    monsters = ids(f"{args.world}/V6__insert_monsters.sql", "monsters")
    items = ids(f"{args.world}/V9__insert_items.sql", "item_templates")
    rows = {}
    skipped = 0
    for line in open(args.drops, encoding="latin-1"):
        match = DROP.search(line)
        if not match:
            continue
        mob, item, threshold, maximum, percent = match.groups()
        mob, item = int(mob), int(item)
        if mob not in monsters or item not in items:
            skipped += 1
            continue
        row = (float(percent), int(threshold), int(maximum))
        if (mob, item) not in rows or row[0] > rows[(mob, item)][0]:
            rows[(mob, item)] = row
    keys = sorted(rows)
    with open(args.out, "w", encoding="utf-8", newline="\n") as out:
        out.write("-- Objets laissés par les monstres : chance de base (pour 100 de prospection d'équipe), seuil de\n")
        out.write("-- prospection et maximum par combat. Seuls les monstres et objets de la base monde sont gardés.\n")
        for start in range(0, len(keys), ROWS_PER_INSERT):
            chunk = keys[start:start + ROWS_PER_INSERT]
            out.write("\nINSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight) VALUES\n")
            out.write(",\n".join(
                f"    ({m}, {i}, {rows[(m, i)][0]:g}, {rows[(m, i)][1]}, {rows[(m, i)][2]})" for m, i in chunk))
            out.write(";\n")
    print("gardés :", len(keys), "écartés (monstre ou objet inconnu) :", skipped,
          "monstres :", len({m for m, _ in keys}), "monstres en base :", len(monsters), "objets en base :", len(items))


if __name__ == "__main__":
    main()
