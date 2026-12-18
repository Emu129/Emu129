#!/usr/bin/env python3
"""Génère la migration « dragodindes » de la base monde (V29) : races, enclos publics, expérience.

Entrées :
  --lang  dossier des .swf de lang du client (rides_fr_*.swf : RI[id] = {n: nom, …}), lus sans outil externe
  --dump  dump SQL d'un ancien serveur 1.29 (iCore) : enclos publics (mountpark_data, propriétaire -1) et
          expérience des montures (colonne « dinde » de la table experience)
  --items migration V9 (modèles d'objets) : les certificats de dragodinde (type 97) y sont retrouvés par leur nom
  --maps  migrations des cartes (V3_*, V22_*) : un enclos dont la carte manque est écarté
  --out   fichier SQL à écrire

Exemple :
  python3 -I generate_mount_migrations.py --lang lang/swf --dump archives/icore-0.2.7/database/database.sql \\
      --items .../db/world/V9__insert_items.sql --maps .../db/world --out .../db/world/V29__create_mounts.sql
"""
import argparse
import glob
import importlib.util
import os
import re

HEADER = """-- Dragodindes : races du client 1.29.1 et leur certificat, enclos publics, expérience des montures.

-- Races (fichier rides du client) ; le certificat est le modèle d'objet qui contient une dragodinde de cette
-- race : ses effets sont les bonus de la race au niveau 100.
CREATE TABLE mount_models (
    id                      INTEGER      NOT NULL PRIMARY KEY,
    name                    VARCHAR(100) NOT NULL,
    certificate_template_id INTEGER      NOT NULL UNIQUE REFERENCES item_templates (id)
);

-- Enclos publics : la barrière (cell_id) donne accès à l'étable ; size est le nombre de dragodindes que
-- l'enclos accueille en liberté, tel que l'affiche le client.
CREATE TABLE mount_parks (
    map_id  INTEGER NOT NULL PRIMARY KEY REFERENCES maps (id),
    cell_id INTEGER NOT NULL CHECK (cell_id >= 0),
    size    INTEGER NOT NULL CHECK (size >= 0)
);

-- Expérience minimale de chaque niveau de dragodinde (1 à 100).
CREATE TABLE mount_experience_levels (
    level      INTEGER NOT NULL PRIMARY KEY CHECK (level BETWEEN 1 AND 100),
    experience BIGINT  NOT NULL CHECK (experience >= 0)
);
"""


def load_reader():
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), "generate_item_migrations.py")
    spec = importlib.util.spec_from_file_location("reader", path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def rides(reader, lang):
    """RI[id] est écrit « RI[id] = {...} » (sans « I. ») : on adapte le lecteur comme pour les sorts."""
    swf = sorted(glob.glob(os.path.join(lang, "rides_fr_*.swf")))[-1]
    source = open(reader.__file__, encoding="utf-8").read().replace(
        'if owner == ("ref", f"I.{table}") and isinstance(value, dict):',
        'if owner in (("ref", f"I.{table}"), ("ref", table)) and isinstance(value, dict):')
    namespace = {"__name__": "reader_patched"}
    exec(compile(source, reader.__file__, "exec"), namespace)
    return namespace["lang_entries"](swf, "RI")


def quote(text):
    return "'" + text.replace("'", "''") + "'"


def main():
    parser = argparse.ArgumentParser()
    for name in ("lang", "dump", "items", "maps", "out"):
        parser.add_argument("--" + name, required=True)
    args = parser.parse_args()

    models = rides(load_reader(), args.lang)
    items = open(args.items, encoding="utf-8").read()
    certificates = {name: int(template) for template, name in
                    re.findall(r"\((\d+), 97, '((?:[^']|'')*)', \d+, \d+, \d+\)", items)}
    model_rows = []
    for model_id in sorted(models):
        name = models[model_id]["n"]
        template = certificates.get(name)
        if template is None:
            raise SystemExit(f"pas de certificat pour {model_id} {name}")
        model_rows.append(f"    ({model_id}, {quote(name)}, {template})")

    maps = set()
    for path in glob.glob(os.path.join(args.maps, "V3_*.sql")) + glob.glob(os.path.join(args.maps, "V22_*.sql")):
        maps.update(int(m) for m in re.findall(r"^\s*\((\d+), -?\d+, -?\d+, -?\d+, \d+, \d+,",
                                                open(path, encoding="utf-8").read(), re.M))
    dump = open(args.dump, encoding="latin-1").read()
    park_rows = []
    for map_id, cell, size, owner in re.findall(
            r"INSERT INTO `mountpark_data` VALUES \('(\d+)', '(\d+)', '(\d+)', '(-?\d+)'", dump):
        if owner == "-1" and int(map_id) in maps:
            park_rows.append((int(map_id), int(cell), int(size)))
    park_rows.sort()

    experience = {}
    for level, mount in re.findall(r"INSERT INTO `experience` VALUES \('(\d+)', '-?\d+', '-?\d+', '(-?\d+)'", dump):
        if 1 <= int(level) <= 100:
            experience[int(level)] = int(mount)
    if sorted(experience) != list(range(1, 101)):
        raise SystemExit("expérience des montures incomplète")

    with open(args.out, "w", encoding="utf-8", newline="\n") as out:
        out.write(HEADER)
        out.write("\nINSERT INTO mount_models (id, name, certificate_template_id) VALUES\n")
        out.write(",\n".join(model_rows) + ";\n")
        out.write("\nINSERT INTO mount_parks (map_id, cell_id, size) VALUES\n")
        out.write(",\n".join(f"    ({m}, {c}, {s})" for m, c, s in park_rows) + ";\n")
        out.write("\nINSERT INTO mount_experience_levels (level, experience) VALUES\n")
        out.write(",\n".join(f"    ({level}, {experience[level]})" for level in range(1, 101)) + ";\n")


if __name__ == "__main__":
    main()
