"""Quêtes d'Astrub vers Amakna et du château d'Allister, d'après les textes du client."""
from .script import come_back, discover, place, reply, say, say_only, sell, talk

# 126 « L'arche de Nowa »
talk(725, 126, offer=2964, visit={213: 2965}, steps={212: 2966}, finished=2979)
say_only(2964, 2610, 2611)
reply(2610, start=126)
talk(726, 126, visit={214: 2967}, steps={214: 2967})
say_only(2967, 2600, 2602)
reply(2600, 2969)
say_only(2969, 2601)
reply(2601, 2970)
say_only(2970, 2602)
reply(2602, 2971)
say_only(2971, 2603)
reply(2603, 2972)
say_only(2972, 2604)
reply(2604, 2973)
say_only(2973, 2605)
reply(2605, 2974)
say_only(2974, 2606)
talk(727, 126, done=2976)
say_only(2976, 2607)
reply(2607, 2977)

# 127 « Le livre d'Acidrik Fenlapanse »
talk(729, 127, offer=2981, visit={216: 2994, 217: 2998}, steps={215: 2989, 216: 2997, 217: 3002}, done=3001,
     finished=2984)
say_only(2981, 2668)
reply(2668, 2982)
say_only(2982, 2614)
reply(2614, start=127)
say_only(2994, 2628)
reply(2628, 2995)
say_only(2998, 2629)
reply(2629, 2999)
say_only(2999, 2630, 2631)
reply(2630, 3000)

# 128 « Le prêtre et la tête de Menalt »
say_only(3017, 2663, 2664)
reply(2663, 3018, start=128)
reply(2664, 3019)
say_only(3019, 2665)
reply(2665, 3018, start=128)
talk(732, 128, visit={219: 3022}, steps={218: 3020, 234: 3021, 219: 3022}, finished=3035)
talk(733, 128, done=3024)
say_only(3024, 2670)
reply(2670, 3025)
# La statue de Xélor « dans l'enceinte de la ville » : devant Montrakwartz, le prêtre de Xélor d'Astrub.
discover(454, 7332)

# 130 « Les prisonniers d'Astrub »
talk(736, 130, offer=3037, steps={221: 3039}, done=3041, finished=3041)
say_only(3037, 2685)
reply(2685, 3039, start=130)
talk(749, 130, steps={221: 3050}, finished=3042)
say_only(3050, 1921)
reply(1921, fight=[(776, 3)])

# 131 « Visite guidée au château d'Allister »
talk(747, 131, offer=3044, steps={222: 3045}, done=3046, finished=3047)
say_only(3044, 2688, 2689)
reply(2688, start=131)
come_back(747, 467)
TOWER, MILITIA, PRISON = (9455, 9666, 9667), (9463, 9607, 9665), (9456, 220, 9616, 9617)
HARBOUR_PRISON, FOUNTAIN = (999, 1000, 1001, 1002, 1003, 1048), (166, 167, 761, 763)
discover(460, *TOWER)
discover(462, *MILITIA)
discover(463, *PRISON)
discover(465, *HARBOUR_PRISON)
discover(466, *FOUNTAIN)

# 132 « Gros oeuvres au château d'Allister »
talk(739, 132, offer=3057, visit={225: 3058, 226: 3059, 227: 3060}, done=3061, finished=3063,
     steps={step: 3062 for step in (224, 225, 226, 227)})
say_only(3057, 2723, 2724)
reply(2723, start=132)

# 134 « Les Dents de la Mère Verumacha »
talk(743, 134, offer=3074, visit={236: 3076, 237: 3077, 238: 3078, 239: 3079},
     steps={235: 3075, 236: 3076, 237: 3077, 238: 3078}, finished=3079)
say_only(3074, 2729, 2730)
reply(2729, start=134)
talk(745, 134, visit={237: 3081, 238: 3082}, steps={237: 3081}, done=3083, finished=3088)
discover(488, 761)

# 136 « Comment mettre un requin en bière »
talk(744, 136, offer=3092, visit={243: 3096, 244: 3097}, steps={245: 3093, 243: 3099, 244: 3097}, done=3098,
     finished=3100)
say_only(3092, 2735, 2736)
reply(2735, 3093, start=136)

ALAKARTE, PINCHAUT, ALAKARTE_BEER, CHABRULE_BEER = 293, 295, 2086, 2044
sell(ALAKARTE, ALAKARTE_BEER)
sell(PINCHAUT, CHABRULE_BEER)

# 138 « Pauvre pomme (de terre) »
POTATO_SACK = 8923
talk(741, 138, offer=3113, steps={250: 3113}, done=3114, finished=3114)
say_only(3113, 2739, 2740)
reply(2739, start=138, give=[(POTATO_SACK, 9)], unless=POTATO_SACK)
place(746, 1000)
talk(746, 138, visit={251: 3110, 252: 3111}, steps={251: 3110, 252: 3111}, finished=3112)

# 139 « De la viande de Dragodinde pour la tablée d'Allister »
talk(740, 139, offer=3053, steps={253: 3055}, done=3054, finished=3056)
say_only(3053, 2721, 2722)
reply(2721, start=139)
