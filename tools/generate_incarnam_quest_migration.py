#!/usr/bin/env python3
"""Génère la migration monde des dialogues de quête d'Incarnam (EMU129-63).

Les enchaînements viennent des scripts publics StarLoco (scripts/data/npcs/incarnam) quand ils existent ; les autres
(quêtes 175, 176, 178, 186, 190, 192, 194 à 198) sont reconstitués d'après les textes du client, dont les numéros
se suivent. Les textes sont ceux de la lang du client.

Usage :
  python3 -I generate_incarnam_quest_migration.py <dialog_fr.txt> <world.db avant la migration> <sortie.sql>
"""
import json
import re
import sqlite3
import sys

# (PNJ, [(quête, situation, question, conditions)]), dans l'ordre où les accueils sont essayés.
BREED_QUESTIONS = {1: (3539, 3134, 3123), 2: (3545, 3140, 3129), 3: (3538, 3133, 3122), 4: (3547, 3142, 3131),
                   5: (3542, 3137, 3126), 6: (3541, 3136, 3125), 7: (3537, 3132, 3121), 8: (3540, 3135, 3124),
                   9: (3536, 3118, 3119), 10: (3544, 3139, 3128), 11: (3546, 3141, 3130), 12: (3543, 3138, 3127)}
# Quête 172 : l'objectif de combat de chaque classe.
BREED_OBJECTIVES = {1: 704, 2: 710, 3: 703, 4: 712, 5: 707, 6: 706, 7: 702, 8: 705, 9: 701, 10: 708, 11: 711, 12: 709}
GUARD_DUTIES = (196, 195, 178, 197)

GREETINGS = {
    843: [(172, 'VISITED', 3548, {}), (172, 'ONGOING', 3634, {}), (172, 'FINISHED', 3549, {})]
    + [(172, 'AVAILABLE', texts[0], {'breed_id': breed}) for breed, texts in sorted(BREED_QUESTIONS.items())],
    846: [(173, 'AVAILABLE', 3567, {}), (173, 'ITEMS_BROUGHT', 3571, {}), (173, 'ONGOING', 3685, {'step_id': 346}),
          (173, 'ONGOING', 3678, {}), (173, 'FINISHED', 3570, {})],
    847: [(174, 'VISITED', 3577, {}), (174, 'AVAILABLE', 3573, {}), (174, 'ONGOING', 3676, {}),
          (174, 'FINISHED', 3578, {})],
    848: [(180, 'VISITED', 3684, {}), (175, 'AVAILABLE', 3589, {}), (175, 'ONGOING', 3593, {}),
          (175, 'FINISHED', 3594, {})],
    849: [(175, 'ITEMS_BROUGHT', 3605, {})],
    850: [(176, 'AVAILABLE', 3606, {}), (176, 'ITEMS_BROUGHT', 3608, {}), (176, 'ONGOING', 3607, {}),
          (176, 'FINISHED', 3609, {})],
    854: [(quest, 'VISITED', 3770, {}) for quest in GUARD_DUTIES]
    + [(quest, 'ONGOING', 3767, {}) for quest in GUARD_DUTIES]
    + [(quest, 'AVAILABLE', 3629, {}) for quest in GUARD_DUTIES]
    + [(GUARD_DUTIES[-1], 'FINISHED', 3765, {})],
    855: [(179, 'VISITED', 3635, {}), (179, 'AVAILABLE', 3636, {}), (179, 'ONGOING', 3688, {}),
          (180, 'VISITED', 3638, {}), (180, 'AVAILABLE', 3637, {}), (180, 'ONGOING', 3688, {}),
          (180, 'FINISHED', 3639, {})],
    856: [(181, 'AVAILABLE', 3646, {}), (181, 'ONGOING', 3644, {}), (181, 'FINISHED', 3673, {})],
    857: [(181, 'AVAILABLE', 3654, {}), (181, 'ONGOING', 3655, {'step_id': 343}), (181, 'ONGOING', 3653, {}),
          (182, 'AVAILABLE', 3660, {}), (182, 'ONGOING', 3654, {}), (182, 'FINISHED', 3654, {})],
    858: [(181, 'ITEMS_BROUGHT', 3659, {}), (180, 'VISITED', 3683, {})],
    859: [(182, 'ITEMS_BROUGHT', 3666, {}), (180, 'VISITED', 3682, {})],
    860: [(179, 'VISITED', 3674, {})],
    861: [(179, 'VISITED', 3690, {})],
    862: [(179, 'VISITED', 3691, {})],
    870: [(186, 'VISITED', 3730, {}), (185, 'AVAILABLE', 3718, {}), (185, 'ITEMS_BROUGHT', 3719, {}),
          (185, 'ONGOING', 3720, {}), (185, 'FINISHED', 3721, {})],
    871: [(186, 'AVAILABLE', 3726, {}), (186, 'ONGOING', 3728, {}), (186, 'FINISHED', 3762, {})],
    872: [(194, 'VISITED', 3814, {})],
    874: [(192, 'ITEMS_BROUGHT', 3808, {}), (192, 'AVAILABLE', 3802, {'item_template_id': 8546}),
          (192, 'AVAILABLE', 3860, {}), (192, 'ONGOING', 3811, {})],
    876: [(188, 'AVAILABLE', 3771, {}), (188, 'ONGOING', 3772, {}), (188, 'FINISHED', 3773, {})],
    878: [(190, 'AVAILABLE', 3786, {}), (190, 'VISITED', 3788, {}), (190, 'ONGOING', 3789, {}),
          (194, 'AVAILABLE', 3788, {}), (194, 'ITEMS_BROUGHT', 3817, {}), (194, 'ONGOING', 3789, {}),
          (194, 'FINISHED', 3789, {})],
    879: [(189, 'AVAILABLE', 3791, {}), (189, 'VISITED', 3793, {}), (189, 'FINISHED', 3794, {})],
    880: [(191, 'AVAILABLE', 3797, {'min_level': 7}), (191, 'ONGOING', 3800, {}), (191, 'FINISHED', 3799, {})],
    884: [(193, 'VISITED', 3815, {}), (193, 'AVAILABLE', 3813, {}), (193, 'ONGOING', 3816, {}),
          (193, 'FINISHED', 3818, {})],
    886: [(198, 'VISITED', 3830, {}), (198, 'AVAILABLE', 3823, {'map_id': 10352}),
          (198, 'ONGOING', 3847, {'map_id': 10352}), (198, 'FINISHED', 3827, {'map_id': 10352})],
    887: [(199, 'AVAILABLE', 3832, {}), (199, 'ITEMS_BROUGHT', 3844, {}), (199, 'ONGOING', 3845, {}),
          (199, 'FINISHED', 3845, {})],
    891: [(200, 'AVAILABLE', 3850, {}), (200, 'ONGOING', 3850, {}), (200, 'FINISHED', 3855, {})],
}

# Question : ses réponses.
ANSWERS = {
    3557: (3120,), 3548: (), 3634: (), 3549: (),
    3567: (3150, 3151), 3568: (3152, 3153), 3569: (3154,), 3571: (), 3685: (), 3678: (), 3570: (),
    3573: (3158, 3156), 3575: (3159, 3160), 3576: (), 3577: (), 3676: (), 3578: (),
    3589: (3174, 3178), 3593: (), 3594: (), 3605: (), 3684: (),
    3606: (3193, 3194), 3607: (3195,), 3608: (), 3609: (),
    3629: (3205, 3206), 3633: (3207,), 3767: (), 3770: (), 3765: (),
    3635: (), 3636: (3208, 3209), 3640: (), 3688: (), 3637: (3240, 3239), 3680: (), 3681: (), 3638: (), 3639: (),
    3646: (3213, 3215, 3214), 3647: (3216,), 3648: (3217,), 3649: (3218,), 3650: (3219, 3220), 3651: (3221,),
    3652: (3222,), 3644: (), 3673: (),
    3654: (), 3655: (3223,), 3656: (3224, 3225), 3657: (3226,), 3653: (),
    3660: (3227, 3228), 3661: (3229,), 3662: (3230,), 3663: (3231,), 3664: (),
    3659: (), 3683: (), 3658: (), 3666: (3233, 3232), 3667: (3234,), 3682: (), 3665: (),
    3674: (), 3690: (), 3691: (),
    3718: (3258, 3257), 3719: (3259,), 3720: (), 3721: (), 3730: (3275, 3276),
    3726: (3267, 3268), 3727: (3270, 3271), 3728: (3272,), 3762: (),
    3814: (), 3802: (3339, 3338), 3804: (3345, 3346), 3805: (3344, 3343), 3806: (3342,), 3808: (), 3811: (), 3860: (),
    3771: (3398,), 3772: (3400,), 3773: (),
    3786: (3323, 3324), 3787: (3325, 3326), 3788: (3347,), 3789: (), 3817: (),
    3791: (3328, 3329), 3792: (3330,), 3793: (), 3794: (),
    3797: (3335, 3334), 3800: (3336, 3337), 3798: (3332, 3331), 3801: (3333,), 3799: (),
    3813: (3349, 3348), 3815: (), 3816: (3350, 3351), 3818: (),
    3823: (3353, 3354), 3824: (3355,), 3826: (3356,), 3847: (), 3827: (), 3830: (),
    3832: (3363, 3364), 3844: (), 3845: (),
    3850: (3388, 3389), 3851: (3390, 3391), 3852: (3392, 3393), 3853: (3394,), 3855: (),
}
ANSWERS.update({texts[0]: texts[1:] for texts in BREED_QUESTIONS.values()})

# Réponse : (question suivante ou None pour finir, effets) ; une réponse absente d'ici ferme le dialogue.
EFFECTS = {
    3120: (None, {'start': 172}),
    3150: (3568, {}), 3152: (3569, {}), 3154: (None, {'start': 173}),
    3158: (3575, {}), 3159: (None, {'start': 174}),
    3174: (None, {'start': 175}), 3193: (3607, {}), 3195: (None, {'start': 176}),
    3205: (3633, {}), 3207: (None, {'start_next': GUARD_DUTIES}),
    3208: (None, {'start': 179}), 3209: (3640, {}), 3240: (3681, {'start': 180}), 3239: (3680, {}),
    3213: (3647, {}), 3214: (3647, {}), 3215: (3647, {}), 3216: (3648, {}), 3217: (3649, {}), 3218: (3650, {}),
    3219: (3651, {}), 3221: (3652, {}), 3222: (None, {'start': 181}),
    3223: (3656, {}), 3224: (3657, {'complete': 745, 'give': 8528}),
    3227: (3661, {}), 3229: (3662, {}), 3230: (3663, {}), 3231: (3664, {'start': 182, 'give': 8529}),
    3233: (3667, {}),
    3258: (None, {'start': 185}), 3267: (3727, {}), 3270: (3728, {}), 3272: (None, {'start': 186}), 3275: (3729, {}),
    3339: (3804, {}), 3338: (3803, {}), 3345: (3805, {}), 3344: (3806, {}), 3342: (None, {'start': 192}),
    3340: (3805, {}),
    3398: (None, {'start': 188}),
    3323: (3787, {}), 3325: (None, {'start': 190}), 3347: (None, {'start': 194}),
    3328: (3792, {}), 3330: (None, {'start': 189}),
    3335: (None, {'start': 191, 'fight': (1002, 2)}), 3336: (None, {'fight': (1002, 2)}), 3332: (3801, {}),
    3349: (None, {'start': 193, 'fight': (984, 1)}), 3350: (None, {'fight': (984, 1)}),
    3353: (3824, {}), 3355: (3826, {}), 3356: (None, {'start': 198}),
    3363: (None, {'start': 199}),
    3388: (None, {'start': 200, 'experience': 6, 'complete': 811}), 3389: (3851, {}),
    3390: (None, {'start': 200, 'experience': 12, 'complete': 811}), 3391: (3852, {}),
    3392: (None, {'start': 200, 'experience': 18, 'complete': 811}), 3393: (3853, {}),
    3394: (None, {'start': 200, 'experience': 24, 'complete': 811}),
}
EFFECTS.update({texts[1]: (3557, {}) for texts in BREED_QUESTIONS.values()})
ANSWERS[3803] = (3340, 3341)
ANSWERS[3729] = ()


# Quête 172 « Premières armes » : un combat selon la classe, puis revenir voir Struk'toer Nhin. L'objectif 713 est un
# « aller voir » pour le client ; en « retourner voir » (9), il attend la victoire.
FIGHTS = {972: (703, 708, 712), 973: (701, 705, 706), 974: (704, 707, 710), 982: (702, 709, 711)}
FIRST_WEAPONS = [
    "INSERT INTO quests (id, name) VALUES (172, 'Premières armes.');",
    "INSERT INTO quest_steps (id, quest_id, position, name, experience) VALUES (329, 172, 0, 'Faire ses preuves', 105);",
    'INSERT INTO quest_objectives (id, step_id, position, type, monster_id, breed_id) VALUES',
    ',\n'.join('    (%d, 329, %d, 6, %d, %d)' % (objective, breed - 1, next(
        monster for monster, objectives in FIGHTS.items() if objective in objectives), breed)
               for breed, objective in sorted(BREED_OBJECTIVES.items())) + ';',
    'INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id) VALUES (713, 329, 12, 9, 843);',
]
COMPLEMENTS = """\
-- Le client ne donne que le texte de ces cartes : la tour de la Milice des Kerubims et le phénix d'Incarnam.
INSERT INTO quest_objective_maps (objective_id, map_id) VALUES (750, 10307), (783, 10347);
-- Ma'ster Donge n'attend le joueur à la sortie qu'une fois le Milimilou vaincu.
UPDATE quest_objectives SET type = 9 WHERE id = 809;
-- Récompenses que seuls les dialogues annoncent : le collier d'Anta Brok et celle de Ma'ster Donge, les deux pièces de
-- la panoplie d'Incarnam qu'aucune autre quête ne donne ; la limonade que Grobid remet pour Aymé.
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES
    (364, 0, 8538, 1),
    (371, 0, 8533, 1),
    (366, 0, 8543, 1);
-- La récompense de Ma'ster Donge laisse aussi le choix de la sortie.
INSERT INTO dialog_passages (map_id, question_id, position, answer_id, toll, key_item_id, target_map_id, target_cell_id)
VALUES
    (10364, 3830, 0, 3360, 'FREE', NULL, 10335, 267),
    (10364, 3830, 1, 3361, 'FREE', NULL, 10354, 297);""".split('\n')


def quote(text):
    return "'" + text.replace("'", "''") + "'"


def lang_texts(path, kind):
    return {int(key): json.loads('"' + value + '"') for key, value in
            re.findall(r'D\.%s\[(\d+)\] = "(.*?)";\n' % kind, open(path, encoding='utf-8').read())}


def main(dialog_path, world_path, output):
    question_texts, answer_texts = lang_texts(dialog_path, 'q'), lang_texts(dialog_path, 'a')
    world = sqlite3.connect(world_path)
    known_questions = {row[0] for row in world.execute('SELECT id FROM dialog_questions')}
    known_answers = {row[0] for row in world.execute('SELECT id FROM dialog_answers')}
    asked = {question for greetings in GREETINGS.values() for _, _, question, _ in greetings}
    asked |= set(ANSWERS) | {following for following, _ in EFFECTS.values() if following}
    offered = sorted({answer for answers in ANSWERS.values() for answer in answers})
    unlisted = (asked - set(ANSWERS)) | (set(EFFECTS) - set(offered))
    if unlisted:
        raise SystemExit('questions sans réponses ou réponses jamais proposées : %s' % sorted(unlisted))
    quests = sorted({quest for greetings in GREETINGS.values() for quest, _, _, _ in greetings})

    lines = ['-- Dialogues des quêtes d\'Incarnam (EMU129-63), générés par tools/generate_incarnam_quest_migration.py.',
             '-- Ne pas modifier à la main : relancer le générateur.', '']

    def insert(table, columns, rows):
        if rows:
            lines.append('INSERT INTO %s (%s) VALUES' % (table, columns))
            lines.append(',\n'.join('    (%s)' % ', '.join(str(value) for value in row) for row in rows) + ';')

    insert('dialog_questions', 'id, text',
           [(question, quote(question_texts[question])) for question in sorted(asked - known_questions)])
    insert('dialog_answers', 'id, text',
           [(answer, quote(answer_texts[answer])) for answer in offered if answer not in known_answers])

    ids = ', '.join(map(str, offered))
    lines.append('')
    lines.append('DELETE FROM dialog_question_answers WHERE question_id IN (%s);' % ', '.join(map(str, sorted(asked))))
    for table in ('dialog_answer_effects', 'dialog_answer_rewards', 'dialog_answer_quests', 'dialog_answer_experience'):
        lines.append('DELETE FROM %s WHERE answer_id IN (%s);' % (table, ids))
    lines.append('-- La quête 188 se prend maintenant dès la première réponse, et la 198 seulement devant la grotte.')
    lines.append('DELETE FROM npc_quest_greetings WHERE quest_id IN (%s);' % ', '.join(map(str, quests)))
    lines.append('')
    lines += FIRST_WEAPONS + ['']
    insert('dialog_question_answers', 'question_id, position, answer_id',
           [(question, position, answer) for question in sorted(asked)
            for position, answer in enumerate(ANSWERS[question])])
    insert('dialog_answer_effects', 'answer_id, position, effect, next_question_id',
           [(answer, 0, "'ASK_QUESTION'", EFFECTS[answer][0]) if EFFECTS.get(answer, (None,))[0]
            else (answer, 0, "'CLOSE'", 'NULL') for answer in offered])
    given = sorted((answer, effects) for answer, (_, effects) in EFFECTS.items() if effects)
    insert('dialog_answer_rewards', 'answer_id, position, item_template_id, quantity',
           [(answer, 0, effects['give'], 1) for answer, effects in given if 'give' in effects])
    insert('dialog_answer_experience', 'answer_id, experience',
           [(answer, effects['experience']) for answer, effects in given if 'experience' in effects])
    changes = []
    for answer, effects in given:
        rows = [("'START_NEXT_QUEST'", quest, 'NULL') for quest in effects.get('start_next', ())]
        if 'start' in effects:
            rows.append(("'START_QUEST'", effects['start'], 'NULL'))
        if 'complete' in effects:
            rows.append(("'COMPLETE_OBJECTIVE'", 'NULL', effects['complete']))
        changes += [(answer, position) + row for position, row in enumerate(rows)]
    insert('dialog_answer_quests', 'answer_id, position, action, quest_id, objective_id', changes)
    insert('dialog_answer_fights', 'answer_id, monster_id, grade',
           [(answer,) + effects['fight'] for answer, effects in given if 'fight' in effects])
    conditions = ('step_id', 'breed_id', 'min_level', 'item_template_id', 'map_id')
    insert('npc_quest_greetings', 'npc_template_id, position, quest_id, situation, question_id, '
           + ', '.join(conditions),
           [(npc, position, quest, quote(situation), question)
            + tuple(audience.get(condition, 'NULL') for condition in conditions)
            for npc, greetings in sorted(GREETINGS.items())
            for position, (quest, situation, question, audience) in enumerate(greetings)])
    lines += [''] + COMPLEMENTS
    open(output, 'w', encoding='utf-8').write('\n'.join(lines) + '\n')
    print('quests', len(quests), 'questions', len(asked), 'answers', len(offered))


if __name__ == '__main__':
    main(*sys.argv[1:4])
