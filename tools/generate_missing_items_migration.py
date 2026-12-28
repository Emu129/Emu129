#!/usr/bin/env python3
"""Génère V133 (objets, panoplies et recettes que le client connaît et que la base n'avait pas) pour EMU129-238.

Sources : la base monde déjà migrée (SQLite, jusqu'à V132), les textes français du client (type, niveau, poids, prix,
conditions, armes, panoplies, recettes) et la base SQL publique de StarLoco (effets, bonus de panoplies, butins).

Usage : python3 -I generate_missing_items_migration.py <world.db> <StarLoco game.sql> <lang/text> <out.sql>
"""
import re
import sqlite3
import sys
import unicodedata

WORLD_DB, STARLOCO, LANG, OUT = sys.argv[1:5]
# Numéros que StarLoco écrit autrement que nous : le bonus de dommages.
SAME_EFFECTS = {121: 112}
# Ni échangeable avant une date (983), ni marqueurs propres à StarLoco pour les objets du débutant (1000, 1001).
IGNORED_EFFECTS = {983, 1000, 1001}
TITLE_EFFECT = 724
PET_TYPE, GIFT_TYPE = 18, 89
# Le client a deux « Marteau de Moon » : 366 est celui que les joueurs apprennent.
SCROLL_SPELLS = {10602: 414, 10603: 413, 10604: 366, 10605: 364}
# Marchands de la zone Duty Free, qui vend tout ce qui se porte : jusqu'au niveau 50, puis au-dessus.
MERCHANTS = {1: (2018, 2019), 2: (2000, 2000), 3: (2001, 2001), 4: (2002, 2002), 5: (2003, 2003), 6: (2004, 2004),
             7: (2005, 2005), 9: (2020, 2021), 10: (2024, 2025), 11: (2022, 2023), 16: (2026, 2027),
             17: (2028, 2029), 19: (2007, 2007), 20: (2008, 2008), 21: (2008, 2008), 23: (1053, 1053),
             82: (2009, 2009), 102: (2000, 2000)}
# Un étal ne montre pas plus de 150 objets : le surplus passe sur l'étal voisin.
FULL_STALL = 149
# Équipements que tous les monstres laissent quand emu.drops.all-items est activé, comme dans V68.
DROPPED_TYPES = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 16, 17, 19, 22, 81, 82}
LIFE_EFFECT, PET_LIFE = 800, 10
# Ce que disent leurs descriptions : un monstre enfermé (les variantes « invoqué »), le zaap d'Astrub.
SPECIAL_USES = {
    10664: ("'HATCH_MONSTER'", 2771, 23),
    10832: ("'HATCH_MONSTER'", 2789, 20),
    10911: ("'TELEPORT'", 7411, 311),
}


def read(name):
    with open(f'{LANG}/{name}_fr.txt', encoding='utf-8') as file:
        return file.read()


def entries(name, prefix):
    pattern = r'^' + re.escape(prefix) + r'\[(\d+)\] = (.*);'
    return {int(found[1]): found[2] for found in re.finditer(pattern, read(name), re.M)}


def number(entry, key, default=0):
    found = re.search(r'\b' + key + r': (-?\d+)', entry)
    return int(found[1]) if found else default


def text(entry, key):
    found = re.search(r'[ {]' + key + r': "((?:[^"\\]|\\.)*)"', entry)
    return re.sub(r'\\(.)', r'\1', found[1]) if found else ''


def numbers(entry, key):
    found = re.search(r'\b' + key + r': \[([^\]]*)\]', entry)
    return [int(value) for value in found[1].split(',') if value.strip()] if found else []


def plain(value):
    ascii_text = unicodedata.normalize('NFKD', value).encode('ascii', 'ignore').decode().lower()
    return re.sub(r'\s+', ' ', ascii_text).strip()


def quoted(value):
    return "'" + value.replace("'", "''") + "'"


def starloco_table(source, name):
    value = r"'(?:[^'\\]|\\.|'')*'"
    for insert in re.finditer(r'INSERT INTO `' + name + r'` VALUES (.*?);\n', source, re.S):
        for row in re.finditer(r'\(((?:' + value + r"|[^()'])*)\)", insert[1]):
            yield [field.strip().strip("'") for field in re.findall(value + r'|[^,\s][^,]*', row[1])]


def effects_of(description):
    """« effet#min#max#paramètre#dé », en hexadécimal ; sans maximum, la valeur est fixe."""
    for part in filter(str.strip, description.split(',')):
        fields = part.split('#')
        effect = int(fields[0], 16)
        if effect in IGNORED_EFFECTS:
            continue
        first, second, third = ([int(value or '0', 16) for value in fields[1:4]] + [0, 0, 0])[:3]
        if effect == TITLE_EFFECT:
            first, second = third, third
        yield SAME_EFFECTS.get(effect, effect), min(first, second or first), max(first, second)


world = sqlite3.connect(WORLD_DB)
known = {row[0] for row in world.execute('SELECT id FROM item_templates')}
monsters = {row[0] for row in world.execute('SELECT id FROM monsters')}
types = {row[0] for row in world.execute('SELECT id FROM item_types')}
items = entries('items', 'I.u')
missing = sorted(set(items) - known)
every = known | set(missing)
names = {}
for template, entry in items.items():
    names.setdefault(plain(text(entry, 'n')), template)
with open(STARLOCO, encoding='utf-8', errors='replace') as file:
    starloco = file.read()
described = {int(row[0]): row for row in starloco_table(starloco, 'item_template')}

rows = {name: [] for name in ('item_templates', 'item_template_effects', 'item_template_conditions',
                              'weapon_templates', 'two_handed_weapons', 'gear_titles', 'item_use_actions')}
for template in missing:
    entry = items[template]
    assert number(entry, 't') in types, template
    rows['item_templates'].append((template, number(entry, 't'), quoted(text(entry, 'n')), number(entry, 'l'),
                                   number(entry, 'w'), number(entry, 'p')))
    for position, (effect, low, high) in enumerate(effects_of(described[template][4])):
        rows['item_template_effects'].append((template, position, effect, low, high))
        if effect == TITLE_EFFECT:
            rows['gear_titles'].append((template, low))
    if text(entry, 'c'):
        rows['item_template_conditions'].append((template, quoted(text(entry, 'c'))))
    weapon = re.search(r'\be: \[([^\]]*)\]', entry)
    if weapon:
        bonus, cost, near, far, hit, failure, line, sight = (value.strip() for value in weapon[1].split(','))
        rows['weapon_templates'].append((template, cost, near, far, hit, failure, bonus, line.upper(), sight.upper()))
    if re.search(r'\btw: true', entry):
        rows['two_handed_weapons'].append((template,))
    if template in SCROLL_SPELLS:
        rows['item_use_actions'].append((template, 1, "'LEARN_SPELL'", SCROLL_SPELLS[template], 0))
    if template in SPECIAL_USES:
        rows['item_use_actions'].append((template, 1, *SPECIAL_USES[template]))
    if text(entry, 'n').startswith("Potion d'Amélioration"):
        for position, pet in enumerate(re.findall(r'PO=(\d+)', text(entry, 'c')), 1):
            rows['item_use_actions'].append((template, position, "'ENHANCE_PET'", int(pet), 0))
    if number(entry, 't') == GIFT_TYPE:
        gift = names.get(plain(text(entry, 'n')[len('Cadeau '):]))
        if gift:
            rows['item_use_actions'].append((template, 1, "'GIVE_ITEM'", gift, 1))

sets = entries('itemsets', 'IS')
known_sets = {row[0] for row in world.execute('SELECT id FROM item_sets')}
placed = set(world.execute('SELECT set_id, item_template_id FROM item_set_items'))
with_bonus = {row[0] for row in world.execute('SELECT set_id FROM item_set_bonuses')}
bonuses = {int(row[0]): row[-1] for row in starloco_table(starloco, 'itemsets')}
rows.update(item_sets=[], item_set_items=[], item_set_bonuses=[])
for set_id, entry in sets.items():
    if set_id not in known_sets:
        rows['item_sets'].append((set_id, quoted(text(entry, 'n'))))
    position = max([found for found, in world.execute('SELECT position FROM item_set_items WHERE set_id = ?',
                                                      (set_id,))], default=0)
    for template in numbers(entry, 'i'):
        if (set_id, template) not in placed and template in every:
            position += 1
            rows['item_set_items'].append((set_id, position, template))
    if set_id not in with_bonus:
        for count, step in enumerate(bonuses.get(set_id, '').split(';'), 2):
            for order, bonus in enumerate(filter(None, step.split(',')), 1):
                effect, value = bonus.split(':')
                rows['item_set_bonuses'].append((set_id, count, order, int(effect), int(value)))

recipes = {row[0] for row in world.execute('SELECT item_template_id FROM recipe_ingredients')}
crafted = set(world.execute('SELECT skill_id, item_template_id FROM skill_recipes'))
crafting = {row[0] for row in world.execute('SELECT skill_id FROM job_skills')}
rows.update(recipe_ingredients=[], skill_recipes=[])
described_recipes = entries('crafts', 'CR')
for template, entry in described_recipes.items():
    if template not in recipes and template in every:
        for ingredient, quantity in re.findall(r'\[(\d+), (\d+)\]', entry):
            assert int(ingredient) in every, (template, ingredient)
            rows['recipe_ingredients'].append((template, int(ingredient), int(quantity)))
for skill, entry in entries('skills', 'SK').items():
    for template in sorted(set(numbers(entry, 'cl'))):
        if skill in crafting and template in described_recipes and (skill, template) not in crafted:
            rows['skill_recipes'].append((skill, template))

rows['monster_drops'] = []
for monster, template, percent, threshold in sorted({(int(row[1]), int(row[3]), row[4], int(row[9]))
                                                     for row in starloco_table(starloco, 'drops')}):
    if template in missing and monster in monsters:
        rows['monster_drops'].append((monster, template, percent, threshold, 1))

rows['npc_sales'] = []
positions = dict(world.execute('SELECT npc_template_id, MAX(position) FROM npc_sales GROUP BY 1'))
for template in missing:
    merchants = MERCHANTS.get(number(items[template], 't'))
    if merchants:
        merchant = merchants[number(items[template], 'l') > 50]
        if positions[merchant] >= FULL_STALL:
            merchant = merchants[1]
        positions[merchant] += 1
        rows['npc_sales'].append((merchant, positions[merchant], template))

met = dict(world.execute("""
    SELECT monster_id, (MIN(level) + MAX(level)) / 2 FROM monster_grades
    WHERE monster_id IN (SELECT monster_id FROM map_monster_candidates
                         UNION SELECT monster_id FROM fixed_monster_group_members)
    GROUP BY monster_id HAVING MAX(experience) > 0"""))
effective = {row[0] for row in rows['item_template_effects']}
gathered = {row[0] for row in rows['recipe_ingredients']} | {row[2] for row in rows['item_set_items']}
certain = {(row[0], row[1]) for row in rows['monster_drops']}
rows['all_item_drops'] = []
for template in missing:
    level = number(items[template], 'l')
    if (number(items[template], 't') not in DROPPED_TYPES or template not in effective
            or level <= 1 and template not in gathered):
        continue
    gaps = {monster: max(0, abs(found - level) - 5) for monster, found in met.items()}
    chosen = sorted(monster for monster, gap in gaps.items() if gap == min(gaps.values()))
    percent = max(0.2, min(2, round(10 / len(chosen), 2)))
    rows['all_item_drops'] += [(monster, template, percent, 0, 1, "'ALL_ITEMS'") for monster in chosen
                               if (monster, template) not in certain]

COLUMNS = {
    'item_templates': 'id, type_id, name, level, weight, price',
    'monster_drops': 'monster_id, item_template_id, percent, threshold, max_per_fight',
}
with open(OUT, 'w', encoding='utf-8') as out:
    out.write('-- Objets, panoplies et recettes que le client connaît et que la base n\'avait pas (EMU129-238).\n'
              '-- Généré par tools/generate_missing_items_migration.py : textes du client et base publique de StarLoco.\n')
    for table in ('item_templates', 'item_template_effects', 'item_template_conditions', 'weapon_templates',
                  'two_handed_weapons', 'gear_titles', 'item_use_actions', 'item_sets', 'item_set_items',
                  'item_set_bonuses', 'recipe_ingredients', 'skill_recipes', 'monster_drops', 'npc_sales'):
        if rows[table]:
            columns = f' ({COLUMNS[table]})' if table in COLUMNS else ''
            values = ',\n'.join('    (' + ', '.join(map(str, row)) + ')' for row in rows[table])
            out.write(f'\nINSERT INTO {table}{columns} VALUES\n{values};\n')
        print(table, len(rows[table]))
    out.write('\n-- Avec emu.drops.all-items, ces équipements tombent sur les monstres de leur tranche de niveau.\n')
    out.write('INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability)'
              ' VALUES\n' + ',\n'.join('    (' + ', '.join(map(str, row)) + ')' for row in rows['all_item_drops'])
              + ';\n')
    print('all_item_drops', len(rows['all_item_drops']))
    ghosts = [(pet, names.get(plain('Fantôme de ' + name))) for pet, name in world.execute(
        'SELECT p.template_id, t.name FROM pets p JOIN item_templates t ON t.id = p.template_id '
        'WHERE p.ghost_template_id IS NULL ORDER BY 1')]
    out.write('\n-- Les fantômes des derniers familiers, qui n\'avaient pas de points de vie à perdre.\n')
    for pet, ghost in ghosts:
        print('ghost', pet, ghost)
        if ghost:
            out.write(f'UPDATE pets SET ghost_template_id = {ghost} WHERE template_id = {pet};\n')
            last = world.execute('SELECT MAX(position) FROM item_template_effects WHERE template_id = ?',
                                 (pet,)).fetchone()[0]
            out.write(f'INSERT INTO item_template_effects VALUES ({pet}, {last + 1}, {LIFE_EFFECT}, {PET_LIFE}, '
                      f'{PET_LIFE});\n')
