#!/usr/bin/env python3
"""Génère V70 (passages, monstres, salles de donjon, placements de combat) et V71 (caractéristiques et butin des
monstres nouvellement placés) pour EMU129-165.

Sources : la base monde déjà migrée (SQLite, jusqu'à V69) et la base publique StarLoco (game.sql et scripts Lua).

Usage : python3 -I generate_map_completion_migration.py <world.db> <StarLoco-Game> <dossier db/world>
"""
import glob
import re
import sqlite3
import sys
from collections import Counter, defaultdict

BASE64 = {c: i for i, c in enumerate('abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_')}
WORLD_DB, STARLOCO, OUT = sys.argv[1:4]
GAME_SQL = f'{STARLOCO}/game.sql'
conn = sqlite3.connect(WORLD_DB)
q = lambda sql, *args: conn.execute(sql, args).fetchall()

# Épouvantails d'Incarnam (déjà gérés) et carte hors donjon : leurs groupes fixes StarLoco ne sont pas repris.
IGNORED_FIXED_MAPS = {10154, 10305, 10356, 10357} | set(range(10321, 10332))
# Labyrinthe à interrupteurs : ses passages s'ouvrent autrement.
SWITCH_MAZE = 'Labyrinthe du Dragon Cochon'
SUNS = {1029, 1030}
DEFAULT_GROUPS, DEFAULT_SIZE = 3, 8


def dump(table):
    prefix, found = f'INSERT INTO `{table}` VALUES (', []
    for line in open(GAME_SQL, encoding='utf-8', errors='replace'):
        if not line.startswith(prefix):
            continue
        body, values, current, quoted, k = line[len(prefix):], [], '', False, 0
        while k < len(body):
            char = body[k]
            if quoted and char == '\\':
                current += body[k + 1]
                k += 2
                continue
            if char == "'":
                quoted = not quoted
            elif not quoted and char in ',)':
                values.append(current.strip())
                current = ''
                if char == ')':
                    break
            else:
                current += char
            k += 1
        found.append(values)
    return found


def insert(table, columns, rows, conflict=True):
    text = []
    for start in range(0, len(rows), 500):
        text.append(f'INSERT INTO {table} ({columns}) VALUES\n' + ',\n'.join(
            '    (' + ', '.join(str(v) if not isinstance(v, str) else f"'{v}'" for v in row) + ')'
            for row in rows[start:start + 500]) + ('\nON CONFLICT DO NOTHING;' if conflict else ';'))
    return text


# ---------------------------------------------------------------- cartes
maps, walk, suns = {}, {}, defaultdict(set)
for map_id, x, y, width, height, cells, area, sub_id, sub in q(
        'SELECT m.id, x, y, width, height, cells, area_id, s.id, s.name FROM maps m JOIN sub_areas s ON s.id = sub_area_id'):
    maps[map_id] = (x, y, width, height, area, sub_id, sub)
    walk[map_id] = []
    for k in range(0, len(cells), 10):
        d = [BASE64[c] for c in cells[k:k + 10]]
        walk[map_id].append((d[2] & 56) >> 3 if d[0] & 32 else 0)
        layers = {((d[0] & 4) << 11) + ((d[4] & 1) << 12) + (d[5] << 6) + d[6],
                  ((d[0] & 2) << 12) + ((d[7] & 1) << 12) + (d[8] << 6) + d[9]}
        if layers & SUNS:
            suns[map_id].add(k // 10)


def walkable(map_id, cell):
    return cell < len(walk[map_id]) and walk[map_id][cell] > 1


def position(map_id, cell):
    width = maps[map_id][2]
    row, rest = divmod(cell, 2 * width - 1)
    return (rest - width + 0.5, row + 0.5) if rest >= width else (rest, row)


def holds_monsters(map_id, cell):
    """Comme MapCell.holdsMonsters : un vrai sol, ni décor ni sortie de bord de carte."""
    return cell < len(walk[map_id]) and walk[map_id][cell] > 2


def nearest(map_id, target, avoid=(), usable=walkable):
    """La cellule praticable la plus proche d'un point (losanges deux fois plus larges que hauts)."""
    def distance(cell):
        x, y = position(map_id, cell)
        return (2 * (x - target[0])) ** 2 + (y - target[1]) ** 2, cell
    return min((c for c in range(len(walk[map_id])) if usable(map_id, c) and c not in avoid), key=distance)


# ---------------------------------------------------------------- passages
ours = {(m, c): (t, tc) for m, c, t, tc in q('SELECT map_id, cell_id, target_map_id, target_cell_id FROM map_exits')}
known, gated, ignored = {}, {}, set()
for row in dump('scripted_cells'):
    key = int(row[0]), int(row[1])
    if row[2] != '0':
        continue
    try:
        target = tuple(int(v) for v in row[4].split(',')[:2])
    except ValueError:
        continue
    if len(target) != 2:
        continue
    if row[5] in ('', '-1'):
        known[key] = target
    elif row[5].startswith('RO='):
        item, quantity = row[5][3:].split(',')
        gated[key] = target, [(int(item), int(quantity), 1)]
    elif row[5].startswith('PO='):
        gated[key] = target, [(int(part[3:]), 1, 0) for part in row[5].split('&')]
    else:
        ignored.add(key)
for path in glob.glob(f'{STARLOCO}/scripts/data/maps/**/*.lua', recursive=True):
    text = open(path, encoding='utf-8', errors='replace').read()
    head = re.search(r'MapDef\(\s*(\d+),', text)
    if head:
        for cell, target, arrival in re.findall(r'\[(\d+)\]\s*=\s*moveEndTeleport\((\d+),\s*(\d+)\)', text):
            known[int(head[1]), int(cell)] = int(target), int(arrival)

entrances = {(room, entrance) for room, entrance in q('SELECT first_room_map_id, entrance_map_id FROM dungeons')}
rooms = {r[0] for r in q('SELECT map_id FROM dungeon_rooms')} | {room for room, _ in entrances}
exits, refused = {}, []
for key, target in known.items():
    if key in ours or key in gated or key in ignored or key[0] not in maps or target[0] not in maps:
        continue
    if not walk[key[0]][key[1]:key[1] + 1] or not walk[key[0]][key[1]] \
            or target[1] >= len(walk[target[0]]) or not walk[target[0]][target[1]]:
        continue
    # On n'entre dans une salle de donjon, et on n'en sort, que par son gardien ou en battant ses monstres ;
    # la première salle peut ramener au gardien.
    if key[0] != target[0] and (key[0] in rooms or target[0] in rooms) and (key[0], target[0]) not in entrances:
        refused.append((key, target))
        continue
    exits[key] = target
gated = {k: v for k, v in gated.items() if k[0] in maps and v[0][0] in maps}


def on_ground(target):
    return target if walkable(*target) else (target[0], nearest(target[0], position(*target)))


exits = {k: on_ground(t) for k, t in exits.items()}
gated = {k: (on_ground(t), needs) for k, (t, needs) in gated.items()}
print('passages', len(exits), 'refusés', refused, 'à condition', len(gated))

everything = {**ours, **exits, **{k: v[0] for k, v in gated.items()}}
DIRECTIONS = {'L': (-1, 0), 'R': (1, 0), 'T': (0, -1), 'B': (0, 1)}
OPPOSITE = {'L': 'R', 'R': 'L', 'T': 'B', 'B': 'T'}


def side(map_id, cell):
    x, y = position(map_id, cell)
    width = maps[map_id][2]
    height = (len(walk[map_id]) - width) / (2 * width - 1)
    margins = {'L': x, 'R': width - 1 - x, 'T': y, 'B': height - y}
    best = min(margins, key=margins.get)
    return best if margins[best] <= 1.1 else None


neighbours, links = defaultdict(list), defaultdict(set)
for map_id, m in maps.items():
    neighbours[m[0], m[1], m[4]].append(map_id)
for (m, _), (t, _) in everything.items():
    links[m].add(t)
missing = {m: {c for c in cells if (m, c) not in everything and (m, c) not in ignored} for m, cells in suns.items()}
derived = {}
for m, cells in missing.items():
    if SWITCH_MAZE in maps[m][6] or m in rooms:
        continue
    for cell in cells:
        edge = side(m, cell)
        if not edge or not walk[m][cell]:
            continue
        dx, dy = DIRECTIONS[edge]
        near = neighbours[maps[m][0] + dx, maps[m][1] + dy, maps[m][4]]
        near = [t for t in near if maps[t][5] == maps[m][5]] or near
        near = [t for t in near if t not in rooms and (
            m in links[t] or any(side(t, c) == OPPOSITE[edge] for c in missing.get(t, ())))]
        if len(near) != 1:
            continue
        target = near[0]
        x, y = position(m, cell)
        width = maps[target][2]
        height = (len(walk[target]) - width) / (2 * width - 1)
        goal = {'L': (width - 2, y), 'R': (1, y), 'T': (x, height - 1), 'B': (x, 1)}[edge]
        sources = suns[target] | {c for (t, c) in everything if t == target}
        arrival = nearest(target, goal, sources)
        ax, ay = position(target, arrival)
        if abs(ax - goal[0]) + abs(ay - goal[1]) <= 4:
            derived[m, cell] = target, arrival
print('passages déduits', len(derived), 'soleils sans passage avant', sum(map(len, missing.values())))

moved = {}
for key, (target, cell) in ours.items():
    if walkable(target, cell):
        continue
    better = known.get(key)
    arrival = better[1] if better and better[0] == target and walkable(*better) \
        else nearest(target, position(target, cell), {c for (t, c) in everything if t == target})
    moved[key] = cell, arrival
print('arrivées corrigées', len(moved))
items = dict(q('SELECT id, name FROM item_templates'))
new_gated = {k: v[0] for k, v in gated.items() if k not in ours}
gate_rows = [(*k, *need) for k, (_, needs) in sorted(gated.items()) for need in needs]
assert all(r[2] in items for r in gate_rows)

# ---------------------------------------------------------------- monstres des cartes
names = dict(q('SELECT id, name FROM monsters'))
levels = defaultdict(dict)
for monster, grade, level in q('SELECT monster_id, grade, level FROM monster_grades ORDER BY grade DESC'):
    levels[monster][level] = grade
star = {int(row[0]): row for row in dump('monsters')}
archmonsters = {m for m, row in star.items() if row[20] == '1'}


def grade(monster, level):
    return levels[monster][min(levels[monster], key=lambda known_level: (abs(known_level - level), known_level))]


spawns = {m: n for m, n in q('SELECT map_id, group_count FROM map_monster_spawns')}
candidates = defaultdict(list)
for m, k, monster in q('SELECT map_id, position, monster_id FROM map_monster_candidates ORDER BY 1, 2'):
    candidates[m].append((k, monster))
fixed = defaultdict(dict)
for group, m, cell in q('SELECT id, map_id, cell_id FROM fixed_monster_groups'):
    fixed[m][group] = cell, q('SELECT monster_id, min_grade, max_grade FROM fixed_monster_group_members '
                              'WHERE group_id = ? ORDER BY position', group)

star_fixed, unknown = defaultdict(list), Counter()
for row in dump('mobgroups_fix'):
    m, cell = int(row[0]), int(row[1])
    if m not in maps or m in IGNORED_FIXED_MAPS:
        continue
    members = []
    for part in filter(None, row[2].split(';')):
        monster, *bounds = (int(v) for v in part.split(','))
        low, high = min(bounds), max(bounds)
        if monster in names and levels[monster]:
            a, b = sorted((grade(monster, low), grade(monster, high)))
            members.append((monster, a, b))
        else:
            unknown[monster] += 1
    if members:
        star_fixed[m].append((cell, members))


def species_of(groups):
    found = groups.values() if isinstance(groups, dict) else groups
    return {member[0] for _, members in found for member in members}


sunk = [(group, nearest(m, position(m, cell), usable=holds_monsters)) for m, groups in fixed.items()
        for group, (cell, _) in groups.items() if m not in star_fixed or species_of(groups) == species_of(star_fixed[m])
        if not walkable(m, cell)]
next_group = 1000  # laisse de la place aux groupes ajoutés à la main dans une migration
replaced, new_groups, new_members = [], [], []
for m, groups in sorted(star_fixed.items()):
    if m in fixed and species_of(fixed[m]) == species_of(groups):
        continue
    if m in fixed:
        replaced.append(m)
    taken = {c for (t, c) in everything if t == m}
    for cell, members in groups:
        if not holds_monsters(m, cell) or cell in taken:
            cell = nearest(m, position(m, cell), taken, holds_monsters)
        taken.add(cell)
        new_groups.append((next_group, m, cell))
        new_members += [(next_group, k, *member) for k, member in enumerate(members)]
        next_group += 1
quiet = sorted(m for m in {g[1] for g in new_groups} if spawns.get(m) and m in rooms)
print('salles remplacées', len(replaced), 'groupes', len(new_groups), 'inconnus', unknown, 'spawn coupé', quiet)

new_spawns, new_candidates, species_added = [], [], Counter()
for row in dump('maps'):
    m = int(row[0])
    if m not in maps:
        continue
    found = []
    for part in row[7].strip('|').split('|'):
        monster, _, level = part.partition(',')
        if monster.isdigit() and int(monster) in names and int(monster) not in archmonsters and levels[int(monster)]:
            found.append((int(monster), grade(int(monster), int(level))))
    found = list(dict.fromkeys(found))
    if not found:
        continue
    if m not in spawns:
        if m in fixed or m in star_fixed:
            continue
        count, size, most = int(row[10]), int(row[12]), int(row[13])
        new_spawns.append((m, count if count > 0 else DEFAULT_GROUPS, size if size > 0 else most if most > 0 else DEFAULT_SIZE))
        rows = found
    else:
        present = {monster for _, monster in candidates[m]}
        rows = [f for f in found if f[0] not in present]
        species_added.update(names[monster] for monster in {f[0] for f in rows})
    start = max((k for k, _ in candidates[m]), default=-1) + 1
    new_candidates += [(m, start + k, *f) for k, f in enumerate(rows)]
print('cartes peuplées', len(new_spawns), 'lignes', len(new_candidates), 'cartes complétées',
      len({c[0] for c in new_candidates} - {s[0] for s in new_spawns}))

# ---------------------------------------------------------------- salles et placements
known_rooms = {r[0] for r in q('SELECT map_id FROM dungeon_rooms')}
new_rooms = []
for row in dump('endfight_action'):
    m = int(row[0])
    if m in known_rooms or m not in maps or row[1] != '4':
        continue
    target, cell = (int(v) for v in row[3].split(','))
    if target != m and target in maps:
        new_rooms.append((m, 0, target, cell if walkable(target, cell) else nearest(target, position(target, cell))))
print('salles', new_rooms)

have_places = {r[0] for r in q('SELECT map_id FROM map_fight_places')}
fighting = {m for m, n in spawns.items() if n} | set(fixed) | set(star_fixed) | {s[0] for s in new_spawns}
new_places = []
for row in dump('maps'):
    m = int(row[0])
    if m not in fighting or m in have_places:
        continue
    teams = []
    for team in (row[4].split('|') + [''])[:2]:
        cells = [BASE64[team[k]] * 64 + BASE64[team[k + 1]] for k in range(0, len(team) - 1, 2)]
        teams.append(list(dict.fromkeys(c for c in cells if walkable(m, c))))
    if min(map(len, teams)) >= 3 and not set(teams[0]) & set(teams[1]):
        new_places.append((m, *(','.join(map(str, team)) for team in teams)))
print('placements', len(new_places), 'sans', len(fighting - have_places - {p[0] for p in new_places}))

sql = ["""-- Cartes complétées (EMU129-165) avec la base publique StarLoco : passages, monstres, groupes des salles de donjon et
-- cellules de placement en combat. Généré par tools/generate_map_completion_migration.py.
-- Une ligne déjà ajoutée en jeu par une commande de maître du jeu reste telle quelle (ON CONFLICT DO NOTHING).

-- Passages entre des cartes déjà en base. Ceux qui entrent dans une salle de donjon par-derrière sont écartés."""]
sql += insert('map_exits', 'map_id, cell_id, target_map_id, target_cell_id',
              [(*k, *t) for k, t in sorted({**exits, **new_gated}.items())])
sql.append('\n-- Soleils de changement de carte connus du client seul : la carte voisine se déduit du bord où ils sont.')
sql += insert('map_exits', 'map_id, cell_id, target_map_id, target_cell_id', [(*k, *t) for k, t in sorted(derived.items())])
sql.append("\n-- Passages qui faisaient arriver sur une cellule où l'on ne peut pas marcher.")
sql += [f'UPDATE map_exits SET target_cell_id = {new} WHERE map_id = {m} AND cell_id = {c} AND target_cell_id = {old};'
        for (m, c), (old, new) in sorted(moved.items())]
sql.append("""
-- Passage qui demande des objets : portés sur soi (consumed = 0) ou pris au passage (consumed = 1), comme les noix de
-- Kokoko sur l'île de Moon.
CREATE TABLE map_exit_items (
    map_id           INTEGER NOT NULL,
    cell_id          INTEGER NOT NULL,
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),
    quantity         INTEGER NOT NULL CHECK (quantity > 0),
    consumed         INTEGER NOT NULL CHECK (consumed IN (0, 1)),
    PRIMARY KEY (map_id, cell_id, item_template_id)
);
""")
sql += insert('map_exit_items', 'map_id, cell_id, item_template_id, quantity, consumed', gate_rows, False)
sql.append('\n-- Cartes sans monstres')
sql += insert('map_monster_spawns', 'map_id, group_count, max_group_size', sorted(new_spawns))
sql.append('\n-- Monstres de ces cartes, et espèces absentes des autres')
sql.append("""-- (table de passage : une carte dont un maître du jeu a retiré les monstres reste vide)
CREATE TABLE added_candidates (map_id INTEGER NOT NULL, position INTEGER NOT NULL, monster_id INTEGER NOT NULL,
                               grade INTEGER NOT NULL);""")
sql += insert('added_candidates', 'map_id, position, monster_id, grade', sorted(new_candidates), False)
sql.append("""INSERT INTO map_monster_candidates (map_id, position, monster_id, grade)
SELECT map_id, position, monster_id, grade FROM added_candidates
WHERE map_id IN (SELECT map_id FROM map_monster_spawns)
ON CONFLICT DO NOTHING;
DROP TABLE added_candidates;""")
sql.append("\n-- Salles de donjon qui avaient les monstres d'un autre donjon (Champs, Forgerons, Ensablé...)")
listed = ', '.join(map(str, replaced))
sql.append('DELETE FROM fixed_monster_group_members WHERE group_id IN (SELECT id FROM fixed_monster_groups WHERE map_id IN '
           f'({listed}));\nDELETE FROM fixed_monster_groups WHERE map_id IN ({listed});')
sql += insert('fixed_monster_groups', 'id, map_id, cell_id', new_groups, False)
sql += insert('fixed_monster_group_members', 'group_id, position, monster_id, min_grade, max_grade', new_members, False)
sql.append("\n-- Groupes posés sur un mur")
sql += [f'UPDATE fixed_monster_groups SET cell_id = {cell} WHERE id = {group};' for group, cell in sunk]
if quiet:
    sql.append(f"UPDATE map_monster_spawns SET group_count = 0 WHERE map_id IN ({', '.join(map(str, quiet))});")
sql.append('\n-- Salles suivantes manquantes')
sql += insert('dungeon_rooms', 'map_id, position, target_map_id, target_cell_id', new_rooms, False)
sql.append('\n-- Cellules de placement en combat')
sql += insert('map_fight_places', 'map_id, first_team, second_team', sorted(new_places))
open(f'{OUT}/V70__complete_maps.sql', 'w', encoding='utf-8').write('\n'.join(sql) + '\n')

# ---------------------------------------------------------------- monstres nouvellement placés
before = {r[0] for r in q('SELECT monster_id FROM map_monster_candidates UNION '
                          'SELECT monster_id FROM fixed_monster_group_members')}
placed = {c[2] for c in new_candidates} | {m[2] for m in new_members}
fresh = sorted(placed - before)
print('monstres nouveaux', len(fresh), [names[m].strip() for m in fresh])
STATS = ('strength', 'wisdom', 'intelligence', 'chance', 'agility')
UNSET, GENERIC, EMPTY_LEVEL = 9999, (80, 0, 80, 80, 0), 20
sql, kept = [], []
for m in fresh:
    grades = q(f"SELECT grade, level, life, action_points, movement_points, initiative, {', '.join(STATS)} "
               'FROM monster_grades WHERE monster_id = ? ORDER BY grade', m)
    row = star[m]
    parts = [[int(n) for n in re.findall(r'\d+', part)][:5] for part in row[6].split('|') if part.strip()]
    bonus = [int(v) for v in row[7].split(';')][:3]
    usable = parts and all(len(part) == 5 for part in parts) and tuple(parts[0]) != GENERIC \
        and (any(map(any, parts)) or any(bonus) or grades[-1][1] < EMPTY_LEVEL)
    if not usable:
        kept.append(names[m].strip())
    starts = [int(v) if v.strip().isdigit() else 0 for v in row[11].split('|')]
    lives = [int(v) if v.strip().isdigit() else 0 for v in row[9].split('|')][:len(grades)]
    lives += [lives[-1]] * (len(grades) - len(lives))
    points = [tuple(map(int, p.split(';'))) for p in row[10].split('|') if re.fullmatch(r'\d+;\d+', p)]
    for k, old in enumerate(grades):
        changes = []
        if min(lives) > 0 and max(lives) >= 10 and lives[k] != old[2]:
            changes.append(f'life = {lives[k]}')
        if old[3:5] == (1, 1):
            # StarLoco laisse aussi 1 PA et 1 PM à trois monstres : ils prennent les points les plus courants.
            action, movement = points[k] if k < len(points) and points[k][0] > 1 else (6, 3)
            changes.append(f'action_points = {action}, movement_points = {movement}')
        if usable:
            part = parts[min(k, len(parts) - 1)]
            if UNSET in part:
                top = max(v for v in part if v < 999)
                part = [top if v >= 999 else v for v in part]
            start = starts[min(k, len(starts) - 1)]
            if start != old[5]:
                changes.append(f'initiative = {start}')
            changes += [f'{n} = {v}' for n, v, was in zip(STATS, part, old[6:]) if v != was]
            changes += [f'{n} = {v}' for n, v in zip(('damage', 'damage_percent', 'heals'), bonus) if v]
        if changes:
            sql.append(f"UPDATE monster_grades SET {', '.join(changes)} WHERE monster_id = {m} AND grade = {old[0]};")
print('caractéristiques gardées', kept)

spell_levels, spells = set(q('SELECT spell_id, grade FROM spell_levels')), []
for m in fresh:
    if q('SELECT 1 FROM monster_grade_spells WHERE monster_id = ? LIMIT 1', m):
        continue
    for (number,), text in zip(q('SELECT grade FROM monster_grades WHERE monster_id = ? ORDER BY grade', m), star[m][8].split('|')):
        known_spells = dict.fromkeys(int(s) for s, l in re.findall(r'(\d+)@(\d+)', text) if (int(s), int(l)) in spell_levels)
        wanted = {int(s): int(l) for s, l in re.findall(r'(\d+)@(\d+)', text)}
        spells += [(m, number, k, s, wanted[s]) for k, s in enumerate(known_spells)]
if spells:
    sql.append("\n-- Sorts des monstres qui n'en avaient aucun")
    sql += insert('monster_grade_spells', 'monster_id, grade, position, spell_id, spell_level', spells, False)
print('sans sort', [names[m] for m in fresh if not q('SELECT 1 FROM monster_grade_spells WHERE monster_id = ?', m)
                   and m not in {s[0] for s in spells}])

QUEST_ITEM, OCHRE = 24, 7754
types = dict(q('SELECT id, type_id FROM item_templates'))
have = {(m, i) for m, i in q("SELECT monster_id, item_template_id FROM monster_drops WHERE availability = 'PERMANENT'")}
drops = []
for r in dump('drops'):
    m, i, percent = int(r[1]), int(r[3]), float(r[8])
    if m in fresh and i in types and r[10] in ('-1', '-2') and percent > 0 and types[i] != QUEST_ITEM and i != OCHRE \
            and (m, i) not in have:
        drops.append((m, i, f'{percent:g}', int(r[9]), 1))
drops = [(m, i, float(p), t, n) for m, i, p, t, n in drops]
print('butin', len(drops))
sql.append("\n-- Le butin « tous les équipements » (V68 et V69) dépend des monstres présents sur les cartes : il est recalculé.\n"
           "DELETE FROM monster_drops WHERE availability = 'ALL_ITEMS';")
sql.append('\n-- Butin de ces monstres')
sql += insert('monster_drops', 'monster_id, item_template_id, percent, threshold, max_per_fight', sorted(drops), False)
equipment = open(glob.glob(f'{OUT}/V68__*.sql')[0], encoding='utf-8').read()
others = open(glob.glob(f'{OUT}/V69__*.sql')[0], encoding='utf-8').read()
sql.append('\n-- Même calcul que V68\n' + equipment[equipment.index('-- Équipements concernés'):].rstrip())
sql.append('\n-- Même calcul que V69\n' + others.rstrip())
open(f'{OUT}/V71__complete_new_monsters.sql', 'w', encoding='utf-8').write(
    """-- Monstres placés pour la première fois par V70 (EMU129-165) : caractéristiques, points de vie, sorts et butin de
-- StarLoco, avec les règles de V61 et V62. Généré par tools/generate_map_completion_migration.py.
""" + '\n'.join(sql) + '\n')
