"""Vocabulaire des scripts de quête : chaque fonction note ce que le générateur écrira dans la migration."""
from collections import defaultdict

greetings = defaultdict(list)   # PNJ : [(rang, quête, situation, question, conditions)]
answers = {}                    # question : (réponses ajoutées, remplacent les anciennes ou non)
effects = {}                    # réponse : effets
placements = []                 # (carte, cellule ou vide, PNJ, orientation)
objective_maps = defaultdict(list)
objective_changes = {}          # objectif : colonnes changées
step_items = defaultdict(list)  # étape : objets donnés en plus par sa récompense
drops = []                      # (monstre, objet, quête en cours)
sales = []
new_quests, new_steps, new_objectives = [], [], []
PLAIN = {'then': None, 'start': None, 'complete': (), 'give': (), 'take': (), 'kamas': 0, 'earn': 0, 'unless': None,
         'refused': None, 'fight': (), 'go': None}
CRAFTED = ('SELECT item_template_id FROM skills WHERE item_template_id IS NOT NULL UNION '
           'SELECT item_template_id FROM skill_recipes')

DONE, VISITED, STEP, OFFER, ONGOING, FINISHED = range(6)
GREETING_CONDITIONS = ('step_id', 'breed_id', 'min_level', 'item_template_id', 'map_id', 'finished_quest_id')


def greet(npc, quest, rank, situation, question, **conditions):
    greetings[npc].append((rank, quest, situation, question, conditions))


def talk(npc, quest, offer=None, steps=None, visit=None, done=None, finished=None, breed=None, level=None, after=None,
         carrying=None):
    """
    Ce que dit un PNJ selon où en est la quête.

    offer    : question posée à qui ne l'a pas commencée (breed, level, after : classe, niveau, quête terminée avant)
    steps    : {étape en cours: question}
    visit    : {étape où il en est après être venu: question}, quand l'abord du PNJ vient de remplir un objectif
    done     : question posée quand l'abord du PNJ vient de terminer la quête
    finished : question posée ensuite
    carrying : {objet porté: question} pendant la quête
    """
    if done:
        greet(npc, quest, DONE, 'VISITED', done, finished_quest_id=quest)
    for step, question in (visit or {}).items():
        greet(npc, quest, VISITED, 'VISITED', question, step_id=step)
    for (step, item), question in (carrying or {}).items():
        greet(npc, quest, STEP, 'ONGOING', question, step_id=step, item_template_id=item)
    for step, question in (steps or {}).items():
        greet(npc, quest, STEP, 'ONGOING', question, step_id=step)
    if offer:
        conditions = {'breed_id': breed, 'min_level': level, 'finished_quest_id': after}
        greet(npc, quest, OFFER, 'AVAILABLE', offer, **{name: value for name, value in conditions.items() if value})
    if finished:
        greet(npc, quest, FINISHED, 'FINISHED', finished)


def say(question, *replies):
    """Réponses ajoutées à celles que la question a déjà."""
    answers[question] = (replies, False)


def say_only(question, *replies):
    """Réponses de la question, à la place des anciennes."""
    answers[question] = (replies, True)


def reply(answer, then=None, start=None, complete=(), give=(), take=(), kamas=0, earn=0, unless=None, refused=None,
          fight=(), go=None):
    """
    Effets d'une réponse, qui ferme le dialogue sauf si une question la suit (then).

    give, take : [(objet, quantité)] ; kamas : prix ; earn : kamas donnés ; unless : objet qui, déjà porté, la fait
    refuser ; refused : question posée à qui ne peut pas payer ; fight : [(monstre, grade)] ; go : (carte, cellule)
    """
    if answer in effects:
        raise SystemExit(f'réponse {answer} décrite deux fois')
    effects[answer] = {'then': then, 'start': start, 'complete': tuple(complete), 'give': tuple(give),
                       'take': tuple(take), 'kamas': kamas, 'earn': earn, 'unless': unless, 'refused': refused,
                       'fight': tuple(fight), 'go': go}


def place(npc, map_id, cell=None, orientation=1):
    placements.append((map_id, cell, npc, orientation))


def discover(objective, *maps):
    """L'objectif est rempli en arrivant sur l'une de ces cartes."""
    objective_changes[objective] = {'type': 4}
    objective_maps[objective] += maps


def come_back(npc, *objectives):
    """Objectifs remplis en revenant voir le PNJ, une fois le reste de l'étape fait."""
    for objective in objectives:
        objective_changes[objective] = {'type': 9, 'npc_template_id': npc}


def visit(npc, *objectives):
    """Objectifs remplis en abordant le PNJ."""
    for objective in objectives:
        objective_changes[objective] = {'type': 1, 'npc_template_id': npc}


def show(*objectives):
    """Objets montrés au PNJ, que le joueur garde."""
    for objective in objectives:
        objective_changes[objective] = {'type': 2}


def by_dialog(*objectives):
    """Objectifs que seule une réponse remplit."""
    for objective in objectives:
        objective_changes[objective] = {'type': 0}


def step_gives(step, *items):
    step_items[step] += items


def sell(npc, *items):
    """Objets ajoutés à la boutique du PNJ."""
    sales.extend((npc, item) for item in items)


def drop(monster, item, quest):
    drops.append((monster, item, quest))


def quest(quest_id, name, *steps):
    """
    Quête absente de la base : steps = [(étape, nom, expérience, kamas, objectifs)], où un objectif est
    (numéro, type, PNJ, objet, monstre, nombre).
    """
    new_quests.append((quest_id, name))
    for rank, (step, title, experience, kamas, objectives) in enumerate(steps):
        new_steps.append((step, quest_id, rank, title, experience, kamas))
        for order, (objective, *columns, quantity) in enumerate(objectives):
            new_objectives.append((objective, step, order, *columns, quantity or 1))


def defeat(objective, monster, quantity=1):
    """L'objectif est rempli en battant ce monstre dans un même combat."""
    objective_changes[objective] = {'type': 6, 'monster_id': monster, 'quantity': quantity}
