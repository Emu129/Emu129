"""
Quêtes de Pandala, du Dark Vlad, de l'Horloge divine et de Wogew l'hewmite, absentes de la base : le client en donne les
noms, les étapes, les objectifs et les dialogues.
"""
from .script import (OFFER, STEP, VISITED, bring, client_quest, come_back, defeat, defeat_there, discover, escort, fighter,
                     grades, greet, greets_with, guard, leave, npc, place, repeats_after, reply, say_only, state, step_gives,
                     talk, visit)

PANDAWA = 12
MASTER_OF_WATER, MASTER_OF_EARTH, MASTER_OF_AIR = 634, 641, 642
LENALD = 633

# --- 98 « Pandala: ses Villages... » : le maître d'Akwadala envoie porter des bambous pour celui de Terrdala
BAMBOO, TRAINING_SHIELD = 7013, 7097
BOUWADA, SHIELD_MASTER = 645, 654
WATER_DISCIPLE = 558
DOJO = 8323

client_quest(98, _162=(328,), _161=(329,), _168=(352, 353))
say_only(2546, 2182)
reply(2182, 2547)
say_only(2547, 2184)
reply(2184, 2548)
say_only(2548, 2186, 2185)
reply(2186, start=98)
reply(2185, 2549)
say_only(2549, 2187)
reply(2187, start=98)
for before in (97, 108):
    greet(MASTER_OF_WATER, 98, OFFER, 'AVAILABLE', 2548, finished_quest_id=before)
talk(MASTER_OF_WATER, 98, steps={162: 2673})
talk(MASTER_OF_EARTH, 98, steps={162: 2550, 161: 2581})
say_only(2550, 2216, 2213)
reply(2216, 2581, complete=(328,), give=((BAMBOO, 10),))
reply(2213, 2552)
say_only(2552, 2217)
reply(2217, 2581, complete=(328,), give=((BAMBOO, 10),))
bring(329, BOUWADA, BAMBOO, 10)
state(BOUWADA, 98, 168, (f'PO!{TRAINING_SHIELD}', 2657))
talk(BOUWADA, 98, visit={168: 2605}, steps={161: 2691, 168: 2656})
say_only(2605, 2265)
reply(2265, 2656)
say_only(2657, 2266)
reply(2266, 2656, take=((BAMBOO, 10),), give=((TRAINING_SHIELD, 1),))
visit(SHIELD_MASTER, 352)
talk(SHIELD_MASTER, 98, visit={168: 2655}, steps={168: 2655})
say_only(2655, 2401)
reply(2401, fight=((WATER_DISCIPLE, 1),), when=f'PO={TRAINING_SHIELD}')
defeat_there(353, WATER_DISCIPLE, 1, DOJO)

# Les gardes des villages laissent passer qui vient de la part du sage Lenald.
WATER_GUARD, EARTH_GUARD, AIR_GUARD = 675, 676, 643
npc(AIR_GUARD, 'Garde Aerdala', 120, greeting=2583)
place(WATER_GUARD, 8214)
place(EARTH_GUARD, 8268)
place(AIR_GUARD, 7951)
say_only(2803, 2416)
reply(2416, 2804, when='Qa=97|Qa=98|Qa=108')
say_only(2804, 2417)
reply(2417, go=(8334, None))
say_only(2805, 2392)
reply(2392, 2806, when='Qa=98')
say_only(2806, 2415)
reply(2415, go=(11587, None))
say_only(2583, 2414)
reply(2414, 2886, when='Qa=100')
say_only(2886, 2322)
reply(2322, go=(8333, None))

# --- 99 « Sources étranges » : Poochan cherche son futur mari, et sa source change en chacha
CHACHA_POOCHAN, POOCHAN, LANMA, GEMPA, SLI, NAKUNNE = 647, 648, 649, 653, 650, 651
CHACHA_LOOK, POTION, FOLLOWING_POOCHAN = 1300, 7061, 7062
GEMPA_MONSTER, IKWA_DISCIPLE = 536, 506
SPRING, DENTO_HOUSE, DENTO_ROOM = 8045, 8307, 8312

client_quest(99, _165=(338, 343, 339), _166=(340, 341, 342, 350), _167=(344, 345, 346, 347), _205=(351,))
fighter(8, GEMPA_MONSTER)
place(POOCHAN, SPRING)
place(NAKUNNE, DENTO_ROOM)
place(NAKUNNE, DOJO)
greets_with(POOCHAN, 2612)
greets_with(NAKUNNE, 2638)
talk(CHACHA_POOCHAN, 99, offer=2612)
say_only(2612, 2228)
reply(2228, 2613, when='Qa!99&Qf!99')
say_only(2613, 2229)
reply(2229, 2614, start=99)
say_only(2614, 2230)
reply(2230)

visit(POOCHAN, 338)
state(POOCHAN, 99, 165, ('Qo=343', 2616))
talk(POOCHAN, 99, visit={165: 2615, 167: 2647, 205: 2640}, steps={165: 2615, 166: 2617, 167: 2647, 205: 2640},
     finished=2890)
say_only(2615, 2254)
reply(2254, give=((POTION, 1),), unless=POTION, look=CHACHA_LOOK)
say_only(2616, 2231)
reply(2231, give=((FOLLOWING_POOCHAN, 1),), unless=FOLLOWING_POOCHAN)
say_only(2617, 2232)
reply(2232)
come_back(POOCHAN, 350, 347)
say_only(2640, 2403)
reply(2403, 2641, complete=(351,))
say_only(2890, 2255)
reply(2255, kamas=2000, look=CHACHA_LOOK)

state(LANMA, 99, 165, (f'PO={POTION}&Qo!343', 2643))
say_only(2643, 2239)
reply(2239, complete=(343,), take=((POTION, 1),))
escort(339, FOLLOWING_POOCHAN, DOJO)
talk(LANMA, 99, steps={166: 2644})
say_only(2644, 2256, 2257)
reply(2256, 2646, take=((FOLLOWING_POOCHAN, 1),), when=f'PO={FOLLOWING_POOCHAN}')
reply(2257, 2645)

# Gèmpa se fait passer pour un pandawa, et ne parle qu'une fois secoué.
state(GEMPA, 99, 166, ('Qo=342', 2632), ('Qo=341', 2624), ('Qo=340', 2623))
talk(GEMPA, 99, steps={166: 2619})
say_only(2619, 2234)
reply(2234, 2620, when='Qa=99')
say_only(2620, 2235)
reply(2235, 2621)
say_only(2621, 2236)
reply(2236, 2622)
say_only(2622, 2237)
say_only(2623, 2237)
reply(2237, complete=(340,), fight=((GEMPA_MONSTER, 1),), when='Qo!341')
defeat(341, GEMPA_MONSTER)
say_only(2624, 2238)
reply(2238, 2625)
say_only(2625, 2246, 2240)
reply(2240, 2626)
say_only(2626, 2241, 2242)
reply(2241, 2628, kamas=50000, complete=(342,))
reply(2242, 2627)
say_only(2627, 2243, 2244)
reply(2243, 2628, kamas=25000, complete=(342,))
reply(2244, 2629)
say_only(2629, 2245, 2246, 2247)
reply(2245, 2628, kamas=5000, complete=(342,))
reply(2246, 2632, complete=(342,))
reply(2247)

state(SLI, 99, 167, ('Qo=344', 2648))
talk(SLI, 99, steps={167: 2633})
say_only(2633, 2248)
reply(2248, 2634, when='Qa=99&Qo!344')
say_only(2634, 2249)
reply(2249, 2635)
say_only(2635, 2250, 2251)
reply(2250, 2636, complete=(344,))
reply(2251, 2637, complete=(344,))
greet(NAKUNNE, 99, VISITED, 'ONGOING', 2649, step_id=167, map_id=DOJO, expression='Qo=345&Qo!346')
state(NAKUNNE, 99, 167, ('Qo=345', 2639))
say_only(2638, 2258)
reply(2258, 2639, complete=(345,), when='Qo=344&Qo!345')
say_only(2649, 2402)
reply(2402, fight=((IKWA_DISCIPLE, 1), (WATER_DISCIPLE, 3)))
defeat_there(346, WATER_DISCIPLE, 1, DOJO)

# --- 108 « Mystères à Pandala » : les Pandawas apportent eux-mêmes le faux Dofus au Grandapan
SHAMAN, PYRITE, GRANDAPAN = 623, 624, 632
FAKE_DOFUS, SPECIAL_FLASK, RECEPTACLE = 7044, 7060, 7893

client_quest(108, _192=(405,), _207=(406,), _193=(407, 408), _194=(409,))
talk(SHAMAN, 108, offer=2692, breed=PANDAWA, after=102, steps={192: 2693})
say_only(2692, 2297)
reply(2297, 2693)
say_only(2693, 2298)
reply(2298, start=108, when='Qa!108&Qf!108')
state(PYRITE, 108, 207, (f'PO!{FAKE_DOFUS}', 2781))
talk(PYRITE, 108, steps={192: 2694, 207: 2782})
say_only(2694, 2300)
reply(2300, 2695)
say_only(2695, 2301)
reply(2301, 2696)
say_only(2696, 2302)
reply(2302, 2697, complete=(405,), give=((FAKE_DOFUS, 1),))
say_only(2781, 2303)
reply(2303, give=((FAKE_DOFUS, 1),), unless=FAKE_DOFUS)
bring(406, GRANDAPAN, FAKE_DOFUS)
talk(GRANDAPAN, 108, visit={193: 2698}, steps={193: 2700})
say_only(2698, 2304)
reply(2304, 2699)
say_only(2699, 2306)
reply(2306, 2700)
say_only(2700, 2307)
reply(2307, 2701)
say_only(2701, 2308)
reply(2308)
discover(407, RECEPTACLE)
visit(LENALD, 408)
state(LENALD, 108, 194, (f'PO!{SPECIAL_FLASK}', 2702))
talk(LENALD, 108, visit={193: 2702, 194: 2702}, steps={193: 2773, 194: 2704})
say_only(2702, 2309)
reply(2309, 2703)
say_only(2703, 2311)
reply(2311, give=((SPECIAL_FLASK, 1),), unless=SPECIAL_FLASK)
bring(409, MASTER_OF_WATER, SPECIAL_FLASK)
talk(MASTER_OF_WATER, 108, done=2543)

# --- 103 « Pandawa et fier de l'être (Episode 2) » : Plumawa envoie les Pandawas espionner Aerdala
PLUMAWA, OUTSIDE_THE_DOJO = 635, 8027

client_quest(103, _170=(354,))
npc(PLUMAWA, 'Plumawa la Marchande', 121, gender=1, greeting=2821)
place(PLUMAWA, DOJO)
place(PLUMAWA, OUTSIDE_THE_DOJO)
greet(PLUMAWA, 103, OFFER, 'AVAILABLE', 2780, breed_id=PANDAWA, finished_quest_id=108, map_id=DOJO)
greet(PLUMAWA, 103, STEP, 'ONGOING', 2824, step_id=170, map_id=OUTSIDE_THE_DOJO)
talk(PLUMAWA, 103, steps={170: 2780})
say_only(2780, 2396)
reply(2396, start=103)
say_only(2824, 2313)
reply(2313, 2825)
say_only(2825, 2314)
reply(2314, complete=(354,), start=100)

# --- 100 « Pandala, son air pur... » : après les villages, et sans réunion d'amis pour les Pandawas
talk(MASTER_OF_WATER, 100, offer=2553, after=98, steps={169: 2555})
for step, question in ((169, 2826), (171, 2828)):
    greet(MASTER_OF_AIR, 100, VISITED, 'ONGOING', question, step_id=step, breed_id=PANDAWA)
talk(MASTER_OF_AIR, 100, steps={169: 2556, 171: 2558})
say_only(2826, 2439)
reply(2439, 2827)
say_only(2827, 2440)
reply(2440, 2828)
say_only(2828, 2406)
reply(2406, complete=(355, 356), fight=((566, 2), (578, 2)))
talk(LENALD, 100, done=2571)

# --- 107 « Voir le Dark Vlad et ne pas mourir »
DARK_VLAD, CLEARING = 673, 325

client_quest(107, _176=(367, 368, 369))
npc(DARK_VLAD, 'Dark Vlad', 1071, greeting=2779)
place(DARK_VLAD, CLEARING)
talk(LENALD, 107, offer=2571, after=100, steps={176: 2573}, done=2574, finished=2773)
say_only(2573, 2209)
reply(2209, start=107)
discover(367, CLEARING)
state(DARK_VLAD, 107, 176, ('Qo=368', 2802))
talk(DARK_VLAD, 107, steps={176: 2778})
say_only(2778, 2413)
reply(2413, 2801, complete=(368,))
come_back(LENALD, 369)
say_only(2574, 2210)
reply(2210, 2575)
say_only(2575, 2211)
reply(2211, 2576)
say_only(2576, 2212)
reply(2212)

# --- 101 « Henual et l'Horloge divine » : le client ne nomme ni Amine ni les deux Henual dans les objectifs
HENUAL, PAST_HENUAL, AMINE, KOUARTZ = 446, 655, 37, 750
CLOCK_ROOM, PAST_CLOCK_ROOM, PAST_VILLAGE = 2050, 8277, 8271

client_quest(101, _172=(358,), _173=(360,), _174=(359,))
place(HENUAL, CLOCK_ROOM)
place(PAST_HENUAL, PAST_CLOCK_ROOM)
visit(AMINE, 358)
talk(HENUAL, 101, offer=2611, steps={172: 2659, 173: 2662, 174: 2663}, finished=2660)
say_only(2611, 2272, 2268, 2267)
reply(2267)
reply(2268, 2658)
reply(2272, 2661)
say_only(2661, 2271)
reply(2271, 2659, start=101)
say_only(2662, 2273)
reply(2273, 2663, take=((KOUARTZ, 1),), complete=(360,))
say_only(2663, 2274)
reply(2274, go=(PAST_VILLAGE, None))
talk(PAST_HENUAL, 101, steps={174: 2664})
say_only(2664, 2275)
reply(2275, 2665, complete=(359,))

# --- 18 « Wogew l'hewmite » : un Wabbit GM attend dans le laboratoire, sous l'île
WOGEW, ASSISTANT, WABBIT_GM = 196, 119, 182
SYRINGE, BLOOD, ANALYSIS, WABBIT_PET = 1745, 1746, 1747, 1748
LABORATORY = 1775

client_quest(18, _55=(102, 115), _57=(104,), _58=(105,))
place(WOGEW, 3783)
guard(LABORATORY, WABBIT_GM)
grades(WABBIT_GM, *({'initiative': 600 + 60 * rank, 'strength': 200 + 20 * rank, 'wisdom': 200 + 20 * rank,
                     'intelligence': 200 + 20 * rank, 'chance': 0, 'agility': 200 + 20 * rank} for rank in range(5)))
state(WOGEW, 18, 55, (f'PO!{SYRINGE}&Qo!102', 985))
talk(WOGEW, 18, offer=985, steps={55: 986, 57: 988, 58: 987})
say_only(985, 685)
reply(685, 986, start=18, give=((SYRINGE, 1),), unless=SYRINGE)
leave(102, SYRINGE, LABORATORY)
defeat(115, WABBIT_GM)
bring(104, ASSISTANT, BLOOD)
step_gives(57, (ANALYSIS, 1))
say_only(987, 686)
reply(686, complete=(105,), take=((ANALYSIS, 1),))
step_gives(58, (WABBIT_PET, 1))
repeats_after(18, 24)
