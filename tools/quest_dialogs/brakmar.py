"""Quêtes d'Oto Mustam, maître d'arme de la milice de Brâkmar : chacune élève d'un niveau d'alignement."""
from .script import (city_quest, defeat, discover, drop, ends_quest, leave, lose, place, redirect, reply, say, say_only,
                     sell, talk, visit)

BRAKMAR = 2
OTO = 183
FIRST, LAST = 375, 414
ACCEPT = 727
# Questions d'Oto : celles qu'il pose pour proposer la quête, et encore tant qu'elle est en cours.
MISSIONS = {375: 812, 376: 813, 377: 814, 378: 815, 379: 816, 380: 817, 381: 818, 382: 819, 383: 1088, 384: 821, 385: 822,
            386: 824, 387: 823, 388: 825, 389: 826, 390: 827, 391: 828, 392: 849, 393: 830, 394: 831, 395: 832, 396: 833,
            397: 834, 398: 835, 399: 860, 400: 837, 401: 1379, 402: 839, 403: 840, 404: 1449, 405: 1496, 406: 843,
            407: 853, 408: 852, 409: 1482, 410: 846, 411: 848, 412: 1491, 413: 850, 414: 851}
# Première étape de chaque quête.
STEPS = {quest_id: 351 + quest_id for quest_id in range(FIRST, 413)} | {413: 766, 414: 767}
# Ce qu'il dit pendant la quête quand ce n'est pas la question qui la proposait.
REMINDERS = {383: 1090}

for quest_id, step in STEPS.items():
    city_quest(quest_id, BRAKMAR, quest_id - 373)
    question = MISSIONS[quest_id]
    talk(OTO, quest_id, offer=question, after=None if quest_id == FIRST else quest_id - 1, when='Ps=2',
         steps={step: REMINDERS.get(quest_id, question)})
talk(OTO, LAST, finished=842, when='Ps=2')
redirect(811, ('Ps=1', 911), ('Ps=2', 1089))
reply(ACCEPT, start=list(STEPS), when='&'.join(f'Qa!{quest_id}' for quest_id in STEPS))


def mission(quest_id, *replies):
    """Ce qu'on peut répondre à Oto : accepter, puis rendre la quête."""
    say_only(MISSIONS[quest_id], ACCEPT, *replies)


def hand_in(quest_id, answer, objective, thanks=None, **effects):
    """Réponse qui rend la quête, proposée seulement tant qu'elle est en cours."""
    effects.setdefault('when', f'Qa={quest_id}')
    reply(answer, thanks, complete=[objective], **effects)


# 375 « Cliquetis fou. »
MAK, BONE = 242, 2042
mission(375, 744)
talk(MAK, 375, steps={726: 1042})
say_only(1042, 741, 760)
reply(741, fight=[(369, 1)], when='Qa=375')
hand_in(375, 744, 1541, 1031, take=[(BONE, 1)])

# 376 « Le professionnel. »
BARMAID, DRUNKARD, CHABRULE, BEER, MURDERER = 312, 243, 6195, 2044, 2043
mission(376, 754)
place(BARMAID, CHABRULE)
sell(BARMAID, BEER)
say_only(1230, 927)
reply(927, 1231)
place(DRUNKARD, CHABRULE)
say_only(1051, 751)
reply(751, 1054, take=[(BEER, 1)], give=[(MURDERER, 1)], unless=MURDERER, when='Qa=376')
hand_in(376, 754, 1542, 1045, take=[(MURDERER, 1)], when=f'Qa=376&PO={MURDERER}')

# 377 « Un coup de fouet. »
mission(377, 756)
hand_in(377, 756, 1543, 1056, take=[(1712, 3)])

# 378 « Le dentiste dément. »
BUTCHER = 271
mission(378, 758)
place(BUTCHER, 6591)
say(1105, 926)
hand_in(378, 758, 1544, 1057, take=[(1870, 32)])

# 379 « La revanche de Mak. »
mission(379, 762)
talk(MAK, 379, steps={730: 1042})
reply(760, fight=[(370, 1)], when='Qa=379')
hand_in(379, 762, 1545, 1060, take=[(BONE, 1)])

# 380 « La noirceur des armes blanches. » : Oto rend un reçu pour chacune des neuf premières caisses
CRATE, RECEIPT, STOREKEEPER = 1879, 2045, 245
mission(380, 764, 779)
say(1061, 763)
reply(763, 1062, give=[(CRATE, 1)], unless=CRATE, when='Qa=380')
hand_in(380, 779, 1546, 1064, take=[(CRATE, 1), (RECEIPT, 9)], when=f'Qa=380&PO={CRATE}&PO={RECEIPT}')

# 381 « La mise à mort. »
KEY = 2046
mission(381, 766)
hand_in(381, 766, 1547, 820, take=[(KEY, 1)])

# 382 « Les gardes d'honneur... à punir. » : un seul garde n'est sur aucune des deux listes
RESTING, HEARTBROKEN, DISGUSTED, POT = 254, 253, 252, 255
TAVERN_LIST, DRUNKARD_LIST, DISGUSTED_CONFESSION, HEARTBROKEN_CONFESSION, POT_CONFESSION = 2047, 2048, 2049, 2050, 2051
mission(382, 777)
talk(RESTING, 382, steps={733: 1065})
say(1065, 767)
reply(767, 1066, when='Qa=382')
say_only(1066, 771)
reply(771, give=[(TAVERN_LIST, 1)], unless=TAVERN_LIST)
talk(DRUNKARD, 382, steps={733: 1068})
say_only(1068, 770)
reply(770, 1069, take=[(BEER, 1)], give=[(DRUNKARD_LIST, 1)], unless=DRUNKARD_LIST)
place(DISGUSTED, 4593)
say(1076, 773)
reply(773, 1078, give=[(DISGUSTED_CONFESSION, 1)], unless=DISGUSTED_CONFESSION, when='Qa=382')
say(1077, 772)
reply(772, 1079, give=[(HEARTBROKEN_CONFESSION, 1)], unless=HEARTBROKEN_CONFESSION, when='Qa=382')
say(1080, 774, 775, 776)
reply(774, 1081, when=f'Qa=382&PO={TAVERN_LIST}&PO!{DRUNKARD_LIST}')
reply(775, 1082, when=f'Qa=382&PO={DRUNKARD_LIST}&PO!{TAVERN_LIST}')
reply(776, 1083, take=[(TAVERN_LIST, 1), (DRUNKARD_LIST, 1)], give=[(POT_CONFESSION, 1)], unless=POT_CONFESSION,
      when=f'Qa=382&PO={TAVERN_LIST}&PO={DRUNKARD_LIST}')
hand_in(382, 777, 1548, 1084,
        take=[(DISGUSTED_CONFESSION, 1), (HEARTBROKEN_CONFESSION, 1), (POT_CONFESSION, 1)], refused=1085)

# 383 « Un oubli regrettable. »
mission(383)
say_only(1090, 929)
hand_in(383, 929, 1549, 1232, take=[(2085, 1)])

# 384 « Le con tondant. »
mission(384, 799)
hand_in(384, 799, 1550, 1134, take=[(145, 10)])

# 385 « Sombres échanges. »
VIL, LETTER, ANSWER = 84, 2083, 2084
mission(385, 959, 811)
reply(959, 1143, give=[(LETTER, 1)], unless=LETTER, when=f'Qa=385&PO!{ANSWER}')
place(VIL, 1186)
talk(VIL, 385, carrying={(736, LETTER): 1273}, steps={736: 1147})
say_only(1273, 814)
reply(814, 1147, complete=[1551], take=[(LETTER, 1)])
say_only(1147, 815)
reply(815, 1148, give=[(ANSWER, 1)], unless=ANSWER)
hand_in(385, 811, 1552, 1144, take=[(ANSWER, 1)], when=f'Qa=385&PO={ANSWER}')

# 386 « Mais si, ce sont des vitamines... »
mission(386, 802)
hand_in(386, 802, 1553, 1137, take=[(1874, 20)])

# 387 « Agent double et demi. »
FINCHE, FINCHE_REPORT = 188, 2081
mission(387, 800)
talk(FINCHE, 387, steps={738: 1470})
say_only(1470, 870, 1114)
reply(870, 1471, complete=[1554], give=[(FINCHE_REPORT, 1)], unless=FINCHE_REPORT, when='Qa=387')
hand_in(387, 800, 1555, 1135, take=[(FINCHE_REPORT, 1)], when=f'Qa=387&PO={FINCHE_REPORT}')

# 388 « Livreur de mauvaise nouvelle. »
BRANK, TINK = 246, 248
mission(388)
talk(BRANK, 388, steps={739: 1070})
say(1070, 930)
reply(930, 1233, when='Qa=388')
place(TINK, 4610)
say(1228, 937)
hand_in(388, 937, 1556, 1248)

# 389 « Une collection digne de Xilébo. »
mission(389, 803)
hand_in(389, 803, 1557, 1138, take=[(2065, 10)])

# 390 « La chasse, tout un art... »
mission(390, 812)
hand_in(390, 812, 1558, 1145, take=[(2117, 1)])

# 391 « Le tabi mangeur de blops. »
mission(391, 940, 804)
hand_in(391, 804, 1559, 1139, take=[(1882, 1)])

# 392 « Alchimie malfaisante. » : la petite Enamira empoche les kamas, Fryda connaît vraiment la recette
ENAMIRA, SHOPKEEPER, FRYDA, RECIPE = 284, 237, 258, 2123
mission(392, 946)
say(1108, 947)
reply(947, 1257, when='Qa=392')
say_only(1257, 948)
reply(948, 1258, kamas=1000, refused=1259)
say(1033, 949)
reply(949, 1260, when='Qa=392')
say(1109, 950)
reply(950, 1261, when='Qa=392')
say_only(1261, 951)
reply(951, 1262, complete=[1560], kamas=1000, give=[(RECIPE, 1)], unless=RECIPE, refused=1263)
hand_in(392, 946, 1562, 1256, take=[(RECIPE, 1)], when=f'Qa=392&PO={RECIPE}')

# 393 « Des capes typiques. »
CAPE = 2118
mission(393, 941, 813)
reply(941, 1251, when='Qa=393')
hand_in(393, 813, 1561, 1146, take=[(CAPE, 5)])

# 394 « Le testament du papa. » : les fantômes du Cimetière des Torturés le gardent
WILL = 2078
mission(394, 801)
hand_in(394, 801, 1563, 1136, take=[(WILL, 1)])
for ghost in (378, 379, 380):
    drop(ghost, WILL, 394)

# 395 « Amadouer ou corrompre ? »
mission(395, 978)
hand_in(395, 978, 1564, 1311, kamas=1000, refused=1312)

# 396 « Taxe gratuite. » : trois taverniers paient, deux se battent
KRACHAN, JIAYE, KRO, MALICIA, ALDIR = 321, 323, 322, 326, 328
CHEQUES = {KRACHAN: 2133, KRO: 2135, JIAYE: 2136, MALICIA: 2137, ALDIR: 2138}
mission(396, 977)
place(KRACHAN, CHABRULE)
say(1284, 968)
reply(968, 1302, when=f'Qa=396&PO!{CHEQUES[KRACHAN]}')
say_only(1302, 974)
reply(974, fight=[(399, 1)])
drop(399, CHEQUES[KRACHAN], 396)
talk(KRACHAN, 396, carrying={(747, CHEQUES[KRACHAN]): 1305})
place(JIAYE, 6196)
say(1287, 969)
reply(969, 1297, when=f'Qa=396&PO!{CHEQUES[JIAYE]}')
say_only(1297, 1000)
reply(1000, fight=[(400, 1)])
drop(400, CHEQUES[JIAYE], 396)
talk(JIAYE, 396, carrying={(747, CHEQUES[JIAYE]): 1305})
for tavern_keeper, tavern, question, answer, paying in ((KRO, 6197, 1285, 971, 1296), (MALICIA, 6127, 1290, 975, 1307),
                                                        (ALDIR, 6194, 1291, 976, 1308)):
    place(tavern_keeper, tavern)
    say(question, answer)
    reply(answer, paying, give=[(CHEQUES[tavern_keeper], 1)], unless=CHEQUES[tavern_keeper], when='Qa=396')
hand_in(396, 977, 1565, 1309, take=[(cheque, 1) for cheque in CHEQUES.values()], refused=1310)

# 397 « Par la force ou par la finesse ? »
LUNG = 2141
mission(397, 982)
say(35, 979)
reply(979, 1315, when=f'Qa=397&PO!{LUNG}')
say_only(1315, 980)
reply(980, fight=[(402, 1)])
hand_in(397, 982, 1566, 1318, take=[(LUNG, 1)])

# 398 « Le dur travail d'éplucheur de patates. »
SBAB = 335
mission(398)
place(SBAB, 6169)
talk(SBAB, 398, steps={749: 1319})
say_only(1319, 984, 986)
reply(984, 1320, when='Qa=398')
hand_in(398, 986, 1567, 1322, take=[(538, 20), (2060, 6), (2056, 3)], refused=1323)

# 399 « Cruel, mais à quel point ? » : lui donner les oreilles, ou garder son honneur
mission(399)
talk(SBAB, 399, steps={750: 1324})
say_only(1324, 988, 994)
reply(988, 1325)
say_only(1325, 966)
reply(966, 1326)
say_only(1326, 1148, 1156)
hand_in(399, 1148, 1568, 1329)
reply(1156, 1327)
hand_in(399, 994, 1568, 1330, take=[(360, 10)])

# 400 « Activités volcaniques. »
RAAGA, RAAGA_BELOW, MINE = 341, 342, 5971
SAMPLES, SAMPLE_LIST, ESCORTED, RAAGA_REPORT = (2164, 2165, 2166, 2167), 2172, 2169, 2171
mission(400, 1037)
place(RAAGA, 4969)
talk(RAAGA, 400, carrying={(751, SAMPLE_LIST): 1373}, steps={751: 1369})
say_only(1369, 1032)
reply(1032, 1370, when='Qa=400')
say_only(1370, 1033)
reply(1033, 1371)
say_only(1371, 1034)
reply(1034, 1372, complete=[1569], give=[(SAMPLE_LIST, 1)], unless=SAMPLE_LIST)
say_only(1373, 1035, 1113)
hand_in(400, 1035, 1570, 1374, take=[(sample, 1) for sample in SAMPLES], refused=1375, when=f'Qa=400&PO!{ESCORTED}')
say_only(1374, 1113)
reply(1113, give=[(ESCORTED, 1)], unless=ESCORTED)
# Ouginak, Croc Gland, Kolérat et Corbac des landes de Sidimote, autour de la mine
for monster, sample in zip((301, 299, 300, 281), SAMPLES):
    drop(monster, sample, 400)
leave(1571, ESCORTED, MINE)
place(RAAGA_BELOW, MINE)
talk(RAAGA_BELOW, 400, steps={751: 1376}, finished=1377)
say_only(1376, 1036)
reply(1036, give=[(RAAGA_REPORT, 1)], unless=RAAGA_REPORT)
hand_in(400, 1037, 1572, take=[(RAAGA_REPORT, 1), (SAMPLE_LIST, 1)], when=f'Qa=400&PO={RAAGA_REPORT}')

# 401 « Chasse à l'espion. »
SENTINEL, CAPTOR, JAILER, JUDGE, PASS = 343, 347, 358, 351, 2174
mission(401)
talk(SENTINEL, 401, visit={752: 1393}, steps={752: 1393})
visit(SENTINEL, 1573)
place(344, 5037)
place(346, 4844)
place(CAPTOR, 4740)
talk(CAPTOR, 401, steps={752: 1394})
say_only(1394, 1044)
reply(1044, 1396, give=[(PASS, 1)], unless=PASS)
place(JAILER, 6171)
place(JUDGE, 6172)
talk(JUDGE, 401, steps={752: 1401}, finished=1442)
for accused in (352, 353, 354):
    place(accused, 6172)
say_only(1401, 1055, 1056, 1057, 1058, 1059)
# La cape bleue qu'ont vue les sentinelles : le premier avoue aimer le bleu.
hand_in(401, 1055, 1574, 1411, take=[(PASS, 1)], refused=1457)
reply(1056, 1409)
reply(1057, 1409)
reply(1058, 1413)
reply(1059, 1412)

# 402 « Un petit oubli. »
DOCUMENTS = 2192
mission(402, 1089)
hand_in(402, 1089, 1575, 1444, take=[(DOCUMENTS, 1)])
drop(299, DOCUMENTS, 402)
drop(301, DOCUMENTS, 402)

# 403 « Le défi du maître guerrier. » : perdre comme le veut Oto, ou battre son fils
PUJA, PUJA_FIGHTER, PUJA_HAIR = 357, 405, 2193
mission(403, 1092)
place(PUJA, 6168)
talk(PUJA, 403, carrying={(754, PUJA_HAIR): 1458}, steps={754: 1445}, finished=1446)
say_only(1445, 1123)
reply(1123, fight=[(PUJA_FIGHTER, 1)])
lose(1576, PUJA_FIGHTER)
hand_in(403, 1092, 1576, 1448, take=[(PUJA_HAIR, 1)], when=f'Qa=403&PO={PUJA_HAIR}')

# 404 « Bois de chauffage. »
mission(404, 1096)
hand_in(404, 1096, 1577, 1451, take=[(434, 10)], refused=1452)

# 405 « L'équipement du traine-savate standard. »
EQUIPMENT = (768, 943, 253, 837, CAPE)
mission(405, 1137)
hand_in(405, 1137, 1578, 1497, when='Qa=405&' + '&'.join(f'PO={item}' for item in EQUIPMENT))

# 406 « L'espionnage nouveau. »
TROJEN, TROJEN_REPORT = 364, 2255
mission(406, 1115)
place(TROJEN, 4344)
talk(TROJEN, 406, steps={757: 1470})
reply(1114, 1471, complete=[1579], give=[(TROJEN_REPORT, 1)], unless=TROJEN_REPORT, when='Qa=406')
hand_in(406, 1115, 1580, 1472, take=[(TROJEN_REPORT, 1)], when=f'Qa=406&PO={TROJEN_REPORT}')

# 407 « Un assassin... chez Bonta ? »
WAND, VAMPIRE_BLOOD = 2263, 752
mission(407, 1121, 1120)
say(1109, 1118)
reply(1118, 1476, when='Qa=407')
say_only(1476, 1119)
reply(1119, 1477, complete=[1581], take=[(VAMPIRE_BLOOD, 1)], kamas=100, give=[(WAND, 1)], unless=WAND)
reply(1121, 1479, when=f'Qa=407&PO={WAND}')
hand_in(407, 1120, 1582, 1478, take=[(WAND, 1)], when=f'Qa=407&PO={WAND}')

# 408 « Pauvre larve. »
LARVA_EYE = 2269
mission(408, 1122)
hand_in(408, 1122, 1583, 1480, take=[(LARVA_EYE, 40)])
drop(31, LARVA_EYE, 408)

# 409 « Pauvre larve... dorée. »
LIBRARIAN, LARVA_CAVE = 127, (6684, 6691, 6692, 6693, 6709, 6710, 6720, 6721, 6722, 6723, 6811, 6812, 6813, 8203)
mission(409, 1125)
reply(1125, 1483, when='Qa=409')
say_only(1483, 1138)
reply(1138, 1499)
say(402, 1127)
reply(1127, 1484, when='Qa=409')
say_only(1484, 1128)
reply(1128, 1485)
discover(1584, *LARVA_CAVE)

# 410 « Un dentier pour l'ami Mak. »
DENTURES, GOLD, SKULL, BLACKSMITH = 408, 313, 2336, 365
mission(410, 1154, 957)
reply(1154, 1490, when='Qa=410')
place(BLACKSMITH, 5277)
say(1500, 1139)
reply(1139, 1501, when='Qa=410')
say_only(1501, 1140)
reply(1140, 1502, take=[(GOLD, 16), (SKULL, 1)], kamas=200, give=[(DENTURES, 1)])
hand_in(410, 957, 1585, 1057, take=[(DENTURES, 1)])

# 411 « Humiliation sans précédent. »
mission(411, 1131)
hand_in(411, 1131, 1586, take=[(2340, 5)])

# 412 « Un choix difficile. » : garder le secret de Domen, ou tout dire à Oto
DOMEN, SECRET_LETTER, WINE, JUICE, TURTLE_EYE = 367, 2344, 2079, 2080, 2345
mission(412, 1132)
talk(OTO, 412, steps={764: 1495, 765: 1494})
talk(DOMEN, 412, visit={763: 1509}, steps={763: 1509})
visit(DOMEN, 1587)
say_only(1509, 1157, 1143)
reply(1143, 1511)
say_only(1511, 1191, 1111)
reply(1191, 1509)
reply(1111, 1518, complete=[1588], give=[(SECRET_LETTER, 1)], unless=SECRET_LETTER)
for question, answer, following in ((1509, 1157, 1510), (1510, 1150, 1512), (1512, 1152, 1514), (1514, 1153, 1515),
                                    (1515, 1130, 1516), (1516, 1126, 1517)):
    if question != 1509:
        say_only(question, answer)
    reply(answer, following)
say_only(1517, 1158, 1159)
reply(1158, 1520)
say_only(1520, 1160)
reply(1160, 1522, complete=[1588], give=[(SECRET_LETTER, 1)], unless=SECRET_LETTER)
reply(1159, 1521)
say_only(1521, 1161)
reply(1161, 1523, complete=[1588], give=[(SECRET_LETTER, 1)], unless=SECRET_LETTER)
reply(1132, 1492, when=f'Qa=412&PO={SECRET_LETTER}')
say_only(1492, 1134, 1133)
reply(1133, 1495, complete=[1589], take=[(SECRET_LETTER, 1)])
reply(1134, 1494, complete=[1589], take=[(SECRET_LETTER, 1)], move_to=765)
ends_quest(764)
say_only(1495, 808)
hand_in(412, 808, 1590, 1142, take=[(WINE, 1)])
talk(DRUNKARD, 412, steps={764: 1249})
say_only(1249, 939)
reply(939, take=[(JUICE, 4)], give=[(WINE, 1)])
drop(216, JUICE, 412)
say_only(1494, 1162)
hand_in(412, 1162, 1591, 1524, take=[(TURTLE_EYE, 10)], refused=1525)
for turtle in (220, 221, 222, 223):
    drop(turtle, TURTLE_EYE, 412)

# 413 « Au combat ! »
LEADER, MILITIAMAN = 366, 296
mission(413)
talk(LEADER, 413, steps={766: 1504}, finished=1527)
say_only(1504, 1141)
reply(1141, 1505, when='Qa=413')
say_only(1505, 1146)
reply(1146, fight=[(MILITIAMAN, 2)] * 3)
defeat(1592, MILITIAMAN, 3)

# 414 « A la rescousse d'un incapable. »
TROF, FREED = 320, 2134
mission(414, 1171)
place(TROF, 6165)
talk(TROF, 414, steps={767: 1576})
say(1576, 1170)
reply(1170, 1535, complete=[1593], give=[(FREED, 1)], unless=FREED, when='Qa=414')
hand_in(414, 1171, 1594, 820, take=[(FREED, 1)], when=f'Qa=414&PO={FREED}')
