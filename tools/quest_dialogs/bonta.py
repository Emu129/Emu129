"""Quêtes d'Amayiro, maître d'arme de la milice de Bonta : chacune élève d'un niveau d'alignement."""
from .script import (city_quest, come_back, defeat, discover, drop, ends_quest, leave, lose, open_recipe, place, quest,
                     redirect, reply, say, say_only, step_pays, talk)

BONTA = 1
AMAYIRO = 180
FIRST, LAST = 57, 94
ACCEPT = 706
# Questions d'Amayiro : celles qu'il pose pour proposer la quête, et encore tant qu'elle est en cours.
MISSIONS = {57: 714, 58: 715, 59: 716, 60: 717, 61: 718, 62: 719, 63: 720, 64: 1012, 65: 722, 66: 723, 67: 724, 68: 725,
            69: 726, 70: 728, 71: 727, 72: 729, 73: 739, 74: 731, 75: 732, 76: 733, 77: 734, 78: 735, 79: 736, 80: 737,
            81: 762, 82: 738, 83: 741, 84: 740, 85: 742, 86: 743, 87: 744, 88: 745, 90: 747, 91: 748, 92: 749, 93: 750,
            94: 751}
# Première étape de chaque quête.
STEPS = {quest_id: 624 + quest_id for quest_id in range(57, 67)}
STEPS |= {quest_id: 625 + quest_id for quest_id in range(67, 81)}
STEPS |= {81: 709, 82: 710, 83: 712, 84: 713, 85: 715, 86: 716, 87: 717, 88: 718, 89: 720, 90: 721, 91: 722, 92: 723,
          93: 724, 94: 725}
# Quêtes qui ne commencent pas par la réponse commune.
APART = (77, 88, 89)

for quest_id, step in STEPS.items():
    city_quest(quest_id, BONTA, quest_id - 53)
    first = quest_id == FIRST
    if quest_id == 86:
        talk(AMAYIRO, 86, offer=743, after=85, when='Ps=1', steps={step: 1277})
    elif quest_id == 89:
        talk(AMAYIRO, 89, offer=746, after=88, when='Ps=1', steps={step: 746})
    else:
        question = MISSIONS[quest_id]
        talk(AMAYIRO, quest_id, offer=question, after=None if first else quest_id - 1,
             when='Ps=1&Pa>2' if first else 'Ps=1', steps={step: question})
talk(AMAYIRO, LAST, finished=761, when='Ps=1')
reply(ACCEPT, start=[quest_id for quest_id in STEPS if quest_id not in APART],
      when='&'.join(f'Qa!{quest_id}' for quest_id in STEPS))


def mission(quest_id, *replies):
    """Ce qu'on peut répondre à Amayiro : accepter, puis rendre la quête."""
    say_only(MISSIONS[quest_id], ACCEPT, *replies)


def hand_in(quest_id, answer, objective, thanks, **effects):
    """Réponse qui rend la quête, proposée seulement tant qu'elle est en cours."""
    effects.setdefault('when', f'Qa={quest_id}')
    reply(answer, thanks, complete=[objective], **effects)


# ---------------------------------------------------------------- deux premiers niveaux, sans quête au journal
HAIR, LETTER, TARCHE = 1726, 1727, 286
redirect(711, ('Ps=1&Pa=1', 712), ('Ps=1&Pa=2', 713), ('Ps=1', 752), ('Ps=2', 1234))
say_only(712, 665, 666)
reply(665, 921)
reply(666, 922, take=[(HAIR, 1)], raise_to=(BONTA, 2), when=f'Ps=1&Pa=1&PO={HAIR}')
say(923, 667)
reply(667, fight=[(TARCHE, 1)])
say_only(713, 669)
redirect(5533, ('Ps=1&Pa=2', 924))
say_only(924, 668)
reply(668, give=[(LETTER, 1)], unless=LETTER)
reply(669, 926, take=[(LETTER, 1)], raise_to=(BONTA, 3), when=f'Ps=1&Pa=2&PO={LETTER}')

# 57 « Du pain pour les braves »
mission(57, 670)
hand_in(57, 670, 1483, 920, take=[(528, 20)])

# 58 « Ned le dentiste »
TOOTH, BOUFTOU, NED = 1870, 101, 231
mission(58, 713, 926)
reply(713, 1017, when='Qa=58')
# Bout d'chair, à Brâkmar, donne la même leçon.
reply(926, 1229, when='Qa=58|Qa=378')
talk(NED, 58, steps={682: 982})
say_only(982, 710)
hand_in(58, 710, 1484, 1014, take=[(TOOTH, 32)], refused=1016)
drop(BOUFTOU, TOOTH)

# 59 « Entraînement avec Torche »
mission(59, 671, 672)
reply(671, 928, when='Qa=59')
talk(194, 59, steps={683: 930})
say_only(930, 729)
reply(729, fight=[(314, 1)], when='Qa=59')
hand_in(59, 672, 1485, 929, take=[(1744, 1)])

# 60 « Cartes spéciales d'Amayiro »
FEUBUK, CARD, FEUBUK_BEER = 240, 1878, 1895
quest(60, "Cartes spéciales d'Amayiro", (684, 'Visite chez le tavernier.', 1500, 0, [
    (1486, 1, FEUBUK, None, None, 1), (1487, 0, None, None, None, 1)]))
mission(60, 714, 715)
talk(FEUBUK, 60, visit={684: 1035}, steps={684: 1035})
say_only(1035, 734)
reply(734, give=[(CARD, 1)], unless=CARD)
reply(714, 1018, when=f'Qa=60&PO={CARD}&PO!{FEUBUK_BEER}')
hand_in(60, 715, 1487, 1019, take=[(CARD, 1), (FEUBUK_BEER, 1)], when=f'Qa=60&PO={CARD}&PO={FEUBUK_BEER}')

# 61 « On a volé le collier de la fille du maire »
NECKLACE, MENDED_NECKLACE = 1871, 1883
mission(61, 742, 704)
reply(742, 1007, when=f'Qa=61&PO={NECKLACE}')
talk(241, 61, steps={685: 935})
say_only(935, 703)
reply(703, 1043, when=f'Qa=61&PO={NECKLACE}')
say_only(1043, 743)
reply(743, 1044, take=[(NECKLACE, 1)], kamas=1000, give=[(MENDED_NECKLACE, 1)], when=f'PO={NECKLACE}')
hand_in(61, 704, 1488, 1008, take=[(MENDED_NECKLACE, 1)], when=f'Qa=61&PO={MENDED_NECKLACE}')

# 62 « Pas de fainéants dans les rangs ! »
BADGES = {260: (943, 783, 2054, 1092), 262: (946, 784, 2053, 1093), 235: (944, 785, 2055, 1094)}
for drinker, (question, answer, badge, handed) in BADGES.items():
    say(question, answer)
    reply(answer, handed, give=[(badge, 1)], unless=badge, when='Qa=62')
mission(62, 716)
hand_in(62, 716, 1489, 1020, take=[(badge, 1) for _, _, badge, _ in BADGES.values()])

# 63 « Première visite à Brâkmar »
mission(63)
discover(1490, 4602)

# 64 « Un sanglier un peu trop agressif... »
mission(64, 709)
hand_in(64, 709, 1491, 1013, take=[(1928, 1)])

# 65 « Du repos mais pas trop... »
mission(65, 702)
hand_in(65, 702, 1492, 915, take=[(138, 20)])

# 66 « Recouvrement de dette à la Tabasse »
TABASSE, CHIPPED_BLADE, CHEQUE, MENDED_BLADE, KOSUKE = 244, 1931, 1935, 1932, 256
mission(66, 717, 718)
talk(AMAYIRO, 66, steps={691: 723})
talk(TABASSE, 66, steps={690: 937})
say_only(937, 749)
reply(749, 1050)
say_only(1050, 752)
reply(752, 1053)
say_only(1053, 816)
reply(816, fight=[(376, 1)])
defeat(1493, 376)
reply(717, 1021, give=[(CHIPPED_BLADE, 1)], unless=CHIPPED_BLADE, when=f'Qa=66&PO={CHEQUE}')
say(945, 778)
reply(778, 1086, complete=[1494], take=[(CHIPPED_BLADE, 1), (CHEQUE, 1)], give=[(MENDED_BLADE, 1)],
      when=f'Qa=66&PO={CHIPPED_BLADE}')
hand_in(66, 718, 1595, 1022, take=[(MENDED_BLADE, 1)], when=f'Qa=66&PO={MENDED_BLADE}')

# 67 « Pot l'agent double »
REPORT = 1937
mission(67, 719)
talk(255, 67, steps={692: 1080})
say_only(1080, 786)
reply(786, 1095, complete=[1495], give=[(REPORT, 1)], unless=REPORT, when='Qa=67')
hand_in(67, 719, 1496, 1023, take=[(REPORT, 1)], when=f'Qa=67&PO={REPORT}')

# 68 « De la poudre aux yeux de Brâkmar »
POWDER = 1872
mission(68, 720)
say(936, 745, 746)
reply(745, 1046)
say_only(1046, 748)
reply(748, 1048)
say_only(1048, 789, 932)
reply(789, 1097, kamas=20000, give=[(POWDER, 10)])
reply(932, 1235)
say_only(1235, 933)
reply(933, 1097, kamas=18000, give=[(POWDER, 9)])
reply(746, 1047)
say_only(1047, 790, 791)
reply(790, 1098)
reply(791, 1099)
hand_in(68, 720, 1497, 1024, take=[(POWDER, 10)])

# 69 « Une brèche à Bonta »
say_only(726, ACCEPT)
talk(187, 69, steps={694: 965})
say_only(965, 796)
hand_in(69, 796, 1498, 1120, take=[(431, 4)])
drop(293, 431, percent=16)

# 70 « Quatre caisses à pied, ça use... » : le capitaine rend un reçu pour chacune des trois premières
CRATE, RECEIPT = 1879, 2045
mission(70, 722)
reply(722, 968, give=[(CRATE, 1)], unless=CRATE, when='Qa=70')
talk(257, 70, steps={695: 991})
say_only(991, 764, 765)
reply(764, take=[(CRATE, 1)], give=[(RECEIPT, 1)], when=f'PO={CRATE}')
hand_in(70, 765, 1499, 1087, take=[(CRATE, 1), (RECEIPT, 3)], when=f'Qa=70&PO={CRATE}&PO={RECEIPT}')

# 71 « L'élite squelettique »
HELMET, ELITE_CHAFER = 2065, 292
mission(71, 721)
hand_in(71, 721, 1500, 1025, take=[(HELMET, 15)])
drop(ELITE_CHAFER, HELMET)

# 72 « La foire du Trool suspectée »
FORM, FILLED_FORM, TURE, LEONZI = 1876, 2124, 233, 197
mission(72, 953)
say(918, 724)
reply(724, 1027, complete=[1501], give=[(FORM, 1)], unless=FORM, when=f'Qa=72&PO!{FILLED_FORM}')
talk(LEONZI, 72, carrying={(697, FORM): 1001})
say_only(1001, 952)
reply(952, 1264, complete=[1502], take=[(FORM, 1)], give=[(FILLED_FORM, 1)])
hand_in(72, 953, 1503, 1265, take=[(FILLED_FORM, 1)], when=f'Qa=72&PO={FILLED_FORM}')

# 73 « Le Tabi d'Amayiro »
GRUEL = 1882
mission(73, 940, 795)
reply(940, 1250, when='Qa=73|Qa=391')
hand_in(73, 795, 1504, 1119, take=[(GRUEL, 1)])
open_recipe(121, GRUEL, {1772: 1, 1776: 1, 1778: 1, 1774: 1})

# 74 « Le fantôme de Tsog »
TSOG, GRAVE, WORDS = 238, 4803, 2121
mission(74, 737)
say(970, 787)
reply(787, 1096, when='Qa=74')
say_only(1096, 864)
reply(864, 1193, compass=GRAVE)
place(TSOG, GRAVE)
talk(TSOG, 74, steps={699: 1397})
say_only(1397, 810)
reply(810, give=[(WORDS, 1)], unless=WORDS)
hand_in(74, 737, 1505, 1025, take=[(WORDS, 1)], when=f'Qa=74&PO={WORDS}')

# 75 « Des anneaux sur le bout des doigts »
mission(75, 725)
hand_in(75, 725, 1506, 1028, take=[(119, 20)])

# 76 « La fureur du Holbaïd »
ZEURG_LETTER = 2127
mission(76, 996)
say(60, 967)
reply(967, 1293, complete=[1507], give=[(ZEURG_LETTER, 1)], unless=ZEURG_LETTER, when='Qa=76')
hand_in(76, 996, 1508, 1282, take=[(ZEURG_LETTER, 1)], when=f'Qa=76&PO={ZEURG_LETTER}')

# 77 « Des capes Bontariennes »
INVITATION, CAPE = 2122, 2119
say_only(734, 942)
reply(942, 1252)
say_only(1252, 943, 944, 945)
reply(943, 1253)
reply(944, 1254)
reply(945, 1255, start=77, give=[(INVITATION, 1)], unless=INVITATION)
talk(336, 77, steps={702: 1336})
say_only(1336, 997)
hand_in(77, 997, 1509, 1337, take=[(INVITATION, 1), (CAPE, 10)])

# 78 « Corvée de patate »
COOK, PEELED = 319, 538
mission(78)
talk(COOK, 78, steps={703: 1280})
say_only(1280, 963)
hand_in(78, 963, 1510, 1281, take=[(PEELED, 200)])
open_recipe(22, PEELED, {537: 1})

# 79 « Lyeno, Abraknyde malgré lui »
LYENO, LARRY, ESCORTED, CURED = 333, 201, 2130, 2152
mission(79, 999)
place(LYENO, 2186)
talk(LYENO, 79, steps={704: 1316})
say_only(1316, 1060)
reply(1060, complete=[1511], give=[(ESCORTED, 1)], unless=ESCORTED, when=f'PO!{CURED}')
say(1241, 998)
reply(998, 1338, take=[(ESCORTED, 1)], give=[(CURED, 1)], when=f'Qa=79&PO={ESCORTED}')
hand_in(79, 999, 1512, 1339, take=[(CURED, 1)], when=f'Qa=79&PO={CURED}')

# 80 « Au service de Danathor » : obéir, ou refuser et finir en cuisine
DANATHOR, SHOPPING_LIST, POISONED_CAKE, ADDRESS, POULTRY = 318, 2139, 2151, 2176, 1896
BUTCHERS = (4233, 4244, 4248, 5707, 5708, 5726, 5728, 5731, 5859, 5862, 5863, 5864)
mission(80)
talk(AMAYIRO, 80, visit={708: 1425}, steps={708: 1425})
talk(DANATHOR, 80, carrying={(705, POISONED_CAKE): 1402, (705, SHOPPING_LIST): 1301}, steps={705: 1299})
say_only(1299, 747)
reply(747, 1304, complete=[1517], give=[(SHOPPING_LIST, 1)], unless=SHOPPING_LIST)
say_only(1301, 972)
reply(972, 1303, take=[(1773, 3), (1732, 1), (1734, 2)])
say_only(1303, 989, 991)
reply(989, 1402, complete=[1517, 1513], give=[(POISONED_CAKE, 1), (ADDRESS, 1)], unless=POISONED_CAKE)
reply(991, 1403)
say_only(1403, 1051, 1052)
reply(1051, 1303)
reply(1052, 1404, move_to=707)
leave(1727, POISONED_CAKE, *BUTCHERS)
ends_quest(705)
step_pays(705, 10000)
talk(COOK, 80, steps={708: 1426})
say_only(1426, 1070)
hand_in(80, 1070, 1516, 1427, take=[(POULTRY, 10)], earn=200)

# 81 « Amayiro à l'ombre du Champo »
MUSHROOM_HAT = 2144
mission(81, 1061, 992)
reply(1061, 1415, when='Qa=81')
hand_in(81, 992, 1518, 1328, take=[(MUSHROOM_HAT, 1)])
drop(371, MUSHROOM_HAT, 81)

# 82 « Le décès de Rimaraf » : trouver le coupable, ou fabriquer de fausses preuves quand c'est soi
BAKER, QUESTIONING, CONFESSION, ANIK = 316, 2178, 2181, 220
FAKE_POISON, FAKE_CONFESSION, FAKE_BADGE = 2147, 2146, 2149
mission(82, 750, 1071, 995)
talk(AMAYIRO, 82, steps={711: 738})
# La même question se pose à l'ivrogne du Chabrulé, qui répond autre chose.
reply(750, 1416, when='Qa=82|Qa=376')
redirect(1416, ('Qa=376', 1051))
say(918, 1080)
reply(1080, 1438, when='Qa=82')
say_only(1438, 1088)
reply(1088, kamas=500, give=[(QUESTIONING, 1)], unless=QUESTIONING)
place(BAKER, 2209)
say(1247, 753)
reply(753, take=[(QUESTIONING, 1)], give=[(CONFESSION, 1)], when=f'Qa=82&PO={QUESTIONING}')
hand_in(82, 1071, 1519, 1428, take=[(CONFESSION, 1)], when=f'Qa=82&PO={CONFESSION}&PO!{FAKE_POISON}')
ends_quest(710)
say(1298, 1082)
reply(1082, 1433, move_to=711, when=f'Qa=82&PO={ADDRESS}&PO!{FAKE_POISON}')
say_only(1433, 1083)
reply(1083, 1439, give=[(FAKE_POISON, 1), (FAKE_CONFESSION, 1)], unless=FAKE_POISON)
say(978, 1084)
reply(1084, 1441, when=f'Qa=82&PO={FAKE_POISON}')
say_only(1441, 1086)
reply(1086, kamas=1000, give=[(FAKE_BADGE, 1)], unless=FAKE_BADGE)
hand_in(82, 995, 1520, 1332, take=[(FAKE_POISON, 1), (FAKE_CONFESSION, 1), (FAKE_BADGE, 1)],
        when=f'Qa=82&PO={FAKE_POISON}&PO={FAKE_BADGE}')

# 83 « Poison de scorbute pour la prison »
mission(83)
talk(330, 83, steps={712: 1417})
say_only(1417, 1065)
hand_in(83, 1065, 1521, 1418, take=[(1874, 30)])

# 84 « Dike Tarak, la menace » : perdre pour lui faire plaisir, puis le battre
DIKE, DIKE_FIGHTER = 227, 398
mission(84)
talk(AMAYIRO, 84, steps={714: 740})
place(DIKE, 4179)
talk(DIKE, 84, steps={713: 1237, 714: 1295}, finished=1294)
say_only(1237, 965)
reply(965, 1283, when='Qa=84')
say_only(1283, 1090)
reply(1090, fight=[(DIKE_FIGHTER, 1)])
lose(1522, DIKE_FIGHTER)
say_only(1295, 738)
reply(738, fight=[(DIKE_FIGHTER, 1)])
defeat(1523, DIKE_FIGHTER)

# 85 « Des combats pas très légaux... » : fermer la maison de paris, ou se laisser acheter
DEED, BROOCH = 2360, 2359
mission(85, 1091, 1147)
say_only(1530, 1164)
reply(1164, 1531)
say_only(1531, 1165)
reply(1165, 1532)
say_only(1532, 1166, 1167)
reply(1166, 1533, kamas=100)
reply(1167, 1534)
talk(369, 85, steps={715: 1565})
# Sa maison n'ouvre qu'avec son code : il se tient aussi devant.
place(369, 2210)
say_only(1565, 1192, 1189)
reply(1192, 1568, when=f'PO!{BROOCH}')
say_only(1568, 1194)
reply(1194, 1569, give=[(DEED, 1)], unless=DEED)
reply(1189, 1566, when=f'PO!{DEED}')
say_only(1566, 1190)
reply(1190, 1567, earn=10000, give=[(BROOCH, 1)], unless=BROOCH)
hand_in(85, 1091, 1524, 1447, take=[(DEED, 1)], when=f'Qa=85&PO={DEED}')
reply(1147, complete=[1524], take=[(BROOCH, 1)], when=f'Qa=85&PO={BROOCH}')

# 86 « Mission de reconnaissance au cimetière »
BOW, ACCOUNT, ARCHER = 2341, 2347, 415
mission(86)
say_only(1277, 1204, 964)
reply(1204, 1580)
say(978, 1195)
reply(1195, 1513, when='Qa=86')
say_only(1513, 1203)
reply(1203, kamas=1000, give=[(BOW, 1)], unless=BOW)
drop(ARCHER, ACCOUNT, 86)
hand_in(86, 964, 1525, 1282, take=[(ACCOUNT, 1)], when=f'Qa=86&PO={ACCOUNT}')

# 87 « Extension du bâtiment de la milice »
mission(87, 1168, 1169)
hand_in(87, 1168, 1526, 1536, take=[(459, 20)], earn=2000)
reply(1169, 1536, complete=[1526], take=[(435, 10)], earn=2000, when='Qa=87')

# 88 « La lettre anonyme » : aider Danathor ou Larry Poller
PARO, ONI, DUST, BWAK_EGG = 315, 249, 2355, 1515
quest(88, 'La lettre anonyme',
      (718, 'Une requête de Danathor.', 11500, 0, [
          (1527, 1, DANATHOR, None, None, 1), (1528, 1, PARO, None, None, 1), (1529, 0, None, None, None, 1),
          (1530, 9, DANATHOR, None, None, 1)]),
      (719, 'Larry Poller.', 11500, 0, [(1531, 1, LARRY, None, None, 1), (1532, 0, None, None, None, 1)]))
ends_quest(718, 719)
come_back(DANATHOR, 1530)
say_only(745, 1174, 1175)
reply(1174, start=88, give=[(2352, 1)], when='Qa!88')
reply(1175, start=88, move_to=719, give=[(2353, 1)], when='Qa!88')
talk(AMAYIRO, 88, steps={719: 745})
talk(DANATHOR, 88, visit={718: 1541}, steps={718: 1541}, done=1575)
talk(PARO, 88, visit={718: 1543}, steps={718: 1543})
say_only(1543, 1182)
reply(1182, 1550, complete=[1529], take=[(DUST, 1)], kamas=200, when='Qa=88')
talk(LARRY, 88, visit={719: 1553}, steps={719: 1553})
say_only(1553, 1184)
hand_in(88, 1184, 1532, 1554, take=[(DUST, 1)], give=[(BWAK_EGG, 1)])
drop(ONI, DUST, 88)

# 89 « Danathor a-t-il tort ? »
GRACE, TABI, SQUIRREL, ACORN = 217, 198, 226, 393
say_only(746)
talk(DANATHOR, 89, offer=1581, after=88, when='Ps=1')
say_only(1581, 1206)
reply(1206, start=89)
talk(LARRY, 89, offer=1555, after=88, when='Ps=1')
say_only(1555, 1185)
reply(1185, start=89)
talk(GRACE, 89, visit={720: 1556}, steps={720: 1556}, finished=1561)
say_only(1556, 1186)
reply(1186, 1557)
talk(TABI, 89, steps={720: 1558}, finished=1559)
say_only(1558, 1187)
reply(1187, 1560)
say(1380, 1209)
hand_in(89, 1209, 1534, 1585, take=[(ACORN, 1)], refused=1584)

# 90 « Dix badges pour la bonne cause »
mission(90, 1202)
hand_in(90, 1202, 1535, 1579, take=[(2308, 10)])

# 91 « Leçon de cuisine »
BRAIN, ROAST = 2354, 1954
mission(91)
talk(COOK, 91, visit={722: 1538}, steps={722: 1538})
say_only(1538, 1172)
hand_in(91, 1172, 1537, 1540, take=[(BRAIN, 1)], give=[(ROAST, 1)])
for turtle in (220, 221, 222, 223):
    drop(turtle, BRAIN, 91)

# 92 « Ras le bol de Lenglad »
LENGLAD = 203
mission(92, 1201)
place(LENGLAD, 4250)
talk(LENGLAD, 92, steps={723: 956})
say_only(956, 761)
reply(761, fight=[(406, 3)])
hand_in(92, 1201, 1538, 1578, take=[(1877, 1)])

# 93 « Dapyus n'est pas doué »
DAPYUS, FREED = 331, 2132
mission(93, 1200)
place(DAPYUS, 6172)
talk(DAPYUS, 93, steps={724: 1576})
say_only(1576, 1199)
reply(1199, give=[(FREED, 1)], unless=FREED, when='Qa=93')
hand_in(93, 1200, 1539, 1577, take=[(FREED, 1)], when=f'Qa=93&PO={FREED}')

# 94 « Les rats d'Hyoactif »
mission(94, 1288)
hand_in(94, 1288, 1540, 1025, take=[(6602, 4)])
