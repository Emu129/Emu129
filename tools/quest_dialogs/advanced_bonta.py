"""Suite des quêtes d'Amayiro : l'enquête sur les bandits, le nouvel équipement de la milice et la Corne Edfrit."""
from .script import (bring, city_quest, client_quest, come_back, defeat, defeat_there, discover, drop, fighter, find,
                     greet, item, leave, npc, place, recipe, redirect, reply, say, say_only, show_items, state, talk, visit,
                     STEP, VISITED)

# Les quêtes se suivent dans cet ordre, une par niveau d'alignement après la dernière quête de la première série.
PREVIOUS = 94
ORDER = (257, 258, 259, 260, 261, 262, 263, 264, 265, 266, 280, 281, 282, 283, 284, 285, 286, 290, 289, 291, 293, 294, 295,
         296, 302, 298, 299, 303, 304, 333)
FIRST_LEVEL = 42
ACCEPT = 3813
BONTA, AMAYIRO = 1, 180
BAGRUTTE, KOSUKE, HERSA, SHERE, MARGE, GRIMPILL, LIROYE, TURE_INGE = 292, 256, 192, 187, 241, 1110, 765, 233
LARRY, RIGAL, BISHOM, REKOJEL, DANATHOR, JERHYN, NORB, MAGE_AX, TURORTE = 201, 45, 255, 259, 318, 305, 971, 726, 977
WITNESS, BANDIT, GUEURLE, NEFORUN, XELOR, XARTHAN, XEPHIRES, THIEF_CHIEF = 735, 1106, 1113, 1117, 1091, 966, 963, 1094
COMMANDER, NARA, LATEM_SA, SETAG, NARBER, DRENA, EPUOP_TIK, JIBWORKNOUILLE, MASKARA = 973, 972, 600, 41, 704, 1118, 43, 1120, 807
TOUH_FLOWA, KAPI_TAIGNE, RIPATE, HARRY_STOTE, LAURA_SOHO, OSHIMO, FIRE_BWAK, LENALD = 492, 1012, 711, 127, 35, 297, 1102, 145
COOK, PARO, SOSH, WOUNDED_SPY, RUNAWAY_SPY, SECI_VES, IOP, MILONE = 155, 315, 133, 979, 981, 245, 982, 277

# Le client n'a que leur nom : ils ont le dessin de leur classe ou de leurs semblables.
npc(BANDIT, 'Bandit des plaines', 60)
npc(NEFORUN, 'Néforun', 100, 0, 6351)
npc(XARTHAN, 'Xarthan', 50)
npc(XEPHIRES, 'Xephirès', 90)
npc(THIEF_CHIEF, 'Chef des voleurs', 40)
npc(COMMANDER, 'Commandant bontarien Kad', 1192)
npc(NARA, 'Nara', 1074)
npc(DRENA, 'Dréna Nassema', 30)
npc(FIRE_BWAK, 'Bwak de feu', 1166)
npc(TURORTE, 'Turorte', 1126, 0, 4675)
npc(WOUNDED_SPY, 'Espion blessé', 40)
npc(RUNAWAY_SPY, 'Espion en fuite', 10)
npc(IOP, 'Iop en cape brâkmarienne', 80)

CRIME_SCENE = 4214
BANDIT_CAMP, LAIR, LAIR_BOTTOM = 3295, 3331, 12072
CONVOY = (4398, 2814, 2960, 3045, 3261, 3457, 3582, 3631)
CONVOY_AMBUSH = CONVOY[6]
XARTHAN_HOUSE, TOWER_SHELF, TOWER_TOP, TOWER_ENTRANCE = (12076, 12077), 6689, 12136, 11930
POISON_STORE, ALCHEMISTS, THIEVES_DEN, BRAKMAR_JEWELLER = 12075, 7598, 12037, 4930
BATTLEFIELD, NARA_CAVE, PORCOS_MINE = 4529, 1037, 12062
CRYPT, ENCHANTED_LAKES, PLANT_PRISON, HIDDEN_OFFICE = 1507, 8995, (8633, 12088), 11857
GRAVEYARD, BRAKMAR_TOWER, BWORK_VILLAGE, DEEP_JUNGLE, MOON_BEACH = 5151, (6697, 6707), 9445, 12069, (1117, 1118)
BWAK_ISLET, BONTA_ROAD, BRAKMAR_ROAD, ALCHEMISTS_CELLAR = 269, 2770, 4837, 12096
place(WITNESS, CRIME_SCENE)
place(BANDIT, BANDIT_CAMP)
place(BANDIT, LAIR_BOTTOM)
place(GUEURLE, CONVOY[0])
place(GUEURLE, CONVOY_AMBUSH)
place(NEFORUN, CONVOY[3])
place(REKOJEL, BRAKMAR_JEWELLER)
place(MILONE, BRAKMAR_JEWELLER)
place(XARTHAN, TOWER_TOP)
place(XEPHIRES, TOWER_ENTRANCE)
place(THIEF_CHIEF, THIEVES_DEN)
place(COMMANDER, BATTLEFIELD)
place(COMMANDER, GRAVEYARD)
place(NARA, NARA_CAVE)
place(NARA, PORCOS_MINE)
place(DRENA, CRYPT)
place(JIBWORKNOUILLE, BWORK_VILLAGE)
place(KAPI_TAIGNE, BRAKMAR_TOWER[0])
place(TURORTE, DEEP_JUNGLE)
place(FIRE_BWAK, BWAK_ISLET)
place(WOUNDED_SPY, BONTA_ROAD)
place(RUNAWAY_SPY, BRAKMAR_ROAD)
place(IOP, MOON_BEACH[0])
place(MAGE_AX, ALCHEMISTS_CELLAR)

# Monstres que la base laissait à dix points de vie, sans un sort : Lenglad et les renégats des quêtes précédentes aussi.
fighter(8, 406, 1119, 1121, 1122, 1125, 1132, 1136, 1137, 1139, 1140, 1141, 1142, 2633, 2649, 2651)

for rank, quest_id in enumerate(ORDER):
    city_quest(quest_id, BONTA, FIRST_LEVEL + rank)
reply(ACCEPT, start=list(ORDER), when='&'.join(f'Qa!{quest_id}' for quest_id in ORDER))


def mission(quest_id, question, *steps, waiting=None, giver=AMAYIRO, accept=ACCEPT):
    """La quête s'offre à qui a fini la précédente ; pendant ces étapes, il redit la mission ou attend des nouvelles."""
    rank = ORDER.index(quest_id)
    talk(giver, quest_id, offer=question, after=ORDER[rank - 1] if rank else PREVIOUS, when='Ps=1',
         steps={step: waiting or question for step in steps})
    say_only(question, accept)


def report(quest_id, step, question, answer, thanks, *objectives, needs='', npc_id=AMAYIRO, **effects):
    """Compte rendu : la question se pose une fois ces conditions remplies, et sa réponse remplit les objectifs."""
    when = f'Qa={quest_id}&{needs}' if needs else f'Qa={quest_id}'
    state(npc_id, quest_id, step, (when, question))
    say(question, answer)
    reply(answer, thanks, complete=objectives, when=when, **effects)


def ask(quest_id, question, answer, then, *objectives, needs='', **effects):
    """Question du joueur à quelqu'un, le temps de la quête."""
    say(question, answer)
    reply(answer, then, complete=objectives, when=f'Qa={quest_id}&{needs}' if needs else f'Qa={quest_id}', **effects)


# ---------------------------------------------------------------- 257 « Vin diou. »
STRANGE_SWORD = 9070
client_quest(257, _461=(1049,), _462=(1050, 1051, 2750, 2751))
mission(257, 4340, 461, 462)
talk(BAGRUTTE, 257, steps={461: 4342})
ask(257, 4342, 5695, 4343, 1049)
talk(WITNESS, 257, steps={462: 4347})
ask(257, 4347, 5725, 4348, 1050, give=[(STRANGE_SWORD, 1)], unless=STRANGE_SWORD)
ask(257, 945, 5696, 4341, 1051, needs=f'Qo=1050&PO={STRANGE_SWORD}')
redirect(6420, ('PS=1', 6421))
ask(257, 6420, 5699, 6422, 2750, needs=f'PO={STRANGE_SWORD}&Qo=1051')
ask(257, 6421, 5700, 6423, 2750, needs=f'PO={STRANGE_SWORD}&Qo=1051')
report(257, 462, 4352, 3814, 4353, 2751, needs='Qo=2750', take=[(STRANGE_SWORD, 1)])

# ---------------------------------------------------------------- 258 « Les Ecas ne flippent pas. »
FEUBUK_NOTES = 9071
mission(258, 4351, 463)
for tavern, answer, rumour in ((1276, 5701, 4354), (1530, 5702, 4355), (5169, 5703, 4356), (4523, 5711, 4359)):
    ask(258, tavern, answer, rumour)
ask(258, 4420, 5708, 4358)
ask(258, 4358, 5705, 6424)
ask(258, 6424, 5706, 6425)
ask(258, 6425, 5707, 6426)
ask(258, 932, 5704, 4357)
ask(258, 4357, 5714, 6429, 1052, give=[(FEUBUK_NOTES, 1)], unless=FEUBUK_NOTES)
ask(258, 950, 5715, 6431, needs='Qo=1052')
ask(258, 6431, 5716, 6432, 2752)
report(258, 463, 4360, 3816, 4353, 1053, needs=f'Qo=2752&PO={FEUBUK_NOTES}', take=[(FEUBUK_NOTES, 1)])

# ---------------------------------------------------------------- 259 « Plaine de chats. »
PLAINS_BANDIT, LIEUTENANT = 1119, 1121
mission(259, 4363, 464, 465, 915, waiting=4364)
discover(1054, BANDIT_CAMP)
state(BANDIT, 259, 464, ('Qo=2904', 4264))
talk(BANDIT, 259, steps={464: 6433, 465: 4264, 915: 4264})
say_only(6433, 5717, 5718)
reply(5717, fight=[(PLAINS_BANDIT, 1), (PLAINS_BANDIT, 2), (PLAINS_BANDIT, 3), (LIEUTENANT, 1)])
reply(5718, 6434, kamas=3000, complete=[2904], when='Qa=259')
defeat(2904, PLAINS_BANDIT, 3)
ask(259, 6420, 5719, 6435)
ask(259, 6421, 5721, 6435)
ask(259, 6435, 5720, 6436, 1055, compass=LAIR)
discover(2753, LAIR)
discover(2754, LAIR_BOTTOM)
report(259, 915, 4265, 3818, 4366, 2755, needs='Qo=2754')

# ---------------------------------------------------------------- 260 « A l'endroit, à l'envers. »
JEWEL, FAKE_JEWEL, XELOR_LETTER = 9074, 9076, 9075
HALTS = (2756, 2757, 2758, 2759, 2760, 2761)
client_quest(260, _466=(1056, *HALTS, 2762), _470=(1062,), _468=(1058, 1059, 1060, 2763, 2764, 2765, 2766, 2767),
             _469=(1061,))
mission(260, 4367, 466, waiting=4368)
greet(GUEURLE, 260, VISITED, 'ONGOING', 6494, step_id=466, map_id=CONVOY_AMBUSH,
      expression='&'.join(f'Qo={halt}' for halt in HALTS))
state(GUEURLE, 260, 466, ('Qo=1056', 6493))
talk(GUEURLE, 260, steps={466: 6492, 470: 6531})
ask(260, 6492, 5785, 6493, 1056)
say_only(6494, 5717)
for halt, map_id in zip(HALTS, CONVOY[1:]):
    discover(halt, map_id)
defeat_there(2762, LIEUTENANT, 1, CONVOY_AMBUSH)
report(260, 470, 4370, 3823, 4372, 1062)
talk(AMAYIRO, 260, steps={468: 4373})
ask(260, 4373, 3824, 4374)
talk(MARGE, 260, steps={468: 4384})
ask(260, 4384, 3832, None, 1058, give=[(JEWEL, 1), (XELOR_LETTER, 1)], unless=XELOR_LETTER, needs='Qo!1060')
state(XELOR, 260, 468, ('Qo=1058&Qo!1059', 4376), ('Qo=1059', 4379))
ask(260, 4376, 3826, 4377, 1059, needs='Qo!1059', take=[(JEWEL, 1)], give=[(FAKE_JEWEL, 1)], earn=10000)
ask(260, 4376, 3828, 4378, 1059, needs='Qo!1059')
state(AMAYIRO, 260, 468, ('Qo=1060', 4383), ('Qo=1059', 4380))
ask(260, 4380, 3829, 4381, 1060, needs=f'PO={JEWEL}', take=[(JEWEL, 1), (XELOR_LETTER, 1)], earn=1000)
ask(260, 4380, 3830, 4382, 1060, needs=f'PO={FAKE_JEWEL}', take=[(FAKE_JEWEL, 1), (XELOR_LETTER, 1)])
for halt, map_id in zip((2763, 2764, 2765, 2766, 2767), (CONVOY[0], CONVOY[2], CONVOY[4], CONVOY[6], CONVOY[7])):
    discover(halt, map_id)
report(260, 469, 4385, 3833, 4386, 1061)

# ---------------------------------------------------------------- 261 « Dans la gueule du chat. »
LAIR_KEY, LAIR_KEY_COPY, JELLY, JELLY_BOOK, BANDIT_PAPERS = 9997, 9999, 10003, 10004, 10005
MERISIER_PLANK, GRIMPILL_MONSTER, KEYMAKING = 7660, 2649, 182
mission(261, 6449, 916, 917, 919, waiting=6466, accept=5739)
reply(5739, 6450, start=261, when='Qa!261')
ask(261, 6420, 5740, 4316, needs='Qo!2769')
ask(261, 6421, 5743, 4316, needs='Qo!2769')
ask(261, 4316, 5741, 4317, 2769, kamas=2000)
discover(2770, 6064)
ask(261, 4523, 5744, 4318)
ask(261, 6444, 5747, 6452)
ask(261, 6452, 5746, 6455)
ask(261, 6443, 5745, 6456, 2771)
ask(261, 970, 5748, 6457, 2772, needs='Qo=2771')
talk(GRIMPILL, 261, steps={916: 6458, 917: 6463})
state(GRIMPILL, 261, 916, ('Qo=2774', 6463), ('Qo=2773', 6460))
ask(261, 6458, 5754, 6459)
ask(261, 6459, 5755, 6460, 2773)
ask(261, 6460, 5756, 6461)
say_only(6461, 5757, 5759, 5758)
reply(5757, 6462, kamas=10000, give=[(LAIR_KEY, 1)], complete=[2774], when='Qa=261')
reply(5759, fight=[(GRIMPILL_MONSTER, 1)], when='Qa=261')
reply(5758)
defeat(2774, GRIMPILL_MONSTER)
report(261, 916, 6707, 6137, None, 2945, needs='Qo=2769&Qo=2772&Qo=2774')
ask(261, 3150, 5762, 6464, 2775, needs='Qo!2776')
state(LIROYE, 261, 917, ('Qo=2775', 6464))
ask(261, 6464, 5763, 6465, 2776, take=[(MERISIER_PLANK, 5)], give=[(JELLY, 1), (JELLY_BOOK, 1)])
recipe(KEYMAKING, LAIR_KEY_COPY, {JELLY: 1, 2665: 1, 749: 1})
talk(BANDIT, 261, steps={919: 6468})
say_only(6468, 5717)
find(2777, BANDIT_PAPERS, LAIR_BOTTOM)
report(261, 919, 6466, 5764, 6467, 2778, needs=f'Qo=2777&PO={BANDIT_PAPERS}', take=[(BANDIT_PAPERS, 1)])

# ---------------------------------------------------------------- 262 « Alimentaire mon cher. »
SUSPICIOUS_REPORT = 10006
mission(262, 4387, 472, 920, 921, waiting=4388, accept=3841)
reply(3841, 4388, start=262, when='Qa!262')
for guard, objective, thanks in ((SHERE, 1064, 6469), (188, 2779, 6476), (189, 2780, 6477)):
    state(guard, 262, 472, (f'Qo={objective}', thanks))
    talk(guard, 262, visit={920: thanks})
state(TURE_INGE, 262, 472, ('Qo=2781', 6482))
talk(TURE_INGE, 262, visit={920: 6482}, steps={472: 6479, 920: 6482, 921: 6482})
ask(262, 6479, 5774, 6480)
ask(262, 6480, 5775, 6481)
discover(2782, TOWER_SHELF)
ask(262, 6483, 5777, 6484, 2783, give=[(SUSPICIOUS_REPORT, 1)], unless=SUSPICIOUS_REPORT)
ask(262, 6483, 5778, 6485)
ask(262, 1241, 5779, 6486, 2785, needs=f'Qo=2783&PO={SUSPICIOUS_REPORT}')
ask(262, 6486, 5780, 6487)
report(262, 921, 4388, 3834, 4389, 2786, needs=f'Qo=2784&Qo=2785&PO={SUSPICIOUS_REPORT}', take=[(SUSPICIOUS_REPORT, 1)])

# ---------------------------------------------------------------- 263 « Bouc à misère. »
SAPPHIRE, POISON_PHIAL, CUSTOMER_REGISTER = 466, 10007, 10008
mission(263, 4390, 473, 474, 922, 923, accept=3835)
reply(3835, start=263, when='Qa!263')
talk(RIGAL, 263, steps={473: 4391, 474: 4392, 922: 4392, 923: 4393})
ask(263, 4391, 3836, 4392, 1065)
talk(BISHOM, 263, steps={474: 4402})
ask(263, 4402, 5781, 6488)
ask(263, 6488, 5782, 6489, 1067, compass=BRAKMAR_JEWELLER)
talk(REKOJEL, 263, steps={474: 6490, 922: 6491})
ask(263, 6490, 5784, 6491, 2787, 2788, take=[(SAPPHIRE, 1)])
find(2789, POISON_PHIAL, POISON_STORE, quantity=10)
find(2790, CUSTOMER_REGISTER, ALCHEMISTS)
ask(263, 4393, 3837, 4394, 2791, 2792, needs=f'PO={CUSTOMER_REGISTER}',
    take=[(POISON_PHIAL, 10), (CUSTOMER_REGISTER, 1)])
report(263, 923, 4395, 3838, 4396, 2793, needs='Qo=2792')

# ---------------------------------------------------------------- 264 « Flagrant délire. »
APPOINTMENT = 10087
mission(264, 4397, 475, 924)
discover(1068, XARTHAN_HOUSE[0])
find(1069, APPOINTMENT, XARTHAN_HOUSE[1])
talk(XARTHAN, 264, steps={924: 4398})
ask(264, 4398, 5735, 4399, 2794)
report(264, 924, 4400, 3840, 4401, 2795, needs='Qo=2794')

# ---------------------------------------------------------------- 265 « Quand y'en a marre de Brâkmar. »
THIEF, THIEF_CHIEF_MONSTER = 1117, 2633
fighter(8, THIEF)
client_quest(265, _476=(1070, 2796, 2797), _477=(1071, 1072))
mission(265, 4407, 476, 477)
talk(BISHOM, 265, steps={476: 4402})
ask(265, 4402, 3843, None)
ask(265, 4402, 3844, 4403)
ask(265, 4403, 3842, 4404, 1070, compass=THIEVES_DEN)
discover(2796, THIEVES_DEN)
talk(THIEF_CHIEF, 265, steps={476: 6496, 477: 6498})
say_only(6496, 5787, 5788, 5789, 5790)
reply(5787, 6496, when='Qa=265')
reply(5788, 6497, kamas=2000, complete=[2797], when='Qa=265')
reply(5789)
reply(5790, fight=[(THIEF_CHIEF_MONSTER, 1), (THIEF, 1), (THIEF, 2)], when='Qa=265')
defeat(2797, THIEF_CHIEF_MONSTER)
talk(MILONE, 265, steps={477: 4405})
say_only(4405, 3845, 3846)
reply(3845, 6500)
say_only(6500, 3846)
reply(3846, 4406, kamas=10000, complete=[1071], when='Qa=265&Qo!1071')
report(265, 477, 4408, 3847, 4409, 1072, needs='Qo=1071')

# ---------------------------------------------------------------- 266 « La capture. »
XEPHIRES_MONSTER, CAPTIVE = 1122, 10009
mission(266, 4410, 925, 478, waiting=4417)
for guard, objective, answer in ((212, 2798, 6501), (189, 2799, 6502), (213, 2800, 6503), (218, 2801, 6504)):
    state(guard, 266, 925, (f'Qo={objective}', answer))
    talk(guard, 266, visit={478: answer}, steps={478: 6505})
state(XEPHIRES, 266, 478, ('Qo=1073', 4415))
talk(XEPHIRES, 266, steps={478: 4411})
ask(266, 4411, 3848, 4412)
ask(266, 4412, 3849, None, fight=[(XEPHIRES_MONSTER, 1)])
defeat(1073, XEPHIRES_MONSTER)
ask(266, 4415, 5765, 4416, give=[(CAPTIVE, 1)], unless=CAPTIVE)
bring(1074, AMAYIRO, CAPTIVE)
talk(AMAYIRO, 266, done=4413)

# ---------------------------------------------------------------- 280 « Le port salue. »
BRAKMAR_WARRIOR = 1125
mission(280, 4491, 496)
talk(AMAYIRO, 280, steps={497: 4492})
greet(COMMANDER, 280, STEP, 'ONGOING', 4540, step_id=496, map_id=BATTLEFIELD)
ask(280, 4540, 3922, None, fight=[(BRAKMAR_WARRIOR, 1)] * 3)
defeat_there(1101, BRAKMAR_WARRIOR, 3, BATTLEFIELD)
ask(280, 4492, 3853, 4493, 1102, needs='Qo!1102')
talk(JERHYN, 280, steps={497: 6549})
ask(280, 6549, 5850, 6550, 2808, needs='Qo!2808', earn=2000)

# ---------------------------------------------------------------- 281 « L'équipe ment. »
LEAN_AXE = 10016
client_quest(281, _498=(1103, 2809, 2810, 2811), _927=(2812, 2813))
mission(281, 4495, 498, 927, waiting=4496)
ask(281, 945, 5852, 6552, 1103)
talk(LATEM_SA, 281, steps={498: 6553, 927: 6554})
ask(281, 6553, 5854, 6554, 2809, 2810, 2811, needs='Qo=1103', take=[(471, 10), (303, 2), (7035, 1)],
    give=[(LEAN_AXE, 1)])
talk(DANATHOR, 281, steps={927: 6555})
ask(281, 6555, 5855, 6556, 2812)
ask(281, 4496, 3894, 4497, 2813, needs=f'Qo=2812&PO={LEAN_AXE}', take=[(LEAN_AXE, 1)])

# ---------------------------------------------------------------- 282 « Une partie de cache-cache. »
AMAYIRO_LETTER, DRUMSTICK = 9099, 7696
client_quest(282, _499=(1104, 1105, 1106, 2814, 2815), _500=(1107, 2816, 2817, 2818, 2819, 2820, 2966, 3018))
mission(282, 4502, 499, 500, waiting=4503)
talk(AMAYIRO, 282, finished=4510)
ask(282, 945, 5865, 6557, 1104)
for smith, answer, reaction, objective in ((39, 5857, 6558, 1105), (370, 5858, 6559, 1106), (38, 5859, 6560, 2814)):
    ask(282, smith, answer, reaction, objective)
ask(282, 4469, 5860, 4498, 2815)
talk(NORB, 282, steps={500: 4498})
ask(282, 4498, 3896, 4499, needs='Qo!1107')
say_only(4499, 3898, 3900, 3897)
reply(3898, 4500, kamas=5000, complete=[1107], when='Qa=282&Qo!1107')
reply(3900, 4505, take=[(AMAYIRO_LETTER, 1)], complete=[1107], when=f'Qa=282&Qo!1107&PO={AMAYIRO_LETTER}')
reply(3897)
ask(282, 4503, 3901, 4504, needs='Qo!1107', give=[(AMAYIRO_LETTER, 1)], unless=AMAYIRO_LETTER)
discover(2966, NARA_CAVE)
state(NARA, 282, 500, ('Qo=2819', 6563), ('Qo=2818', 6562), ('Qo=2816', 6561))
talk(NARA, 282, steps={500: 6571})
ask(282, 6571, 3904, 4507, needs='Qo=1107')
ask(282, 4507, 3905, 4508)
ask(282, 4508, 5861, 6561, 2816)
ask(282, 6561, 5862, 6562, 2817, 2818, take=[(1814, 5), (2044, 2)])
ask(282, 6562, 5863, 6563, 2819, 3018, take=[(DRUMSTICK, 1)])
for question, obey, following, refuse in ((6563, 5872, 6564, None), (6564, 5866, 6565, 5868), (6565, 5867, 6566, 5869),
                                          (6566, 5870, 6568, 5871)):
    ask(282, question, obey, following)
    if refuse:
        ask(282, question, refuse, 6567, 2820)

# ---------------------------------------------------------------- 283 « Pour vivre heureux. »
ENUTROF_SOUVENIR, KATANA = 1498, 10017
client_quest(283, _501=(1108, 1109, 2821, 2822, 2823), _955=(2824,), _928=(2825, 2826, 2827, 2828, 2829, 2830, 2831, 2832))
mission(283, 4513, 501, waiting=4522, giver=NARA, accept=3912)
reply(3912, 4522, start=283, when='Qa!283')
talk(AMAYIRO, 283, steps={501: 4510, 955: 4510, 928: 4510})
ask(283, 103, 5874, 6569, 1108, needs='Qo!1109')
state(SETAG, 283, 501, ('Qo=1108&Qo!1109', 6569))
ask(283, 6569, 5875, 6570, 1109, kamas=3000)
ask(283, 6569, 5876, 6570, 1109, take=[(ENUTROF_SOUVENIR, 1)])
for objective, map_id in ((2821, 715), (2822, 11858), (2823, PORCOS_MINE)):
    discover(objective, map_id)
state(NARA, 283, 928, ('Qo=2831', 6574), ('Qo=2830', 6573))
talk(NARA, 283, steps={955: 6571, 928: 6572})
ask(283, 6571, 5877, 6572, 2824)
ask(283, 6572, 5878, 6573, 2825, 2826, 2827, 2828, 2829, 2830, needs='Qo!2830',
    take=[(460, 20), (1334, 1), (312, 30), (750, 1), (749, 5), (2511, 10)])
ask(283, 6573, 5879, 6574, 2831, give=[(KATANA, 1)], unless=KATANA)
ask(283, 4510, 3906, 4512, 2832, needs=f'Qo=2831&PO={KATANA}', take=[(KATANA, 1)])

# ---------------------------------------------------------------- 284 « La tactique des gens d'armes. »
LENGLAD, LENGLAD_MONSTER, BAWEURK, LENGLAD_PANTS, RIB = 203, 406, 1132, 9100, 108
mission(284, 4514, 502, waiting=4515)
state(LENGLAD, 284, 502, (f'PO={LENGLAD_PANTS}', 4517))
talk(LENGLAD, 284, steps={502: 4516})
ask(284, 4516, 3909, None, fight=[(LENGLAD_MONSTER, 3), (BAWEURK, 3)])
ask(284, 4515, 3910, 4518, 1110, needs=f'PO={LENGLAD_PANTS}', take=[(LENGLAD_PANTS, 1)])
state(JERHYN, 284, 502, ('Qo=2833', 6575))
talk(JERHYN, 284, visit={929: 6575}, steps={929: 6576})
ask(284, 6575, 5728, 6576)
ask(284, 2926, 5881, 6577, 2834, needs='Qo!2834')
discover(2835, CRYPT)
talk(DRENA, 284, steps={929: 6578})
state(DRENA, 284, 929, ('Qo=2836', 4669))
ask(284, 6578, 5882, 6579)
ask(284, 6579, 5883, 6580)
ask(284, 6580, 6160, None, fight=[(RIB, 1), (RIB, 2), (RIB, 3), (RIB, 4)])
defeat_there(2836, RIB, 4, CRYPT)
state(JERHYN, 284, 929, ('Qo=2979', 6582), ('Qo=2836', 6581))
ask(284, 6581, 5884, 6582, 2979)
talk(AMAYIRO, 284, steps={929: 4518}, done=4506)
come_back(AMAYIRO, 2837)

# ---------------------------------------------------------------- 285 « La panoplie du milicien. »
TOOLBOX, BRAKMAR_ENIRIPSA = 9101, 2651
MATERIALS = ((2839, 749, 2), (2840, 445, 10), (2841, 446, 20), (2842, 7033, 15), (2843, 2357, 20), (2844, TOOLBOX, 1))
client_quest(285, _503=(1111, 2838, *(objective for objective, _, _ in MATERIALS)))
mission(285, 4519, 503, waiting=4520)
talk(NORB, 285, steps={503: 4521})
ask(285, 4521, 5885, 6583, 1111)
ask(285, 6583, 5886, None, fight=[(BRAKMAR_ENIRIPSA, 1)])
ask(285, 6583, 5887, None)
ask(285, 4521, 5888, 6584, 2838, give=[(TOOLBOX, 1)], unless=TOOLBOX)
talk(NARA, 285, steps={503: 6585}, finished=6585)
ask(285, 6585, 5889, 6573, *(objective for objective, _, _ in MATERIALS), needs='Qo=1111&Qo=2838',
    take=[(material, quantity) for _, material, quantity in MATERIALS])

# ---------------------------------------------------------------- 286 « Ambition ambigüe. »
CLOTHESPINS, CLOTHESPIN_PLAN, SHABBY_DOLL, MENDED_DOLL, ENCHANTED_DOLL, HANDYMAN = 10019, 10018, 10020, 10021, 10022, 171
DOLL_REPAIR = ((2851, 642, 1), (2852, 7494, 1), (2853, 2249, 5), (2854, 884, 2), (2855, SHABBY_DOLL, 1))
IMPOSSIBLE_CURES = (2993, 2994, 2995, 2996, 2997)
mission(286, 4525, 504, 930, 931, 932, waiting=4526, accept=3914)
reply(3914, start=286, when='Qa!286')
talk(DANATHOR, 286, steps={504: 4527, 930: 4529, 931: 4529, 932: 6600})
ask(286, 4527, 3915, 4528)
ask(286, 4528, 5935, 4676)
ask(286, 4676, 5896, 4529, 1112)
ask(286, 1241, 5890, 4530)
ask(286, 4530, 5891, 6586)
ask(286, 4530, 5892, 6587)
ask(286, 6587, 6168, 6588, 2845)
ask(286, 92, 5895, 6589)
ask(286, 6589, 5729, 6590, 2846)
talk(JIBWORKNOUILLE, 286, steps={930: 6591, 931: 6593})
state(JIBWORKNOUILLE, 286, 931, ('Qo=2849', 6597))
ask(286, 6591, 5897, 6592)
ask(286, 6592, 5898, 6593, 2847)
ask(286, 3150, 5900, 6596, needs='Qo!2848')
ask(286, 6596, 5901, None, kamas=500, give=[(CLOTHESPIN_PLAN, 1)], unless=CLOTHESPIN_PLAN)
recipe(HANDYMAN, CLOTHESPINS, {CLOTHESPIN_PLAN: 1, 8078: 10, 747: 10})
# Les autres remèdes auxquels pense la quête n'attendent personne : la pince à linge suffit.
ask(286, 6593, 5902, 6597, 2848, 2849, *IMPOSSIBLE_CURES, needs='Qo!2849', take=[(CLOTHESPINS, 1)],
    give=[(SHABBY_DOLL, 1)])
ask(286, 3330, 5903, 6598, 2850, needs='Qo=2849&Qo!2850')
state(MASKARA, 286, 931, ('Qo=2850', 6598), ('Qo=2849', 3330))
ask(286, 6598, 5905, 6599, *(objective for objective, _, _ in DOLL_REPAIR),
    take=[(material, quantity) for _, material, quantity in DOLL_REPAIR], give=[(MENDED_DOLL, 1)])
leave(2980, MENDED_DOLL, ENCHANTED_LAKES)
find(2856, ENCHANTED_DOLL, ENCHANTED_LAKES)
redirect(6600, ('PS=1', 6601))
for question, answer, thanks in ((6600, 5907, 6602), (6601, 5908, 6603)):
    ask(286, question, answer, thanks, 2857, needs=f'PO={ENCHANTED_DOLL}', take=[(ENCHANTED_DOLL, 1)], earn=5000)

# ---------------------------------------------------------------- 290 « Trâknar. »
PATROL_REGISTER, GRAVEYARD_WARRIOR, GRAVEYARD_KILLER = 10023, 1136, 1137
client_quest(290, _509=(1119, 1120, 2858, 2859, 2860, 2861))
mission(290, 4543, 509, waiting=4531)
talk(BISHOM, 290, steps={509: 4402})
ask(290, 4402, 5909, 6604, 1119)
discover(1120, HIDDEN_OFFICE)
find(2858, PATROL_REGISTER, HIDDEN_OFFICE)
ask(290, 4531, 5910, 4532, 2859, needs=f'PO={PATROL_REGISTER}&Qo!2859', take=[(PATROL_REGISTER, 1)])
state(AMAYIRO, 290, 509, ('Qo=2859', 4544))
greet(COMMANDER, 290, STEP, 'ONGOING', 4539, step_id=509, map_id=GRAVEYARD)
ask(290, 4539, 3921, None, needs='Qo=2859',
    fight=[(GRAVEYARD_WARRIOR, 1), (GRAVEYARD_WARRIOR, 2), (GRAVEYARD_KILLER, 1), (GRAVEYARD_KILLER, 2)])
defeat_there(2860, GRAVEYARD_WARRIOR, 2, GRAVEYARD)
come_back(AMAYIRO, 2861)
talk(AMAYIRO, 290, done=4546)

# ---------------------------------------------------------------- 289 « La Grafioze. »
GRIMOIRE = 10024
mission(289, 4536, 508, 933, accept=3923)
reply(3923, start=289, when='Qa!289')
visit(DANATHOR, 1117)
talk(DANATHOR, 289, steps={508: 6600, 933: 6600})
ask(289, 1998, 5911, 4533, 1118, compass=PLANT_PRISON[0])
discover(2863, PLANT_PRISON[0])
find(2864, GRIMOIRE, PLANT_PRISON[1])
ask(289, 6600, 5912, 4676, 2865, needs=f'PO={GRIMOIRE}', take=[(GRIMOIRE, 1)])
say(6601, 5912)

# ---------------------------------------------------------------- 291 « Attaque à retardement. »
ATTACK_PLAN, CANCEL_ORDER = 9103, 10092
mission(291, 4537, 510, 956, waiting=4547, accept=5913)
say(4537, 5914)
reply(5914, 4538)
say_only(4538, 5913)
reply(5913, start=291, when='Qa!291')
find(1121, ATTACK_PLAN, BRAKMAR_TOWER[0])
find(2983, CANCEL_ORDER, BRAKMAR_TOWER[1])
ask(291, 4547, 3925, 4548, 1122, needs=f'Qo=2981&Qo=2982&Qo=2998&Qo=2999&PO={CANCEL_ORDER}', take=[(CANCEL_ORDER, 1)])

# ---------------------------------------------------------------- 293 « Une rumeur intéressante. »
SHELLS, GLOUTOBURG, GLOUTOBURG_RECIPE, KOKOKO_NUT, ALCHEMY = (2609, 2610, 2611, 2613), 9968, 9967, 997, 23
item(GLOUTOBURG, GLOUTOBURG_RECIPE)
mission(293, 4561, 512, 513, 934, waiting=4562)
talk(AMAYIRO, 293, steps={935: 4534})
ask(293, 4557, 3935, 4558, 1126)
talk(RIPATE, 293, steps={513: 4559})
ask(293, 4559, 3508, 4560, 1127, take=[(shell, 1) for shell in SHELLS])
ask(293, 4559, 5915, 4560, 1127, kamas=10000)
ask(293, 402, 5635, 6368)
ask(293, 6368, 5634, 6369)
ask(293, 6369, 6165, 6370)
ask(293, 6370, 6166, 6371, 2866)
ask(293, 102, 5636, 6372, 2867, give=[(GLOUTOBURG_RECIPE, 1)], unless=GLOUTOBURG_RECIPE)
recipe(ALCHEMY, GLOUTOBURG, {7045: 5, 2632: 1, 1974: 10})
show_items(2868, AMAYIRO, KOKOKO_NUT, 50)
ask(293, 4534, 5916, 4535, 1128, needs='Qo=2868')

# ---------------------------------------------------------------- 294 « Investigations à Moon. »
FOURBACOIFFE = 6764
mission(294, 4567, 514, waiting=4568)
talk(TURORTE, 294, steps={514: 4675})
state(TURORTE, 294, 514, (f'Qo!1129&PO={FOURBACOIFFE}&PO={GLOUTOBURG}', 4570), ('Qo=1129', 4571))
ask(294, 4570, 3938, 4571, 1129, take=[(GLOUTOBURG, 1)])
ask(294, 4571, 3939, 4572)
ask(294, 4572, 3940, 4573)
ask(294, 4573, 3941, 4574)
ask(294, 4568, 3945, 4569, 1130, needs='Qo=1129')

# ---------------------------------------------------------------- 295 « Manière douce. »
FISH_SALAD, FISH_SALAD_RECIPE, FISHMONGER = 10083, 10026, 135
item(FISH_SALAD, FISH_SALAD_RECIPE)
client_quest(295, _515=(1131, 1132, 2869))
mission(295, 4575, 515, waiting=4576)
ask(295, 523, 5638, 6374, 1131, give=[(FISH_SALAD_RECIPE, 1)], unless=FISH_SALAD_RECIPE)
recipe(FISHMONGER, FISH_SALAD, {1780: 2, 1765: 3, 1736: 2, 1974: 4, 993: 2})
talk(TURORTE, 295, steps={515: 4570})
ask(295, 4570, 5917, 4551, 1132, needs='Qo!1132', take=[(FISH_SALAD, 1)])
come_back(AMAYIRO, 2869)
talk(AMAYIRO, 295, done=4577)

# ---------------------------------------------------------------- 296 « Histoires de tortues. »
mission(296, 4581, 936, 516, waiting=4584)
ask(296, 1150, 3954, 4634, 2870)
visit(FIRE_BWAK, 2871)
talk(FIRE_BWAK, 296, steps={936: 6377})
come_back(OSHIMO, 2872)
state(OSHIMO, 296, 936, ('Qo=2870', 4634))
talk(OSHIMO, 296, visit={516: 6378}, steps={516: 6378})
talk(LENALD, 296, steps={516: 4552})
ask(296, 4552, 5918, 4587, 1133)

# ---------------------------------------------------------------- 302 « Bandanarthrie. »
TORN_BANDANA, MENDED_BANDANA, CLOTH_RECIPE, DYE_RECIPE, PATCH_CLOTH, ORANGE_DYE = 9109, 10032, 10028, 10029, 10030, 10031
TAILOR_BOOK, WA_WABBIT, SEWING = 966, 180, 64
item(TORN_BANDANA, MENDED_BANDANA, CLOTH_RECIPE, DYE_RECIPE, PATCH_CLOTH, ORANGE_DYE)
client_quest(302, _523=(1144, 1145), _937=(2873, 2874, 2875, 2876, 2877))
mission(302, 4607, 523, 937, waiting=4608, accept=3970)
reply(3970, 4608, start=302, earn=1000, when='Qa!302')
drop(WA_WABBIT, TORN_BANDANA, 302)
ask(302, 4608, 3971, 4609, 1144, 1145, needs=f'PO={TORN_BANDANA}&Qo!1145')
ask(302, 1245, 5920, 4554, 2873, needs='Qo!2873')
ask(302, 459, 5921, 4555, 2874, needs='Qo!2874')
state(SOSH, 302, 937, ('Qo=2875', 4580), ('Qo=2874', 4555))
ask(302, 4555, 5922, 4580, 2875, take=[(TAILOR_BOOK, 1)], give=[(CLOTH_RECIPE, 1), (DYE_RECIPE, 1)])
recipe(SEWING, PATCH_CLOTH, {409: 5, 646: 5, 418: 3, 1690: 3, 643: 1})
recipe(ALCHEMY, ORANGE_DYE, {1686: 1, 1689: 1, 2455: 10, 1805: 5})
ask(302, 4580, 5923, 4582, 2876, 2877, take=[(PATCH_CLOTH, 1), (ORANGE_DYE, 1), (TORN_BANDANA, 1)],
    give=[(MENDED_BANDANA, 1)])

# ---------------------------------------------------------------- 298 « Course-poursuite. »
DANATHOR_LETTER, BONTA_SECRETS, WOUNDED_SPY_MONSTER, BRAKMAR_AGENT = 9105, 9106, 1139, 1140
item(DANATHOR_LETTER, BONTA_SECRETS)
mission(298, 4591, 519, waiting=4592, accept=3956)
reply(3956, 4592, start=298, give=[(DANATHOR_LETTER, 1)], when='Qa!298', compass=BONTA_ROAD)
talk(WOUNDED_SPY, 298, steps={519: 4593})
ask(298, 4593, 3957, None, fight=[(WOUNDED_SPY_MONSTER, 1), (BRAKMAR_AGENT, 1)])
drop(BRAKMAR_AGENT, BONTA_SECRETS, 298)
defeat(1138, BRAKMAR_AGENT)
ask(298, 4592, 3959, 4595, 1139, needs=f'PO={BONTA_SECRETS}', take=[(BONTA_SECRETS, 1)])
state(DANATHOR, 298, 519, (f'PO={BONTA_SECRETS}', 4597))
ask(298, 4597, 3961, 4598, 1139, needs=f'PO={BONTA_SECRETS}', take=[(BONTA_SECRETS, 1)], earn=10000)

# ---------------------------------------------------------------- 299 « A la poursuite d'Octolliard rouge. »
SPY_ORDERS, BRAKMAR_SECRETS, MISSION_ORDER, PURSUER = 9107, 9108, 10033, 1141
item(SPY_ORDERS, BRAKMAR_SECRETS, MISSION_ORDER)
client_quest(299, _520=(1140,), _521=(1143, 2878, 3234), _952=(1141, 2879))
mission(299, 4599, 520, 521, 952, accept=3964)
reply(3964, start=299, give=[(SPY_ORDERS, 1)], when='Qa!299', compass=BRAKMAR_ROAD)
discover(1140, BRAKMAR_ROAD)
visit(RUNAWAY_SPY, 1143)
talk(RUNAWAY_SPY, 299, steps={521: 4600})
ask(299, 4600, 3968, None, fight=[(PURSUER, 1)] * 3, needs='Qo!2878')
defeat(2878, PURSUER, 3)
drop(PURSUER, BRAKMAR_SECRETS, 299)
come_back(RUNAWAY_SPY, 3234)
talk(RUNAWAY_SPY, 299, visit={952: 4600}, steps={952: 4600})
ask(299, 1061, 5925, 4583, 2879, needs='Qo!2879')
ask(299, 4599, 5926, 4585, 1141, needs=f'PO={BRAKMAR_SECRETS}', take=[(BRAKMAR_SECRETS, 1)])

# ---------------------------------------------------------------- 303 « Une Corne Edfrit sans sel. »
HORN, IOP_MONSTER = 9110, 1142
item(HORN)
client_quest(303, _524=(1146, 1147), _525=(1148, 2880))
mission(303, 4610, 524, waiting=4612, accept=3972)
reply(3972, start=303, when='Qa!303')
talk(TURORTE, 303, steps={524: 4570})
state(TURORTE, 303, 524, ('Qo=1146', 4611))
ask(303, 4570, 5927, 4601, needs=f'PO={MENDED_BANDANA}')
ask(303, 4601, 5928, 4611, 1146, take=[(MENDED_BANDANA, 1)])
talk(IOP, 303, steps={524: 4614})
ask(303, 4614, 3973, 4615)
redirect(4615, ('PS=1', 4613))
ask(303, 4615, 3974, None, fight=[(IOP_MONSTER, 1)])
ask(303, 4613, 5930, None, fight=[(IOP_MONSTER, 1)])
defeat(1147, IOP_MONSTER)
find(2880, HORN, MOON_BEACH[1])
talk(AMAYIRO, 303, steps={525: 4612})
ask(303, 4612, 3975, 4616, 1148, needs=f'Qo=2880&PO={HORN}')

# ---------------------------------------------------------------- 304 « Un sombre pouvoir. »
AX_LIST, RITUAL_RESULT = 10034, 10035
RITUAL = [(1335, 5), (311, 10), (7059, 10), (519, 4), (472, 2), (1337, 4)]
item(AX_LIST, RITUAL_RESULT)
client_quest(304, _526=(1149,), _938=(2881, 2882, 2883, 2884), _939=(1150,))
mission(304, 4617, 526, 938)
talk(MAGE_AX, 304, steps={526: 4618, 938: 4602, 939: 4603})
ask(304, 4618, 5932, 4619, 1149, needs=f'PO={HORN}', give=[(AX_LIST, 1)])
discover(2884, ALCHEMISTS_CELLAR)
ask(304, 4602, 5934, 4605, needs='Qo!2882')
ask(304, 4602, 5933, 4603, 2881, 2882, 2883, needs='Qo=2884&Qo!2882', take=RITUAL, give=[(RITUAL_RESULT, 1)])
talk(AMAYIRO, 304, steps={939: 4620})
ask(304, 4620, 3978, 4621, 1150)

# ---------------------------------------------------------------- 333 « Le subterfuge de la corne. »
MITETERS, ROYAL_GREASE = 9265, 9266
item(MITETERS, ROYAL_GREASE)
client_quest(333, _572=(1260, 1261, 1262, 1263, 1264), _573=(1265, 1266, 2885))
mission(333, 4880, 572, waiting=4882)
for friend, objective, answer in ((336, 1260, 4883), (TURE_INGE, 1261, 4886), (MARGE, 1262, 4885), (186, 1263, 4884)):
    visit(friend, objective)
    state(friend, 333, 572, (f'Qo={objective}', answer))
come_back(AMAYIRO, 1264, 2885)
for craqueleur in (106, 293, 669):
    drop(craqueleur, MITETERS, 333)
for royal_jelly in (58, 85, 86, 430):
    drop(royal_jelly, ROYAL_GREASE, 333)
bring(1265, AMAYIRO, MITETERS, 3)
bring(1266, AMAYIRO, ROYAL_GREASE)
talk(AMAYIRO, 333, visit={573: 4887}, steps={573: 4890}, done=4892, finished=4892)
