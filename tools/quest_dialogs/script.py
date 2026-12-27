"""Vocabulaire des scripts de quête : chaque fonction note ce que le générateur écrira dans la migration."""
from collections import defaultdict

greetings = defaultdict(list)   # PNJ : [(rang, quête, situation, question, conditions)]
answers = {}                    # question : (réponses ajoutées, remplacent les anciennes ou non)
effects = {}                    # réponse : effets
placements = []                 # (carte, cellule ou vide, PNJ, orientation)
objective_maps = defaultdict(list)
objective_changes = {}          # objectif : colonnes changées
step_items = defaultdict(list)  # étape : objets donnés en plus par sa récompense
barters = []  # (PNJ, objet, nombre, objets demandés)
withdrawals = []  # (PNJ, carte)
guardians = []  # (carte, cellule ou vide, monstre)
drops = []                      # (monstre, objet, quête en cours ou vide, chances sur 100)
sales = []
new_quests, new_steps, new_objectives = [], [], []
answer_conditions = {}          # réponse : condition pour la proposer
redirects = {}                  # question : [(condition, question posée à la place)]
city_levels = {}                # quête : (camp, niveau d'alignement qu'elle donne)
step_kamas = {}                 # étape : kamas de sa récompense
final_steps = []                # étapes qui terminent leur quête, même si d'autres suivent
new_npcs = []                   # (numéro, nom, dessin, sexe, question d'accueil)
base_questions = {}             # PNJ : question d'accueil hors quête, à la place de l'ancienne
trials = {}                     # quête : spécialisation d'alignement gagnée en la terminant
open_recipes = []               # (compétence, objet, {ingrédient: quantité})
recipes = []                    # (compétence de métier, objet, {ingrédient: quantité})
new_items = []                  # objets que le client connaît et que la base n'a pas
client_quests = []              # (quête, {étape: objectifs}), dont le client donne les noms et les récompenses
repeats = {}                    # quête : heures à attendre, une fois finie, pour la refaire
quest_jobs = {}                 # quête : métier qu'il faut exercer pour qu'on la propose
level_rewards = {}              # étape : [(niveau minimum, expérience, kamas)]
currencies = {}                 # PNJ : objet qui lui sert de monnaie
graded = {}                     # monstre : [caractéristiques de chaque grade]
breed_spells = {}               # réponse : {classe: sort appris}
# Objets demandés que la boutique vendait : aucun joueur ne peut encore se les procurer.
shop_items = set()
mingling = set()                # PNJ dont les nouveaux accueils se glissent parmi les anciens
soul_powers = {}                # pierre d'âme vide : (chances sur 100, puissance)
uncapturable = []               # monstres dont l'âme ne se capture pas
fighters = []                   # (monstre, points de vie par niveau)
PLAIN = {'then': None, 'start': None, 'complete': (), 'give': (), 'take': (), 'kamas': 0, 'earn': 0, 'unless': None,
         'refused': None, 'fight': (), 'go': None, 'raise_to': None, 'move_to': None, 'compass': None, 'leave_order': False,
         'own': 0, 'matching': None, 'souls': None, 'service': None, 'look': None}
CRAFTED = ('SELECT item_template_id FROM skills WHERE item_template_id IS NOT NULL UNION '
           'SELECT item_template_id FROM skill_recipes')

DONE, VISITED, STEP, OFFER, ONGOING, FINISHED = range(6)
GREETING_CONDITIONS = ('step_id', 'breed_id', 'min_level', 'item_template_id', 'map_id', 'finished_quest_id', 'expression')


def greet(npc, quest, rank, situation, question, **conditions):
    greetings[npc].append((rank, quest, situation, question, conditions))


def state(npc, quest, step, *cases):
    """Selon les objectifs déjà remplis de cette étape : [(condition, question)], la première remplie l'emporte."""
    for expression, question in cases:
        greet(npc, quest, VISITED, 'ONGOING', question, step_id=step, expression=expression)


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
          fight=(), go=None, raise_to=None, move_to=None, compass=None, leave_order=False, own=0,
          matching=None, souls=None, service=None, look=None, when=None):
    """
    Effets d'une réponse, qui ferme le dialogue sauf si une question la suit (then).

    give, take : [(objet, quantité)], take acceptant un niveau à partir duquel l'objet est demandé ; kamas : prix ; earn : kamas donnés ; unless : objet qui, déjà porté, la fait
    refuser ; refused : question posée à qui ne peut pas payer ; fight : [(monstre, grade)] ; go : (carte, cellule) ;
    start : une quête, ou plusieurs dont la première jamais commencée commence ; raise_to : (camp, niveau d'alignement) ;
    leave_order : vrai pour quitter son ordre ;
    own : nombre de pièces à payer dans la monnaie du PNJ ; matching : monstre à combattre, au niveau du joueur ;
    service : ce que le PNJ rend possible (FORGET_SPELL, RESET_CHARACTERISTICS…) ;
    look : apparence que prend le joueur ;
    souls : PNJ à qui l'on donne les pierres d'âme que ses quêtes demandent ;
    move_to : étape où passe la quête en cours ; compass : carte montrée à la boussole ; when : condition pour la
    proposer
    """
    if answer in effects:
        raise SystemExit(f'réponse {answer} décrite deux fois')
    effects[answer] = {'then': then, 'start': start, 'complete': tuple(complete), 'give': tuple(give),
                       'take': tuple(take), 'kamas': kamas, 'earn': earn, 'unless': unless, 'refused': refused,
                       'fight': tuple(fight), 'go': go, 'raise_to': raise_to, 'move_to': move_to, 'compass': compass,
                       'leave_order': leave_order, 'own': own, 'matching': matching, 'souls': souls,
                       'service': service, 'look': look}
    if when:
        answer_conditions[answer] = when


def place(npc, map_id, cell=None, orientation=1):
    placements.append((map_id, cell, npc, orientation))


def withdraw(npc, map_id):
    """Le PNJ n'est plus sur cette carte."""
    withdrawals.append((npc, map_id))


def guard(map_id, monster, cell=None):
    """Le monstre attend toujours sur cette carte."""
    guardians.append((map_id, cell, monster))


def npc(npc_id, name, gfx, gender=0, greeting=None):
    """PNJ que le client nomme mais dont la base n'a pas l'allure."""
    new_npcs.append((npc_id, name, gfx, gender, greeting))


def greets_with(npc_id, question):
    """Ce que dit le PNJ à qui n'a aucune quête à voir avec lui."""
    base_questions[npc_id] = question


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


def show_items(objective, npc_id, item_id, quantity=1):
    """Objets que le PNJ veut voir quand on l'aborde, et que le joueur garde."""
    objective_changes[objective] = {'type': 2, 'npc_template_id': npc_id, 'item_template_id': item_id,
                                    'quantity': quantity}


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


def barter(npc, item, cost, quantity=1):
    """Ce que le PNJ échange contre ces objets : cost = [(objet, quantité)]."""
    barters.append((npc, item, quantity, tuple(cost)))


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


def client_quest(quest_id, **steps):
    """
    Quête absente de la base, dont les textes du client donnent les noms et les récompenses : _étape=(objectifs…). Ses
    objectifs attendent une réponse, tant qu'on ne dit pas autrement comment les remplir.
    """
    client_quests.append((quest_id, {int(step[1:]): objectives for step, objectives in steps.items()}))


def item(*item_ids):
    """Objets que la base n'a pas : le client en donne le nom, le type et le poids."""
    new_items.extend(item_ids)


def recipe(skill, item_id, ingredients):
    """Recette de métier."""
    recipes.append((skill, item_id, ingredients))


def find(objective, item_id, *maps, quantity=1, leaving=None):
    """
    L'objectif est rempli en arrivant sur l'une de ces cartes, où l'on trouve l'objet. leaving : objet qu'il faut porter
    pour le trouver, une clef par exemple, et que l'on y laisse.
    """
    objective_changes[objective] = {'type': 4, 'found_item_id': item_id, 'quantity': quantity}
    if leaving:
        objective_changes[objective]['item_template_id'] = leaving
    objective_maps[objective] += maps


def fighter(life, *monsters):
    """Monstres de quête que la base laisse sans force ni sort : points de vie par niveau."""
    fighters.extend((monster, life) for monster in monsters)


def defeat(objective, monster, quantity=1):
    """L'objectif est rempli en battant ce monstre dans un même combat."""
    objective_changes[objective] = {'type': 6, 'monster_id': monster, 'quantity': quantity}


def lose(objective, monster):
    """L'objectif est rempli en se laissant battre par ce monstre."""
    objective_changes[objective] = {'type': 0, 'monster_id': monster, 'to_lose': 1}


def bring(objective, npc_id, item, quantity=1):
    """Objets que le PNJ prend dès qu'on l'aborde."""
    objective_changes[objective] = {'type': 3, 'npc_template_id': npc_id, 'item_template_id': item,
                                    'quantity': quantity}


def soul(objective, npc_id, monster, quantity=1):
    """Âmes à rapporter au PNJ dans des pierres, par une réponse qui les lui donne (souls)."""
    objective_changes[objective] = {'type': 12, 'npc_template_id': npc_id, 'monster_id': monster, 'quantity': quantity}


def reserve(objective, breed):
    """L'objectif ne concerne que cette classe."""
    objective_changes.setdefault(objective, {})['breed_id'] = breed


def escort(objective, item, *maps):
    """L'objectif est rempli en arrivant sur l'une de ces cartes avec l'objet, que le joueur garde."""
    objective_changes[objective] = {'type': 10, 'item_template_id': item, 'quantity': 1}
    objective_maps[objective] += maps


def defeat_there(objective, monster, quantity, *maps):
    """Comme defeat, mais seuls comptent les combats livrés sur ces cartes."""
    defeat(objective, monster, quantity)
    objective_maps[objective] += maps


def trial(quest_id, specialization):
    """Finir la quête donne cette place dans un ordre."""
    trials[quest_id] = specialization


def leave(objective, item, *maps, quantity=1):
    """L'objectif est rempli en laissant l'objet sur l'une de ces cartes."""
    objective_changes[objective] = {'type': 4, 'item_template_id': item, 'quantity': quantity}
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


def repeats_after(quest_id, hours):
    """La quête se refait, ce nombre d'heures après l'avoir finie."""
    repeats[quest_id] = hours


def asks_job(quest_id, job_id):
    """La quête ne se propose qu'à qui exerce ce métier."""
    quest_jobs[quest_id] = job_id


def step_rewards(step, *shares):
    """Récompense qui dépend du niveau du joueur : [(niveau minimum, expérience, kamas)]."""
    level_rewards[step] = shares


def currency(npc_id, item_id):
    """Objet qui sert de monnaie à ce PNJ."""
    currencies[npc_id] = item_id


def grades(monster, *rows):
    """Grades d'un monstre, à la place des siens : [{colonne: valeur}] ; les nouveaux reprennent les sorts du dernier."""
    graded[monster] = rows
