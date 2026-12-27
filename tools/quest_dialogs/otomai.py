"""Quêtes de l'île d'Otomaï et du voyage qui y mène, d'après les textes du client et les scripts StarLoco."""
from .script import FINISHED, greet, place, reply, say, say_only, talk

# 231 et 232 : le voyage du capitaine Kradoc, dont l'accueil dépend aussi de la carte où il se trouve
DOCK, CASTAWAY_ISLAND = 9402, 10437
reply(3620, start=231)
talk(925, 231, steps={422: 4158}, done=4126)
greet(925, 231, FINISHED, 'FINISHED', 4127, map_id=DOCK)
say_only(4158)
reply(3626, start=232)
say_only(4132, 3626)
talk(925, 232, steps={423: 4132}, done=4133)
greet(925, 232, FINISHED, 'FINISHED', 4134, map_id=CASTAWAY_ISLAND)

# 229 « Le déguisement du Koalak »
say(4073, 3513)
reply(3513, 4074, start=229)
talk(762, 229, offer=4073, steps={420: 4074}, done=3316, finished=3316)

# 230 « Le Gardien du Pont de la Mort » : une mauvaise réponse se paie d'un combat
GUARDIAN = [(1094, 5)]
talk(928, 230, offer=4114, steps={421: 4115}, finished=4122)
say_only(4114, 3589, 3590)
reply(3589, 4115, start=230)
say_only(4115, 3594, 3592, 3593, 3591)
for colour in (3591, 3592, 3593, 3594):
    reply(colour, 4116)
say_only(4116, 3595, 3596, 3597)
for sex in (3595, 3596):
    reply(sex, 4117)
say_only(4117, 3598, 3599, 3600)
for arms in (3598, 3599):
    reply(arms, 4118)
say_only(4118, 3601, 3602, 3603, 3604, 3605)
for corals in (3601, 3602, 3603, 3604):
    reply(corals, 4120)
say_only(4120, 3611, 3612, 3613, 3614, 3615)
reply(3614, 4119)
say_only(4119, 3606, 3607, 3608, 3609, 3610)
reply(3610, 4121, complete=(940,))
for mistake in (3597, 3600, 3605, 3606, 3607, 3608, 3609, 3611, 3612, 3613, 3615):
    reply(mistake, fight=GUARDIAN)

# 233 « Le Chevalier Noir et Rose »
KNIGHT = 1093
place(927, 10692)
talk(927, 233, offer=4136, steps={424: 4136}, finished=4137)
say_only(4136, 3631)
say_only(4137, 3631, 3632)
reply(3632)
reply(3631, start=233, fight=[(KNIGHT, 3)])

# 234 « La Potion Bulbique »
talk(926, 234, offer=4138, steps={425: 4140}, done=4142, finished=4141)
say_only(4138, 3633)
reply(3633, 4139)
say_only(4139, 3634)
reply(3634, start=234)

# 235 « Polka Merer a besoin de vous »
talk(929, 235, offer=4143, steps={426: 4145}, done=4146, finished=4147)
say_only(4143, 3636)
reply(3636, 4144)
say_only(4144, 3637)
reply(3637, start=235)

# 236 « Paulette Pain-bèche la boulangère »
talk(931, 236, offer=4148, steps={427: 4151}, done=4152, finished=4153)
say_only(4148, 3639)
reply(3639, 4149)
say_only(4149, 3640)
reply(3640, 4150)
say_only(4150, 3641)
reply(3641, start=236)

# 238 « La femme perdue »
place(933, 10622)
place(934, 10454)
talk(933, 238, offer=4160, steps={429: 4161}, done=4165, finished=4167)
say_only(4160, 3647)
reply(3647, 4161, start=238)
say_only(4165, 3651)
reply(3651, 4166)
talk(934, 238, offer=4163, steps={429: 4162})
say_only(4162, 3648)
reply(3648, 4163)
say_only(4163, 3649)
reply(3649, 4164)
say_only(4164, 3650)
reply(3650)

# 239, 240, 242 et 243 : les pilotes de Scaéroplane, qui emmènent ensuite d'un Scaéroport à l'autre
PLAINS, BREEDERS, COAST, TREE = 10476, 10600, 10750, 10490
place(935, TREE)
place(939, COAST)
place(940, BREEDERS)
say_only(4172, 3656, 3657, 3658, 3659)
for answer, airport in ((3656, PLAINS), (3657, BREEDERS), (3658, COAST), (3659, TREE)):
    reply(answer, go=(airport, None))
talk(935, 239, offer=4168, steps={430: 4170}, done=4171, finished=4172)
say_only(4168, 3653)
reply(3653, 4169)
say_only(4169, 3654)
reply(3654, start=239)
talk(936, 240, offer=4174, steps={431: 4176}, done=4177, finished=4172)
say_only(4174, 3660)
reply(3660, 4175)
say_only(4175, 3661)
reply(3661, start=240)
talk(939, 242, offer=4183, steps={437: 4185}, done=4186, finished=4172)
say_only(4183, 3665)
reply(3665, 4184)
say_only(4184, 3666)
reply(3666, start=242)
talk(940, 243, offer=4187, steps={438: 4188}, done=4189, finished=4172)
say_only(4187, 3667)
reply(3667, start=243)

# 241 « Les Chasses de Crocodaille Dandi »
talk(937, 241, offer=4178, steps={step: 4180 for step in range(432, 437)}, finished=4181)
place(937, 10584)
say_only(4178, 3663)
reply(3663, 4179)
say_only(4179, 3664)
reply(3664, start=241)
