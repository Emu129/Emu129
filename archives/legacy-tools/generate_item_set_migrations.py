#!/usr/bin/env python3
"""Génère V32__add_item_set_bonuses.sql : bonus des panoplies de V31 (nom et objets, tirés du lang du client).

Le nombre d'objets de chaque panoplie vient du lang du client (itemsets_fr_*.swf) ; le client 1.29.1
n'a pas les bonus, que le serveur lui envoie (paquet OS) : ils viennent de la base d'iCore 0.2.7
(archives/icore-0.2.7/database/database.sql, table itemsets, colonne bonus : « effet:valeur,… » pour
2 objets, puis « ; » et ceux pour 3 objets, etc.). Les objets absents de item_templates sont ignorés.

  python3 -I generate_item_set_migrations.py <racine du dépôt emu129> <sortie.sql>
"""
import inspect
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import generate_item_migrations as gim  # noqa: E402

# Dans itemsets, les entrées sont écrites dans « IS[id] » et non « I.IS[id] ».
_source = inspect.getsource(gim.lang_entries).replace('f"I.{table}"', 'table')
_namespace = dict(vars(gim))
exec(_source, _namespace)
lang_entries = _namespace["lang_entries"]

root = Path(sys.argv[1])
output = Path(sys.argv[2])

sets = lang_entries(next((root / "lang/swf").glob("itemsets_fr_*.swf")), "IS")
templates = set()
for block in re.finditer(r"INSERT INTO item_templates \([^)]*\) VALUES(.*?);\n",
                         (root / "emu-infrastructure/src/main/resources/db/world/V9__insert_items.sql")
                         .read_text(encoding="utf-8"), re.S):
    templates |= {int(x) for x in re.findall(r"^\s*\((\d+),", block.group(1), re.M)}

dump = (root / "archives/icore-0.2.7/database/database.sql").read_text(encoding="latin-1")
bonuses = {int(m[0]): m[1] for m in re.findall(
    r"INSERT INTO `itemsets` VALUES \('(\d+)', '(?:[^'\\]|\\.)*', '[^']*', '([^']*)'\);", dump)}


def quote(text):
    return "'" + text.replace("'", "''") + "'"


set_rows, item_rows, bonus_rows = [], [], []
skipped_items = 0
for set_id in sorted(sets):
    entry = sets[set_id]
    items = [int(i) for i in entry["i"]]
    kept = [i for i in items if i in templates]
    skipped_items += len(items) - len(kept)
    if not kept:
        continue
    set_rows.append(f"    ({set_id}, {quote(entry['n'])})")
    item_rows += [f"    ({set_id}, {position}, {item})" for position, item in enumerate(kept, 1)]
    for count, part in enumerate(bonuses.get(set_id, "").split(";"), 2):
        if count > len(items):
            break
        position = 0
        for effect in filter(None, part.split(",")):
            # « 225:25% » (Panoplignon) : coquille de la base d'iCore, lue comme 25.
            effect_id, value = (int(x.rstrip("%")) for x in effect.split(":"))
            if value == 0:
                continue
            position += 1
            bonus_rows.append(f"    ({set_id}, {count}, {position}, {effect_id}, {value})")

print(f"sets={len(set_rows)} items={len(item_rows)} bonuses={len(bonus_rows)} "
      f"skipped_items={skipped_items} without_bonus={len(set(sets) - set(bonuses))}", file=sys.stderr)

lines = [
    "-- Bonus des panoplies (V31) selon le nombre d'objets portés (2 objets ou plus), en valeur fixe d'un effet du",
    "-- client (118 force, 125 vitalité…). Le client 1.29.1 ne les connaît pas : le serveur les lui envoie (paquet OS).",
    "-- Ils viennent de la base d'iCore 0.2.7 (archives/icore-0.2.7, table itemsets).",
    "-- Généré par archives/legacy-tools/generate_item_set_migrations.py.",
    "",
    "CREATE TABLE item_set_bonuses (",
    "    set_id     INTEGER NOT NULL REFERENCES item_sets (id),",
    "    item_count INTEGER NOT NULL CHECK (item_count >= 2),",
    "    position   INTEGER NOT NULL,",
    "    effect_id  INTEGER NOT NULL,",
    "    value      INTEGER NOT NULL,",
    "    PRIMARY KEY (set_id, item_count, position)",
    ");",
    "",
    "INSERT INTO item_set_bonuses (set_id, item_count, position, effect_id, value) VALUES",
    ",\n".join(bonus_rows) + ";",
]
output.write_text("\n".join(lines) + "\n", encoding="utf-8")
