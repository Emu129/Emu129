"""Vocabulaire des scripts de quête : chaque fonction note ce que le générateur écrira dans la migration."""
from collections import defaultdict

greetings = defaultdict(list)   # PNJ : [(rang, quête, situation, question, conditions)]
answers = {}                    # question : (réponses ajoutées, remplacent les anciennes ou non)
effects = {}                    # réponse : effets
placements = []                 # (carte, cellule ou vide, PNJ, orientation)
objective_maps = defaultdict(list)
objective_changes = {}          # objectif : colonnes changées
step_items = defaultdict(list)  # étape : objets donnés en plus par sa récompense
drops = []                      # (monstre, objet, quête en cours ou vide, chances sur 100)
sales = []
new_quests, new_steps, new_objectives = [], [], []
answer_conditions = {}          # réponse : condition pour la proposer
redirects = {}                  # question : [(condition, question posée à la place)]
city_levels = {}                # quête : (camp, niveau d'alignement qu'elle donne)
step_kamas = {}                 # étape : kamas de sa récompense
final_steps = []                # étapes qui terminent leur quête, même si d'autres suivent
open_recipes = []               # (compétence, objet, {ingrédient: quantité})
PLAIN = {'then': None, 'start': None, 'complete': (), 'give': (), 'take': (), 'kamas': 0, 'earn': 0, 'unless': None,
         'refused': None, 'fight': (), 'go': None, 'raise_to': None, 'move_to': None, 'compass': None}
CRAFTED = ('SELECT item_template_id FROM skills WHERE item_template_id IS NOT NULL UNION '
           'SELECT item_template_id FROM skill_recipes')

DONE, VISITED, STEP, OFFER, ONGOING, FINISHED = range(6)
GREETING_CONDITIONS = ('step_id', 'breed_id', 'min_level', 'item_template_id', 'map_id', 'finished_quest_id', 'expression')


def greet(npc, quest, rank, situation, question, **conditions):
    greetings[npc].append((rank, quest, situation, question, conditions))


def talk(npc, quest, offer=None, steps=None, visit=None, done=None, finished=None, breed=None, level=None, after=None,
         carrying=None, when=None):
    """
    Ce que dit un PNJ selon où en est la quête.

    offer    : question posée à qui ne l'a pas commencée (breed, level, after : classe, niveau, quête terminée avant)
    steps    : {étape en cours: question}
    visit    : {étape où il en est après être venu: question}, quand l'abord du PNJ vient de remplir un objectif
    done     : question posée quand l'abord du PNJ vient de terminer la quête
    finished : question posée ensuite
    carrying : {(étape, objet porté): question} pendant la quête
    when     : condition de l'offre et de la fin, écrite comme celles des objets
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
        conditions = {'breed_id': breed, 'min_level': level, 'finished_quest_id': after, 'expression': when}
        greet(npc, quest, OFFER, 'AVAILABLE', offer, **{name: value for name, value in conditions.items() if value})
    if finished:
        greet(npc, quest, FINISHED, 'FINISHED', finished, **({'expression': when} if when else {}))


def say(question, *replies):
    """Réponses ajoutées à celles que la question a déjà, dans la base comme dans les scripts."""
    known, only = answers.get(question, ((), False))
    answers[question] = (known + replies, only)


def say_only(question, *replies):
    """Réponses de la question, à la place des anciennes."""
    answers[question] = (replies, True)


def reply(answer, then=None, start=None, complete=(), give=(), take=(), kamas=0, earn=0, unless=None, refused=None,
          fight=(), go=None, raise_to=None, move_to=None, compass=None, when=None):
    """
    Effets d'une réponse, qui ferme le dialogue sauf si une question la suit (then).

    give, take : [(objet, quantité)] ; kamas : prix ; earn : kamas donnés ; unless : objet qui, déjà porté, la fait
    refuser ; refused : question posée à qui ne peut pas payer ; fight : [(monstre, grade)] ; go : (carte, cellule) ;
    start : une quête, ou plusieurs dont la première jamais commencée commence ; raise_to : (camp, niveau d'alignement) ;
    move_to : étape où passe la quête en cours ; compass : carte montrée à la boussole ; when : condition pour la
    proposer
    """
    if answer in effects:
        raise SystemExit(f'réponse {answer} décrite deux fois')
    effects[answer] = {'then': then, 'start': start, 'complete': tuple(complete), 'give': tuple(give),
                       'take': tuple(take), 'kamas': kamas, 'earn': earn, 'unless': unless, 'refused': refused,
                       'fight': tuple(fight), 'go': go, 'raise_to': raise_to, 'move_to': move_to, 'compass': compass}
    if when:
        answer_conditions[answer] = when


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


def drop(monster, item, quest=None, percent=100):
    """Butin du monstre, pendant la quête ; sans quête, pour tout le monde."""
    drops.append((monster, item, quest, percent))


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


def lose(objective, monster):
    """L'objectif est rempli en se laissant battre par ce monstre."""
    objective_changes[objective] = {'type': 0, 'monster_id': monster, 'to_lose': 1}


def leave(objective, item, *maps):
    """L'objectif est rempli en laissant l'objet sur l'une de ces cartes."""
    objective_changes[objective] = {'type': 4, 'item_template_id': item, 'quantity': 1}
    objective_maps[objective] += maps


def redirect(question, *targets):
    """Pose une autre question à qui remplit une condition : [(condition, question)]."""
    redirects[question] = targets


def city_quest(quest_id, alignment, level):
    """Finir la quête élève à ce niveau d'alignement qui sert ce camp."""
    city_levels[quest_id] = (alignment, level)


def ends_quest(*steps):
    final_steps.extend(steps)


def open_recipe(skill, item, ingredients):
    """Recette d'un atelier où tout le monde travaille, sans métier."""
    open_recipes.append((skill, item, ingredients))


def step_pays(step, kamas):
    step_kamas[step] = kamas
