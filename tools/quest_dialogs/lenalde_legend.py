"""
« Légende Lénalde » (106), entre « Pandala, son air pur... » et le Dark Vlad : le client en donne les étapes, les
objectifs et tous les dialogues, les guides son déroulement. https://wiki-dofus.eu/w/Legende,lenalde
"""
from .script import (OFFER, STEP, VISITED, by_dialog, defeat, discover, greet, mingling, reply, reserve, say, say_only,
                     state, talk, visit)

QUEST, DARK_VLAD_QUEST, ISLAND_STEP, TEMPLE_STEP = 106, 107, 175, 188
RONALD, WANALD, WALLY, LANSEUFT = 633, 640, 447, 88
WABBIT_SHORE, MALEFIC_DOPPLE, ROUTE_BOOK = 818, 505, 7179
LABYRINTH = (624, 175)
FOUGHT, MET_WALLY, SENT_TO_LABYRINTH = 398, 399, 400

# (maître du temple, sa question, dresseur de Dopeuls, sa question), dans l'ordre des classes et des objectifs
TEMPLES = ((79, 2586, 433, 2791), (42, 2588, 436, 2792), (41, 2589, 440, 2793), (45, 2590, 441, 2794),
           (37, 2591, 437, 2795), (40, 2592, 438, 2790), (46, 2593, 435, 2796), (38, 2594, 434, 2797),
           (47, 2595, 439, 2798), (43, 2596, 442, 2799), (384, 2597, 443, 2800), (644, 2598, 672, 2749))
FIRST_TEMPLE, FIRST_DOUBT, FIRST_ANSWER = 386, 2329, 2720
AFFIRM, TAKE_THE_TEST, START_THE_FIGHT = 2412, 2370, 2397

# ---------------------------------------------------------------- Ronald envoie sur l'île des Wabbits
mingling.add(RONALD)
greet(RONALD, QUEST, OFFER, 'AVAILABLE', 2560, finished_quest_id=100)
talk(RONALD, QUEST, steps={ISLAND_STEP: 2561, TEMPLE_STEP: 2561})
say_only(2560, 2197)
reply(2197, 2561)
say_only(2561, 2203)
reply(2203, start=QUEST, when=f'Qa!{QUEST}')

discover(363, WABBIT_SHORE)
talk(WANALD, QUEST, visit={ISLAND_STEP: 2562, TEMPLE_STEP: 2562}, steps={ISLAND_STEP: 2562, TEMPLE_STEP: 2562})
say_only(2562, 2198)
reply(2198, 2563)
say_only(2563, 2199)
reply(2199, 2564)
say_only(2564, 2200)
reply(2200)
say_only(2744, 2365, 2366)
reply(2365, 2745)
say_only(2745, 2363)
reply(2363, 2746)

# ---------------------------------------------------------------- le temple de sa classe
for rank, (master, advice, trainer, guess) in enumerate(TEMPLES):
    objective, breed, doubt = FIRST_TEMPLE + rank, rank + 1, FIRST_DOUBT + 2 * rank
    visit(master, objective)
    reserve(objective, breed)
    for situation, order in (('VISITED', VISITED), ('ONGOING', STEP)):
        greet(master, QUEST, order, situation, advice, step_id=TEMPLE_STEP, breed_id=breed)
    say_only(advice, doubt)
    reply(doubt, FIRST_ANSWER + rank)
    say_only(FIRST_ANSWER + rank, doubt + 1)
    reply(doubt + 1)
    state(trainer, QUEST, TEMPLE_STEP, (f'Qo={objective}&Qo!{FOUGHT}', guess))
    say_only(guess, AFFIRM)
reply(AFFIRM, 2750)
say_only(2750, TAKE_THE_TEST)
reply(TAKE_THE_TEST, 2777)
say_only(2777, START_THE_FIGHT)
reply(START_THE_FIGHT, fight=((MALEFIC_DOPPLE, 1),))
defeat(FOUGHT, MALEFIC_DOPPLE)

# ---------------------------------------------------------------- la route de la forêt maléfique
by_dialog(MET_WALLY, SENT_TO_LABYRINTH)
mingling.add(WALLY)
state(WALLY, QUEST, TEMPLE_STEP, (f'Qo!{MET_WALLY}', 2733))
say_only(2733, 2355)
reply(2355, 2734)
say_only(2734, 2356)
reply(2356, 2735)
say_only(2735, 2357)
reply(2357, complete=(MET_WALLY,), give=((ROUTE_BOOK, 1),))

say(243, 2408)
reply(2408, 2776, when=f'Qa={QUEST}&Qo={FOUGHT}&Qo={MET_WALLY}')
say_only(2776, 2393)
reply(2393, complete=(SENT_TO_LABYRINTH,), start=DARK_VLAD_QUEST, go=LABYRINTH)
