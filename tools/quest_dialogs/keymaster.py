"""Quêtes de Metag et du maître des clefs (151 à 157) et des livreurs de Dragodindes, d'après les textes du client."""
from .script import discover, place, reply, say_only, step_gives, talk

# 151 « Tire laine »
talk(810, 151, offer=3353, steps={267: 3356}, done=3358, finished=3357)
reply(2987, start=151)

# 152 « Le tour du monde »
talk(811, 152, offer=3364, visit={281: 3367}, steps={268: 3370, 281: 3369}, finished=3408)
reply(3010, start=152)

# 153 à 157 : chaque étape gagnée donne la clef de la suivante
FIELDS, BOUFTOU, SKELETON, SCARALEAF, SMITH, BWORK, BULB, ABRAKNYDE = 8143, 1568, 1570, 8139, 1569, 8135, 7310, 7557
CRACKLER, KITSOU, KOULOSSE, CANINE, FIREFOX, MINOTOROR = 7927, 7311, 7908, 8156, 7309, 7924
PIG_DRAGON, TOFU, CROW, PANDIKAZE, DRAGON_EGG = 8320, 7918, 7926, 7309, 8342
SKEUNK, BONTA_RAT, BRAKMAR_RAT, MINOTOT, SOFT_OAK, BWORKER = 8073, 8439, 8438, 8307, 8436, 6884
place(813, 6251)
place(814, 7320)
place(817, 4701)

talk(813, 153, offer=3371, after=152, visit={270: 3374, 271: 3375, 272: 3376, 280: 3377},
     steps={269: 3373, 270: 3373, 271: 3373, 272: 3373, 280: 3373})
talk(813, 152, done=3371)
say_only(3371, 3016, 3017)
reply(3016, start=153, give=[(FIELDS, 1)])
step_gives(269, (BOUFTOU, 1))
step_gives(270, (SKELETON, 1))

discover(578, 2118)
talk(814, 153, done=3380)
talk(814, 154, offer=3380, after=153, visit={274: 3382, 275: 3383, 276: 3384, 277: 3385, 278: 3387, 279: 3386},
     steps={step: 3381 for step in range(273, 280)}, finished=3388)
say_only(3380, 3018, 3019)
reply(3018, start=154, give=[(SCARALEAF, 1)])
step_gives(273, (SMITH, 1))
step_gives(274, (BWORK, 1))
step_gives(276, (BULB, 1))
step_gives(277, (ABRAKNYDE, 1))

talk(815, 154, done=3389)
talk(815, 155, offer=3389, after=154, visit={283: 3391, 284: 3392, 285: 3393, 286: 3394, 287: 3395, 288: 3396},
     steps={step: 3390 for step in range(282, 289)}, finished=3397)
say_only(3389, 3020, 3021)
reply(3020, start=155, give=[(CRACKLER, 1)])
step_gives(282, (KITSOU, 1))
step_gives(283, (KOULOSSE, 1))
step_gives(284, (CANINE, 1))
step_gives(285, (FIREFOX, 1))
step_gives(286, (MINOTOROR, 1))

talk(817, 155, done=3398)
talk(817, 156, offer=3398, after=155, visit={290: 3400, 291: 3401, 295: 3402, 296: 3403, 297: 3405},
     steps={step: 3399 for step in (289, 290, 291, 295, 296, 297)}, finished=3404)
say_only(3398, 3022, 3034)
reply(3022, start=156, give=[(PIG_DRAGON, 1)])
step_gives(289, (TOFU, 1))
step_gives(290, (CROW, 1))
step_gives(291, (PANDIKAZE, 1))
step_gives(295, (DRAGON_EGG, 1))

talk(813, 156, done=3377)
talk(813, 157, offer=3377, after=156,
     visit={306: 3374, 307: 3375, 299: 3376, 300: 3374, 301: 3375, 302: 3378},
     steps={step: 3373 for step in (298, 306, 307, 299, 300, 301, 302)}, finished=3379)
say_only(3377, 3014, 3015)
reply(3014, start=157, give=[(SKEUNK, 1)])
step_gives(298, (BONTA_RAT, 1))
step_gives(306, (BRAKMAR_RAT, 1))
step_gives(307, (MINOTOT, 1))
step_gives(299, (SOFT_OAK, 1))
step_gives(300, (BWORKER, 1))
talk(811, 157, steps={298: 3409, 306: 3409, 307: 3409, 299: 3410, 300: 3410, 301: 3410}, done=3407, finished=3411)

# 141 et 142 : les nouvelles bibliothèques de Bonta et de Brâkmar
talk(801, 141, offer=3296, steps={256: 3299}, done=3298, finished=3300)
say_only(3296, 2955)
reply(2955, 3297)
say_only(3297, 2956)
reply(2956, start=141)
talk(802, 142, offer=3301, steps={258: 3306}, done=3305, finished=3307)
say_only(3301, 2957)
reply(2957, 3302)
say_only(3302, 2960)
reply(2960, 3303)
say_only(3303, 2961)
reply(2961, start=142)

# 143 à 147 : Dragodindes et montagne des Koalaks
talk(803, 143, offer=3308, steps={259: 3312}, done=3311, finished=3313)
reply(2964, start=143)
talk(804, 144, offer=3315, steps={260: 3314}, done=3316, finished=3317)
say_only(3315, 2968, 2969)
reply(2968, start=144)
place(805, 6167)
talk(805, 145, offer=3318, steps={261: 3320}, done=3319, finished=3321)
say_only(3318, 2970, 2971)
reply(2970, start=145)
talk(806, 146, offer=3322, steps={262: 3325}, done=3324, finished=3326)
reply(2972, start=146)
talk(807, 147, offer=3327, steps={263: 3328}, done=3329, finished=3330)
say_only(3327, 2974, 2975)
reply(2974, start=147)
