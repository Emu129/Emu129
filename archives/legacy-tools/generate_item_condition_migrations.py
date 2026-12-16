#!/usr/bin/env python3
"""Génère la migration V17 de la base monde : conditions pour porter ou utiliser chaque objet.

Les conditions viennent du champ « c » des modèles d'objets du fichier lang du client (items_fr_*.swf),
lu avec le lecteur de generate_item_migrations.py (même dossier). Seuls les objets déjà présents dans la
migration V9 sont gardés. Les sources ne sont jamais modifiées.

Exemple :
  python3 generate_item_condition_migrations.py --lang ".../lang/lang/swf" \
      --items ".../resources/db/world/V9__insert_items.sql" --output ".../resources/db/world"
"""
import argparse
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_item_migrations import lang_entries, statements  # noqa: E402

HEADER = """-- Conditions des objets, telles que le client les affiche : critères reliés par & (et), | (ou) et
-- parenthèses. Exemples : CS>30 (force totale de plus de 30), Cs<25 (force de base de moins de 25),
-- PG=9 (classe), PS=0 (sexe), PL>59 (niveau), PO=2177 (possède l'objet), BI (jamais équipable)."""


def main():
    parser = argparse.ArgumentParser(description="Génère la migration des conditions des objets.")
    parser.add_argument("--lang", required=True, help="dossier des fichiers lang .swf")
    parser.add_argument("--items", required=True, help="migration V9, pour ne garder que les objets connus")
    parser.add_argument("--output", required=True, help="dossier où écrire la migration")
    args = parser.parse_args()

    lang_file, = Path(args.lang).glob("items_fr_*.swf")
    items = lang_entries(lang_file, "u")
    text = Path(args.items).read_text(encoding="utf-8")
    section = text[text.index("INSERT INTO item_templates"):text.index("INSERT INTO item_template_effects")]
    known = {int(m) for m in re.findall(r"^\s+\((\d+),", section, re.M)}

    rows = []
    for item_id in sorted(known):
        condition = (items.get(item_id) or {}).get("c")
        condition = condition.strip() if isinstance(condition, str) else ""
        if condition:
            rows.append((item_id, condition))

    schema = """CREATE TABLE item_template_conditions (
    template_id INTEGER      NOT NULL PRIMARY KEY REFERENCES item_templates (id),
    expression  VARCHAR(500) NOT NULL
);
"""
    body = "\n".join(statements("item_template_conditions", "template_id, expression", rows))
    path = Path(args.output) / "V17__insert_item_conditions.sql"
    path.write_text(HEADER + "\n\n" + schema + "\n" + body, encoding="utf-8", newline="\n")
    print(f"écrit : {path} ({len(rows)} objets avec conditions sur {len(known)})")


if __name__ == "__main__":
    main()
