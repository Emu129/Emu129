#!/usr/bin/env python3
"""Importe des contenus du Dofus Retro (monstres, sorts, butins, objets, panoplies, recettes, dialogues) pour EMU129-282.

Un plan (JSON, dans tools/retro_content/) liste ce qu'on importe et ce que les fichiers du Retro ne disent pas
(expérience, kamas, niveau de chasseur…). Le programme écrit la migration de ce qui manque à la base et ajoute aux textes
du client les lignes qui lui manquent : relancé, il n'ajoute rien de plus. Une ligne 1.29 n'est jamais modifiée, sauf les
sorts cités par « replaced_spells » et les noms de sous-zones cités par « sub_areas ».

Sources : la base monde déjà migrée (SQLite), les textes de langue du Retro convertis par RetroLangToText.java, et la base
SQL publique de StarLoco (caractéristiques des monstres, et tout ce que le Retro tait des monstres invoqués).

Usage : python3 -I generate_retro_content_migration.py <world.db> <textes du Retro> <StarLoco game.sql> <plan.json>
        <lang/text> <out.sql> [cartes.tsv]
        cartes.tsv : id, version du fichier, clef retrouvée et cellules en clair des cartes citées par « maps ».
"""
import json
import re
import sqlite3
import sys

ALPHABET = 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_'
TOKEN = re.compile(r'\s*(?:"((?:[^"\\]|\\.)*)"|(-?\d+(?:\.\d+)?)|(new Object\(\)|new Array\(\))|([A-Za-z_]\w*)'
                   r'|([\[\]{},:]))')
GRADES = range(1, 6)
# Effets propres au Retro, que le client 1.29 écrit élément par élément (eau, terre, air, feu, neutre).
SPLIT_EFFECTS = {2182: (211, 210, 212, 213, 214), 2183: (216, 215, 217, 218, 219)}
# Pièges et glyphes : leur premier paramètre est le sort que déclenche la zone.
ZONE_EFFECTS = {400, 401, 402}
# Marqueur interne aux sorts du Retro, sans équivalent en 1.29.
IGNORED_SPELL_EFFECTS = {300}
# Marqueurs sans effet en jeu : lié au compte ou au personnage, échangeable à partir d'une date, dessin d'une
# transformation (le serveur le prend au monstre).
IGNORED_EFFECTS = {239, 521, 983, 2151}
# Effets dont la valeur tient dans le troisième paramètre : efficacité et résistance d'un objet d'élevage,
# durée d'un don de la Source, gène d'une monture.
THIRD_VALUE_EFFECTS = {448, 811, 812, 945, 2196, 2197}
# Critère que le client ne sait pas nommer (aucune monture équipée) : seul le serveur le vérifie.
SERVER_CRITERION = re.compile(r'&?Pq=0')
HUNTING_TYPE = 63
# Taille des cartes ordinaires, et longueur d'une cellule dans le texte d'une carte.
USUAL_SIZE, USUAL_CELLS, CELL_LENGTH = (15, 17), 479, 10
# Clés d'un objet que notre client connaît, dans l'ordre de son fichier ; les autres sont propres au Retro.
ITEM_KEYS = ('n', 't', 'd', 'ep', 'g', 'l', 'wd', 'fm', 'w', 'an', 'tw', 'e', 'c', 's', 'u', 'ut', 'm', 'p')
# Marchands de la zone Duty Free, qui vend tout ce qui se porte au-dessus du niveau 50, comme dans V133.
MERCHANTS = {1: 2019, 2: 2000, 3: 2001, 4: 2002, 5: 2003, 6: 2004, 7: 2005, 9: 2021, 10: 2025, 11: 2023, 16: 2027,
             17: 2029, 19: 2007}


def parse(source):
    """Une valeur ActionScript (objet, tableau, texte, nombre) en valeur Python."""
    tokens = []
    position = 0
    while position < len(source):
        token = TOKEN.match(source, position)
        if not token:
            raise ValueError(source[position:position + 40])
        position = token.end()
        tokens.append(token)
    cursor = 0

    def value():
        nonlocal cursor
        token = tokens[cursor]
        cursor += 1
        if token[1] is not None:
            return re.sub(r'\\(.)', lambda found: {'n': '\n', 'r': '\r', 't': '\t'}.get(found[1], found[1]), token[1])
        if token[2]:
            return float(token[2]) if '.' in token[2] else int(token[2])
        if token[3]:
            return {} if 'Object' in token[3] else []
        if token[4]:
            return {'true': True, 'false': False}.get(token[4])
        closing = {'[': ']', '{': '}'}[token[5]]
        result = [] if closing == ']' else {}
        while tokens[cursor][5] != closing:
            if closing == '}':
                key = tokens[cursor][4] or tokens[cursor][2] or tokens[cursor][1]
                cursor += 2
                result[key] = value()
            else:
                result.append(value())
            if tokens[cursor][5] == ',':
                cursor += 1
        cursor += 1
        return result

    return value()


def written(value):
    """L'inverse de parse, comme l'écrit RetroLangToText."""
    if value is None:
        return 'null'
    if isinstance(value, bool):
        return 'true' if value else 'false'
    if isinstance(value, str):
        return '"' + value.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n').replace('\r', '\\r') + '"'
    if isinstance(value, list):
        return '[' + ', '.join(map(written, value)) + ']'
    if isinstance(value, dict):
        return '{' + ', '.join(f'{key}: {written(entry)}' for key, entry in value.items()) + '}'
    return str(value)


def entries(path, prefix):
    pattern = re.compile(re.escape(prefix) + r'\[(\d+)\] = (.*);\s*$')
    result = {}
    with open(path, encoding='utf-8') as file:
        for line in file:
            found = pattern.match(line)
            if found:
                result[int(found[1])] = parse(found[2])
    return result


def cells_of(places):
    """Les cellules de placement d'une équipe : deux caractères par cellule."""
    return [ALPHABET.index(first) * 64 + ALPHABET.index(second) for first, second in zip(places[::2], places[1::2])]


def grades_of(monster):
    """Les grades d'un monstre : cinq d'ordinaire, un seul pour certains monstres invoqués."""
    return [grade for grade in GRADES if f'g{grade}' in monster]


def recovered_maps(path):
    with open(path, encoding='latin-1') as file:
        rows = [line.rstrip('\n').split('\t') for line in file]
    return {int(number): (version, cipher_key, cells) for number, version, cipher_key, cells in rows}


def drops_by_monster(path):
    result = {}
    with open(path, encoding='utf-8') as file:
        for line in file:
            found = re.match(r'MD\[(\d+)\]\[(\d+)\] = (.*);', line)
            if found:
                result.setdefault(int(found[1]), []).append((int(found[2]), parse(found[3])))
    return result


def starloco_monsters(path):
    text = r"'(?:[^'\\]|\\.|'')*'"
    with open(path, encoding='utf-8', errors='replace') as file:
        for line in file:
            found = re.match(r'INSERT INTO `monsters` VALUES \((.*)\);', line)
            if found:
                row = [field.strip().strip("'") for field in re.findall(text + r'|[^,\s][^,]*', found[1])]
                yield int(row[0]), {'stats': row[6], 'spells': row[8], 'life': row[9], 'points': row[10],
                                    'initiative': row[11]}


def quoted(value):
    return "'" + value.replace("'", "''") + "'"


def sql(value):
    if value is None:
        return 'NULL'
    if isinstance(value, bool):
        return 'TRUE' if value else 'FALSE'
    return quoted(value) if isinstance(value, str) else str(value)


def effects_of(description):
    """« effet#min#max#paramètre#dés », en hexadécimal ; sans maximum, la valeur est fixe."""
    for part in filter(str.strip, description.split(',')):
        fields = part.split('#')
        effect = int(fields[0], 16)
        if effect in IGNORED_EFFECTS:
            continue
        if effect in THIRD_VALUE_EFFECTS:
            value = int(fields[3], 16)
            yield effect, value, value
            continue
        first, second = ([int(value or '0', 16) for value in fields[1:3]] + [0, 0])[:2]
        yield effect, min(first, second or first), max(first, second)


def objective_of(objective):
    """Type, PNJ, objet, monstre et quantité d'un objectif de quête."""
    kind, values = objective['t'], objective['p']
    if kind in (0, 4):
        return kind, None, None, None, 1
    if kind in (1, 9):
        return kind, values[0], None, None, 1
    if kind in (2, 3):
        return kind, *values[:2], None, (values + [1])[2]
    if kind == 6:
        return kind, None, None, *values
    raise SystemExit(f'Objectif de type {kind} non géré')


class LangText:
    """Un fichier de lang/text : on ne fait qu'y ajouter des lignes, ou remplacer celles qu'on nomme."""

    def __init__(self, directory, name):
        self.path = f'{directory}/{name}_fr.txt'
        with open(self.path, encoding='utf-8') as file:
            self.lines = file.read().rstrip('\n').split('\n')

    def find(self, key):
        return next((index for index, line in enumerate(self.lines) if line.startswith(key + ' = ')), None)

    def add(self, key, value):
        """Après la dernière ligne du même tableau."""
        if self.find(key) is None:
            family = key[:key.rindex('[') + 1]
            last = max(index for index, line in enumerate(self.lines) if line.startswith(family)
                       or line.startswith(family[:-1] + ' = new Object()'))
            self.lines.insert(last + 1, f'{key} = {value};')

    def replace(self, key, value):
        self.lines[self.find(key)] = f'{key} = {value};'

    def value(self, key):
        index = self.find(key)
        return None if index is None else parse(self.lines[index].split(' = ', 1)[1].rstrip(';'))

    def save(self):
        with open(self.path, 'w', encoding='utf-8') as file:
            file.write('\n'.join(self.lines) + '\n')


class Importer:

    def __init__(self, world, retro, starloco, plan, texts, header):
        self.world = sqlite3.connect(world)
        self.retro = retro
        self.starloco = dict(starloco_monsters(starloco))
        self.plan = plan
        self.texts_directory = texts
        self.texts = {}
        self.header = header
        self.rows = {}
        self.statements = []
        self.items = entries(f'{retro}/items_fr.txt', 'I.u')
        self.sets = entries(f'{retro}/itemsets_fr.txt', 'IS')
        self.recipes = entries(f'{retro}/crafts_fr.txt', 'CR')
        self.recipes.update({int(item): recipe['ingredients'] for item, recipe in plan.get('recipes', {}).items()})
        self.known_items = self.known('SELECT id FROM item_templates')
        self.item_ids = []

    def known(self, query):
        rows = self.world.execute(query).fetchall()
        return {row[0] for row in rows} if not rows or len(rows[0]) == 1 else set(rows)

    def lang(self, name):
        if name not in self.texts:
            self.texts[name] = LangText(self.texts_directory, name)
        return self.texts[name]

    def add(self, table, *row):
        self.rows.setdefault(table, []).append(row)

    def run(self):
        self.import_kinds()
        self.import_items()
        self.import_sets()
        self.import_recipes()
        self.import_spells()
        self.import_monsters()
        self.import_dialogs()
        self.import_quests()
        self.import_areas()
        self.import_sub_areas()
        self.import_maps()
        self.replace_maps()
        self.import_interactive_objects()
        for number, state in entries(f'{self.retro}/states_fr.txt', 'ST').items():
            if number in self.plan.get('states', []):
                self.lang('states').add(f'ST[{number}]', written({key: state[key] for key in ('p', 'n', 'd', 's')}))

    # --- Cartes et décor ---

    def import_areas(self):
        areas = entries(f'{self.retro}/maps_fr.txt', 'MA.a')
        known = self.known('SELECT id FROM areas')
        for number in self.plan.get('areas', []):
            self.lang('maps').add(f'MA.a[{number}]', written(areas[number]))
            if number not in known:
                self.add('areas', number, areas[number]['sua'], areas[number]['n'])

    def import_sub_areas(self):
        areas = entries(f'{self.retro}/maps_fr.txt', 'MA.sa')
        names = dict(self.world.execute('SELECT id, name FROM sub_areas'))
        for number, name in self.plan.get('sub_areas', {}).items():
            key, number = f'MA.sa[{number}]', int(number)
            self.lang('maps').add(key, written(areas[number]))
            self.lang('maps').replace(key, written({**self.lang('maps').value(key), 'n': name}))
            if number not in names:
                self.add('sub_areas', number, areas[number]['a'], name)
            elif names[number] != name:
                self.statements.append(f'UPDATE sub_areas SET name = {quoted(name)} WHERE id = {number};')

    def import_maps(self):
        places = entries(f'{self.retro}/maps_fr.txt', 'MA.m')
        known = self.known('SELECT id FROM maps')
        for number in self.plan.get('maps', []):
            entry = places[number]
            self.lang('maps').add(f'MA.m[{number}]', written({key: entry[key] for key in ('ep', 'sa', 'y', 'x')}))
            if number in known:
                continue
            version, cipher_key, cells = self.maps[number]
            if len(cells) != USUAL_CELLS * CELL_LENGTH:
                raise SystemExit(f'Carte {number} : dimensions inhabituelles')
            self.add('maps', number, entry['sa'], entry['x'], entry['y'], *USUAL_SIZE, version, cipher_key, cells)
            if 'p1' in entry:
                teams = [','.join(map(str, cells_of(entry[team]))) for team in ('p1', 'p2')]
                self.add('map_fight_places', number, *teams)

    def replace_maps(self):
        """Cartes de 1.29 que le Retro a redessinées : leurs cellules, leur version et leurs places de combat."""
        places = entries(f'{self.retro}/maps_fr.txt', 'MA.m')
        for number in self.plan.get('redrawn_maps', []):
            entry = places[number]
            version, cipher_key, cells = self.maps[number]
            teams = [','.join(map(str, cells_of(entry[team]))) for team in ('p1', 'p2')]
            self.statements.append(
                f'UPDATE maps SET version = {quoted(version)}, cipher_key = {quoted(cipher_key)}, '
                f'cells = {quoted(cells)} WHERE id = {number};')
            self.statements.append(f'UPDATE map_fight_places SET first_team = {quoted(teams[0])}, '
                                   f'second_team = {quoted(teams[1])} WHERE map_id = {number};')

    def import_interactive_objects(self):
        wanted = self.plan.get('interactive_objects', [])
        if not wanted:
            return
        types = entries(f'{self.retro}/interactiveobjects_fr.txt', 'IO.d')
        graphics = entries(f'{self.retro}/interactiveobjects_fr.txt', 'IO.g')
        skills = entries(f'{self.retro}/skills_fr.txt', 'SK')
        known = self.known('SELECT id FROM interactive_object_types')
        for number in wanted:
            looks = [look for look, kind in graphics.items() if kind == number]
            self.lang('interactiveobjects').add(f'IO.d[{number}]', written(types[number]))
            for look in looks:
                self.lang('interactiveobjects').add(f'IO.g[{look}]', written(number))
            for skill in types[number]['sk']:
                self.lang('skills').add(f'SK[{skill}]', written(skills[skill]))
            if number not in known:
                self.add('interactive_object_types', number, types[number]['t'], types[number]['n'])
                for look in looks:
                    self.add('interactive_object_graphics', look, number)
                for skill in types[number]['sk']:
                    self.add('skills', skill, number, skills[skill]['j'], None, skills[skill]['d'])

    # --- Objets ---

    def import_kinds(self):
        """Types d'objets et textes d'effets que notre client ne connaît pas encore."""
        types = entries(f'{self.retro}/items_fr.txt', 'I.t')
        known = self.known('SELECT id FROM item_types')
        for number in self.plan.get('item_types', []):
            self.lang('items').add(f'I.t[{number}]', written(types[number]))
            if number not in known:
                self.add('item_types', number, types[number]['t'], types[number]['n'])
        effects = entries(f'{self.retro}/effects_fr.txt', 'E')
        for number in self.plan.get('effects', []):
            self.lang('effects').add(f'E[{number}]', written(effects[number]))

    def import_items(self):
        wanted = list(self.plan.get('items', []))
        drops = drops_by_monster(f'{self.retro}/monsterdrops_fr.txt')
        self.drops = {monster: [(item, drop) for item, drop in drops.get(monster, []) if self.is_imported(item, drop)]
                      for monster in self.plan.get('monsters', {})}
        wanted += [item for set_id in self.plan.get('item_sets', []) for item in self.sets[set_id]['i']]
        wanted += [item for found in self.drops.values() for item, _ in found]
        while wanted:
            item = wanted.pop(0)
            if item not in self.item_ids:
                self.item_ids.append(item)
                if item not in self.known_items or self.lang('items').find(f'I.u[{item}]') is None:
                    wanted += [ingredient for ingredient, _ in self.recipes.get(item, [])]
        self.item_ids.sort()
        described = {}
        with open(f'{self.retro}/itemstats_fr.txt', encoding='utf-8') as file:
            for line in file:
                found = re.match(r'ISTA\[(\d+)\] = "(.*)";', line)
                if found:
                    described[int(found[1])] = found[2]
        types = self.known('SELECT id FROM item_types') | set(self.plan.get('item_types', []))
        stalls = dict(self.world.execute('SELECT npc_template_id, MAX(position) FROM npc_sales GROUP BY 1'))
        sold = self.known('SELECT npc_template_id, item_template_id FROM npc_sales')
        sales = [(MERCHANTS[self.items[item]['t']], item) for item in self.item_ids
                 if item not in self.known_items and self.items[item]['t'] in MERCHANTS]
        sales += [(int(merchant), item) for merchant, items in self.plan.get('sales', {}).items() for item in items]
        for item in self.item_ids:
            entry = self.items[item]
            if entry.get('c'):
                # « POE » demande de porter l'objet : notre client ne sait dire que « PO », le posséder.
                entry['c'] = entry['c'].replace('POE', 'PO=')
            if entry['t'] not in types:
                raise SystemExit(f'Type {entry["t"]} inconnu pour {item}')
            shown = {**entry, 'c': SERVER_CRITERION.sub('', entry.get('c') or '')}
            if not shown['c']:
                del shown['c']
            self.lang('items').add(f'I.u[{item}]', written({key: shown[key] for key in ITEM_KEYS if key in shown}))
            if item in self.known_items:
                continue
            self.add('item_templates', item, entry['t'], entry['n'], entry['l'], entry['w'], entry['p'])
            for position, effect in enumerate(effects_of(described.get(item, ''))):
                self.add('item_template_effects', item, position, *effect)
            if entry.get('c'):
                self.add('item_template_conditions', item, entry['c'])
            if entry.get('e'):
                bonus, cost, near, far, hit, failure, line, sight = entry['e'][:8]
                self.add('weapon_templates', item, cost, near, far, hit, failure, bonus, line, sight)
            if entry.get('tw'):
                self.add('two_handed_weapons', item)
        for merchant, item in sales:
            if (merchant, item) not in sold:
                stalls[merchant] = stalls.get(merchant, -1) + 1
                self.add('npc_sales', merchant, stalls[merchant], item)

    def is_imported(self, item, drop):
        """Pas ce qui dépend des succès (cartes, trophées, jetons), ni les gemmes réservées à un métier."""
        if item in self.plan.get('ignored_drops', []) or drop.get('sc'):
            return False
        return (not drop['c'] or self.items[item]['t'] == HUNTING_TYPE
                or item in self.plan.get('conditional_drops', []))

    def import_sets(self):
        known = self.known('SELECT id FROM item_sets')
        for set_id in self.plan.get('item_sets', []):
            entry = self.sets[set_id]
            self.lang('itemsets').add(f'IS[{set_id}]', written({'i': entry['i'], 'n': entry['n']}))
            if set_id in known:
                continue
            self.add('item_sets', set_id, entry['n'])
            for position, item in enumerate(entry['i'], 1):
                self.add('item_set_items', set_id, position, item)
            for step, bonus in sorted(entry['b'].items()):
                for position, (effect, value, _) in enumerate(effects_of(bonus), 1):
                    self.add('item_set_bonuses', set_id, int(step[1:]), position, effect, value)

    def import_recipes(self):
        cooked = self.known('SELECT item_template_id FROM recipe_ingredients')
        crafted = self.known('SELECT skill_id, item_template_id FROM skill_recipes')
        crafting = self.known("SELECT skill_id FROM job_skills WHERE kind = 'CRAFT'")
        for item in self.item_ids:
            if item not in self.recipes:
                continue
            self.lang('crafts').add(f'CR[{item}]', written(self.recipes[item]))
            if item not in cooked:
                for ingredient, quantity in self.recipes[item]:
                    self.add('recipe_ingredients', item, ingredient, quantity)
        for skill, entry in entries(f'{self.retro}/skills_fr.txt', 'SK').items():
            planned = {int(item) for item, recipe in self.plan.get('recipes', {}).items() if recipe['skill'] == skill}
            for item in sorted((set(entry.get('cl') or []) | planned) & set(self.item_ids) & set(self.recipes)):
                if skill not in crafting:
                    continue
                ours = self.lang('skills').value(f'SK[{skill}]')
                if item not in ours['cl']:
                    self.lang('skills').replace(f'SK[{skill}]', written({**ours, 'cl': ours['cl'] + [item]}))
                if (skill, item) not in crafted:
                    self.add('skill_recipes', skill, item)

    # --- Sorts ---

    def import_spells(self):
        self.spells = entries(f'{self.retro}/spells_fr.txt', 'S')
        monsters = entries(f'{self.retro}/monsters_fr.txt', 'M')
        self.monsters = {monster: self.monster(monster, monsters[monster]) for monster in self.plan.get('monsters', {})}
        ignored = self.plan.get('ignored_spells', [])
        for entry in self.monsters.values():
            for grade in entry['grades']:
                grade['spells'] = [(spell, level) for spell, level in grade['spells'] if spell not in ignored]
        used = {spell for entry in self.monsters.values() for grade in entry['grades'] for spell, _ in grade['spells']}
        used |= {effect[1] for spell in used for level in self.spell_levels(self.spells[spell]).values()
                 for effect in level[0] or [] if effect[0] in ZONE_EFFECTS}
        known = self.known('SELECT id FROM spells')
        names = dict(self.world.execute('SELECT id, name FROM spells'))
        for spell in sorted(used | set(self.plan.get('replaced_spells', []))):
            entry = self.spells[spell]
            key = f'S[{spell}]'
            replaced = spell in self.plan.get('replaced_spells', [])
            if replaced or self.lang('spells').find(key) is None:
                line = written(self.spell_text(entry))
                self.lang('spells').add(key, line)
                self.lang('spells').replace(key, line)
            else:
                ours = self.lang('spells').value(key)
                if ours['n'] != entry['n'] and '[wait_mod' in ours['n']:
                    self.lang('spells').replace(key, written({**ours, 'n': entry['n']}))
            if spell not in known:
                self.add('spells', spell, entry['n'], *self.plan.get('spell_sprites', {}).get(str(spell), (-1, '0,0,0')))
                self.write_spell(spell, entry, False)
            else:
                if '[wait_mod' in names[spell]:
                    self.statements.append(f'UPDATE spells SET name = {quoted(entry["n"])} WHERE id = {spell};')
                if replaced and not self.is_up_to_date(spell, entry):
                    self.write_spell(spell, entry, True)

    @staticmethod
    def spell_levels(entry):
        return {int(key[1:]): split_level(level) for key, level in entry.items()
                if re.fullmatch(r'l\d', key) and level}

    def is_up_to_date(self, spell, entry):
        """Le temps de recharge et les effets suffisent à reconnaître un sort déjà remplacé."""
        ours = {grade: tuple(level) for grade, *level in self.world.execute(
            'SELECT grade, action_points, min_range, max_range, max_casts_per_turn, cooldown FROM spell_levels '
            'WHERE spell_id = ?', (spell,))}
        effects = {}
        for grade, *effect in self.world.execute(
                'SELECT grade, critical, effect_id, param_1, param_2, duration, chance FROM spell_effects '
                'WHERE spell_id = ? ORDER BY grade, critical, position', (spell,)):
            effects.setdefault(grade, []).append(tuple(effect))
        for grade, level in self.spell_levels(entry).items():
            theirs = [(critical, effect[0], effect[1], effect[2], effect[4], effect[5])
                      for critical, found in enumerate(level[:2]) for effect in found or []]
            if ours.get(grade) != (*level[2:5], level[12], level[14]) or effects.get(grade, []) != theirs:
                return False
        return True

    def spell_text(self, entry):
        """La fiche du sort comme l'écrit le client 1.29 : sans les cibles ni l'identifiant que le Retro ajoute."""
        levels = {f'l{grade}': level for grade, level in sorted(self.spell_levels(entry).items(), reverse=True)}
        return {**levels, 'd': entry.get('d', ''), 'n': entry['n']}

    def write_spell(self, spell, entry, replaced):
        if replaced:
            for table in ('spell_effects', 'spell_level_states'):
                self.statements.append(f'DELETE FROM {table} WHERE spell_id = {spell};')
        for grade, level in sorted(self.spell_levels(entry).items()):
            normal, critical = level[0] or [], level[1] or []
            values = (level[18], *level[2:11], level[12], level[13], level[14], level[19])
            if replaced:
                columns = ('required_level', 'action_points', 'min_range', 'max_range', 'critical_hit_rate',
                           'critical_failure_rate', 'line_only', 'line_of_sight', 'free_cell', 'boostable_range',
                           'max_casts_per_turn', 'max_casts_per_target', 'cooldown', 'critical_failure_ends_turn')
                self.statements.append('UPDATE spell_levels SET '
                                       + ', '.join(f'{column} = {sql(value)}' for column, value in zip(columns, values))
                                       + f' WHERE spell_id = {spell} AND grade = {grade};')
            else:
                self.add('spell_levels', spell, grade, *values)
            zones = [level[15][index:index + 2] for index in range(0, len(level[15]), 2)]
            for is_critical, effects in ((False, normal), (True, critical)):
                for position, effect in enumerate(effects):
                    zone = zones[position + (len(normal) if is_critical else 0)]
                    dice = effect[6] if len(effect) > 6 else None
                    row = (spell, grade, is_critical, position, *effect[:6], dice, zone[0], ALPHABET.index(zone[1]))
                    self.add('spell_effects_replaced' if replaced else 'spell_effects', *row)
            for required, states in ((True, level[16]), (False, level[17])):
                for state in sorted(set(states or [])):
                    self.add('spell_states_replaced' if replaced else 'spell_level_states', spell, grade, state, required)

    # --- Monstres ---

    def monster(self, number, entry):
        settings = self.plan['monsters'][number]
        public = self.starloco.get(number)
        grades = []
        for grade in grades_of(entry):
            ours = entry[f'g{grade}']

            def from_starloco(field, separator='|'):
                values = [value for value in public[field].split(separator) if value]
                return values[min(grade, len(values)) - 1]

            if 'like' in settings:
                life, action, movement, initiative, spells = self.combat_of(settings['like'], grade)
            elif 'combat' in settings:
                life, action, movement, initiative, spells = settings['combat']
            elif 'lp' in ours:
                life, action, movement, initiative = ours['lp'], ours['ap'], ours['mp'], ours['i']
                spells = [(spell['i'], spell['l']) for spell in ours.get('s', [])]
            else:
                life, initiative = int(from_starloco('life')), int(from_starloco('initiative'))
                action, movement = map(int, from_starloco('points').split(';'))
                spells = [tuple(map(int, spell.split('@'))) for spell in from_starloco('spells').split(';')]
            stats = self.stats_of(settings['stats_like']) if 'stats_like' in settings else settings.get('stats')
            strength, wisdom, intelligence, chance, agility = (stats[grade - 1] if stats else
                                                               map(int, from_starloco('stats').split(',')))
            grades.append({'level': ours['l'], 'resistances': ours['r'], 'spells': spells, 'values': (
                life, action, max(0, movement), initiative, settings.get('experience', [0] * 5)[grade - 1],
                strength, wisdom, intelligence, chance, agility)})
        return {'entry': entry, 'settings': settings, 'grades': grades}

    def combat_of(self, model, grade):
        """Vie, points et sorts d'un monstre que la base connaît déjà, pour celui qui lui ressemble en tout."""
        found = self.world.execute('SELECT life, action_points, movement_points, initiative FROM monster_grades '
                                   'WHERE monster_id = ? AND grade = ?', (model, grade)).fetchone()
        spells = self.world.execute('SELECT spell_id, spell_level FROM monster_grade_spells '
                                    'WHERE monster_id = ? AND grade = ? ORDER BY position', (model, grade)).fetchall()
        return *found, spells

    def stats_of(self, model):
        return self.world.execute('SELECT strength, wisdom, intelligence, chance, agility FROM monster_grades '
                                  'WHERE monster_id = ? ORDER BY grade', (model,)).fetchall()

    def import_monsters(self):
        known = self.known('SELECT id FROM monsters')
        races = entries(f'{self.retro}/monsters_fr.txt', 'MR')
        for number, monster in sorted(self.monsters.items()):
            entry, settings = monster['entry'], monster['settings']
            if entry['b'] in races:
                self.lang('monsters').add(f'MR[{entry["b"]}]', written(races[entry['b']]))
            text = {f'g{grade}': {'r': entry[f'g{grade}']['r'], 'l': entry[f'g{grade}']['l']}
                    for grade in reversed(grades_of(entry))}
            text.update({key: entry[key] for key in ('k', 'a', 'b', 'g', 'n')})
            if entry.get('d'):
                text['d'] = True
            self.lang('monsters').add(f'M[{number}]', written(text))
            if number in known:
                continue
            colors = [entry['colors'][color] for color in ('c1', 'c2', 'c3')]
            least, most = settings.get('kamas', (0, 0))
            self.add('monsters', number, entry['n'], entry['g'], *(None if color < 0 else color for color in colors),
                     entry['a'], least, most, settings.get('capturable', True))
            for grade, found in enumerate(monster['grades'], 1):
                self.add('monster_grades', number, grade, found['level'], *found['values'], *found['resistances'], 0, 0, 0)
                for position, (spell, level) in enumerate(found['spells']):
                    self.add('monster_grade_spells', number, grade, position, spell, level)
            best = {}
            for item, drop in self.drops[number]:
                percent = round(sum(drop['t'][:5]) / len(drop['t'][:5]), 3)
                if item not in best or best[item][0] < percent:
                    best[item] = (percent, drop['pp'], drop.get('dc') or 1)
            for item, (percent, threshold, most_found) in sorted(best.items()):
                meat = self.items[item]['t'] == HUNTING_TYPE
                self.add('monster_drops', number, item, percent, threshold, most_found, 'PERMANENT',
                         'HUNTER_LEVEL' if meat else 'NONE',
                         self.plan['hunter_levels'][str(self.items[item]['n'].count('*'))] if meat else None)

    # --- Personnages et dialogues ---

    def import_dialogs(self):
        for name, table, prefix in (('questions', 'dialog_questions', 'D.q'), ('answers', 'dialog_answers', 'D.a')):
            texts = entries(f'{self.retro}/dialog_fr.txt', prefix)
            known = self.known(f'SELECT id FROM {table}')
            for number in self.plan.get(name, []):
                self.lang('dialog').add(f'{prefix}[{number}]', written(texts[number]))
                if number not in known:
                    self.add(table, number, texts[number])
        people = entries(f'{self.retro}/npc_fr.txt', 'N.d')
        known = self.known('SELECT id FROM npc_templates')
        for number, settings in self.plan.get('npcs', {}).items():
            person = people[int(number)]
            self.lang('npc').add(f'N.d[{number}]', written({'n': person['n'], 'a': person['a']}))
            if int(number) not in known:
                self.add('npc_templates', int(number), person['n'], settings['gfx'], 100, 100, settings.get('gender', 0),
                         *[None] * 10, settings['question'])

    # --- Quêtes ---

    def import_quests(self):
        quests, steps, objectives = (entries(f'{self.retro}/quests_fr.txt', prefix) for prefix in ('Q.q', 'Q.s', 'Q.o'))
        known = self.known('SELECT id FROM quests')
        for number, wanted in self.plan.get('quests', {}).items():
            number = int(number)
            self.lang('quests').add(f'Q.q[{number}]', written(quests[number]['n']))
            for rank, (step, asked) in enumerate(wanted.items()):
                step, found = int(step), steps[int(step)]
                self.lang('quests').add(f'Q.s[{step}]', written({key: found[key] for key in ('r', 'd', 'n')}))
                for objective in asked:
                    self.lang('quests').add(f'Q.o[{objective}]', written(objectives[objective]))
                if number in known:
                    continue
                experience, kamas, items = found['r'][:3]
                self.add('quest_steps', step, number, rank, found['n'], experience or 0, kamas or 0)
                for position, (item, quantity) in enumerate(items or []):
                    self.add('quest_step_reward_items', step, position, item, quantity)
                for position, objective in enumerate(asked):
                    self.add('quest_objectives', objective, step, position, *objective_of(objectives[objective]))
            if number not in known:
                self.add('quests', number, quests[number]['n'])

    # --- Écriture ---

    ORDER = {
        'areas': None, 'sub_areas': None, 'maps': 'id, sub_area_id, x, y, width, height, version, cipher_key, cells',
        'map_fight_places': None, 'interactive_object_types': None, 'interactive_object_graphics': None, 'skills': None,
        'item_types': None,
        'item_templates': 'id, type_id, name, level, weight, price',
        'item_template_effects': None, 'item_template_conditions': None, 'weapon_templates': None,
        'two_handed_weapons': None, 'item_sets': None, 'item_set_items': None, 'item_set_bonuses': None,
        'recipe_ingredients': None, 'skill_recipes': None,
        'spells': 'id, name, sprite_id, sprite_infos', 'spell_levels': None,
        'spell_effects': 'spell_id, grade, critical, position, effect_id, param_1, param_2, param_3, duration, chance, '
                         'dice, zone_shape, zone_size',
        'spell_level_states': None,
        'monsters': 'id, name, gfx_id, color_1, color_2, color_3, alignment, min_kamas, max_kamas, capturable',
        'monster_grades': None, 'monster_grade_spells': None,
        'monster_drops': 'monster_id, item_template_id, percent, threshold, max_per_fight, availability, '
                         'drop_condition, condition_value',
        'dialog_questions': None, 'dialog_answers': None, 'npc_templates': None, 'npc_sales': None,
        'quests': None, 'quest_steps': 'id, quest_id, position, name, experience, kamas',
        'quest_step_reward_items': None,
        'quest_objectives': 'id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity',
    }

    def save(self, out):
        for text in self.texts.values():
            text.save()
        with open(out, 'w', encoding='utf-8') as file:
            file.write(self.header)
            replacements = {'spell_effects_replaced': 'spell_effects', 'spell_states_replaced': 'spell_level_states'}
            if self.statements:
                file.write('\n' + '\n'.join(self.statements) + '\n')
            for source, table in [*replacements.items(), *((table, table) for table in self.ORDER)]:
                rows = self.rows.get(source)
                if rows:
                    columns = f' ({self.ORDER[table]})' if self.ORDER[table] else ''
                    values = ',\n'.join('    (' + ', '.join(map(sql, row)) + ')' for row in rows)
                    file.write(f'\nINSERT INTO {table}{columns} VALUES\n{values};\n')
                    print(source, len(rows))


def split_level(level):
    """Un niveau de sort du Retro, écrit comme en 1.29 : un effet par élément, sans cibles ni identifiant."""
    zones = [level[15][index:index + 2] for index in range(0, len(level[15]), 2)]
    result, kept_zones = [], []
    for effects in level[:2]:
        kept = []
        for effect in effects or []:
            zone = zones.pop(0)
            if effect[0] in IGNORED_SPELL_EFFECTS:
                continue
            values = effect[:6] + ([effect[-1]] if len(effect) > 8 else [])
            for split in SPLIT_EFFECTS.get(effect[0], (effect[0],)):
                kept.append([split] + values[1:])
                kept_zones.append(zone)
        result.append(kept or None)
    return result + level[2:15] + [''.join(kept_zones)] + level[16:20]


def main():
    world, retro, starloco, plan_path, texts, out = sys.argv[1:7]
    with open(plan_path, encoding='utf-8') as file:
        plan = json.load(file)
    plan['monsters'] = {int(number): settings for number, settings in plan.get('monsters', {}).items()}
    header = (f'-- {plan["title"]}\n-- Généré par tools/generate_retro_content_migration.py avec '
              f'tools/retro_content/{plan_path.rsplit("/", 1)[-1]} :\n'
              '-- textes du Dofus Retro 1.50 et base publique de StarLoco. Estimé, faute de source : expérience et kamas des monstres, niveaux de '
              'chasseur.\n')
    importer = Importer(world, retro, starloco, plan, texts, header)
    if plan.get('maps') or plan.get('redrawn_maps'):
        importer.maps = recovered_maps(sys.argv[7])
    importer.run()
    importer.save(out)


if __name__ == '__main__':
    main()
