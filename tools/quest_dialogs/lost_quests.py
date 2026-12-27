"""
Quêtes d'Amakna, d'Astrub et d'Otomaï que la base n'avait pas du tout : le client en garde les textes, les étapes, les
objectifs et les récompenses.
"""
from .script import (OFFER, STEP, barter, bring, by_dialog, client_quest, come_back, defeat,
                     discover, drop, fighter, find, greet, greets_with, item, npc, place, reply, say, sell, show_items,
                     state, step_gives, talk, visit, withdraw)

# --- Kartier Tremai se met à table (133) : un dîner aux chandelles, une bague, et trois invités.
KARTIER, MONABELLA, VERUMACHA, GUEDIN = 739, 742, 743, 744
GREU_VETTE_FRITTER, GRILLED_BASS, DEMONIC_PETAL, GOLDEN_BRIOCHE, BREAD, RED_CANDLE = 1811, 1809, 309, 743, 468, 2309
WEDDING_RING, BEER = 1501, 351

npc(MONABELLA, 'Monabella', 71, gender=1, greeting=3108)
place(MONABELLA, 918)

client_quest(133, _228=(474, 475, 473, 477, 478, 630), _229=(479,), _230=(480, 486), _231=(481, 487), _232=(482, 483))
bring(474, KARTIER, GREU_VETTE_FRITTER, 8)
bring(475, KARTIER, GRILLED_BASS, 2)
bring(473, KARTIER, DEMONIC_PETAL, 6)
bring(477, KARTIER, GOLDEN_BRIOCHE, 2)
bring(478, KARTIER, BREAD, 2)
bring(630, KARTIER, RED_CANDLE, 5)
show_items(479, KARTIER, WEDDING_RING)
show_items(480, MONABELLA, WEDDING_RING)
visit(VERUMACHA, 481)
come_back(KARTIER, 486, 487)
bring(482, KARTIER, BEER, 12)
visit(GUEDIN, 483)

talk(KARTIER, 133, offer=3064, after=132, steps={228: 3064, 229: 3065, 230: 3066, 231: 3067, 232: 3068},
     visit={229: 3065, 230: 3066, 231: 3067, 232: 3068}, done=3069, finished=3069)
say(3064, 2726)
reply(2726, start=133, when='Qa!133&Qf!133')
talk(MONABELLA, 133, visit={230: 3070})
say(3070, 2727)
reply(2727)
talk(VERUMACHA, 133, visit={231: 3071})
say(3071, 2728)
reply(2728, then=3072)
talk(GUEDIN, 133, visit={232: 3073}, done=3073)
say(3073, 2734)
reply(2734)

# Rien ne donnait de bougie rouge : l'épicier du port en vend.
sell(92, RED_CANDLE)

# --- La potion de lèche-bottes (135) : Squale Lerouge la prépare, Monabella n'en veut pas, Haraquiri l'achète.
SQUALE, HARAQUIRI = 745, 740
BOUFCOUL_HORN, EMPTIED_KRALAMOURE, POPPY_SEED, BOOTLICKING_POTION = 7906, 1798, 300, 8480

client_quest(135, _240=(497, 498, 500, 503), _241=(504, 505), _242=(506, 507))
bring(497, SQUALE, BOUFCOUL_HORN, 3)
bring(498, SQUALE, DEMONIC_PETAL, 6)
bring(500, SQUALE, EMPTIED_KRALAMOURE, 6)
bring(503, SQUALE, POPPY_SEED, 10)
step_gives(240, (BOOTLICKING_POTION, 1))
show_items(504, MONABELLA, BOOTLICKING_POTION)
bring(506, HARAQUIRI, BOOTLICKING_POTION)
come_back(SQUALE, 505, 507)

talk(SQUALE, 135, offer=3084, after=134, steps={240: 3164, 241: 3085, 242: 3086}, visit={241: 3085, 242: 3086},
     done=3087, finished=3087)
say(3084, 2732, 2733)
reply(2732, start=135, then=3164)
reply(2733)
talk(MONABELLA, 135, visit={241: 3089})
talk(HARAQUIRI, 135, visit={242: 3090})

# --- La belle ermite (137) : la maison isolée de Monabella, qui ne se confie qu'à qui a aidé tout le port.
GEMFE = 746
SUNFLOWER_OIL, DRAGOTURKEY, WHITE_KITTEN = 389, 7809, 7414
# « Au nord-ouest de la montagne des Eleveurs, au bord des lacs enchantés. »
HIDEOUT = (9022, 9025, 9029, 9030, 9031, 9032)

client_quest(137, _246=(516, 517), _247=(518, 519), _248=(520, 521), _249=(522,))
visit(GEMFE, 516)
discover(518, *HIDEOUT)
come_back(MONABELLA, 517, 519)
bring(520, MONABELLA, SUNFLOWER_OIL, 6)
bring(521, MONABELLA, DRAGOTURKEY)
bring(522, MONABELLA, WHITE_KITTEN, 6)

talk(MONABELLA, 137, offer=3101, when='Qf=133&Qf=135', steps={246: 3102, 247: 3103, 248: 3107, 249: 3107},
     visit={247: 3103, 248: 3104, 249: 3105}, done=3106)
say(3101, 2737, 2738)
reply(2737, start=137, then=3102)
reply(2738)
talk(GEMFE, 137, visit={246: 3109})

# --- A la recherche de l'éleveur (129) : Oshar Marif n'est jamais revenu de la caverne du Koulosse. Le client compte
# deux autres objectifs, sans PNJ ni texte : la quête s'arrête à l'entrée de la caverne.
KOULOSSE_CAVE = 8950

client_quest(129, _220=(456,))
discover(456, KOULOSSE_CAVE)
say(3160, 2782)
reply(2782, start=129, when='Qa!129&Qf!129')

# --- Epicerie fine, Course polaire et Charger la mule (148 à 150) : les trois listes de Koka Dekolak.
KOKA = 808
KALIPTUS_FLOWER, KALIPTUS_LEAF, PERFECT_KOALAK_SKIN = 7904, 7903, 10786
WILD_GINGER_SPIKE, DRAGOTURKEY_SPIKE, DRAGOTURKEY_TOOTH, WILD_GINGER_WING, DRAGOTURKEY_WING = 2598, 2599, 2179, 10787, 10788
FOREST_KOALAK_HAIR, MAMA_KOALAK_BONE, WARKO_BEARD = 10789, 10790, 10791
WILD_ALMOND, WILD_GINGER, IMMATURE_KOALAK, FOREST_KOALAK, MAMA_KOALAK, BROWN_WARKO = 171, 200, 748, 785, 755, 746

item(PERFECT_KOALAK_SKIN, WILD_GINGER_WING, DRAGOTURKEY_WING, FOREST_KOALAK_HAIR, MAMA_KOALAK_BONE, WARKO_BEARD)
drop(IMMATURE_KOALAK, PERFECT_KOALAK_SKIN, 148, 6)
drop(WILD_GINGER, WILD_GINGER_WING, 149, 15)
drop(WILD_ALMOND, DRAGOTURKEY_WING, 149, 15)
drop(FOREST_KOALAK, FOREST_KOALAK_HAIR, 150, 6)
drop(MAMA_KOALAK, MAMA_KOALAK_BONE, 150, 6)
drop(BROWN_WARKO, WARKO_BEARD, 150, 6)

client_quest(148, _264=(553, 554, 555))
bring(553, KOKA, KALIPTUS_FLOWER, 2)
bring(554, KOKA, KALIPTUS_LEAF, 2)
bring(555, KOKA, PERFECT_KOALAK_SKIN, 2)
client_quest(149, _265=(558, 559, 560, 3515, 3516))
bring(558, KOKA, WILD_GINGER_SPIKE, 5)
bring(559, KOKA, DRAGOTURKEY_SPIKE, 5)
bring(560, KOKA, DRAGOTURKEY_TOOTH, 10)
bring(3515, KOKA, WILD_GINGER_WING, 3)
bring(3516, KOKA, DRAGOTURKEY_WING, 3)
client_quest(150, _266=(562, 563, 564))
bring(562, KOKA, FOREST_KOALAK_HAIR, 2)
bring(563, KOKA, MAMA_KOALAK_BONE)
bring(564, KOKA, WARKO_BEARD)

talk(KOKA, 148, offer=3331, level=65, steps={264: 3334}, done=3333)
talk(KOKA, 149, offer=3337, level=65, after=148, steps={265: 3334}, done=3338)
talk(KOKA, 150, offer=3339, level=85, after=149, steps={266: 3334}, done=3340)
say(3331, 2976, 2977)
reply(2976, start=148)
reply(2977)
say(3337, 2978, 2979)
reply(2978, start=149)
reply(2979)
say(3339, 3004, 3005)
reply(3004, start=150)
reply(3005)

# --- Ca est frugal, une fois (158) : Hans et Gret, les enfants El, sont chez la sorcière Paindep.
MISTER_EL, MADAME_EL, PAINDEP, MARIE_ZOTO, FRED_AUSTERE, JORG_DY, POL_BOKUZ, MOUSS_BOUFF = 819, 820, 821, 822, 823, 824, 825, 826
FILTOUNGA_RECIPE, FILTOUNGA = 8497, 8508
PAINDEP_MONSTER = 948
CLEARING, SECRET_CABIN = 10233, 10232

npc(PAINDEP, 'Paindep', 1101, gender=1, greeting=3440)
npc(MOUSS_BOUFF, 'Mouss Bouff', 30, greeting=3447)
place(PAINDEP, SECRET_CABIN)
place(MOUSS_BOUFF, 10243)
place(POL_BOKUZ, 6148)
place(MARIE_ZOTO, 951)
greets_with(POL_BOKUZ, 3444)
greets_with(MARIE_ZOTO, 3437)
fighter(15, PAINDEP_MONSTER)

client_quest(158, _308=(635,), _309=(636, 637, 638), _310=(639, 643), _311=(640, 641), _312=(642,),
             _313=tuple(range(644, 660)), _314=(660,), _315=(661,), _316=(662,))
by_dialog(635, 641, 643)
visit(FRED_AUSTERE, 636)
visit(MARIE_ZOTO, 637)
visit(JORG_DY, 638)
discover(639, CLEARING)
visit(POL_BOKUZ, 640)
come_back(POL_BOKUZ, 642, 661)
for objective, ingredient, quantity in (
        (644, 381, 20), (645, 400, 10), (646, 1930, 3), (647, 1959, 2), (648, 287, 20), (649, 2253, 4), (650, 390, 1),
        (651, 1736, 2), (652, 2331, 3), (653, 537, 5), (654, 1974, 3), (655, 1975, 4), (656, 598, 2), (657, 600, 3),
        (658, 7149, 10), (659, 7046, 1)):
    bring(objective, POL_BOKUZ, ingredient, quantity)
# Rien ne donnait de chocolat noir non plus : l'épicier du village en vend.
sell(115, 7149)
bring(660, MOUSS_BOUFF, FILTOUNGA_RECIPE)
step_gives(315, (FILTOUNGA, 1))
bring(662, PAINDEP, FILTOUNGA)

reply(3039, start=158, then=3431)
talk(MISTER_EL, 158, steps={step: 3431 for step in range(308, 317)}, finished=3426)
say(3432, 3041)
reply(3041, complete=(635,), then=3433, when='Qa=158')
talk(MADAME_EL, 158, steps={309: 3433}, finished=3425)
talk(FRED_AUSTERE, 158, visit={309: 3434, 310: 3434})
talk(MARIE_ZOTO, 158, visit={309: 3435, 310: 3435})
talk(JORG_DY, 158, visit={309: 3438, 310: 3438})
say(3440, 3043)
reply(3043, then=3441, when='Qa=158')
say(3441, 3044)
reply(3044, then=3442)
say(3442, 3045, 3046)
reply(3045, complete=(643,))
reply(3046, fight=((PAINDEP_MONSTER, 1),))
talk(PAINDEP, 158, done=3453)
talk(POL_BOKUZ, 158, visit={311: 3443, 313: 3448, 314: 3449, 316: 3452},
     steps={311: 3443, 313: 3448, 314: 3449})
talk(MOUSS_BOUFF, 158, steps={311: 3445}, visit={315: 3450})
say(3445, 3047)
reply(3047, complete=(641,), give=((FILTOUNGA_RECIPE, 1),), unless=FILTOUNGA_RECIPE, then=3446)

# --- Bienvenue au Krazybwork saloon (164) : lui rendre sa bêtise d'un bon coup sur la tête.
KRAZYBWORK, KRAZYBWORK_MONSTER = 831, 950

npc(KRAZYBWORK, 'Krazybwork', 1004, greeting=3482)
place(KRAZYBWORK, 10244)
fighter(15, KRAZYBWORK_MONSTER)

client_quest(164, _322=(674, 697))
defeat(674, KRAZYBWORK_MONSTER)
come_back(KRAZYBWORK, 697)
talk(KRAZYBWORK, 164, offer=3484, steps={322: 3483}, done=3491)
say(3484, 3066)
reply(3066, then=3485)
say(3485, 3075)
reply(3075, then=3487)
say(3487, 3076)
reply(3076, then=3488)
say(3488, 3087)
reply(3087, then=3489)
say(3489, 3078)
reply(3078, start=164, then=3490)
say(3490, 3071)
say(3483, 3071)
reply(3071, fight=((KRAZYBWORK_MONSTER, 1),))

# --- Titi Gobelait le magobelin (167) : le mener à Bworknroll sans le vendre au Mulou.
BWORKNROLL, PLASTIK, TITI, GRANKROK, GRANKROK_MONSTER = 833, 837, 838, 841, 1006
GATROOL, GRATROOLL, RED_CAPE = 8519, 8520, 8521
GOBLIN_HUT, BWORK_DUNGEON_ENTRANCE = 10245, 9470

npc(PLASTIK, 'Plastik Gobelait', 9090, greeting=3524)
npc(TITI, 'Titi Gobelait', 9090, greeting=3523)
npc(GRANKROK, 'Mulou Grankrok', 1069)
place(PLASTIK, GOBLIN_HUT)
place(TITI, GOBLIN_HUT)
place(GRANKROK, BWORK_DUNGEON_ENTRANCE)
fighter(12, GRANKROK_MONSTER)

client_quest(167, _328=(689, 690, 694), _375=(817, 815), _376=(816,), _374=(814,))
show_items(689, PLASTIK, GATROOL)
show_items(690, PLASTIK, GRATROOLL)
show_items(694, PLASTIK, RED_CAPE)
discover(817, BWORK_DUNGEON_ENTRANCE)
defeat(815, GRANKROK_MONSTER)
by_dialog(816, 814)
talk(PLASTIK, 167, offer=3527, steps={328: 3528, 375: 3526, 376: 3526, 374: 3525}, visit={375: 3526},
     finished=3525)
say(3527, 3105, 3106, 3107)
reply(3105)
reply(3106, start=167, earn=1573, then=3528)
reply(3107, start=167, then=3528)
say(3526, 3108)
reply(3108)
say(3525, 3109)
reply(3109, complete=(814,))
talk(TITI, 167, steps={375: 3520, 376: 3520}, finished=3521)
say(3521, 3102)
reply(3102, then=3522)
say(3522, 3103)
reply(3103)
talk(GRANKROK, 167, steps={375: 3529})
say(3529, 3104, 3110)
reply(3104, fight=((GRANKROK_MONSTER, 1),))
# Vendre Titi termine la quête.
reply(3110, move_to=374, complete=(814,), take=((GATROOL, 1), (GRATROOLL, 1), (RED_CAPE, 1)), earn=10000, then=3530)
talk(BWORKNROLL, 167, steps={376: 3532})
say(3532, 3101)
reply(3101, complete=(816,), take=((GATROOL, 1), (GRATROOLL, 1), (RED_CAPE, 1)))

# --- Le fils caché (237) : Jean Nauh boude au fond d'un laboratoire d'Otomaï.
JEAN_NAUH, DOCTOR_NAUH = 932, 930
PLAINS, LABORATORY, LABORATORY_END = 10620, 11254, 11541

npc(JEAN_NAUH, 'Jean Nauh', 40, greeting=4157)
place(JEAN_NAUH, LABORATORY_END)
place(DOCTOR_NAUH, PLAINS)
greets_with(DOCTOR_NAUH, 4154)
client_quest(237, _428=(969, 970))
by_dialog(969)
come_back(DOCTOR_NAUH, 970)
talk(DOCTOR_NAUH, 237, steps={428: 4155}, done=4156, finished=4156)
say(4154, 3643)
say(4155, 3643)
reply(3643, start=237, go=(LABORATORY, 210))
say(4157, 3644)
reply(3644, complete=(969,), go=(PLAINS, 225), when='Qa=237')

# --- Des racines et des ouailles (493) : le jus de ouassingue de Pandale Douce, et l'enquête de Sel Dawa.
NIBE, MAGE_AX, SEL_DAWA, PANDALE, PHIL_ARTHUR, PHIL_ARTHUR_MONSTER = 486, 726, 1225, 1226, 1227, 2784
NAME_LIST, CRATE, STRANGE_LIQUID, FADED_PETAL, ANTIDOTE, INITIATE_AXE = 10813, 10814, 10815, 10816, 10817, 10818
NORTH_OF_ASTRUB, HOUSE_ENTRANCE, HOUSE_BACK, HOUSE_FRONT = 7408, 7551, 7552, 7428
DEMONIC_ROSES = (78, 980)
NIBE_GREETING = 2030

item(NAME_LIST, CRATE, STRANGE_LIQUID, FADED_PETAL, ANTIDOTE, INITIATE_AXE)
# La zone hors taxes vend tout ce qui se porte.
sell(2007, INITIATE_AXE)
npc(SEL_DAWA, 'Sel Dawa', 120, greeting=7552)
npc(PHIL_ARTHUR, 'Phil Arthur', 40, greeting=7602)
greets_with(PANDALE, 7556)
place(SEL_DAWA, 7461)
# Elle tenait à l'atelier voisin un discours de serveur de test.
withdraw(PANDALE, 7554)
place(PANDALE, NORTH_OF_ASTRUB)
place(PANDALE, HOUSE_BACK)
place(PHIL_ARTHUR, HOUSE_FRONT)
fighter(8, PHIL_ARTHUR_MONSTER)
for rose in DEMONIC_ROSES:
    drop(rose, FADED_PETAL, 493)

client_quest(493, _1056=(3517, 3518, 3519, 3520), _1057=(3521, 3522, 3523),
             _1058=(3524, 3525, 3526, 3527, 3528))
discover(3519, HOUSE_BACK)
come_back(PANDALE, 3520)
step_gives(1056, (CRATE, 1))
find(3521, NAME_LIST, HOUSE_ENTRANCE)
defeat(3522, PHIL_ARTHUR_MONSTER)

greet(PANDALE, 493, OFFER, 'AVAILABLE', 7553, map_id=NORTH_OF_ASTRUB)
greet(PANDALE, 493, STEP, 'ONGOING', 7560, step_id=1057, map_id=NORTH_OF_ASTRUB)
greet(PANDALE, 493, STEP, 'ONGOING', 7559, step_id=1057, map_id=HOUSE_BACK)
talk(PANDALE, 493, visit={1057: 7557})
say(7553, 7531, 7529)
reply(7531, start=493, complete=(3517, 3518), then=7555)
reply(7529, then=7554)
say(7557, 7533)
reply(7533, then=7558)
say(7602, 7631, 7633)
reply(7631, fight=((PHIL_ARTHUR_MONSTER, 1),), when=f'PO={CRATE}')
reply(7633)
say(7552, 7534, 7538, 7541)
reply(7534, then=7561, when=f'PO={NAME_LIST}')
say(7561, 7535)
reply(7535, complete=(3523,), take=((NAME_LIST, 1), (CRATE, 1)), give=((STRANGE_LIQUID, 1),), then=7562)
state(MAGE_AX, 493, 1058, (f'PO={STRANGE_LIQUID}', 7563))
say(7563, 7537)
reply(7537, complete=(3524,), take=((STRANGE_LIQUID, 1),), then=7564)
reply(7538, complete=(3525,), then=7565, when='Qa=493&Qo=3524&Qo!3525')
say(NIBE_GREETING, 7539)
state(NIBE, 493, 1058, ('Qo=3526&Qo!3527', 7566), ('Qo=3525&Qo!3526', NIBE_GREETING))
reply(7539, complete=(3526,), then=7566, when='Qa=493&Qo=3525&Qo!3526')
say(7566, 7540)
reply(7540, complete=(3527,), take=((FADED_PETAL, 1),), give=((ANTIDOTE, 1),), then=7567, when=f'PO={FADED_PETAL}')
reply(7541, complete=(3528,), take=((ANTIDOTE, 1),), then=7568, when=f'PO={ANTIDOTE}')

# --- Gobiere Trokeur échange la bière des Bworks contre de quoi manger, à Plastik Gobelait comme aux pious de Gobrose.
TROKEUR, BWORK_BEER, PIOU_EGG = 836, 8145, 8525

place(TROKEUR, 10248)
greets_with(TROKEUR, 3502)
barter(TROKEUR, GATROOL, [(BWORK_BEER, 20)])
barter(TROKEUR, GRATROOLL, [(BWORK_BEER, 16)])
# Même tarif au piou, mais huit bières et non seize : l'échange se reconnaît à ce qui est posé.
barter(TROKEUR, PIOU_EGG, [(BWORK_BEER, 8)], quantity=4)

# --- PNJ sans quête, qui n'étaient nulle part : ceux qui accueillent dans les temples, le bibliothécaire du Maître
# Corbac, le frère de Jiaye Djaul et les gardes de la milice de Brâkmar.
for welcomer, temple in ((422, 752), (423, 731), (424, 753), (426, 724), (418, 744), (432, 50)):
    place(welcomer, temple)
greets_with(432, 4565)
place(769, 9589)
place(325, 6196)
place(349, 6259)
place(350, 6259)
place(348, 6171)
