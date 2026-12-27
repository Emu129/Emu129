-- Derniers services des PNJ : labyrinthes, transformations, jeux de hasard et sort Cawotte.

-- Dessin que prend le joueur qui choisit cette réponse, jusqu'à sa déconnexion ; 0 lui rend le sien.
CREATE TABLE dialog_answer_looks (
    answer_id INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    gfx_id    INTEGER NOT NULL CHECK (gfx_id >= 0)
);

-- Réponse qui tente la chance : gagnée une fois sur « one_in », elle rapporte « prize » kamas et suit ses effets.
CREATE TABLE dialog_answer_gambles (
    answer_id        INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    one_in           INTEGER NOT NULL CHECK (one_in > 0),
    prize            BIGINT  NOT NULL CHECK (prize >= 0),
    lost_question_id INTEGER NOT NULL REFERENCES dialog_questions (id)
);

-- Phrases qui manquaient.
INSERT INTO dialog_questions (id, text) VALUES
    (111, 'Vous n''avez pas assez de kamas pour acheter un ticket de tombola, il vous faut au moins 10 kamas.'),
    (137, 'Mais vous ne pouvez pas jouer, vous n''avez pas assez de kamas pour miser cette somme. Misez moins ou revenez avec plus de kamas.'),
    (163, 'Fantastique, quelle chance ! Vous avez gagné, et cela faisait longtemps que ça n''était pas arrivé dans cette taverne. \n \n(Grizmine vous donne les kamas en se grattant les moustaches et en ronronnant)'),
    (473, 'Voila, tu pouwwas désowmais faiwe poussew des cawottes.'),
    (1347, 'Hmm, si tu gagnes une partie, je t''apprends à y jouer n''importe où et avec n''importe qui.'),
    (1349, '*Pierre* \nHmm, j''ai perdu, tu n''es pas si mauvais, passons à la 2eme manche.'),
    (1352, '*Ciseaux* \nHmm, j''ai perdu, tu es plutôt bon, passons à la 3eme manche.'),
    (1353, '*Pierre* \nHmm, j''ai perdu, tu es plutôt bon, passons à la 3eme manche.'),
    (1354, '*Feuille* \nHmm, j''ai perdu, tu es plutôt bon, passons à la 3eme manche.'),
    (1358, '*Agite la main*'),
    (1359, 'Tu n''as même pas 10 kamas sur toi, espèce de roublard !');

-- Labyrinthe du Minotoror (Lorkos) : la clef se montre à l'entrée, puis se donne avec les deux reliques à la porte
-- du centre. Jusqu'ici, la clef menait droit à la salle du Minotoror.
UPDATE dialog_passages SET toll = 'SHOWN', target_map_id = 9876, target_cell_id = 437
WHERE map_id = 9538 AND question_id = 3204 AND answer_id = 2844;
INSERT INTO dialog_passages (map_id, question_id, position, answer_id, toll, key_item_id, target_map_id, target_cell_id)
VALUES (9557, 3209, 0, 2838, 'KEYRING_OR_KEY', 7924, 9880, 394);
INSERT INTO dialog_passage_items (map_id, question_id, answer_id, item_template_id, quantity, consumed) VALUES
    (9557, 3209, 2838, 8305, 1, 1),
    (9557, 3209, 2838, 8306, 1, 1);
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES (2837, 'PO=8305&PO=8306');
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (3208, 2, 2834);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (2836, 0, 'TELEPORT', NULL, 9876, 287);

-- Labyrinthe du Dragon Cochon (Fwoued) : de même, avec la clef du labyrinthe, qu'aucun trousseau ne porte, puis les deux
-- clefs.
UPDATE dialog_passages SET toll = 'FREE', key_item_id = NULL, target_map_id = 9396, target_cell_id = 387
WHERE map_id = 9397 AND question_id = 3216 AND answer_id = 2847;
DELETE FROM dialog_answer_effects WHERE answer_id = 2856;
DELETE FROM dialog_question_answers WHERE question_id = 3223 AND answer_id = 2856;
DELETE FROM dialog_question_answers WHERE question_id = 3216 AND answer_id = 2847;
INSERT INTO dialog_passages (map_id, question_id, position, answer_id, toll, key_item_id, target_map_id, target_cell_id)
VALUES (9395, 3223, 0, 2856, 'KEYRING_OR_KEY', 8320, 8541, 336);
INSERT INTO dialog_passage_items (map_id, question_id, answer_id, item_template_id, quantity, consumed)
VALUES
    (9397, 3216, 2847, 7511, 1, 0),
    (9395, 3223, 2856, 7511, 1, 1);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (3223, 0, 2853);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (2853, 0, 'TELEPORT', NULL, 9396, 387),
    (2855, 0, 'TELEPORT', NULL, 9397, 90);

-- L'entrée de ces deux donjons est désormais au centre de leur labyrinthe.
UPDATE dungeons SET entrance_map_id = 9557 WHERE first_room_map_id = 9880;
UPDATE dungeons SET entrance_map_id = 9395 WHERE first_room_map_id = 8541;

-- Transformations : malédiction des Abraknydes et guérison (Josette), enveloppes de fantôme (Walak) que reprend
-- Oshima, potions du mariage royal.
INSERT INTO dialog_answer_looks (answer_id, gfx_id) VALUES
    (2946, 1001),
    (2933, 0),
    (6152, 1326),
    (6153, 1330),
    (6154, 1313),
    (6155, 1300),
    (2741, 0);

CREATE TABLE new_item_use_actions (
    template_id  INTEGER     NOT NULL REFERENCES item_templates (id),
    position     INTEGER     NOT NULL,
    action       VARCHAR(20) NOT NULL CHECK (action IN ('TELEPORT', 'LEARN_SPELL', 'GIVE_ITEM', 'FIREWORK',
                                                        'FORGET_SPELL', 'FORGET_JOB', 'RETURN_HOME', 'CHANGE_LOOK')),
    first_value  INTEGER     NOT NULL,
    second_value INTEGER     NOT NULL,
    PRIMARY KEY (template_id, position)
);
INSERT INTO new_item_use_actions SELECT template_id, position, action, first_value, second_value FROM item_use_actions;
DROP TABLE item_use_actions;
ALTER TABLE new_item_use_actions RENAME TO item_use_actions;
INSERT INTO item_use_actions (template_id, position, action, first_value, second_value) VALUES
    (8593, 1, 'CHANGE_LOOK', 1109, 0),
    (8594, 1, 'CHANGE_LOOK', 1109, 0);

-- Wob échange son sort contre 100 cawottes, à qui ne le connaît pas.
INSERT INTO dialog_answer_costs (answer_id, kamas) VALUES (398, 0);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES (398, 361, 100, 1);
INSERT INTO dialog_answer_spells (answer_id, spell_id) VALUES (398, 367);
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES (398, 'SK!367');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (398, 0, 'ASK_QUESTION', 473, NULL, NULL);

-- Grizmine : chopines (une chance sur trois de doubler sa mise), tombola (une sur 2 500 pour 20 000 kamas).
INSERT INTO dialog_answer_costs (answer_id, kamas, refused_question_id) VALUES
    (118, 10, 111),
    (122, 100, 137),
    (130, 10, 137),
    (1004, 10, 1359),
    (1010, 10, 1359),
    (1012, 10, 1359),
    (1014, 10, 1359),
    (1019, 10, 1359),
    (1021, 10, 1359),
    (1022, 10, 1359);
INSERT INTO dialog_answer_gambles (answer_id, one_in, prize, lost_question_id) VALUES
    (124, 3, 20, 164),
    (126, 3, 20, 164),
    (127, 3, 20, 164),
    (128, 3, 20, 164),
    (133, 3, 200, 164),
    (134, 3, 200, 164),
    (135, 3, 200, 164),
    (136, 3, 200, 164),
    (131, 2500, 20000, 164);
DELETE FROM dialog_answer_rewards WHERE answer_id IN (124, 133);
UPDATE dialog_answer_effects SET next_question_id = 140
WHERE answer_id IN (124, 126, 127, 128, 133, 134, 135, 136) AND position = 0;
UPDATE dialog_answer_effects SET next_question_id = 163 WHERE answer_id = 131 AND position = 0;

-- Pierre-feuille-ciseaux, 10 kamas la manche : Grizmine perd la première manche,
-- une fois sur trois la deuxième, jamais la troisième.
INSERT INTO dialog_answer_gambles (answer_id, one_in, prize, lost_question_id) VALUES
    (1016, 3, 0, 1355),
    (1017, 3, 0, 1356),
    (1018, 3, 0, 1357);
DELETE FROM dialog_answer_effects WHERE answer_id IN
    (1005, 1007, 1012, 1016, 1017, 1018, 1019, 1021, 1022, 1025, 1026, 1027);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (1005, 0, 'ASK_QUESTION', 1347, NULL, NULL),
    (1007, 0, 'ASK_QUESTION', 1349, NULL, NULL),
    (1012, 0, 'ASK_QUESTION', 1351, NULL, NULL),
    (1016, 0, 'ASK_QUESTION', 1352, NULL, NULL),
    (1017, 0, 'ASK_QUESTION', 1353, NULL, NULL),
    (1018, 0, 'ASK_QUESTION', 1354, NULL, NULL),
    (1019, 0, 'ASK_QUESTION', 1358, NULL, NULL),
    (1021, 0, 'ASK_QUESTION', 1358, NULL, NULL),
    (1022, 0, 'ASK_QUESTION', 1358, NULL, NULL),
    (1025, 0, 'ASK_QUESTION', 1355, NULL, NULL),
    (1026, 0, 'ASK_QUESTION', 1356, NULL, NULL),
    (1027, 0, 'ASK_QUESTION', 1357, NULL, NULL);
DELETE FROM dialog_question_answers WHERE question_id IN
    (136, 138, 144, 145, 1345, 1346, 1348, 1349, 1350, 1351, 1352, 1353, 1354, 1358);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (136, 0, 131),
    (138, 0, 133), (138, 1, 134), (138, 2, 135), (138, 3, 136),
    (144, 0, 122), (144, 1, 130), (144, 2, 141),
    (145, 0, 126), (145, 1, 127), (145, 2, 128), (145, 3, 124),
    (1345, 0, 1004), (1345, 1, 1005),
    (1346, 0, 1006), (1346, 1, 1007), (1346, 2, 1008),
    (1348, 0, 1010), (1348, 1, 1011),
    (1349, 0, 1012), (1349, 1, 1013),
    (1350, 0, 1014), (1350, 1, 1015),
    (1351, 0, 1016), (1351, 1, 1017), (1351, 2, 1018),
    (1352, 0, 1019), (1352, 1, 1020),
    (1353, 0, 1021), (1353, 1, 1023),
    (1354, 0, 1022), (1354, 1, 1024),
    (1358, 0, 1025), (1358, 1, 1026), (1358, 2, 1027);
