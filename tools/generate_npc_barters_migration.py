#!/usr/bin/env python3
"""Génère V84 (trocs des PNJ) pour EMU129-169.

Sources : la base monde déjà migrée (SQLite, jusqu'à V83), les scripts Lua publics de StarLoco et les textes français
du client, qui disent à quels PNJ il propose « Échanger » (2) ou « Échanger une monture » (8).

Usage : python3 -I generate_npc_barters_migration.py <world.db> <StarLoco-Game> <lang/text> <out.sql>
"""
import glob
import re
import sqlite3
import sys

WORLD_DB, STARLOCO, LANG, OUT = sys.argv[1:5]
# Oshimo ressuscite les familiers : son échange passe par la table de résurrection, qui garde leurs bonus.
PET_HEALERS = {297}
BARTER_ACTIONS = {2, 8}


def parse(source):
    """Table Lua de nombres, en (valeurs dans l'ordre, valeurs par nom)."""
    tokens = re.findall(r'[{}]|\w+(?=\s*=)|\d+|[=,]', re.sub(r'--.*', '', source))
    position = 0

    def value():
        nonlocal position
        token = tokens[position]
        position += 1
        if token != '{':
            return int(token)
        ordered, named = [], {}
        while tokens[position] != '}':
            if tokens[position] == ',':
                position += 1
            elif tokens[position + 1] == '=':
                name = tokens[position]
                position += 2
                named[name] = value()
            else:
                ordered.append(value())
        position += 1
        return ordered, named

    return value()


def stack(table):
    ordered, named = table
    return (named['itemID'], named['quantity']) if named else tuple(ordered)


def stacks(table):
    """Une pile seule s'écrit parfois sans sa liste."""
    ordered, named = table
    return [stack(table)] if named or isinstance(ordered[0], int) else [stack(found) for found in ordered]


def braces(source, start):
    depth = 0
    for end in range(start, len(source)):
        depth += {'{': 1, '}': -1}.get(source[end], 0)
        if depth == 0:
            return source[start:end + 1]
    raise ValueError('unbalanced table')


world = sqlite3.connect(WORLD_DB)
items = {row[0] for row in world.execute('SELECT id FROM item_templates')}
names = dict(world.execute('SELECT id, name FROM npc_templates'))
with open(f'{LANG}/npc_fr.txt', encoding='utf-8') as lang:
    offered = {int(npc): {int(action) for action in actions.split(',')}
               for npc, actions in re.findall(r'N\.d\[(\d+)\] = \{.*?a: \[([\d, ]+)\]', lang.read())}

barters = {}
for path in sorted(glob.glob(f'{STARLOCO}/scripts/data/npcs/**/*.lua', recursive=True)):
    with open(path, encoding='utf-8') as script:
        source = script.read()
    found = re.search(r'npc\.barters\s*=\s*', source)
    if not found:
        continue
    npc = int(re.search(r'Npc\((\d+)', source)[1])
    if npc in PET_HEALERS:
        continue
    if not offered.get(npc, set()) & BARTER_ACTIONS:
        print(f'à vérifier : le client ne propose aucun échange au PNJ {npc}')
    known = {}
    for _, barter in parse(braces(source, found.end()))[0]:
        given, cost = stack(barter['to']), tuple(sorted(stacks(barter['from'])))
        if any(item not in items for item, _ in (given, *cost)):
            print(f'écarté : objet inconnu dans {given} contre {cost} (PNJ {npc})')
        elif cost in known:
            print(f'écarté : {cost} déjà échangé contre {known[cost]} (PNJ {npc})')
        else:
            known[cost] = given
    barters[npc] = [(given, cost) for cost, given in known.items()]

for npc in sorted(npc for npc, actions in offered.items() if actions & BARTER_ACTIONS):
    if npc not in barters and npc not in PET_HEALERS:
        print(f'sans donnée : PNJ {npc} {names.get(npc, "")}')

rows = [(npc, position, *given) for npc in sorted(barters) for position, (given, _) in enumerate(barters[npc])]
costs = [(npc, position, *asked) for npc in sorted(barters) for position, (_, cost) in enumerate(barters[npc])
         for asked in cost]
write = lambda values: ',\n'.join('    (' + ', '.join(map(str, row)) + ')' for row in values)
with open(OUT, 'w', encoding='utf-8') as out:
    out.write(f"""-- Trocs des PNJ (EMU129-169), générés par tools/generate_npc_barters_migration.py.
-- Ne pas modifier à la main : relancer le générateur.

-- Ce que donne chaque troc d'un PNJ.
CREATE TABLE npc_barters (
    npc_template_id  INTEGER NOT NULL REFERENCES npc_templates (id),
    position         INTEGER NOT NULL CHECK (position >= 0),
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),
    quantity         INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (npc_template_id, position)
);

-- Ce qu'il demande en échange.
CREATE TABLE npc_barter_costs (
    npc_template_id  INTEGER NOT NULL,
    position         INTEGER NOT NULL,
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),
    quantity         INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (npc_template_id, position, item_template_id),
    FOREIGN KEY (npc_template_id, position) REFERENCES npc_barters (npc_template_id, position)
);

INSERT INTO npc_barters (npc_template_id, position, item_template_id, quantity) VALUES
{write(rows)};

INSERT INTO npc_barter_costs (npc_template_id, position, item_template_id, quantity) VALUES
{write(costs)};
""")
print(f'{len(barters)} PNJ, {len(rows)} trocs')
