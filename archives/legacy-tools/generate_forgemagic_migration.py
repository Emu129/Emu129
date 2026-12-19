#!/usr/bin/env python3
"""Génère V36__create_forgemagic.sql : ateliers de forgemagie, runes et potions de forgemagie.

Sources :
  - lang/text/skills_fr.txt (SK[id] = {f: type d'objet amélioré, …}) : le type d'objet que chaque atelier de
    forgemagie accepte ;
  - Job.doFmCraft d'iCore 0.2.7 (sources archivées) : effet, valeur et poids de chaque rune, élément de chaque
    potion de forgemagie (le niveau de la potion, 1, 25 ou 50, est celui de son modèle).

Seuls les ateliers de V34 (job_skills) et les objets de V9 (item_templates) sont repris.

  python3 -I generate_forgemagic_migration.py <racine du dépôt emu129> <sortie.sql>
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

forge_skills = []
for line in (root / "lang/text/skills_fr.txt").read_text(encoding="utf-8").splitlines():
    match = re.match(r"^SK\[(\d+)\] = \{(.*)\};$", line)
    if match and int(match[1]) in craft_skills:
        improved = re.search(r"(?:^|, )f: (\d+)", match[2])
        if improved:
            forge_skills.append((int(match[1]), int(improved[1])))

source = (root / "archives/icore-0.2.7/sources/icore/object/job/Job.java").read_text(encoding="latin-1")
body = source[source.index("private void doFmCraft()"):source.index("default :", source.index("private void doFmCraft()"))]
runes, potions = [], []
for case in re.split(r"\bcase ", body)[1:]:
    template = int(re.match(r"(\d+)", case)[1])
    if template not in templates:
        continue
    element = re.search(r"statsID = (\d+);", case)
    stat = re.search(r'statsObjectFm = "([0-9a-f]+)";\s*statsAdd = (\d+);\s*poid = (\d+);', case)
    if element:
        potions.append((template, int(element[1])))
    elif stat:
        runes.append((template, int(stat[1], 16), int(stat[2]), int(stat[3])))

lines = [
    "-- Forgemagie. Généré par archives/legacy-tools/generate_forgemagic_migration.py (lang du client et iCore 0.2.7).",
    "",
    "-- Ateliers de forgemagie : le type d'objet que chacun améliore.",
    "CREATE TABLE forge_skills (",
    "    skill_id     INTEGER NOT NULL PRIMARY KEY REFERENCES job_skills (skill_id),",
    "    item_type_id INTEGER NOT NULL",
    ");",
    "",
    "-- Runes : l'effet qu'elles ajoutent, de combien, et leur poids (puissance de la rune).",
    "CREATE TABLE forge_runes (",
    "    item_template_id INTEGER NOT NULL PRIMARY KEY REFERENCES item_templates (id),",
    "    effect_id        INTEGER NOT NULL,",
    "    amount           INTEGER NOT NULL CHECK (amount > 0),",
    "    weight           INTEGER NOT NULL CHECK (weight > 0)",
    ");",
    "",
    "-- Potions de forgemagie : l'effet de dégâts élémentaires qui remplace les dégâts neutres d'une arme.",
    "CREATE TABLE forge_potions (",
    "    item_template_id INTEGER NOT NULL PRIMARY KEY REFERENCES item_templates (id),",
    "    effect_id        INTEGER NOT NULL",
    ");",
    "",
    "INSERT INTO forge_skills (skill_id, item_type_id) VALUES",
    ",\n".join(f"    ({skill}, {item_type})" for skill, item_type in forge_skills) + ";",
    "",
    "INSERT INTO forge_runes (item_template_id, effect_id, amount, weight) VALUES",
    ",\n".join(f"    ({t}, {e}, {a}, {w})" for t, e, a, w in sorted(runes)) + ";",
    "",
    "INSERT INTO forge_potions (item_template_id, effect_id) VALUES",
    ",\n".join(f"    ({t}, {e})" for t, e in sorted(potions)) + ";",
    "",
]
output.write_text("\n".join(lines), encoding="utf-8")
print(f"{len(forge_skills)} ateliers de forgemagie, {len(runes)} runes, {len(potions)} potions")
