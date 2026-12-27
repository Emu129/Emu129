"""Capture d'âmes : les pierres, l'éternelle moisson d'Otomaï, et les quêtes qui demandaient déjà des âmes."""
from .script import (DONE, OFFER, STEP, come_back, discover, greet, greets_with, mingling, redirect, reply, reserve, say,
                     say_only, soul, soul_powers, step_gives, talk, uncapturable, visit)

# ---------------------------------------------------------------- les pierres
HAZARDOUS, COMMON, LUCKY, PERFECT = 25, 50, 75, 100
SMALL, MEDIUM, GREAT, HUGE, GIGA, SUBLIME = 50, 100, 150, 200, 500, 2000
for chance, stones in ((HAZARDOUS, (6987, 7004, 7005, 7006, 7336, 9474)), (COMMON, (7007, 7008, 7009, 7331, 7337, 9475)),
                       (LUCKY, (7332, 7333, 7334, 7335, 7338, 9476))):
    soul_powers.update({stone: (chance, power)
                        for stone, power in zip(stones, (SMALL, MEDIUM, GREAT, HUGE, GIGA, SUBLIME))})
SMALL_PERFECT, KRALAMOURE_STONE = 9686, 9718
for stone, power in ((SMALL_PERFECT, SMALL), (9687, MEDIUM), (9688, GREAT), (9689, HUGE), (9690, 1000),
                     (KRALAMOURE_STONE, SUBLIME)):
    soul_powers[stone] = (PERFECT, power)
DOPPLES = (160, 161, 162, 163, 164, 165, 166, 167, 168, 169, 455, 2691)
uncapturable.extend(DOPPLES + (246, 290, 865, 866, 1108, 2630))

# ---------------------------------------------------------------- 440 « Une collecte discutable. »
OTOMAI, ASSISTANT, CAPTURE_SPELL = 914, 1077, 413
HARVEST, LESSON, LOWEST_LEVEL = 439, 440, 50
AKWADALA_ENTRANCE, AKWADALA_EXIT = 8244, 8351
OFFER_HELP, ACCEPT, NOT_NOW, INTERESTED, NO_THANKS = 5340, 5367, 5343, 5345, 5344
say(4058, OFFER_HELP)
reply(OFFER_HELP, 5794, when=f'Qa!{HARVEST}&Qf!{HARVEST}')
redirect(5794, (f'PL<{LOWEST_LEVEL}', 6168), (f'SK!{CAPTURE_SPELL}&Qa={LESSON}', 6160), (f'SK!{CAPTURE_SPELL}', 6158))
say(6158, INTERESTED, NO_THANKS)
reply(INTERESTED, 6160, start=LESSON, compass=AKWADALA_ENTRANCE)
discover(2607, AKWADALA_EXIT)
discover(2609, AKWADALA_ENTRANCE)

# ---------------------------------------------------------------- 439 « L'éternelle moisson. »
FIRST_STEP, LAST_SOULS_STEP, KRALAMOURE_STEP, OCHRE_DOFUS = 847, 880, 881, 7754
FIRST_REQUEST, FIRST_DELIVERY = 6122, 5306
say(5794, ACCEPT, NOT_NOW)
# Chaque étape finie donne les pierres de la suivante ; celles de la première viennent avec la quête.
reply(ACCEPT, start=HARVEST, give=[(SMALL_PERFECT, 20)])
for rank, step in enumerate(range(FIRST_STEP, LAST_SOULS_STEP + 1)):
    say_only(FIRST_REQUEST + rank, FIRST_DELIVERY + rank)
    reply(FIRST_DELIVERY + rank, souls=ASSISTANT)
talk(ASSISTANT, HARVEST, steps={step: FIRST_REQUEST + rank
                                for rank, step in enumerate(range(FIRST_STEP, LAST_SOULS_STEP + 1))})
greets_with(ASSISTANT, 6167)
step_gives(LAST_SOULS_STEP, (KRALAMOURE_STONE, 1))
talk(OTOMAI, HARVEST, steps={KRALAMOURE_STEP: 6156}, done=6157)
say(6156, 3532, 3577)
visit(OTOMAI, 2608)
step_gives(KRALAMOURE_STEP, (OCHRE_DOFUS, 1))

# ---------------------------------------------------------------- les quêtes qui attendaient la capture
EMIA, HUNGRY_SUNFLOWER = 558, 799
soul(2952, EMIA, HUNGRY_SUNFLOWER)
say(2342, 6089)
reply(6089, 6710, souls=EMIA, when=f'Qa=112&SC={HUNGRY_SUNFLOWER}')

DIVAD, WELL_KEEPER, OTO, WELL_TUNNEL, AMBUSH = 684, 1097, 183, 12053, 3433
MASTER_VAMPIRE, DARK_BAKER, DARK_SMITH, DARK_MINER, CRUNCHER = 124, 153, 119, 118, 299
soul(2674, DIVAD, MASTER_VAMPIRE)
say(6302, 5540)
reply(5540, 6305, compass=WELL_TUNNEL, souls=DIVAD, when=f'Qa=445&(SC={MASTER_VAMPIRE}|Qo!2673)')
CORRUPTED_STONES, CORRUPTED_SOUL = (9953, 9954, 9955), 9956
BANDITS = ((2675, DARK_BAKER, 3), (2676, DARK_SMITH, 2), (2677, DARK_MINER, 2))
for objective, bandit, quantity in BANDITS:
    soul(objective, WELL_KEEPER, bandit, quantity)
reply(5550, complete=[2680], take=[(stone, 1) for stone in CORRUPTED_STONES], give=[(CORRUPTED_SOUL, 1)],
      unless=CORRUPTED_SOUL, souls=WELL_KEEPER,
      when='Qa=445&' + '&'.join(f'(SC={bandit},{quantity}|Qo={objective})' for objective, bandit, quantity in BANDITS))

soul(2704, OTO, CRUNCHER)
say(6337, 5585, 5587)
reply(5585, 6339, compass=AMBUSH, souls=OTO, when=f'Qa=275&(SC={CRUNCHER}|Qo=2704)')

# ---------------------------------------------------------------- 471 « Dévotion. »
DEVOTION, DEVOTION_STEP, FIRST_TEMPLE_VISIT, FIRST_RETURN = 471, 996, 3202, 3214
INVITATION, WAY_TO_TEMPLE, WELCOME_BACK, USUAL_TALK = 7142, 7143, 7144, 4047
GO_TO_TEMPLE, LATER = 7225, 7226
# Par classe : le mentor, son temple, et ce que dit le mentor à qui remet la visite à plus tard.
MENTORS = ((471, 1554, 2257), (497, 1546, 2221), (481, 1470, 1935), (476, 6926, 1978), (473, 1469, 2199),
           (495, 1544, WAY_TO_TEMPLE), (479, 6928, 1942), (494, 1549, 2028), (483, 1558, 2083), (496, 1466, 2064),
           (609, 6949, WAY_TO_TEMPLE), (630, 8490, 2525))
for breed, (mentor, temple, _) in enumerate(MENTORS, 1):
    mingling.add(mentor)
    discover(FIRST_TEMPLE_VISIT + breed - 1, temple)
    come_back(mentor, FIRST_RETURN + breed - 1)
    reserve(FIRST_TEMPLE_VISIT + breed - 1, breed)
    reserve(FIRST_RETURN + breed - 1, breed)
    greet(mentor, DEVOTION, DONE, 'VISITED', WELCOME_BACK, breed_id=breed, finished_quest_id=DEVOTION)
    greet(mentor, DEVOTION, STEP, 'ONGOING', WAY_TO_TEMPLE, breed_id=breed, step_id=DEVOTION_STEP)
    greet(mentor, DEVOTION, OFFER, 'AVAILABLE', INVITATION, breed_id=breed)
reply(GO_TO_TEMPLE, WAY_TO_TEMPLE, start=DEVOTION)
# Question jamais posée : chaque classe est renvoyée vers les paroles habituelles de son mentor.
reply(LATER, USUAL_TALK)
redirect(USUAL_TALK, *((f'PG={breed}', words) for breed, (_, _, words) in enumerate(MENTORS, 1)))
