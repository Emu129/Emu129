-- Avis de recherche (EMU129-163) : chaque hors-la-loi attend sur une carte de la région que cite son avis. Vaincu, il
-- remplit le premier objectif et suit son vainqueur ; livré au gardien de la prison d'Astrub, il termine la quête.
INSERT INTO dialog_answers (id, text) VALUES
    (2110, 'Livrer Nervoes Brakdoun');
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (2450, 11, 2110);
INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability, drop_condition,
                           condition_value) VALUES
    (461, 6872, 100, 0, 1, 'PERMANENT', 'ONGOING_QUEST', 31);

INSERT INTO fixed_monster_groups (id, map_id, cell_id) VALUES
    (1077, 4363, 239),
    (1078, 7356, 239),
    (1079, 2170, 239),
    (1080, 5151, 239),
    (1081, 4985, 239),
    (1082, 7346, 239),
    (1083, 4584, 380),
    (1084, 7897, 238),
    (1085, 7981, 239),
    (1086, 7947, 211),
    (1087, 8061, 239),
    (1088, 8064, 225);
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    (1077, 0, 459, 1, 5),
    (1078, 0, 460, 1, 5),
    (1079, 0, 461, 1, 5),
    (1080, 0, 481, 1, 5),
    (1081, 0, 464, 1, 5),
    (1082, 0, 463, 1, 5),
    (1083, 0, 462, 1, 5),
    (1084, 0, 550, 1, 5),
    (1085, 0, 552, 1, 5),
    (1086, 0, 554, 1, 5),
    (1087, 0, 555, 1, 5),
    (1088, 0, 446, 1, 5);

UPDATE quest_objectives SET type = 7, monster_id = 459 WHERE id = 215;
UPDATE quest_objectives SET type = 7, monster_id = 460 WHERE id = 213;
UPDATE quest_objectives SET type = 7, monster_id = 461 WHERE id = 211;
UPDATE quest_objectives SET type = 7, monster_id = 464 WHERE id = 209;
UPDATE quest_objectives SET type = 7, monster_id = 463 WHERE id = 207;
UPDATE quest_objectives SET type = 7, monster_id = 462 WHERE id = 313;
UPDATE quest_objectives SET type = 7, monster_id = 550 WHERE id = 421;
UPDATE quest_objectives SET type = 7, monster_id = 552 WHERE id = 423;
UPDATE quest_objectives SET type = 7, monster_id = 554 WHERE id = 425;
UPDATE quest_objectives SET type = 7, monster_id = 555 WHERE id = 428;
UPDATE quest_objectives SET type = 7, monster_id = 446 WHERE id = 431;

-- Le gardien prend le prisonnier.
INSERT INTO dialog_answer_costs (answer_id, kamas) VALUES
    (2108, 0),
    (2109, 0),
    (2110, 0),
    (2111, 0),
    (2112, 0),
    (2113, 0),
    (2114, 0),
    (2550, 0),
    (2551, 0),
    (2552, 0),
    (2553, 0),
    (2554, 0);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (2108, 6870, 1, 1),
    (2109, 6871, 1, 1),
    (2110, 6872, 1, 1),
    (2111, 6873, 1, 1),
    (2112, 6874, 1, 1),
    (2113, 6875, 1, 1),
    (2114, 6876, 1, 1),
    (2550, 7351, 1, 1),
    (2551, 7352, 1, 1),
    (2552, 7353, 1, 1),
    (2553, 7354, 1, 1),
    (2554, 7350, 1, 1);
INSERT INTO dialog_answer_quests (answer_id, position, action, objective_id) VALUES
    (2108, 0, 'COMPLETE_OBJECTIVE', 215),
    (2108, 1, 'COMPLETE_OBJECTIVE', 216),
    (2109, 0, 'COMPLETE_OBJECTIVE', 213),
    (2109, 1, 'COMPLETE_OBJECTIVE', 214),
    (2110, 0, 'COMPLETE_OBJECTIVE', 211),
    (2110, 1, 'COMPLETE_OBJECTIVE', 212),
    (2111, 0, 'COMPLETE_OBJECTIVE', 310),
    (2111, 1, 'COMPLETE_OBJECTIVE', 312),
    (2112, 0, 'COMPLETE_OBJECTIVE', 209),
    (2112, 1, 'COMPLETE_OBJECTIVE', 210),
    (2113, 0, 'COMPLETE_OBJECTIVE', 207),
    (2113, 1, 'COMPLETE_OBJECTIVE', 208),
    (2114, 0, 'COMPLETE_OBJECTIVE', 313),
    (2114, 1, 'COMPLETE_OBJECTIVE', 205),
    (2550, 0, 'COMPLETE_OBJECTIVE', 421),
    (2550, 1, 'COMPLETE_OBJECTIVE', 422),
    (2551, 0, 'COMPLETE_OBJECTIVE', 423),
    (2551, 1, 'COMPLETE_OBJECTIVE', 424),
    (2552, 0, 'COMPLETE_OBJECTIVE', 425),
    (2552, 1, 'COMPLETE_OBJECTIVE', 426),
    (2553, 0, 'COMPLETE_OBJECTIVE', 428),
    (2553, 1, 'COMPLETE_OBJECTIVE', 429),
    (2554, 0, 'COMPLETE_OBJECTIVE', 431),
    (2554, 1, 'COMPLETE_OBJECTIVE', 432);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id) VALUES
    (2108, 0, 'ASK_QUESTION', 2906),
    (2109, 0, 'ASK_QUESTION', 2906),
    (2110, 0, 'ASK_QUESTION', 2906),
    (2111, 0, 'ASK_QUESTION', 2906),
    (2112, 0, 'ASK_QUESTION', 2906),
    (2113, 0, 'ASK_QUESTION', 2906),
    (2114, 0, 'ASK_QUESTION', 2906),
    (2550, 0, 'ASK_QUESTION', 2906),
    (2552, 0, 'ASK_QUESTION', 2906),
    (2553, 0, 'ASK_QUESTION', 2906),
    (2554, 0, 'ASK_QUESTION', 2906);

-- Caractéristiques propres de Rok Gnorok et de Marzwel, à la place de la valeur passe-partout de l'ancien dump.
UPDATE monster_grades SET strength = 50, wisdom = 0, intelligence = 0, chance = 0, agility = 0 WHERE monster_id = 550;
UPDATE monster_grades SET strength = 0, wisdom = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100
WHERE monster_id = 554;
