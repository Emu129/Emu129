"""Dopeuls des temples : un combat par jour contre celui de chaque classe, ses doplons, et ce qu'ils achètent."""
from .script import (come_back, currency, defeat, grades, redirect, repeats_after, reply, say, say_only, state, step_gives,
                     step_rewards, talk)

# classe : (maître, son accueil, réponse « S'entraîner », monstre, quête, étape, victoire, retour, doplon, victoire de 470)
TEMPLES = {
    'feca': (433, 1769, 6407, 160, 469, 992, 3180, 3181, 10306, 3196),
    'osamodas': (436, 1766, 1485, 161, 461, 984, 3164, 3165, 10308, 3192),
    'enutrof': (440, 1764, 2264, 162, 464, 987, 3170, 3171, 10305, 3189),
    'sram': (441, 1773, 1575, 163, 467, 990, 3176, 3177, 10312, 3199),
    'xelor': (437, 1758, 1415, 164, 468, 991, 3178, 3179, 10313, 3198),
    'ecaflip': (438, 1772, 1515, 165, 459, 982, 3160, 3161, 10303, 3190),
    'eniripsa': (435, 1768, 6747, 166, 462, 985, 3166, 3167, 10304, 3193),
    'iop': (434, 1771, 1559, 167, 460, 983, 3162, 3163, 10307, 3191),
    'cra': (439, 1767, 1509, 168, 458, 979, 3147, 3148, 10302, 3197),
    'sadida': (442, 1770, 1581, 169, 465, 988, 3172, 3173, 10311, 3195),
    'sacrieur': (443, 1799, 1520, 455, 463, 986, 3168, 3169, 10310, 3194),
    'pandawa': (672, 6963, 6429, 2691, 466, 989, 3174, 3175, 10309, 3188),
}
TOUR, TOUR_STEP, TOUR_REPORT = 470, 995, 3200
LOWEST_LEVEL, HOURS_BETWEEN_FIGHTS = 9, 23
TOO_YOUNG, TIRED, REWARDED, ABOUT, TOUR_OFFER, TOUR_DONE = 1784, 1834, 7106, 205, 7136, 7135
ASK_ABOUT, ASK_TOUR, START_TOUR, REFUSE_TOUR, CLAIM = 1419, 6772, 6770, 6771, 5378
ASK_TRADE, TRADE, ASK_SCROLLS, NOTHING, TOO_POOR = 6697, 7108, 7355, 6768, 7519

# ---------------------------------------------------------------- un adversaire tous les vingt niveaux
ACTION_POINTS, MOVEMENT_POINTS = (6, 6, 7, 7, 9, 9, 10, 10, 10, 12), (3, 3, 4, 4, 4, 5, 5, 5, 5, 5)
EXPERIENCE = (1000, 3500, 10000, 20000, 27500, 32500, 42500, 50000, 55000, 67500)
DODGES = (14, 29, 43, 58, 72, 87, 101, 116, 130, 145)
STRENGTHS = ('strength', 'wisdom', 'intelligence', 'chance', 'agility')
RESISTANCES = ('resist_neutral', 'resist_earth', 'resist_fire', 'resist_water', 'resist_air')


def grade(rank):
    return {'level': 20 * rank, 'life': 320 * rank, 'action_points': ACTION_POINTS[rank - 1],
            'movement_points': MOVEMENT_POINTS[rank - 1], 'initiative': 320 * rank, 'experience': EXPERIENCE[rank - 1],
            **{name: 80 * rank for name in STRENGTHS}, **{name: 2 * rank for name in RESISTANCES},
            'dodge_action_points': DODGES[rank - 1], 'dodge_movement_points': DODGES[rank - 1],
            'damage': 0, 'damage_percent': 0, 'heals': 0}


# ---------------------------------------------------------------- le combat du jour
FROM_LEVELS = (1, 20, 40, 60, 80, 100, 120, 140, 160, 180)
FIGHT_EXPERIENCE = (1300, 8000, 18000, 30000, 45000, 60000, 85000, 130000, 170000, 185000)
TOUR_EXPERIENCE = (3000, 25000, 50000, 75000, 125000, 300000, 300000, 500000, 750000, 1000000)
ALL_BEATEN = '&'.join(f'Qo={temple[-1]}' for temple in TEMPLES.values())
for master, greeting, train, monster, quest, step, victory, report, doploon, tour_victory in TEMPLES.values():
    grades(monster, *map(grade, range(1, 11)))
    redirect(greeting, (f'PL<{LOWEST_LEVEL}', TOO_YOUNG))
    say_only(greeting, train, ASK_TRADE, ASK_TOUR, ASK_ABOUT)
    reply(train, start=quest, matching=monster)
    defeat(victory, monster)
    come_back(master, report)
    talk(master, quest, done=REWARDED, finished=TIRED)
    repeats_after(quest, HOURS_BETWEEN_FIGHTS)
    step_gives(step, (doploon, 1))
    step_rewards(step, *((level, experience, 100 * rank) for rank, (level, experience)
                         in enumerate(zip(FROM_LEVELS, FIGHT_EXPERIENCE), 1)))
    defeat(tour_victory, monster)
    state(master, TOUR, TOUR_STEP, (ALL_BEATEN, TOUR_DONE))
    currency(master, doploon)

say_only(TIRED, ASK_TRADE, ASK_TOUR)
reply(ASK_ABOUT, ABOUT)
reply(ASK_TOUR, TOUR_OFFER, when=f'Qa!{TOUR}')
reply(START_TOUR, start=TOUR)
reply(REFUSE_TOUR)
say(TOUR_DONE, CLAIM)
reply(CLAIM, complete=[TOUR_REPORT])
repeats_after(TOUR, 0)
step_rewards(TOUR_STEP, *((level, experience, 0) for level, experience in zip(FROM_LEVELS, TOUR_EXPERIENCE)))

# ---------------------------------------------------------------- l'échange des doplons
# taille : (réponse, question suivante, première réponse de caractéristique, première question de prix, doplons du temple,
# doplons de chacun des temples, parchemins reçus)
SIZES = ((7356, 7511, 7360, 7520, 7, 1, 2), (7357, 7512, 7371, 7532, 14, 2, 1),
         (7358, 7513, 7379, 7526, 28, 4, 1), (7359, 7514, 7387, 7538, 70, 10, 1))
FIRST_PRICE, FIRST_PAYMENT = 7520, 7395
# agilité, intelligence, chance, force, sagesse, vitalité : l'ordre des réponses du client
SCROLLS = ((798, 686, 809, 683, 802, 806), (799, 815, 811, 795, 803, 807),
           (800, 816, 812, 796, 804, 808), (801, 817, 814, 797, 805, 810))
ALL_DOPLOONS = [temple[-2] for temple in TEMPLES.values()]
say_only(TRADE, ASK_SCROLLS, NOTHING)
reply(ASK_TRADE, TRADE)
for (size, stats, first_stat, first_price, own, each, count), scrolls in zip(SIZES, SCROLLS):
    reply(size, stats)
    say_only(stats, *range(first_stat, first_stat + len(scrolls)))
    for rank, scroll in enumerate(scrolls):
        price = first_price + rank
        from_each = FIRST_PAYMENT + 2 * (price - FIRST_PRICE)
        reply(first_stat + rank, price)
        say_only(price, from_each, from_each + 1)
        reply(from_each, give=[(scroll, count)], take=[(doploon, each) for doploon in ALL_DOPLOONS], refused=TOO_POOR)
        reply(from_each + 1, give=[(scroll, count)], own=own, refused=TOO_POOR)
