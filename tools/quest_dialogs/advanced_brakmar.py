"""Suite des quêtes d'Oto Mustam : la corruption de Xephirès, le sabotage de la milice de Bonta et la Corne Edfrit."""
from .missions import Missions, ask
from .script import (bring, city_quest, client_quest, come_back, defeat, defeat_there, discover, drop, escort, fighter,
                     find, greet, item, leave, lose, npc, open_recipe, place,
                     recipe, redirect, reply, say, say_only, show_items, state, talk, visit, OFFER)

# Les quêtes se suivent dans cet ordre, après la dernière de la première série. Quand plusieurs se partagent un rang,
# ce que fait le joueur décide de la seule qu'il jouera ; les étapes sans récompense du client ne montent pas le niveau.
PREVIOUS = 414
ORDER = ((246,), (247,), (248,), (250,), (251,), (252,), (253,), (249, 254), (255,), (256,), (445,), (267,), (268,),
         (446,), (270,), (271,), (272, 273, 274), (275,), (276,), (277,), (278,), (279,), (305,), (306,), (307,), (308,), (309,),
         (310,), (311,), (313,), (314,), (315,), (317,))
WITHOUT_LEVEL = (253, 271, 310)
FIRST_LEVEL = 42
ACCEPT = 3764
BRAKMAR, OTO = 2, 183
BAGRUTTE, ECALINE, KATE, XELORA, PARO, MARGE, MILONE, EXORAM, KELOG = 292, 1108, 1109, 1091, 315, 241, 277, 962, 51
SABINE, JAILER, STARKY, KLAKO, PIETINOR, XEPHIRES, THIEF_CHIEF = 1092, 1093, 804, 771, 805, 963, 1094
BOYRUN, PANDALIDA, BOYOWA, REKOJEL, JIAYE, UGLY_LASS, DIVAD, WELL_KEEPER = 682, 1090, 625, 259, 323, 1096, 684, 1097
KAD, KAFFRA, YBUR, MULIC, KOSUKE, LATEM_SA, SPY_CHIEF, HIGHLAMBERT = 973, 310, 1098, 365, 256, 600, 968, 1099
TACTICIAN, RIYOU, MIGHTY_GUARD, OTHO, NORB, NARA, CONVOY_CHIEF = 969, 1100, 970, 111, 971, 972, 1101
LILY, BANWANA, VERUMACHA, SQUALE, SIMGOOD, KARTIER = 134, 668, 743, 745, 91, 739
RIPATE, TURORTE, OSHIMO, FIRE_BWAK, LELIEVWE, FIDJI, LARRY, WOUNDED_SPY = 711, 977, 297, 1102, 1103, 766, 201, 979
RUNAWAY_SPY, RUCAR, SIM, SADIDA, BRULI, TRAPE, SAM_CROA, MERLAN = 981, 274, 1104, 984, 312, 1115, 463, 1010
BRANK, MAXY, ROTTANCE, DUGROS = 246, 249, 250, 252

# Le client n'a que leur nom : ils ont le dessin de leur monstre, de leur classe ou de leurs semblables.
npc(EXORAM, 'Exoram', 40)
npc(JAILER, 'Geôlier de Sabine', 1205)
npc(UGLY_LASS, 'Nana moche qui rit', 51, 1)
npc(WELL_KEEPER, 'Gardien du puits', 20)
npc(SPY_CHIEF, 'Chef des espions', 40)
npc(HIGHLAMBERT, 'Highlambert', 1056)
npc(TACTICIAN, 'Tacticien de Bonta', 30)
npc(MIGHTY_GUARD, 'Puissant milicien bontarien', 1192)
npc(CONVOY_CHIEF, 'Chef du convoi', 1191)
npc(SADIDA, 'Sadida en cape bontarienne', 100)
npc(TRAPE, 'Trape', 41, 1)

BAGRUTTE_TAVERN, TOWER_FLOOR, THICKET, NORTH_OF_THICKET = 6064, 6361, 2146, 2142
GOBLIN_CAMP, GOBLIN_PEN, ESCAPE_ROUTE, TRACKS, LEDGE, SRAM_TEMPLE = 9479, 9481, 8617, 2065, 12032, 748
DRUNKEN_PANDAWA, SABINE_HOUSE, SABINE_JAIL, ALCHEMISTS = 8195, 12034, 12036, 7598
THIEVES_DEN, THIEVES_CHIEF_ROOM, PANDALIDA_HOME, PANDALIDA_ROOMS = 12038, 12040, 7985, (12041, 12042, 12043)
YOUNGSTERS_DEN, YOUNGSTERS_ROOM, WELL_TUNNEL, WELL = 12044, 12050, 12053, 12054
BATTLEFIELD, ARMOURY, ARMOURY_STORE, LATEM_FORGE, FORGE_STREET = 4529, 12055, 12056, 7614, 7441
SPY_CORNER, HIDEOUT, HIDEOUT_BOTTOM, LIBRARY, LIBRARY_ROOM, RIYOU_ROOM = 9278, 12058, 12060, 8760, 8729, 8759
AMBUSH, ASTRUB_ROAD, PORCOS_MINE, NARA_CAVE, CONVOY, BANWANA_BOAT = 3433, 3631, 12062, 1037, 3277, 8182
KENNEL_ISLET, SKELETON_ISLE, SPECIAL_FORGE, BONTA_ROAD, BRAKMAR_ROAD = 269, 783, 12066, 2770, 4837
BAKERS_STREET, KANIGROU_PLAIN, CAULDRON, MOON_STATUE = 4630, 4464, 12068, 1118
GAMING_ROOM, MINERS_MARKET = 12079, 5311
place(EXORAM, THICKET)
place(EXORAM, LEDGE)
place(EXORAM, SRAM_TEMPLE)
place(KELOG, GOBLIN_PEN)
place(XEPHIRES, DRUNKEN_PANDAWA)
place(JAILER, SABINE_JAIL)
place(STARKY, SABINE_JAIL)
place(THIEF_CHIEF, THIEVES_CHIEF_ROOM)
place(UGLY_LASS, YOUNGSTERS_ROOM)
place(WELL_KEEPER, WELL)
place(SPY_CHIEF, SPY_CORNER)
place(HIGHLAMBERT, HIDEOUT_BOTTOM)
place(TACTICIAN, LIBRARY_ROOM)
place(MIGHTY_GUARD, ASTRUB_ROAD)
place(CONVOY_CHIEF, CONVOY)
place(LELIEVWE, SKELETON_ISLE)
place(RUCAR, BAKERS_STREET)
place(SIM, KANIGROU_PLAIN)
place(SADIDA, MOON_STATUE)
place(MAXY, 4604)
place(MAXY, GAMING_ROOM)
place(ROTTANCE, 5125)
place(TRAPE, MINERS_MARKET)

GOBLIN, SABINE_MONSTER, THIEF, THIEF_CHIEF_MONSTER, JISSEY = 178, 2632, 1117, 2633, 2673
UGLY_LASS_MONSTER, UGLY_SRAM, SIAOM, WELL_KEEPER_MONSTER = 2634, 2635, 2640, 2636
BONTA_WARRIOR, TACTICIAN_MONSTER, MIGHTY_GUARD_MONSTER, NARA_MONSTER = 1124, 2749, 1128, 1129
CONVOY_GUARD, CONVOY_CHIEF_MONSTER, TURORTE_MONSTER, PURSUER, SADIDA_MONSTER = 2643, 2644, 1138, 1143, 1144
# Monstres que la base laissait à dix points de vie, sans un sort.
fighter(8, SABINE_MONSTER, JISSEY, UGLY_LASS_MONSTER, UGLY_SRAM, SIAOM, WELL_KEEPER_MONSTER, BONTA_WARRIOR,
        TACTICIAN_MONSTER, MIGHTY_GUARD_MONSTER, NARA_MONSTER, CONVOY_GUARD, CONVOY_CHIEF_MONSTER, TURORTE_MONSTER,
        PURSUER, SADIDA_MONSTER)

ALCHEMY, POLISH, BAKING, MILLING, BUTCHERY, FISHMONGER, HANDYMAN, SHOVELS, WANDS, CRUSHING = (
    23, 48, 27, 47, 134, 135, 171, 21, 16, 121)

QUESTS = [quest_id for choices in ORDER for quest_id in choices]
level = FIRST_LEVEL - 1
for choices in ORDER:
    level += choices[0] not in WITHOUT_LEVEL
    for quest_id in choices:
        city_quest(quest_id, BRAKMAR, level)
MISSIONS = Missions(BRAKMAR, OTO, ACCEPT, {quest_id: previous for previous, choices in zip(((PREVIOUS,),) + ORDER, ORDER)
                                           for quest_id in choices})
mission, report = MISSIONS.mission, MISSIONS.report
# Celles que lance une autre réponse : Oto donne un objet, ou une autre question vient avant.
STARTED_ELSEWHERE = (253, 249, 254, 255, 256, 445, 446, 271, 272, 273, 274, 310, 311, 314, 315, 317)
accepted = [quest_id for quest_id in QUESTS if quest_id not in STARTED_ELSEWHERE]
reply(ACCEPT, start=accepted, when='&'.join(f'Qa!{quest_id}' for quest_id in accepted))


def gendered(quest_id, question, answer, for_men, for_women, *objectives, **effects):
    """Réponse dont la suite s'adresse à un homme ou à une femme."""
    redirect(for_men, ('PS=1', for_women))
    ask(quest_id, question, answer, for_men, *objectives, **effects)


# ---------------------------------------------------------------- 246 « Triple X. »
TORN_PAPER = 9060
client_quest(246, _442=(1016,), _889=(2620, 2621, 2622), _443=(1017,))
mission(246, 4266, 442, 889)
find(1016, TORN_PAPER, TOWER_FLOOR)
discover(2620, BAGRUTTE_TAVERN)
ask(246, 6443, 5431, 6212)
gendered(246, 6444, 5425, 6207, 6208)
ask(246, 6207, 5427, 6209)
ask(246, 6208, 5429, 6210)
ask(246, 4523, 5424, 6206)
ask(246, 6206, 5433, 6213)
ask(246, 6213, 5434, 6214, 2621, kamas=2000)
ask(246, 6213, 5435, 6214, 2621)
ask(246, 6215, 5437, 6216)
ask(246, 6215, 5436, 6217)
ask(246, 6217, 5438, 6218, 2622, needs='Qo=2621')
report(246, 443, 4266, 3766, 4267, 1017, needs=f'Qo!1017&PO={TORN_PAPER}', take=[(TORN_PAPER, 1)])

# ---------------------------------------------------------------- 247 « X comme Xephirès. »
client_quest(247, _444=(1018, 1019, 1020, 1021, 1022, 2623, 2624, 2625, 1023), _445=(1024,), _446=(1025,),
             _890=(1026, 2627), _891=(2628,))
mission(247, 4268, 445, 446, 890, waiting=6227)
talk(OTO, 247, steps={444: 4276, 891: 4281})
for tavern, answer, rumour, objective in ((932, 5440, 4273, 1021), (1276, 5441, 4270, 1022), (4420, 5442, 4271, 1018),
                                          (1530, 5444, 4272, 2623), (5169, 5445, 4275, 1019), (1149, 5443, 6219, 1020)):
    ask(247, tavern, answer, rumour, objective)
ask(247, 1245, 5446, 6220)
ask(247, 6220, 5447, 6221, 2624)
ask(247, 6220, 5448, 6222)
ask(247, 935, 5449, 6223)
ask(247, 6223, 5450, 6224)
ask(247, 6224, 5451, 6225, 2625)
ask(247, 6224, 5452, 6226, 2625)
ask(247, 4276, 5453, 6227, 1023, compass=THICKET,
    needs='&'.join(f'Qo={objective}' for objective in (1018, 1019, 1020, 1021, 1022, 2623, 2624, 2625)))
talk(EXORAM, 247, steps={445: 4277, 446: 6228})
ask(247, 4277, 5439, 4278)
ask(247, 4278, 5454, 6228, 1024)
discover(1025, NORTH_OF_THICKET)
discover(1026, THICKET)
discover(2627, THICKET)
ask(247, 4281, 5455, 6229, 2628)

# ---------------------------------------------------------------- 248 « Opération commando. »
CLIMBING_ROPE, EXORAM_ITEM, XEPHIRES_FILE = 9935, 9061, 9062
client_quest(248, _447=(2629, 2630, 2631), _448=(1027, 2632, 2633, 2634), _892=(2635, 2636), _918=(2637, 2638))
mission(248, 6248, 447, 448, 892, 918, waiting=4282)
discover(2629, GOBLIN_CAMP, GOBLIN_PEN)
discover(2630, GOBLIN_PEN)
greet(KELOG, 248, 2, 'ONGOING', 6233, step_id=447, map_id=GOBLIN_PEN)
greet(KELOG, 248, 2, 'ONGOING', 6234, step_id=448, map_id=GOBLIN_PEN)
ask(248, 6233, 5456, 6230)
ask(248, 6230, 5457, 6231)
ask(248, 6231, 5458, 6232)
ask(248, 6232, 5459, None, fight=[(GOBLIN, 3), (GOBLIN, 4), (GOBLIN, 5)])
ask(248, 6233, 5461, None, fight=[(GOBLIN, 3), (GOBLIN, 4), (GOBLIN, 5)])
defeat_there(2631, GOBLIN, 3, GOBLIN_PEN)
recipe(HANDYMAN, CLIMBING_ROPE, {425: 30, 643: 5, 2656: 1})
discover(1027, ESCAPE_ROUTE)
discover(2632, TRACKS)
escort(2633, CLIMBING_ROPE, TRACKS)
discover(2634, LEDGE)
state(EXORAM, 248, 892, ('Qo=2635', 6237))
talk(EXORAM, 248, steps={448: 4283, 892: 4283, 918: 6238})
ask(248, 4283, 5460, 6235)
ask(248, 6235, 5465, 6236)
ask(248, 6236, 5466, 6237, 2635, needs='Qo!2635', take=[(CLIMBING_ROPE, 1)])
ask(248, 6237, 5467, None, needs='Qo=2635', give=[(EXORAM_ITEM, 1)], unless=EXORAM_ITEM, compass=SRAM_TEMPLE)
escort(2636, EXORAM_ITEM, SRAM_TEMPLE)
ask(248, 6238, 5468, 6239, 2637, needs='Qo!2637', give=[(XEPHIRES_FILE, 1)])
state(EXORAM, 248, 918, ('Qo=2637', 6240))
report(248, 918, 4282, 5469, 4286, 2638, needs=f'Qo=2637&PO={XEPHIRES_FILE}', take=[(XEPHIRES_FILE, 1)])

# ---------------------------------------------------------------- 250 « Rencontre du premier type. »
MILONE_LIST = 9063
client_quest(250, _451=(1031, 1032), _452=(1033, 2639, 1034))
mission(250, 4291, 451, waiting=4292)
talk(OTO, 250, steps={452: 4294})
talk(XEPHIRES, 250, steps={451: 4288}, finished=4309)
ask(250, 4288, 3778, 4289, 1031)
ask(250, 4292, 3781, 4293, 1032, needs='Qo=1031')
ask(250, 935, 5470, 6241, 2639)
ask(250, 1118, 3779, 4290)
ask(250, 4290, 5472, 6244)
ask(250, 6244, 5473, 6245)
ask(250, 6245, 5474, 6246)
ask(250, 6246, 5475, None, 1033, give=[(MILONE_LIST, 1)], unless=MILONE_LIST)
ask(250, 4294, 3782, 4295, 1034, needs=f'Qo=2639&PO={MILONE_LIST}', take=[(MILONE_LIST, 1)])

# ---------------------------------------------------------------- 251 « Joyau... ze fête. »
GOLD_INGOT, MOTHER_OF_PEARL, ROYAL_DROOL, ROYAL_GOBBALL = 745, 9941, 9064, 147
client_quest(251, _453=(1035, 1036, 1039, 2641))
mission(251, 4296, 453, waiting=4300)
show_items(1035, OTO, GOLD_INGOT, 5)
show_items(1036, OTO, MOTHER_OF_PEARL)
show_items(1039, OTO, ROYAL_DROOL)
drop(ROYAL_GOBBALL, ROYAL_DROOL, 251)
ask(251, 4300, 5476, 6247, 2641, needs='Qo=1035&Qo=1036&Qo=1039')

# ---------------------------------------------------------------- 252 « Le cristal de Kain Dharyn. »
SABINE_ITEM, CRYSTAL, ENCHANTED_CRYSTAL, HARMONY, GUST_POTION, KOBALITE = 9993, 9946, 9947, 1478, 1342, 6458
client_quest(252, _455=(1040, 2642), _953=(2643, 2644), _893=(2645, 2646), _894=(2647,), _895=(2648, 2649, 2650, 2651),
             _896=(2652, 2653, 2654, 2655))
mission(252, 4297, 455, 953, 893, 894, 895, 896, waiting=4298)
ask(252, 4297, 5478, 6255)
redirect(4301, ('PS=1', 6250))
ask(252, 4298, 3787, 4301, needs='Qo!2643&Qo!2648')
talk(SABINE, 252, steps={455: 6249})
ask(252, 6249, 5483, 6254)
ask(252, 6254, 5484, None, fight=[(SABINE_MONSTER, 1)])
defeat_there(1040, SABINE_MONSTER, 1, SABINE_HOUSE)
defeat(2642, SABINE_MONSTER)
drop(SABINE_MONSTER, SABINE_ITEM, 252)
state(OTO, 252, 953, ('Qo=2643', 6251))
ask(252, 4298, 5480, 6251, 2643, needs=f'PO={SABINE_ITEM}', take=[(SABINE_ITEM, 1)])
ask(252, 6251, 5481, 6252, needs='Qo=2643')
ask(252, 6252, 5482, 6253, 2644)
ask(252, 3320, 5486, 6256)
ask(252, 6256, 5487, 6257, 2645, compass=8779)
ask(252, 3160, 5488, 6258)
ask(252, 6258, 5489, 6259, 2646)
discover(2647, SABINE_JAIL)
visit(JAILER, 2648)
talk(JAILER, 252, visit={895: 6260}, steps={895: 6260})
ask(252, 6260, 5490, 6261)
ask(252, 6261, 5491, 6262)
ask(252, 3160, 5492, 6263, needs='Qo=2648')
ask(252, 6263, 5493, 6264)
ask(252, 6264, 5494, None, 2649, kamas=2000, refused=6265, compass=SABINE_JAIL)
greet(STARKY, 252, 1, 'ONGOING', 6266, step_id=895, map_id=SABINE_JAIL, expression='Qo=2649&Qo!2650')
ask(252, 6266, 5495, 6267)
ask(252, 6267, 5496, None, 2650, give=[(CRYSTAL, 1)], unless=CRYSTAL)
ask(252, 4298, 5497, 6268, 2651, needs=f'Qo=2650&PO={CRYSTAL}')
recipe(ALCHEMY, ENCHANTED_CRYSTAL, {CRYSTAL: 1, ROYAL_DROOL: 1, HARMONY: 1, GUST_POTION: 1, KOBALITE: 1})
escort(2652, ENCHANTED_CRYSTAL, ALCHEMISTS)
ask(252, 4298, 5500, 6270, 2653, 2654, 2655, needs=f'Qo=2652&PO={ENCHANTED_CRYSTAL}', earn=5000,
    take=[(ENCHANTED_CRYSTAL, 1), (GOLD_INGOT, 5), (MOTHER_OF_PEARL, 1)])

# ---------------------------------------------------------------- 253 « Cambriolage. », puis 249 ou 254
LETTER_FOR_MILONE, THIEF_LETTER, THIEF_SHINBONE, FEUDALA_GETA = 9065, 9066, 9948, 7244
mission(253, 4314, 456, waiting=4322, accept=3798)
reply(3798, start=253, give=[(LETTER_FOR_MILONE, 1)], when='Qa!253')
state(MILONE, 253, 456, (f'PO={THIEF_LETTER}', 4320), ('Qo=1043', 4321))
talk(MILONE, 253, steps={456: 4315})
ask(253, 4315, 3799, None, fight=[(THIEF, 3), (THIEF, 4), (THIEF, 5)])
lose(1043, THIEF)
ask(253, 4320, 5464, None, 1041, 1043, needs=f'PO={THIEF_LETTER}', take=[(THIEF_LETTER, 1)], start=249,
    compass=THIEVES_DEN)
ask(253, 4321, 5629, None, 1041, start=254)

# ---------------------------------------------------------------- 249 « La récompense du compétent. »
client_quest(249, _449=(1028, 1038, 2656))
talk(OTO, 249, steps={449: 4323})
discover(1028, THIEVES_DEN)
state(THIEF_CHIEF, 249, 449, ('Qo=1038', 6275))
talk(THIEF_CHIEF, 249, steps={449: 6271})
ask(249, 6271, 5501, 6272)
ask(249, 6272, 5502, 6273)
ask(249, 6272, 5503, 6274)
ask(249, 6272, 5504, None, fight=[(THIEF_CHIEF_MONSTER, 1), (THIEF, 1), (THIEF, 2)])
ask(249, 6273, 5505, 6275, 1038, kamas=2000)
ask(249, 6274, 5506, 6276)
ask(249, 6274, 5508, 6276)
ask(249, 6274, 5509, 6278, 1038)
defeat(1038, THIEF_CHIEF_MONSTER)
ask(249, 4323, 5512, 6280, 2656, needs=f'Qo=1038&PO={THIEF_SHINBONE}', take=[(THIEF_SHINBONE, 1)])
ask(249, 4323, 5513, 6281, 2656, needs=f'Qo=1038&PO!{THIEF_SHINBONE}')

# ---------------------------------------------------------------- 254 « La punition de l'incompétent. »
client_quest(254, _457=(1042, 2658))
talk(OTO, 254, steps={457: 4323})
bring(1042, MILONE, FEUDALA_GETA)
ask(254, 4323, 5510, 6279, 2658, needs='Qo=1042')

# ---------------------------------------------------------------- 255 « Livraison rapide. »
LETTER_FOR_XEPHIRES, TRA_KHBEN_DOUGH = 9067, 9949
client_quest(255, _458=(1044, 1045), _897=(2659, 2974, 2975, 2660, 2992), _898=(2661, 2662))
mission(255, 4324, 458, 897, 898, waiting=4328, accept=3805)
reply(3805, start=255, give=[(LETTER_FOR_XEPHIRES, 1)], when='Qa!255')
discover(1044, DRUNKEN_PANDAWA)
ask(255, 2844, 5514, 6283, needs='Qo!1045')
ask(255, 6283, 5515, 6284, 1045, kamas=500, compass=PANDALIDA_HOME)
ask(255, 6283, 5516, None)
ask(255, 2844, 6147, 4488, needs='Qo=1045')
ask(255, 4488, 6148, 4487, kamas=500)
open_recipe(CRUSHING, TRA_KHBEN_DOUGH, {386: 15, 2630: 5, 8309: 1})
for objective, room in zip((2659, 2974, 2975), PANDALIDA_ROOMS):
    leave(objective, TRA_KHBEN_DOUGH, room)
state(PANDALIDA, 255, 897, ('Qo=2660', 6285), ('Qo=2659&Qo=2974&Qo=2975', 6282))
ask(255, 6282, 5518, 6285, 2660)
ask(255, 6285, 6189, None, fight=[(JISSEY, 1)])
defeat(2992, JISSEY)
visit(PANDALIDA, 2661)
talk(PANDALIDA, 255, visit={898: 6286}, steps={898: 6286})
ask(255, 4328, 3806, 4329, 2662, needs='Qo=2661', take=[(LETTER_FOR_XEPHIRES, 1)])

# ---------------------------------------------------------------- 256 « Le moment de vérité. »
MILONE_JEWEL, NEW_LETTER, GOODS = 9068, 9069, 10089
client_quest(256, _459=(1046, 2978, 2663), _460=(1048,), _899=(2664, 2665, 2768), _900=(2666, 2667, 2668))
mission(256, 4333, 459, accept=3808)
reply(3808, start=256, give=[(MILONE_JEWEL, 1), (NEW_LETTER, 1)], when='Qa!256')
state(XEPHIRES, 256, 459, ('Qo=2978', 6287), ('Qo=1046', 4334))
talk(XEPHIRES, 256, steps={459: 4332, 460: 4338})
ask(256, 4332, 3809, 4334, 1046, needs='Qo!1046', take=[(NEW_LETTER, 1)], give=[(GOODS, 1)], compass=8255)
ask(256, 2521, 6158, None, 2978, needs='Qo!2978', take=[(GOODS, 1)], compass=DRUNKEN_PANDAWA)
ask(256, 6287, 5524, 4338, 2663, take=[(MILONE_JEWEL, 1)])
state(OTO, 256, 900, (f'PO={MILONE_JEWEL}', 6291))
talk(OTO, 256, steps={460: 4335, 899: 6288, 900: 6288})
ask(256, 4335, 5527, 4336)
ask(256, 4336, 5528, 6293)
ask(256, 4335, 5520, 6288, 1048)
ask(256, 1123, 5521, 6289)
ask(256, 6289, 5522, 6290, 2664, kamas=1000, compass=YOUNGSTERS_DEN)
ask(256, 6289, 5523, None)
discover(2665, YOUNGSTERS_DEN)
visit(JIAYE, 2768)
discover(2666, YOUNGSTERS_ROOM)
talk(UGLY_LASS, 256, steps={900: 6294})
ask(256, 6294, 5529, 6295)
ask(256, 6294, 5530, None)
ask(256, 6295, 5531, None, fight=[(UGLY_LASS_MONSTER, 1), (UGLY_SRAM, 1), (SIAOM, 1)])
defeat(2667, UGLY_LASS_MONSTER)
ask(256, 6291, 5526, 6292, 2668, needs=f'Qo=2667&PO={MILONE_JEWEL}', take=[(MILONE_JEWEL, 1)])

# ---------------------------------------------------------------- 445 « Les 7 bandits. »
IMPURE_STONES, STONES, SOUL_STONE = (9950, 9951, 9952), (9953, 9954, 9955), 9956
RAW_RECIPE, POLISHED_RECIPE = 10519, 10520
DARK_BAKER, DARK_SMITH, DARK_MINER, MASTER_VAMPIRE = 153, 119, 118, 124
client_quest(445, _901=(2669, 2670, 2671, 2672), _902=(2673, 2674), _903=(2675, 2676, 2677, 2678, 2679, 2680, 2681))
mission(445, 6298, accept=5536)
reply(5536, 6299)
say_only(6299, 3767)
reply(3767, start=445, give=[(RAW_RECIPE, 1), (POLISHED_RECIPE, 1)], when='Qa!445')
talk(OTO, 445, steps={901: 6299, 902: 6300, 903: 6297})
for impure, stone, jelly, objective in zip(IMPURE_STONES, STONES, (757, 2436, 369), (2669, 2670, 2671)):
    recipe(ALCHEMY, impure, {jelly: 2, 580: 1})
    recipe(POLISH, stone, {impure: 10, 311: 10})
    show_items(objective, OTO, stone)
ask(445, 6299, 5537, 6300, 2672, needs='Qo=2669&Qo=2670&Qo=2671')
state(DIVAD, 445, 902, ('Qo=2673', 6302))
talk(DIVAD, 445, steps={902: 6301, 903: 6304})
ask(445, 6301, 5538, 6302, 2673, compass=1113)
ask(445, 6301, 5539, 6303)
ask(445, 6304, 5540, 6305, compass=WELL_TUNNEL)
# Tant que la capture d'âmes n'existe pas, une victoire vaut une âme.
defeat(2674, MASTER_VAMPIRE)
defeat(2675, DARK_BAKER)
defeat(2676, DARK_SMITH)
defeat(2677, DARK_MINER)
discover(2678, WELL_TUNNEL)
state(WELL_KEEPER, 445, 903, ('Qo=2679', 6296))
talk(WELL_KEEPER, 445, steps={903: 6303})
ask(445, 6303, 1766, None, needs='Qo=2678&Qo!2679', fight=[(WELL_KEEPER_MONSTER, 1)])
defeat(2679, WELL_KEEPER_MONSTER)
ask(445, 6296, 5544, 6306)
gendered(445, 6296, 5545, 6307, 6308)
ask(445, 6306, 5543, 6296)
ask(445, 6307, 5546, 6296)
ask(445, 6308, 5548, 6296)
ask(445, 6296, 5550, None, 2680, needs='Qo=2675&Qo=2676&Qo=2677', take=[(stone, 1) for stone in STONES],
    give=[(SOUL_STONE, 1)], unless=SOUL_STONE)
ask(445, 6297, 5554, 6309, 2681, needs=f'Qo=2680&PO={SOUL_STONE}', take=[(SOUL_STONE, 1)], earn=5000)

# ---------------------------------------------------------------- 267 « Le carnage des plaines. »
client_quest(267, _479=(1075,), _480=(1077,), _481=(1078, 1079))
mission(267, 4421, 479)
greet(KAD, 267, 2, 'ONGOING', 4539, step_id=479, map_id=BATTLEFIELD)
ask(267, 4539, 1680, None, fight=[(BONTA_WARRIOR, 1), (BONTA_WARRIOR, 2), (BONTA_WARRIOR, 3)])
defeat_there(1075, BONTA_WARRIOR, 3, BATTLEFIELD)
talk(OTO, 267, steps={480: 4422, 481: 4426})
ask(267, 4422, 1163, 4424, 1077)
visit(KAFFRA, 1078)
talk(KAFFRA, 267, visit={481: 4425}, steps={481: 4425})
ask(267, 4426, 3854, 4427, 1079, needs='Qo=1078')

# ---------------------------------------------------------------- 268 « Dans la peau de Sphincter Cell. »
BAGRUTTE_BEER, ARMOURY_KEYS, BONTA_CRATE, EXPERT_REPORT = 2087, 9960, 9958, 9959
client_quest(268, _482=(1080,), _483=(1082, 2682, 2683, 2684, 2685))
mission(268, 4428, 482, 483, waiting=4429)
discover(1080, ARMOURY)
ask(268, 6310, 5555, 6311)
ask(268, 6310, 5556, 6312)
ask(268, 6310, 5557, 6313)
ask(268, 6310, 5559, 6314)
ask(268, 6310, 5561, 6316)
ask(268, 6316, 5562, None)
ask(268, 6314, 5560, 6315, 1082, take=[(BAGRUTTE_BEER, 5)], give=[(ARMOURY_KEYS, 1)], unless=ARMOURY_KEYS)
find(2682, BONTA_CRATE, ARMOURY_STORE, leaving=ARMOURY_KEYS)
ask(268, 1500, 5563, 6317, 2683, needs='Qo!2683', take=[(BONTA_CRATE, 1)])
ask(268, 1500, 5564, 6318, 2684, needs='Qo=2683', give=[(EXPERT_REPORT, 1)], unless=EXPERT_REPORT)
ask(268, 4429, 3857, 4430, 2685, needs=f'Qo=2684&PO={EXPERT_REPORT}', take=[(EXPERT_REPORT, 1)])

# ---------------------------------------------------------------- 446 « Le forgeron aux deux mains gauches. »
MARTEL_HAMMER, ORE_CRATE = 9961, 9962
client_quest(446, _963=(3027,), _904=(2686, 2691, 2687, 2973), _905=(2688, 2689, 2690))
mission(446, 4431, 963, accept=3858)
reply(3858, start=446, when='Qa!446')
show_items(3027, OTO, MARTEL_HAMMER, 5)
talk(OTO, 446, visit={904: 4432}, steps={904: 4432, 905: 6322})
ask(446, 945, 5565, 6319, 2686, needs='Qo!2686', compass=LATEM_FORGE)
ask(446, 2411, 5566, 6320, 2691)
ask(446, 6320, 5567, 6321, 2687, kamas=1000)
discover(2973, FORGE_STREET)
find(2688, ORE_CRATE, LATEM_FORGE)
leave(2689, MARTEL_HAMMER, LATEM_FORGE, quantity=5)
ask(446, 6322, 5568, 6323, 2690, needs='Qo=2688&Qo=2689', take=[(ORE_CRATE, 1)])

# ---------------------------------------------------------------- 270 « Mon nom est poison. »
BWORK_POISON, STRING, BWORK_MAGI = 9094, 420, (44, 53)
client_quest(270, _485=(1085,), _906=(2692, 2693, 2694))
mission(270, 4441, 485, 906, waiting=4443)
for bwork in BWORK_MAGI:
    drop(bwork, BWORK_POISON, 270)
talk(SPY_CHIEF, 270, steps={485: 4440, 906: 4442}, finished=4445)
ask(270, 4440, 3862, 4442, 1085, take=[(BWORK_POISON, 1)], compass=HIDEOUT)
discover(2692, HIDEOUT)
state(HIGHLAMBERT, 270, 906, ('Qo=2693', 6542))
talk(HIGHLAMBERT, 270, steps={906: 6324}, finished=6542)
ask(270, 6324, 5570, 6325, 2693, take=[(STRING, 10)])
ask(270, 4442, 5571, 6326, 2694, needs='Qo=2692&Qo=2693')

# ---------------------------------------------------------------- 271 « Un maître ès pion. », puis 272, 273 ou 274
TACTICIAN_ITEM, DOG_METHOD = 9096, 9965
mission(271, 4446, 487, 486, waiting=4448, accept=3864)
reply(3864, 4447, start=271, when='Qa!271')
discover(1087, LIBRARY)
talk(TACTICIAN, 271, steps={486: 4449})
ask(271, 4449, 3865, 4450)
say(4450, 3867, 3868)
ask(271, 4450, 3869, None, fight=[(TACTICIAN_MONSTER, 5)])
defeat(1086, TACTICIAN_MONSTER)
reply(3867, 4452, start=273, complete=[1086], when='Qa=271')
reply(3868, 4453, start=274, complete=[1086], kamas=50000, refused=4454, give=[(TACTICIAN_ITEM, 1)], when='Qa=271')
client_quest(272, _488=(1088,), _907=(2695, 2696, 2697))
client_quest(273, _489=(1089,), _908=(2698, 2699, 2700))
client_quest(274, _490=(1090,), _909=(2701, 2702, 2703))
say(4460, 3871)
reply(3871, 4461, start=272, complete=[1088], when='Qa!273&Qa!274')
ask(273, 4460, 3872, 4461, 1089)
ask(274, 4460, 3873, 4462, 1090, take=[(TACTICIAN_ITEM, 1)], earn=60000)
talk(TACTICIAN, 274, steps={490: 4458, 909: 4459}, finished=4459)
TRAINING = {272: (488, 907, 2695, 2696, 2697), 273: (489, 908, 2698, 2699, 2700), 274: (490, 909, 2701, 2702, 2703)}
for quest_id, (first, second, library, breeder, back) in TRAINING.items():
    state(OTO, quest_id, second, (f'Qo={breeder}', 6335))
    talk(OTO, quest_id, steps={first: 4460, second: 4462 if quest_id == 274 else 4461})
    discover(library, RIYOU_ROOM)
TRAINED = '(Qa=272|Qa=273|Qa=274)'
METHOD = {'complete': [2696, 2699, 2702], 'give': [(DOG_METHOD, 1)], 'unless': DOG_METHOD}
say(6328, 5576)
reply(5576, 6331, when=TRAINED)
say(6331, 5577, 5579, 5580, 5581)
reply(5577, 6332, when=TRAINED)
reply(5579, 6333, kamas=2000, when=f'{TRAINED}&(PS=0|PG!6)', **METHOD)
reply(5580, 6334, when=f'{TRAINED}&PS=1&PG=6', **METHOD)
reply(5581, when=TRAINED)
say(6335, 5582)
reply(5582, 6336, complete=[2697, 2700, 2703], take=[(DOG_METHOD, 1)],
      when='(Qo=2696|Qo=2699|Qo=2702)')

# ---------------------------------------------------------------- 275 « Supermilicien. »
GUARD_BADGE, CRUNCHER = 9097, 299
client_quest(275, _491=(2704, 1091, 2705, 2706, 2707, 1092))
mission(275, 4464)
state(OTO, 275, 491, ('Qo=2707', 4465), ('Qo=2704&Qo!1091', 6338))
talk(OTO, 275, steps={491: 6337})
defeat(2704, CRUNCHER)
ask(275, 6338, 5587, None)
gendered(275, 6338, 5585, 6339, 6340, compass=AMBUSH)
discover(1091, AMBUSH)
discover(2705, AMBUSH)
visit(MIGHTY_GUARD, 2706)
talk(MIGHTY_GUARD, 275, visit={491: 4463}, steps={491: 4463})
ask(275, 4463, 3874, None, fight=[(MIGHTY_GUARD_MONSTER, 1)])
ask(275, 4463, 3875, None, 2707)
defeat(2707, MIGHTY_GUARD_MONSTER)
ask(275, 4465, 5588, 4468, 1092, needs=f'PO={GUARD_BADGE}', take=[(GUARD_BADGE, 1)])
ask(275, 4465, 5589, 4467, 1092, needs=f'PO!{GUARD_BADGE}')

# ---------------------------------------------------------------- 276 « Le forgeron. »
client_quest(276, _492=(1093, 2708, 2709))
mission(276, 4472, 492, waiting=4474)
ask(276, 370, 5591, 6341)
ask(276, 945, 5592, 6342)
ask(276, 6342, 5593, 6343)
ask(276, 6343, 5594, 6344)
ask(276, 6344, 5595, 6345)
ask(276, 6344, 5596, 6346)
ask(276, 4469, 3879, 4470)
ask(276, 4470, 3880, 4471, 1093, compass=PORCOS_MINE)
ask(276, 4474, 3883, 4475, needs='Qo=1093')
discover(2708, PORCOS_MINE)
talk(NARA, 276, steps={492: 4476}, finished=4479)
ask(276, 4476, 3884, 4477, 2709)

# ---------------------------------------------------------------- 277 « Paranoïa aigüe. »
NARA_HAMMER = 9098
NARA_WISHES = ((1095, 7696, 1), (1096, 2302, 10), (2710, 2507, 10), (2711, 8078, 20))
client_quest(277, _493=(1095, 1096, 2710, 2711, 2712, 2713))
mission(277, 4478, 493)
state(NARA, 277, 493, ('Qo=2712', 4479), ('Qo=2711', 4482))
talk(NARA, 277, steps={493: 4479})
ask(277, 4479, 5598, 6347, needs='Qo!2711')
ask(277, 4479, 5601, 6348, *(objective for objective, _, _ in NARA_WISHES), needs='Qo!2711',
    take=[(wish, quantity) for _, wish, quantity in NARA_WISHES])
ask(277, 6348, 5600, 6349)
ask(277, 4482, 3887, None, fight=[(NARA_MONSTER, 1)])
defeat(2712, NARA_MONSTER)
ask(277, 4478, 5602, 6350, 2713, needs=f'Qo=2712&PO={NARA_HAMMER}', take=[(NARA_HAMMER, 1)])

# ---------------------------------------------------------------- 278 « A la manière des Brâkmariens. »
CONVOY_LOOT = 9966
client_quest(278, _494=(1097, 2714, 2715, 2716))
mission(278, 4480, 494, waiting=4483)
ask(278, 4483, 3886, 4481, needs='Qo!2715')
discover(1097, CONVOY)
state(CONVOY_CHIEF, 278, 494, ('Qo!2714', 6351))
ask(278, 6351, 5603, None, fight=[(CONVOY_CHIEF_MONSTER, 1), (CONVOY_GUARD, 1), (CONVOY_GUARD, 2)])
defeat(2714, CONVOY_CHIEF_MONSTER)
ask(278, 3320, 5606, 6352, 2715, needs=f'PO={CONVOY_LOOT}', take=[(CONVOY_LOOT, 1)])
ask(278, 4483, 5609, None, 2716, needs='Qo=2715', earn=5000)

# ---------------------------------------------------------------- 279 « Le trésor de La Descemer. »
PORT_FOLK = (1100, 2717, 2718, 2719)
client_quest(279, _495=(1099, *PORT_FOLK, 2720, 2721, 2722))
mission(279, 4484, 495, waiting=4486)
state(LILY, 279, 495, ('Qo!1099', 6354), ('Qo!2720', 6355))
ask(279, 6354, 5612, 6355, 1099)
for person, chat, chatting, question, answer, objective in (
        (3080, 5613, 6356, 5615, 6357, 1100), (3088, 5617, 6358, 5618, 6359, 2717),
        (283, 5619, 6360, 5620, 6361, 2718), (3057, 5621, 6362, 5622, 6363, 2719)):
    ask(279, person, chat, chatting)
    ask(279, person, question, answer, objective)
ask(279, 6355, 5623, 6364, 2720, needs='&'.join(f'Qo={objective}' for objective in PORT_FOLK))
state(LILY, 279, 495, ('Qo=2720&Qo!2721', 6364))
ask(279, 6364, 5624, None, kamas=500, go=(BANWANA_BOAT, 421))
ask(279, 6364, 5625, None, compass=BANWANA_BOAT)
ask(279, 2739, 5626, 6365, 2721, needs='Qo=2720')
ask(279, 4486, 5627, 6366, 2722, needs='Qo=2721')
say(6366, 5628)
reply(5628, 4485)

# ---------------------------------------------------------------- 305 « Une rumeur alléchante. »
# Bonta mène la même enquête : ses réponses servent aux deux camps.
SHELLS, GLOUTOBURG_RECIPE, KOKOKO_NUT = (2609, 2610, 2611, 2613), 9967, 997
client_quest(305, _527=(1151,), _528=(1153,), _910=(2723, 2724), _911=(2725, 1156))
mission(305, 4623, 527, 528, 910, waiting=4624)
talk(OTO, 305, steps={911: 4624})
ask(305, 4557, 5631, 4558, 1151)
talk(RIPATE, 305, steps={528: 4559})
ask(305, 4559, 4161, 4560, 1153, take=[(shell, 1) for shell in SHELLS])
ask(305, 4559, 3979, 4622, 1153)
EITHER_RUMOUR = '(Qa=293|Qa=305)'
reply(5635, 6368, when=EITHER_RUMOUR)
reply(5634, 6369, when=EITHER_RUMOUR)
reply(6165, 6370, when=EITHER_RUMOUR)
reply(6166, 6371, complete=[2866, 2723], when=EITHER_RUMOUR)
reply(5636, 6372, complete=[2867, 2724], give=[(GLOUTOBURG_RECIPE, 1)], unless=GLOUTOBURG_RECIPE, when=EITHER_RUMOUR)
show_items(2725, OTO, KOKOKO_NUT, 50)
ask(305, 4624, 5637, 4625, 1156, needs='Qo=2725')

# ---------------------------------------------------------------- 306 « Enquête à Moon. »
FOURBACOIFFE, GLOUTOBURG = 6764, 9968
client_quest(306, _529=(1154, 1155))
mission(306, 4627, 529, waiting=4626)
talk(TURORTE, 306, steps={529: 4675})
state(TURORTE, 306, 529, (f'Qo!1154&PO={FOURBACOIFFE}&PO={GLOUTOBURG}', 4570), ('Qo=1154', 4571))
EITHER_ISLAND = '(Qa=294|Qa=306)'
reply(3938, 4571, complete=[1129, 1154], take=[(GLOUTOBURG, 1)], when=EITHER_ISLAND)
reply(3939, 4572, when=EITHER_ISLAND)
reply(3940, 4573, when=EITHER_ISLAND)
reply(3941, 4574, when=EITHER_ISLAND)
ask(306, 4626, 3819, 4628, 1155, needs='Qo=1154')

# ---------------------------------------------------------------- 307 « Manière forte. »
POISONED_FISH, POISONED_FISH_RECIPE, FISH_RECIPE = 9969, 9970, 10026
item(POISONED_FISH, POISONED_FISH_RECIPE)
client_quest(307, _530=(1157,), _912=(2726, 2727, 1158))
mission(307, 4629, 530, 912, waiting=4630)
talk(TURORTE, 307, steps={530: 4574, 912: 4570})
# Elle est bien trop forte : l'avoir provoquée suffit, quelle que soit l'issue.
ask(307, 4574, 3942, None, 1157, fight=[(TURORTE_MONSTER, 1)])
reply(5638, 6374, complete=[1131], give=[(FISH_RECIPE, 1)], unless=FISH_RECIPE, when='(Qa=295|Qa=307)')
ask(307, 6374, 5648, 6375, 2726, give=[(POISONED_FISH_RECIPE, 1)], unless=POISONED_FISH_RECIPE)
recipe(FISHMONGER, POISONED_FISH, {1780: 2, 1765: 3, 1736: 2, 1974: 4, 2151: 1})
ask(307, 4570, 5840, 6376, 2727, needs='Qo!2727', take=[(POISONED_FISH, 1)])
ask(307, 4630, 5641, 4632, 1158, needs='Qo=2727')

# ---------------------------------------------------------------- 308 « Retour aux origines. »
mission(308, 4633, 531, 913, waiting=4631)
reply(3954, 4634, complete=[2870, 1159], when='(Qa=296|Qa=308)')
talk(FIRE_BWAK, 308, steps={531: 6377})
ask(308, 6377, 5643, None, 2728, needs='Qo=1159&Qo!2728', take=[(CLIMBING_ROPE, 1)])
ask(308, 1150, 5645, 6378, 2729, needs='Qo=2728')
talk(OSHIMO, 308, steps={913: 6378})
ask(308, 6378, 5646, 6379, compass=SKELETON_ISLE)
talk(LELIEVWE, 308, steps={913: 6383}, finished=6383)
ask(308, 6383, 5653, 6384)
ask(308, 6384, 5654, 6385, 2730)

# ---------------------------------------------------------------- 309 « Une faille dans sa carapace. »
MULIC_KEYS, SCRATCHER_END, SCRATCHER_HANDLE, UNFINISHED_SCRATCHER, SCRATCHER = 9971, 9973, 9975, 9976, 9977
SCRATCHER_WORK = (2733, 2734, 2735, 2736)
item(MULIC_KEYS, SCRATCHER_END, SCRATCHER_HANDLE, UNFINISHED_SCRATCHER, SCRATCHER)
client_quest(309, _532=(1160, 2731, 2732), _914=SCRATCHER_WORK)
mission(309, 4635, 532, 914, waiting=4636)
ask(309, 1500, 5656, 6386, 1160, needs='Qo!1160')
ask(309, 3154, 5657, 6387, 2731, give=[(MULIC_KEYS, 1)], unless=MULIC_KEYS)
ask(309, 1500, 5658, 6388, 2732, needs=f'Qo=2731&PO={MULIC_KEYS}', take=[(MULIC_KEYS, 1)])
talk(MULIC, 309, steps={914: 6390})
ask(309, 6390, 5659, 6389, compass=SPECIAL_FORGE)
for answer, advice in ((5661, 6391), (5663, 6393), (5665, 6394), (5667, 6395)):
    ask(309, 6390, answer, advice)
recipe(SHOVELS, SCRATCHER_END, {747: 2, 312: 5, 397: 1})
recipe(WANDS, SCRATCHER_HANDLE, {471: 2, 1985: 5})
recipe(HANDYMAN, UNFINISHED_SCRATCHER, {746: 2, SCRATCHER_END: 1, SCRATCHER_HANDLE: 1})
ask(309, 6390, 5668, 6396, *SCRATCHER_WORK, needs=f'PO={UNFINISHED_SCRATCHER}', take=[(UNFINISHED_SCRATCHER, 1)],
    give=[(SCRATCHER, 1)])

# ---------------------------------------------------------------- 310 « Les documents avant tout. », puis 311
SPY_ORDERS, STOLEN_PAPERS, CRUMPLED_PAPERS, TICK_ARMY, PLAINS_BOAR = 9112, 9113, 9114, 9978, 297
item(SPY_ORDERS, STOLEN_PAPERS, TICK_ARMY)
mission(310, 4643, 533, waiting=4644, accept=3992)
reply(3992, start=310, give=[(SPY_ORDERS, 1)], when='Qa!310', compass=BONTA_ROAD)
discover(1161, BONTA_ROAD)
client_quest(311, _534=(1162, 1163, 2738))
talk(WOUNDED_SPY, 311, offer=4645, after=310)
state(WOUNDED_SPY, 311, 534, (f'PO={CRUMPLED_PAPERS}', 4651), ('Qo!1162', 4648), ('Qo=1162', 4650))
say_only(4645, 3993, 3995)
reply(3993, 4646)
say(4646, 3994)
reply(3994, 4647)
say(4647, 3996)
reply(3996, start=311, complete=[1162], give=[(STOLEN_PAPERS, 1)])
reply(3995, 4648, start=311)
ask(311, 4648, 3997, None, needs='Qo!1162', fight=[(PURSUER, 1), (PURSUER, 2), (PURSUER, 3)])
defeat(1162, PURSUER, 3)
drop(PURSUER, CRUMPLED_PAPERS, 311)
state(OTO, 311, 534, ('Qo=1163', 4639))
talk(OTO, 311, steps={534: 4649})
ask(311, 4649, 3999, 4653, 1163, 2738, needs=f'Qo!1163&PO={STOLEN_PAPERS}', take=[(STOLEN_PAPERS, 1)], earn=10000)
ask(311, 4649, 4000, 4654, 1163, needs=f'Qo!1163&PO={CRUMPLED_PAPERS}', take=[(CRUMPLED_PAPERS, 1)], earn=5000)
ask(311, 4654, 5671, 4637)
drop(PLAINS_BOAR, TICK_ARMY, 311, percent=20)
ask(311, 4639, 5669, 4638, 2738, take=[(TICK_ARMY, 1)])

# ---------------------------------------------------------------- 313 « Contre-espion. »
BRAKMAR_SECRETS = 9108
client_quest(313, _536=(1165, 2740, 1166))
mission(313, 4659, 536, waiting=4657)
state(RUNAWAY_SPY, 313, 536, ('Qo!1165', 4655), ('Qo=1165', 4656))
ask(313, 4655, 4001, 4640, 1165, give=[(BRAKMAR_SECRETS, 1)], unless=BRAKMAR_SECRETS)
ask(313, 1241, 5670, 6397, 2740, needs='Qo=1165&Qo!2740')
ask(313, 4657, 4002, 4658, 1166, needs=f'Qo=2740&PO={BRAKMAR_SECRETS}', take=[(BRAKMAR_SECRETS, 1)])

# ---------------------------------------------------------------- 314 « Histoires de salaces. »
POLLEN_LETTUCE, INGREDIENT_LIST, KANIGROU_SKIN = 9115, 9984, 7030
PHILTRE, GRA_VETTE, SMOKED_FLOUR, HOUBEE_SALAD, PHECTE_BREAD = 9979, 9980, 9981, 9982, 9983
BREAD_RECIPE, FLOUR_RECIPE, SALAD_RECIPE, GRA_VETTE_RECIPE, PHILTRE_RECIPE = 9985, 9986, 9987, 9988, 9989
item(POLLEN_LETTUCE, INGREDIENT_LIST, PHILTRE, GRA_VETTE, SMOKED_FLOUR, HOUBEE_SALAD, PHECTE_BREAD, BREAD_RECIPE,
     FLOUR_RECIPE, SALAD_RECIPE, GRA_VETTE_RECIPE, PHILTRE_RECIPE)
client_quest(314, _537=(1167, 2741, 2742, 2743, 2744, 2745, 2746, 2747, 2748, 2749), _538=(1168, 1169))
mission(314, 4660, accept=6167)
reply(6167, 6398)
say_only(6398, 4003)
reply(4003, start=314, give=[(INGREDIENT_LIST, 1)], when='Qa!314')
talk(OTO, 314, steps={537: 6398, 538: 4661})
ask(314, 1124, 5672, 6399, 1167)
ask(314, 34, 5673, 6400, 2741)
ask(314, 25, 5674, 6401, 2742, give=[(BREAD_RECIPE, 1)], unless=BREAD_RECIPE)
ask(314, 1903, 5675, 6402, 2743)
ask(314, 32, 5676, 6403, 2744, give=[(FLOUR_RECIPE, 1)], unless=FLOUR_RECIPE)
ask(314, 1319, 5680, 6408, 2745)
ask(314, 1105, 5681, 6409, 2746, compass=KANIGROU_PLAIN)
ask(314, 6404, 5678, 6406)
ask(314, 6404, 5679, 6407)
ask(314, 6404, 5682, 6410)
ask(314, 6410, 5683, 6411, 2747, take=[(KANIGROU_SKIN, 10)], give=[(SALAD_RECIPE, 1)], unless=SALAD_RECIPE)
ask(314, 6410, 5684, 6412, 2747, give=[(SALAD_RECIPE, 1)], unless=SALAD_RECIPE)
ask(314, 3156, 5685, 6413)
ask(314, 6413, 5686, 6414, 2748, kamas=500, refused=6415, give=[(GRA_VETTE_RECIPE, 1)], unless=GRA_VETTE_RECIPE)
ask(314, 5116, 5688, 6416)
ask(314, 6416, 5689, 6417, 2749, kamas=1000, give=[(PHILTRE_RECIPE, 1)], unless=PHILTRE_RECIPE)
recipe(MILLING, SMOKED_FLOUR, {6672: 1, 2239: 1, 1975: 4})
recipe(BAKING, PHECTE_BREAD, {SMOKED_FLOUR: 2, 311: 5, 286: 2})
recipe(BUTCHERY, HOUBEE_SALAD, {1972: 5, 2556: 20, 437: 10})
recipe(FISHMONGER, GRA_VETTE, {1812: 10, 1736: 5, 1974: 10})
recipe(ALCHEMY, PHILTRE, {1406: 2, 793: 10, 7652: 2})
# Le chaudron n'est pas un atelier : un alchimiste mêle le plat, que l'on va y laisser mijoter.
recipe(ALCHEMY, POLLEN_LETTUCE, {PHECTE_BREAD: 1, HOUBEE_SALAD: 1, GRA_VETTE: 1, PHILTRE: 1})
escort(1168, POLLEN_LETTUCE, CAULDRON)
ask(314, 4661, 4005, 4662, 1169, needs=f'Qo=1168&PO={POLLEN_LETTUCE}')
say(4662, 5691)
reply(5691, 6418, take=[(PHILTRE, 1)], earn=10000, when=f'PO={PHILTRE}')

# ---------------------------------------------------------------- 315 « Affrontement ! »
client_quest(315, _539=(1170,), _540=(1171,), _541=(1172,), _542=(1173,))
mission(315, 4668, accept=4009)
reply(4009, start=315, when='Qa!315')
talk(OTO, 315, steps={step: 4666 for step in (539, 540, 541, 542)})
talk(TURORTE, 315, steps={539: 4570, 540: 4675})
ask(315, 4570, 4010, 4671, 1170, take=[(POLLEN_LETTUCE, 1), (SCRATCHER, 1)], compass=MOON_STATUE)
discover(1171, MOON_STATUE)
talk(SADIDA, 315, steps={541: 4673})
ask(315, 4673, 4013, 4674)
ask(315, 4674, 4014, None, fight=[(SADIDA_MONSTER, 1)])
defeat(1172, SADIDA_MONSTER)
report(315, 542, 4666, 4008, 4667, 1173)

# ---------------------------------------------------------------- 317 « Légitime défense. »
EQUIPMENT_CRATE, GAMING_KEY, TRAPE_HEART, OTHER_TRAPE_HEART, TRAPE_CHEQUE = 9116, 10010, 10011, 10012, 10014
item(EQUIPMENT_CRATE, GAMING_KEY, TRAPE_HEART, OTHER_TRAPE_HEART, TRAPE_CHEQUE)
client_quest(317, _544=(1184, 1185, 1186, 1187, 1188), _926=(2802, 2803, 2804, 2805, 2806))
mission(317, 4677, accept=4015)
reply(4015, start=317, give=[(EQUIPMENT_CRATE, 4)], when='Qa!317')
talk(OTO, 317, steps={544: 4682, 926: 4672})
for warrior, objective, thanks in ((BRANK, 1184, 4678), (MAXY, 1185, 4679), (ROTTANCE, 1186, 4680), (DUGROS, 1187, 4681)):
    bring(objective, warrior, EQUIPMENT_CRATE)
    talk(warrior, 317, visit={544: thanks})
ask(317, 4682, 5694, 4672, 1188, needs='Qo=1184&Qo=1185&Qo=1186&Qo=1187')
ask(317, 1123, 5801, 6507)
ask(317, 6507, 5802, 6508, kamas=1000)
ask(317, 6507, 5803, 6509, 2802, kamas=1500, refused=6510, compass=6195)
gendered(317, 1230, 5805, 6511, 6512, 2803, give=[(GAMING_KEY, 1)], unless=GAMING_KEY)
state(MAXY, 317, 926, ('Qo=2803', 6518))
ask(317, 6518, 5808, 6519)
ask(317, 6519, 5810, 6543)
ask(317, 6543, 5842, 6521, kamas=100)
ask(317, 6543, 5843, 6544, kamas=1000)
ask(317, 6543, 5844, 6545, kamas=5000)
ask(317, 6521, 5813, 6523, 2804, compass=MINERS_MARKET)
ask(317, 6544, 5846, 6522, 2804, compass=MINERS_MARKET)
ask(317, 6545, 5847, 6524, 2804, compass=MINERS_MARKET)
say(6522, 5817, 5818)
say(6524, 5819, 5820)
reply(5817, earn=2000)
reply(5818)
reply(5819, earn=10000)
reply(5820)
state(TRAPE, 317, 926, ('Qo=2805', 6530), ('Qo=2804', 6527))
ask(317, 6527, 5824, 6528)
ask(317, 6528, 5825, None, 2805, give=[(TRAPE_HEART, 1)], unless=TRAPE_HEART)
ask(317, 6528, 5826, None, 2805, give=[(OTHER_TRAPE_HEART, 1), (TRAPE_CHEQUE, 1)], unless=TRAPE_CHEQUE)
ask(317, 6528, 5830, 6529, 2805, give=[(TRAPE_CHEQUE, 1)], unless=TRAPE_CHEQUE)
state(OTO, 317, 926, ('Qo=2805', 6534))
ask(317, 6534, 5833, 6535, 2806, needs=f'PO={TRAPE_HEART}', take=[(TRAPE_HEART, 1)], earn=5000)
ask(317, 6534, 5834, 6536, 2806, needs=f'PO={OTHER_TRAPE_HEART}', earn=10000,
    take=[(OTHER_TRAPE_HEART, 1), (TRAPE_CHEQUE, 1)])
ask(317, 6534, 5838, 6540, 2806, needs=f'PO={TRAPE_CHEQUE}&PO!{OTHER_TRAPE_HEART}', take=[(TRAPE_CHEQUE, 1)])

# Ceux à qui d'autres quêtes prêtent un autre accueil reçoivent quand même l'envoyé d'Oto.
for person, quest_id, step, question in (
        (PIETINOR, 252, 893, 3320), (LATEM_SA, 446, 904, 2411), (NORB, 276, 492, 4469), (PIETINOR, 278, 494, 3320),
        (VERUMACHA, 279, 495, 3080), (SQUALE, 279, 495, 3088), (KARTIER, 279, 495, 3057), (FIDJI, 309, 532, 3154),
        (SAM_CROA, 314, 537, 1903), (MERLAN, 314, 537, 5116)):
    talk(person, quest_id, steps={step: question})

# Oto demande si le tacticien est mort à qui l'a vaincu, une fois sûr qu'il n'a rien de plus avancé à dire.
greet(OTO, 310, OFFER, 'FINISHED', 4644, expression='Qa!311')
greet(OTO, 317, OFFER, 'FINISHED', 4310)
talk(OTO, 272, offer=4460, after=271)
