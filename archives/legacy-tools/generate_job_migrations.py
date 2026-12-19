#!/usr/bin/env python3
"""Génère V34__create_jobs.sql : métiers, expérience des métiers, outils, compétences de récolte et d'atelier,
et réponses de dialogue des maîtres de métier qui apprennent un métier.

Sources :
  - lang/text/jobs_fr.txt (J[id] = {g: icône, s: métier de base d'une spécialisation, n: nom}) : les métiers
    dont l'icône est renseignée (les autres sont des restes inutilisés du client) ;
  - lang/text/skills_fr.txt (SK[id] = {cl: objets fabricables, f: type d'objet amélioré, j: métier…}) : les
    compétences d'atelier, celles qui fabriquent (cl) ou améliorent (f) un objet ;
  - la base d'iCore 0.2.7 (archives/icore-0.2.7/database/database.sql) : expérience des métiers (table
    experience, colonne metier) et outils (table jobs_data, colonne tools) ;
  - HARVESTS ci-dessous, repris de Constant.getPosActionsToJob d'iCore (sources archivées) : niveau requis,
    quantité au niveau requis et expérience de chaque ressource. La cueillette de la sauge (69) remplace la
    compétence 54, qu'iCore donnait par erreur aux alchimistes de niveau 10.

Les compétences absentes de la table skills (V28) et les outils absents de item_templates (V9) sont ignorés.

  python3 -I generate_job_migrations.py <racine du dépôt emu129> <sortie.sql>
"""
import re
import sys
from pathlib import Path

root = Path(sys.argv[1])
output = Path(sys.argv[2])
world = root / "emu-infrastructure/src/main/resources/db/world"

# (compétence, niveau requis, quantité minimale et maximale au niveau requis, expérience) par métier.
# Pêche : toujours un poisson, quel que soit le niveau.
HARVESTS = {
    2: [  # Bûcheron
        (6, 1, 1, 2, 10), (39, 10, 1, 2, 15), (40, 20, 1, 2, 20), (10, 30, 1, 2, 25), (139, 35, 1, 2, 30),
        (141, 35, 1, 2, 30), (37, 40, 1, 2, 35), (33, 50, 1, 2, 40), (154, 50, 1, 2, 40), (41, 60, 1, 2, 45),
        (34, 70, 1, 2, 50), (174, 75, 1, 2, 55), (38, 80, 1, 2, 65), (155, 80, 1, 2, 65), (35, 90, 1, 2, 70),
        (158, 100, 1, 2, 75),
    ],
    24: [  # Mineur
        (24, 1, 1, 2, 10), (25, 10, 1, 2, 15), (26, 20, 1, 2, 20), (28, 30, 1, 2, 25), (56, 40, 1, 2, 30),
        (55, 50, 1, 2, 35), (162, 50, 1, 2, 35), (29, 60, 1, 2, 40), (31, 70, 1, 2, 50), (30, 80, 1, 2, 55),
        (161, 100, 1, 2, 60),
    ],
    26: [  # Alchimiste
        (68, 1, 1, 2, 10), (69, 10, 1, 2, 15), (71, 20, 1, 2, 20), (72, 30, 1, 2, 25), (73, 40, 1, 2, 30),
        (74, 50, 1, 2, 35), (160, 50, 1, 2, 35),
    ],
    28: [  # Paysan
        (45, 1, 1, 2, 10), (53, 10, 1, 2, 15), (57, 20, 1, 2, 20), (46, 30, 1, 2, 25), (50, 40, 1, 2, 30),
        (52, 50, 1, 2, 35), (159, 50, 1, 2, 35), (58, 60, 1, 2, 40), (54, 70, 1, 2, 45),
    ],
    36: [  # Pêcheur
        (124, 1, 1, 1, 10), (128, 1, 1, 1, 10), (136, 1, 1, 1, 5), (140, 1, 1, 1, 50), (125, 10, 1, 1, 15),
        (129, 20, 1, 1, 20), (126, 40, 1, 1, 25), (130, 50, 1, 1, 30), (127, 70, 1, 1, 35), (131, 75, 1, 1, 35),
    ],
}
FISHING_JOB_ID = 36

# Réponses de dialogue qui apprennent un métier (texte « Apprendre le métier de … » ou équivalent).
LEARNING_ANSWERS = {
    271: 28,   # Apprendre le métier de Paysan
    280: 2,    # Apprendre le métier de Bûcheron
    284: 16,   # Apprendre le métier de Bijoutier
    322: 24,   # Apprendre le métier de Mineur
    327: 15,   # Apprendre le métier de Cordonnier
    353: 19,   # Apprendre le métier de Sculpteur de Baguettes
    354: 13,   # Apprendre le métier de Sculpteur d'Arcs
    355: 18,   # Apprendre le métier de Sculpteur de Bâtons
    358: 25,   # Apprendre le métier de Boulanger
    543: 26,   # Apprendre le métier d'alchimiste
    1982: 13,  # Apprendre le métier sculpteur d'Arc
    1983: 18,  # Apprendre le métier sculpteur de Bâton
    2008: 36,  # Apprendre le métier (pêcheurs Shani Sings et Kana Petch)
    2015: 2,   # Apprendre le métier : Bucheron
    2533: 60,  # Apprendre le métier de forgeur de bouclier
    2774: 65,  # Apprendre le métier de bricoleur
}


def lang_objects(path, prefix):
    """{id: texte de l'objet} pour chaque ligne « prefix[id] = {…}; »."""
    pattern = re.compile(rf"^{re.escape(prefix)}\[(\d+)\] = \{{(.*)\}};$")
    entries = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        match = pattern.match(line)
        if match:
            entries[int(match[1])] = match[2]
    return entries


def field(body, name):
    match = re.search(rf"(?:^|, ){name}: (\"(?:[^\"\\]|\\.)*\"|\[[^\]]*\]|-?\d+)", body)
    return None if match is None else match[1]


def inserted_ids(sql_path, table):
    ids = set()
    for block in re.finditer(rf"INSERT INTO {table} \([^)]*\) VALUES(.*?);\n", sql_path.read_text(encoding="utf-8"),
                             re.S):
        ids.update(int(i) for i in re.findall(r"^\s*\((\d+),", block[1], re.M))
    return ids


def sql_text(text):
    return "'" + text.replace("'", "''") + "'"


jobs = {}
for job_id, body in lang_objects(root / "lang/text/jobs_fr.txt", "J").items():
    if job_id == 1 or int(field(body, "g")) <= 0:
        continue
    jobs[job_id] = (field(body, "n")[1:-1], int(field(body, "s")))

skills = lang_objects(root / "lang/text/skills_fr.txt", "SK")
known_skills = inserted_ids(world / "V28__create_interactive_objects.sql", "skills")
templates = inserted_ids(world / "V9__insert_items.sql", "item_templates")

icore = (root / "archives/icore-0.2.7/database/database.sql").read_text(encoding="latin-1")
experience = {int(level): int(job) for level, job in re.findall(
    r"INSERT INTO `experience` VALUES \('(\d+)', '-?\d+', '(-?\d+)'", icore) if 1 <= int(level) <= 100}
tools = {}
for job_id, listed in re.findall(r"INSERT INTO `jobs_data` VALUES \('(\d+)', '([^']*)'", icore):
    tools[int(job_id)] = sorted({int(t) for t in listed.split(",") if t} & templates)

lines = [
    "-- Métiers : récolte, ateliers et apprentissage. Généré par archives/legacy-tools/generate_job_migrations.py",
    "-- (lang du client et base d'iCore 0.2.7).",
    "",
    "-- Métiers du client. base_job_id : pour une spécialisation (forgemagie…), le métier qu'elle prolonge.",
    "CREATE TABLE jobs (",
    "    id          INTEGER      NOT NULL PRIMARY KEY,",
    "    name        VARCHAR(60)  NOT NULL,",
    "    base_job_id INTEGER REFERENCES jobs (id)",
    ");",
    "",
    "-- Expérience minimale de chaque niveau de métier (1 à 100).",
    "CREATE TABLE job_experience_levels (",
    "    level      INTEGER NOT NULL PRIMARY KEY,",
    "    experience BIGINT  NOT NULL",
    ");",
    "",
    "-- Outils de chaque métier : l'arme qu'il faut porter pour récolter ou travailler à un atelier.",
    "CREATE TABLE job_tools (",
    "    job_id           INTEGER NOT NULL REFERENCES jobs (id),",
    "    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),",
    "    PRIMARY KEY (job_id, item_template_id)",
    ");",
    "",
    "-- Compétences de chaque métier. HARVEST : récolter une ressource, à partir de min_level, min_quantity à",
    "-- max_quantity exemplaires au niveau requis (un de plus tous les 5 niveaux si quantity_grows), experience",
    "-- points de métier à chaque récolte. CRAFT : travailler à un atelier (fabriquer ou améliorer un objet).",
    "CREATE TABLE job_skills (",
    "    skill_id       INTEGER     NOT NULL PRIMARY KEY REFERENCES skills (id),",
    "    job_id         INTEGER     NOT NULL REFERENCES jobs (id),",
    "    kind           VARCHAR(10) NOT NULL CHECK (kind IN ('HARVEST', 'CRAFT')),",
    "    min_level      INTEGER     NOT NULL DEFAULT 1,",
    "    min_quantity   INTEGER     NOT NULL DEFAULT 0,",
    "    max_quantity   INTEGER     NOT NULL DEFAULT 0,",
    "    quantity_grows BOOLEAN     NOT NULL DEFAULT FALSE,",
    "    experience     INTEGER     NOT NULL DEFAULT 0",
    ");",
    "",
    "-- Réponses de dialogue qui apprennent un métier, avant leurs autres effets.",
    "CREATE TABLE dialog_answer_jobs (",
    "    answer_id INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),",
    "    job_id    INTEGER NOT NULL REFERENCES jobs (id)",
    ");",
    "",
]

# Les métiers de base d'abord : la clé étrangère base_job_id doit trouver son métier.
ordered = sorted(jobs.items(), key=lambda entry: (entry[1][1] != 0, entry[0]))
lines.append("INSERT INTO jobs (id, name, base_job_id) VALUES")
lines.append(",\n".join(f"    ({job_id}, {sql_text(name)}, {base if base else 'NULL'})"
                        for job_id, (name, base) in ordered) + ";")
lines.append("")
lines.append("INSERT INTO job_experience_levels (level, experience) VALUES")
lines.append(",\n".join(f"    ({level}, {experience[level]})" for level in sorted(experience)) + ";")
lines.append("")
lines.append("INSERT INTO job_tools (job_id, item_template_id) VALUES")
lines.append(",\n".join(f"    ({job_id}, {tool})" for job_id in sorted(tools) if job_id in jobs
                        for tool in tools[job_id]) + ";")
lines.append("")

rows = []
for job_id, harvests in HARVESTS.items():
    for skill_id, level, low, high, xp in harvests:
        if skill_id in known_skills:
            grows = "FALSE" if job_id == FISHING_JOB_ID else "TRUE"
            rows.append((skill_id, f"    ({skill_id}, {job_id}, 'HARVEST', {level}, {low}, {high}, {grows}, {xp})"))
harvested = {row[0] for row in rows}
for skill_id, body in skills.items():
    job_id = int(field(body, "j") or 0)
    makes = field(body, "cl") is not None or field(body, "f") is not None
    if makes and job_id in jobs and skill_id in known_skills and skill_id not in harvested:
        rows.append((skill_id, f"    ({skill_id}, {job_id}, 'CRAFT', 1, 0, 0, FALSE, 0)"))
lines.append("INSERT INTO job_skills (skill_id, job_id, kind, min_level, min_quantity, max_quantity, quantity_grows,"
             " experience) VALUES")
lines.append(",\n".join(row for _, row in sorted(rows)) + ";")
lines.append("")

answers = set().union(*(inserted_ids(path, "dialog_answers") for path in world.glob("V*.sql")))
learning = {answer: job for answer, job in LEARNING_ANSWERS.items() if answer in answers}
lines.append("INSERT INTO dialog_answer_jobs (answer_id, job_id) VALUES")
lines.append(",\n".join(f"    ({answer}, {job})" for answer, job in sorted(learning.items())) + ";")
lines.append("")

output.write_text("\n".join(lines), encoding="utf-8")
print(f"{len(jobs)} métiers, {len(rows)} compétences, {len(learning)} réponses d'apprentissage")
