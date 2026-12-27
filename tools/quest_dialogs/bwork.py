"""Quêtes des camps de Bworks et de Gobelins, d'après les textes du client."""
from .script import discover, drop, place, reply, say, say_only, talk

# 161 « Pinta Gone veut se remplir de bière Bwork »
RECIPE = 8509
reply(3063, start=161)
talk(839, 161, steps={319: 3463, 327: 3463}, done=3462, finished=3464)
discover(666, 9445)
talk(833, 161, visit={327: 4095}, steps={327: 4095})
say(4095, 3088)
reply(3088, give=[(RECIPE, 1)], unless=RECIPE)

# 162 « Un avenir de krotte de Trooll »
place(835, 9488)
talk(835, 162, offer=3468, steps={320: 3466}, done=3467, finished=3467)
say_only(3468, 3067)
reply(3067, 3469)
say_only(3469, 3077)
reply(3077, 3465)
say_only(3465, 3079)
reply(3079, 3470, start=162)

# 163 « Les Gobelins de la Manufacture »
talk(834, 163, offer=3474, steps={321: 3477}, done=3475, finished=3476)
say_only(3479, 3070)
reply(3070, start=163)

# 165 « Bworkidais le paxifik »
place(832, 1659)
talk(832, 165, offer=3495, steps={323: 3493}, done=3494, finished=3494)
say_only(3495, 3081, 3080)
say_only(3496, 3082, 3083)
reply(3082, 3497)
say_only(3497, 3084)
reply(3084, 3498)
say_only(3498, 3085)
reply(3085, 3499, start=165)
say_only(3499, 3086)
reply(3086, 3500)
say_only(3500, 3171)
say(3493, 3171)
reply(3171, fight=[(951, 3)])

# 166 « Manque de moule »
SCALPEL, HEART, WIFE = 8513, 8516, 953
talk(833, 166, offer=3507, after=161, visit={325: 3513, 326: 3515}, steps={324: 3511, 325: 3512, 326: 3514},
     done=3517, finished=3505)
say_only(3507, 3073)
reply(3073, 3508)
say_only(3508, 3074)
reply(3074, 3509)
say_only(3509, 3093)
reply(3093, 3510)
say_only(3510, 3095)
reply(3095, 3511, start=166, give=[(SCALPEL, 1)])
say_only(3515, 3099)
say_only(3514, 3099)
reply(3099, 3516)
talk(840, 166, steps={325: 3518})
say_only(3518, 3100)
reply(3100, 3519, fight=[(WIFE, 1)])
drop(WIFE, HEART, 166)
# Émeraude, Saphira, Rubise et Diamantine, les Sadidettes de Skeunk
for sadida in (673, 675, 677, 681):
    drop(sadida, 6688, 166)

# 168 « Manque de peaux »
talk(842, 168, offer=3550, steps={330: 3556}, done=3554, finished=3555)
say_only(3551, 3116, 3115)
reply(3116, start=168)
reply(3117, fight=[(986, 3)])

# 169 « Une baguette pour Chef Bworkestre »
talk(844, 169, steps={331: 3559}, done=3566, finished=3560)
reply(3145, start=169)

# 170 « Ange de Gobriel »
place(845, 9489)
talk(845, 170, offer=3581, steps={334: 3580}, done=3585, finished=3587)
say_only(3581, 3165)
reply(3165, 3582)
say_only(3582, 3166)
reply(3166, 3583)
say_only(3583, 3167)
reply(3167, start=170)
say_only(3585, 3168, 3170)
reply(3168, 3586)
reply(3170, 3586)

# 177 « Gobmichet vibre pour Gobrose »
CHICK, EGG, DEN = 993, 8525, 10336
place(853, 9489)
talk(853, 177, offer=3611, visit={339: 3614}, steps={336: 3616, 337: 3616, 338: 3616, 339: 3614, 340: 3614},
     done=3615, finished=3617)
say_only(3611, 3197)
reply(3197, 3612)
say_only(3612, 3198)
reply(3198, 3613)
say_only(3613, 3512)
reply(3512, start=177)
discover(734, DEN)
talk(851, 177, visit={337: 3621, 340: 3627}, steps={336: 3619, 337: 3622, 338: 3623, 339: 3625})
say_only(3621, 3204)
reply(3204, 3622)
say_only(3625, 3199)
reply(3199, 3626, fight=[(CHICK, 1)] * 8)
drop(CHICK, EGG, 177)
talk(852, 177, steps={338: 3630, 339: 3631, 340: 3630}, finished=3632)
