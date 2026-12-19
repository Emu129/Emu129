#!/usr/bin/env python3
"""Génère V35__create_recipes.sql : les recettes des ateliers et ce que chaque compétence d'atelier fabrique.

Sources :
  - lang/text/crafts_fr.txt (CR[objet] = [[ingrédient, quantité], …]) : les recettes ;
  - lang/text/skills_fr.txt (SK[id] = {cl: [objets fabricables], …}) : ce que fabrique chaque compétence.

Seules les compétences d'atelier de V34 (job_skills, kind CRAFT) sont reprises, et seules les recettes dont l'objet
et tous les ingrédients existent dans item_templates (V9).

  python3 -I generate_recipe_migration.py <racine du dépôt emu129> <sortie.sql>
"""
import re
import sys
from pathlib import Path

root = Path(sys.argv[1])
output = Path(sys.argv[2])
world = root / "emu-infrastructure/src/main/resources/db/world"


def inserted_ids(sql_path, table):
    ids = set()
    for block in re.finditer(rf"INSERT INTO {table} \([^)]*\) VALUES(.*?);\n", sql_path.read_text(encoding="utf-8"),
                             re.S):
        ids.update(int(i) for i in re.findall(r"^\s*\((\d+),", block[1], re.M))
    return ids


templates = inserted_ids(world / "V9__insert_items.sql", "item_templates")
jobs_sql = (world / "V34__create_jobs.sql").read_text(encoding="utf-8")
craft_skills = {int(skill) for skill in re.findall(r"^\s*\((\d+), \d+, 'CRAFT'", jobs_sql, re.M)}

recipes = {}
for line in (root / "lang/text/crafts_fr.txt").read_text(encoding="utf-8").splitlines():
    match = re.match(r"^CR\[(\d+)\] = \[(.*)\];$", line)
    if not match:
        continue
    item = int(match[1])
    ingredients = {}
    for ingredient, quantity in re.findall(r"\[(\d+), (\d+)\]", match[2]):
        ingredients[int(ingredient)] = ingredients.get(int(ingredient), 0) + int(quantity)
    if item in templates and ingredients and all(ingredient in templates for ingredient in ingredients):
        recipes[item] = ingredients

made = set()
skill_rows = []
for line in (root / "lang/text/skills_fr.txt").read_text(encoding="utf-8").splitlines():
    match = re.match(r"^SK\[(\d+)\] = \{(.*)\};$", line)
    if not match or int(match[1]) not in craft_skills:
        continue
    listed = re.search(r"(?:^|, )cl: \[([^\]]*)\]", match[2])
    if listed is None:
        continue
    for item in sorted({int(i) for i in re.findall(r"\d+", listed[1])}):
        if item in recipes:
            skill_rows.append((int(match[1]), item))
            made.add(item)

lines = [
    "-- Recettes des ateliers. Généré par archives/legacy-tools/generate_recipe_migration.py (lang du client).",
    "",
    "-- Ingrédients de chaque objet fabricable.",
    "CREATE TABLE recipe_ingredients (",
    "    item_template_id       INTEGER NOT NULL REFERENCES item_templates (id),",
    "    ingredient_template_id INTEGER NOT NULL REFERENCES item_templates (id),",
    "    quantity               INTEGER NOT NULL CHECK (quantity > 0),",
    "    PRIMARY KEY (item_template_id, ingredient_template_id)",
    ");",
    "",
    "-- Ce que fabrique chaque compétence d'atelier.",
    "CREATE TABLE skill_recipes (",
    "    skill_id         INTEGER NOT NULL REFERENCES job_skills (skill_id),",
    "    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),",
    "    PRIMARY KEY (skill_id, item_template_id)",
    ");",
    "",
    "INSERT INTO recipe_ingredients (item_template_id, ingredient_template_id, quantity) VALUES",
    ",\n".join(f"    ({item}, {ingredient}, {quantity})" for item in sorted(made)
               for ingredient, quantity in sorted(recipes[item].items())) + ";",
    "",
    "INSERT INTO skill_recipes (skill_id, item_template_id) VALUES",
    ",\n".join(f"    ({skill}, {item})" for skill, item in skill_rows) + ";",
    "",
]
output.write_text("\n".join(lines), encoding="utf-8")
print(f"{len(made)} recettes, {len(skill_rows)} recettes d'atelier, {len(craft_skills)} compétences d'atelier")
