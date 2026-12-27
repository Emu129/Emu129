"""Mariage royal d'Amakna, au service du roi ou des Roublards, d'après les textes du client."""
from .script import (bring, client_quest, come_back, defeat, discover, drop, fighter, find, greets_with, npc, place,
                     reply, say_only, state, step_gives, talk, visit)

RIGAL, SHIKA, BOUDE, VIL, LILY = 45, 54, 82, 84, 134
UBA, KANDE, BOFF, VID, BENN = 166, 167, 168, 169, 170
TABACH, PARO, SBAB, ALLISTERIA, PANDAWUSHU, KLAKO = 307, 315, 335, 471, 664, 771
BAGRUTTE, ALAKARTE, CHOPENBOIS, PINCHAUT, FERAYEUR = 292, 293, 294, 295, 296
YSE, SETH, LAVALSS, AL, NOBLE, LADY, PRINCE = 893, 894, 897, 900, 902, 903, 904
BOB, DEAUJ, LELISDANLA = 906, 907, 911

SILK, WABBIT_CLOTH, CAWOTTE, PURPLE_CLOTH, POISONED_BREAD = 643, 654, 361, 2273, 2151
WABBIT_STAFF, WABBIT_EARS, WABBIT_STOMACH, HEMP, WABBIT_FOOT, WABBIT_TOOTH = 336, 360, 406, 428, 2288, 305
RECOMMENDATION, BADGE, CONTRACT, FIRST_POTION, SECOND_POTION = 8576, 8588, 8590, 8593, 8594
TOFU_EGG, FATTENING_POTION, LIVERY, WEDDING_DRESS = 8595, 8597, 8603, 8606

BANDIT, MONSTER, GREAT_MONSTER, OBESE_TOFU = 155, 1012, 1011, 1013
ASSASSIN, FALSE_PRINCE, DISCIPLE, LENALD = 1014, 1015, 1016, 1017

GREAT_HALL, LIBRARY, THRONE_ROOM, MEETING_POINT = 9608, 9610, 9611, 7782
CEMETERY, LAIR, HIDDEN_CRYPT, HUNTING_GROUND, LENALD_CAMP = 1174, 1498, 10415, 4515, 7954

npc(SETH, 'Seth Zérauséro', 80, greeting=3876)
npc(AL, 'Al Blourrad', 9023)
npc(DEAUJ, 'Valet Deauj', 9038, greeting=4009)
for character, *maps in ((YSE, GREAT_HALL, MEETING_POINT), (VIL, LAIR, MEETING_POINT), (LAVALSS, LIBRARY),
                         (NOBLE, GREAT_HALL), (LADY, THRONE_ROOM), (SETH, CEMETERY), (AL, HIDDEN_CRYPT),
                         (PRINCE, HUNTING_GROUND), (BOB, LENALD_CAMP), (DEAUJ, 6113)):
    for map_id in maps:
        place(character, map_id)
greets_with(YSE, 3896)
greets_with(VIL, 3893)
greets_with(LAVALSS, 3897)
greets_with(NOBLE, 4050)
greets_with(LADY, 4050)
greets_with(BOB, 3976)
fighter(15, ASSASSIN, FALSE_PRINCE, DISCIPLE)

# 208 « Le Guide du Roublard »
WOMAN, MAN = 'PS=1', 'PS=0'
talk(YSE, 208, offer=3865, level=20, when=MAN, steps={384: 3896}, visit={385: 3871}, done=3872)
talk(YSE, 208, offer=4051, level=20, when=WOMAN, steps={385: 3871})
say_only(3865, 3410, 3412, 3413)
say_only(4051, 3410, 3527, 3528)
reply(3410, 3866)
for curious, refusal in ((3412, 3413), (3527, 3528)):
    reply(curious, 3869)
    reply(refusal)
say_only(3866, 3417, 3418)
reply(3417, 3868)
reply(3418, 3869)
say_only(3869, 3416)
reply(3416, 3868)
say_only(3868, 3414, 3415)
reply(3414, start=208)
reply(3415)
reply(158, 191, complete=(826,))
discover(828, CEMETERY)

# 209 « Crypte Honnie »
client_quest(209, _386=(830, 831, 832, 833, 834, 835), _387=(836, 837, 838), _388=(839,))
state(SETH, 209, 387, ('Qo=836', 3878))
talk(SETH, 209, offer=3873, after=208, steps={386: 3875, 387: 3877, 388: 3876}, visit={387: 3877}, finished=3876)
say_only(3873, 3421, 3419)
reply(3421, 3874)
reply(3419)
say_only(3874, 3423, 3422)
reply(3423, start=209)
reply(3422)
for objective, crypt in ((830, 1505), (831, 1507), (832, 1503), (833, 1504), (834, 1509)):
    discover(objective, crypt)
come_back(SETH, 835, 837)
find(836, BADGE, HIDDEN_CRYPT)
talk(AL, 209, steps={387: 3908, 388: 3908})
talk(YSE, 209, visit={387: 3879, 388: 3879}, steps={388: 3879})
come_back(YSE, 838)
talk(BOUDE, 209, steps={388: 3887})
say_only(3887, 3436, 3435)
reply(3436, go=(LAIR, None))
reply(3435)
visit(VIL, 839)
talk(VIL, 209, done=3880, finished=3880, when='Qa!211&Qf!211')
say_only(3880, 3426, 3427, 3428)
reply(3426, 3882)
reply(3427, 3882)
reply(3428, 3881)
say_only(3881, 3429, 3430)
reply(3429, 3882)
reply(3430, 3883, start=211)

# 211 « Traître ou pas traître, telle est la question... » : la recommandation d'Yse distingue ceux qui le suivent
talk(YSE, 211, steps={390: 3899}, done=3900)
say_only(3899, 3446, 3447)
reply(3446, 3900, complete=(842,), give=[(RECOMMENDATION, 1)])
reply(3447, fight=[(BANDIT, 3), (BANDIT, 4), (BANDIT, 5)])
drop(BANDIT, CONTRACT, 211)
say_only(3897, 3442, 3441)
reply(3442, 3898, when='Qa=211')
reply(3441)
say_only(3898, 3450, 3451)
reply(3450, 3903, take=[(CONTRACT, 1)], complete=(842,), refused=3906)
reply(3451, 3906)

# 215 « Emissaire du roi »
LOYAL = f'Qa!216&Qf!216&PO!{RECOMMENDATION}'
talk(LAVALSS, 215, offer=3909, after=211, level=30, when=LOYAL, steps={394: 3911}, done=4057)
state(LAVALSS, 215, 394, ('Qo=849&Qo!927', 4057))
say_only(3909, 3452)
reply(3452, 3910)
say_only(3910, 3453, 3454)
reply(3453, 3911, start=215)
reply(3454)
visit(FERAYEUR, 849)
WORDS = {NOBLE: 3914, LADY: 3913, TABACH: 3912, ALLISTERIA: 3917, BAGRUTTE: 3915, CHOPENBOIS: 3915,
                 ALAKARTE: 3916, PINCHAUT: 3916, FERAYEUR: 3918}
for informant, word in WORDS.items():
    talk(informant, 215, steps={394: word})
talk(FERAYEUR, 215, visit={394: 3918})
say_only(4057, 3467)
discover(860, HUNTING_GROUND)
# 3467 « Euh, d'accord ! » : chez San Lavalss, puis chez Uba Tessé pour l'une et l'autre potion
reply(3467, complete=(927, 861, 915))
reply(3466)

# 221 « Le Pwince Monseigneuw »
talk(PRINCE, 221, offer=3983, after=215, level=40, visit={408: 3986}, steps={408: 3986}, done=3990)
state(PRINCE, 221, 408, ('Qo!883', 3985), ('Qo=884&Qo!885', 4041))
say_only(3983, 3478, 3479, 3480)
reply(3478, 3985)
reply(3479)
reply(3480)
say_only(3985, 3519)
reply(3519, start=221, fight=[(MONSTER, 2)])
say_only(3986, 3481)
reply(3481, 3987)
say_only(3987, 3482, 3483)
reply(3482, 3988, complete=(884,))
reply(3483)
say_only(4041, 3515)
reply(3515, fight=[(GREAT_MONSTER, 3)])
come_back(PRINCE, 886)

# 222 « Suite Woyale » : quatre personnes, deux valets, une cuisinière et un garde
talk(PRINCE, 222, offer=3992, after=221, level=50, steps={409: 3989})
say_only(3992, 3487, 3486)
reply(3487, start=222)
reply(3486)
state(LELISDANLA, 222, 409, ('Qo!887', 4014), ('Qo=887', 4043))
say_only(4014, 3505)
reply(3505, 4015)
say_only(4015, 3507)
reply(3507, 4042, kamas=5000, complete=(887,))
bring(888, DEAUJ, LIVERY)
talk(DEAUJ, 222, steps={409: 4010}, visit={409: 4012}, done=4012)
state(DEAUJ, 222, 409, ('Qo=888', 4012))
say_only(4010, 3517)
reply(3517)
state(PARO, 222, 409, ('Qo!888', 4016))
say_only(4016, 3521)
reply(3521, 4017, take=[(PURPLE_CLOTH, 1), (SILK, 10)], give=[(LIVERY, 1)], unless=LIVERY)
state(PANDAWUSHU, 222, 409, ('Qo!889', 3993), ('Qo=889', 4011))
talk(PANDAWUSHU, 222, done=4011)
say_only(3993, 3492, 3491, 3489)
reply(3492, 3994)
reply(3491, 4002)
reply(3489, 4002)
say_only(3994, 3494, 3493)
reply(3494, 4000)
reply(3493, 3999)
say_only(4000, 3495)
reply(3495, 4001)
say_only(4001, 3425)
say_only(3999, 3425)
reply(3425, fight=[(DISCIPLE, 3)])
defeat(889, DISCIPLE)
state(SBAB, 222, 409, ('Qo!890', 4003), ('Qo=890', 4007))
say_only(4003, 3488, 3498, 3496)
reply(3488, 4004)
reply(3498, 4004)
reply(3496)
say_only(4004, 3499, 3500, 3501, 3503)
reply(3499, 4005)
reply(3500, 4005)
reply(3501, 4007, kamas=20000, complete=(890,))
reply(3503, 4007, kamas=50000, complete=(890,))

# 224 « Un mawiage pwincier »
client_quest(224, _414=(909, 910, 911))
talk(LAVALSS, 224, offer=4035, after=222, level=60, steps={414: 4036}, done=4040)
state(LAVALSS, 224, 414, ('Qo=909', 4091))
say_only(4035, 3526, 3514)
reply(3526, 4036, start=224)
reply(3514)
# La robe s'apporte après les cawottes : un PNJ prend d'un coup tout ce qu'une étape lui fait rapporter
say_only(4036, 3520)
reply(3520, 4091, take=[(CAWOTTE, 10)], complete=(909,))
bring(910, PARO, WABBIT_CLOTH, 10)
bring(911, LAVALSS, WEDDING_DRESS)
talk(PARO, 224, steps={414: 4038}, visit={414: 4092})
state(PARO, 224, 414, ('Qo=910', 4092))
say_only(4092, 3522)
reply(3522, give=[(WEDDING_DRESS, 1)], unless=WEDDING_DRESS)

# 225 « Qui veut la peau du Wabbit? »
talk(PRINCE, 225, offer=4019, after=224, level=70, visit={416: 4024}, steps={415: 4019, 416: 4024, 417: 4024})
say_only(4019, 3485)
reply(3485, start=225, fight=[(ASSASSIN, 2), (ASSASSIN, 2)])
INGREDIENTS = (918, 919, 920, 921, 922, 923, 924)
state(UBA, 225, 416, ('Qo=915', 3944))
state(UBA, 225, 417, ('&'.join(f'Qo={objective}' for objective in INGREDIENTS), 4034))
talk(UBA, 225, visit={417: 4033}, steps={416: 4026, 417: 4032})
say_only(4026, 3467, 3466)
say_only(4034, 3530)
reply(3530, give=[(SECOND_POTION, 1)], unless=SECOND_POTION)
visit(VID, 916)
talk(VID, 225, visit={416: 4029}, steps={416: 4029})
for alchemist, answer in ((BOFF, 4027), (KANDE, 4028), (BENN, 4030)):
    talk(alchemist, 225, steps={416: answer})
come_back(UBA, 917)
talk(NOBLE, 225, carrying={(417, SECOND_POTION): 3949})
say_only(3949, 3464)
reply(3464, 3948, take=[(SECOND_POTION, 1)], complete=(930,))
state(LADY, 225, 417, ('Qo=930&Qo!932', 3950))
say_only(3950, 3469, 3471)
reply(3471, fight=[(LENALD, 3)], when='Qa=225')
defeat(932, LENALD)

# 216 « Info pour un vrai traître »
client_quest(216, _395=(853, 854, 855), _396=(856, 857))
talk(VIL, 216, offer=3921, after=211, level=30, when=f'PO={RECOMMENDATION}', steps={395: 3922, 396: 3925},
     visit={396: 3923}, done=3924)
say_only(3921, 3434, 3433)
reply(3434, start=216, earn=1000)
reply(3433)
say_only(3923, 3529)
reply(3529)
talk(PARO, 216, steps={395: 3931}, visit={395: 3934})
state(PARO, 216, 395, ('Qo=854', 3934), ('Qo=853', 3933))
say_only(3931, 3455, 3456)
reply(3455, 3932)
reply(3456, 4054)
say_only(3932, 3457, 3458)
reply(3457, complete=(853,))
reply(3458)
bring(854, PARO, SILK, 10)
come_back(VIL, 855, 857)
visit(LILY, 856)
talk(LILY, 216, visit={396: 3935}, steps={396: 3935})
for informant, word in {NOBLE: 3926, LADY: 3930, LAVALSS: 3920, TABACH: 3929, BAGRUTTE: 3928, CHOPENBOIS: 3928,
                        ALAKARTE: 3938, PINCHAUT: 3938, FERAYEUR: 3937}.items():
    talk(informant, 216, steps={395: word, 396: word})

# 217 « Usuwpation d'identité »
talk(VIL, 217, offer=3941, after=216, level=40, steps={399: 3905, 400: 3905, 401: 3905, 402: 3905})
say_only(3941, 3460, 3459)
reply(3460, start=217)
reply(3459)
talk(UBA, 217, steps={399: 3942, 400: 3944, 401: 3946, 402: 3947}, visit={401: 3945, 402: 3947})
say_only(3942, 3467, 3466)
for objective, alchemist, answer in ((862, BOFF, 3955), (863, KANDE, 3954), (864, BENN, 3956)):
    visit(alchemist, objective)
    talk(alchemist, 217, steps={400: answer}, visit={400: answer})
come_back(UBA, 872, 929)
step_gives(401, (FIRST_POTION, 1))
talk(NOBLE, 217, steps={402: 3948})
talk(LAVALSS, 217, steps={402: 3951})
say_only(3951, 3465)
reply(3465, 3953, complete=(873,))

# 218 « Tomber sur un bec »
client_quest(218, _403=(874, 875, 876), _404=(877, 878))
talk(VIL, 218, offer=3957, after=217, level=50, steps={403: 3957, 404: 3958}, visit={404: 3958},
     carrying={(404, FATTENING_POTION): 3959})
say_only(3957, 3462, 3463)
# 3463 « Oui. » accepte la prochaine des trois missions
reply(3463, start=[218, 219, 220])
reply(3462)
visit(SHIKA, 874)
talk(SHIKA, 218, visit={403: 3982}, steps={403: 3982})
say_only(3982, 3509)
reply(3509, fight=[(OBESE_TOFU, 3)])
defeat(875, OBESE_TOFU)
drop(OBESE_TOFU, TOFU_EGG, 218)
come_back(VIL, 876)
visit(KLAKO, 877)
talk(KLAKO, 218, visit={404: 3960}, steps={404: 3960})
say_only(3960, 3518)
reply(3518, give=[(FATTENING_POTION, 1)], unless=FATTENING_POTION)
say_only(3959, 3525)
reply(3525, take=[(TOFU_EGG, 1), (FATTENING_POTION, 1)], complete=(878,))

# 219 « A roublard, roublard et demi »
client_quest(219, _405=(879,), _406=(880,))
talk(VIL, 219, offer=3961, after=218, level=60, steps={405: 3962, 406: 3964}, visit={406: 3963})
say_only(3961, 3463, 3462)
bring(879, VIL, POISONED_BREAD)
say_only(3963, 3516)
say_only(3964, 3516)
reply(3516, 3965, kamas=30000, complete=(880,), refused=3964)

# 220 « Trouble-fête »
talk(VIL, 220, offer=3966, after=219, level=70, steps={407: 3905})
say_only(3966, 3463, 3462)
state(BOB, 220, 407, ('Qo!881', 3976), ('Qo=881', 3979))
say_only(3976, 3473, 3472)
reply(3472)
reply(3473, 3977, when='Qa=220')
say_only(3977, 3474)
reply(3474, 3978)
say_only(3978, 3475)
reply(3475, 3980)
say_only(3980, 3477)
reply(3477, 3979, complete=(881,))
state(LADY, 220, 407, ('Qo=881&Qo!926', 3950))
reply(3469, fight=[(FALSE_PRINCE, 5)], when='Qa=220')
defeat(926, FALSE_PRINCE)

# Un PNJ s'en tient à la dernière quête finie : la plus avancée passe avant les autres
for character, quest_id, words in ((PRINCE, 225, 4025),
                                   (PRINCE, 222, 4018),
                                   (PRINCE, 221, 3991),
                                   (LAVALSS, 224, 4040),
                                   (VIL, 220, 3893),
                                   (VIL, 219, 3965),
                                   (VIL, 218, 4021),
                                   (VIL, 217, 4020),
                                   (VIL, 216, 3924)):
    talk(character, quest_id, finished=words)
