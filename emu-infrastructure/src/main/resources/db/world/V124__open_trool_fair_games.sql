-- EMU129-210 : jeux de la foire du Trool. Le client joue leurs scénarios (« data/tutorials ») ; lots et cagnotte viennent de
-- ses propres textes, les cartes où l'on joue et la chance à la roulette d'un serveur 1.29 existant.

-- La cagnotte de la roulette s'affiche dans la question qui propose d'y jouer.
CREATE TABLE dialog_question_parameters_new (
    question_id INTEGER     NOT NULL REFERENCES dialog_questions (id),
    position    INTEGER     NOT NULL,
    parameter   VARCHAR(20) NOT NULL CHECK (parameter IN ('PLAYER_NAME', 'BANK_COST', 'JACKPOT')),
    PRIMARY KEY (question_id, position)
);
INSERT INTO dialog_question_parameters_new (question_id, position, parameter)
SELECT question_id, position, parameter FROM dialog_question_parameters;
DROP TABLE dialog_question_parameters;
ALTER TABLE dialog_question_parameters_new RENAME TO dialog_question_parameters;

-- Réponse qui lance un jeu. Sans arène, il se joue sur place ; sans sortie, le joueur reste là où il est.
CREATE TABLE dialog_answer_minigames (
    answer_id     INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    scenario_id   INTEGER NOT NULL,
    arena_map_id  INTEGER REFERENCES maps (id),
    arena_cell_id INTEGER,
    exit_map_id   INTEGER REFERENCES maps (id),
    exit_cell_id  INTEGER,
    CHECK ((arena_map_id IS NULL) = (arena_cell_id IS NULL) AND (exit_map_id IS NULL) = (exit_cell_id IS NULL))
);

-- Lots, selon le résultat que le client annonce.
CREATE TABLE dialog_answer_minigame_prizes (
    answer_id        INTEGER NOT NULL REFERENCES dialog_answer_minigames (answer_id),
    outcome          INTEGER NOT NULL,
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),
    quantity         INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (answer_id, outcome, item_template_id)
);

-- Réponse qui fait tourner une roue : gagnée une fois sur « one_in », elle vide la cagnotte ; perdue, elle la grossit.
CREATE TABLE dialog_answer_jackpots (
    answer_id        INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    one_in           INTEGER NOT NULL CHECK (one_in > 0),
    lost_scenario_id INTEGER NOT NULL,
    won_scenario_id  INTEGER NOT NULL,
    start_kamas      BIGINT  NOT NULL CHECK (start_kamas >= 0),
    increase         BIGINT  NOT NULL CHECK (increase >= 0),
    final_cell_id    INTEGER NOT NULL
);

-- Ce que proposent Rudla Faurtune, Hinss Hairt, Belguel Cul-Talon, Ka Tuor, Pat Pott et Fey Gnan.
DELETE FROM dialog_question_answers WHERE question_id IN (1646, 1648, 1667, 1672, 1677, 1681, 1690, 1691, 1692, 1693, 1694, 1695);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (1646, 0, 1273),
    (1648, 0, 1306),
    (1667, 0, 1286), (1667, 1, 1287),
    (1672, 0, 1290), (1672, 1, 1291), (1672, 2, 1289),
    (1677, 0, 1297), (1677, 1, 1295),
    (1681, 0, 1299), (1681, 1, 1298),
    (1690, 0, 1307), (1690, 1, 1308), (1690, 2, 1309), (1690, 3, 1310), (1690, 4, 1311),
    (1691, 0, 1312), (1691, 1, 1313), (1691, 2, 1314), (1691, 3, 1315), (1691, 4, 1316),
    (1694, 0, 1317), (1694, 1, 1318), (1694, 2, 1319), (1694, 3, 1320), (1694, 4, 1321),
    (1694, 5, 1322), (1694, 6, 1323), (1694, 7, 1324), (1694, 8, 1325), (1694, 9, 1326),
    (1695, 0, 1327), (1695, 1, 1328), (1695, 2, 1329), (1692, 0, 1330), (1692, 1, 1331),
    (1693, 0, 1332), (1693, 1, 1333);
DELETE FROM dialog_question_parameters WHERE question_id = 1646;
INSERT INTO dialog_question_parameters (question_id, position, parameter) VALUES (1646, 0, 'JACKPOT');

DELETE FROM dialog_answer_effects WHERE answer_id IN (1273, 1286, 1290, 1291, 1297, 1299) OR answer_id BETWEEN 1312 AND 1333;
DELETE FROM dialog_answer_costs WHERE answer_id IN (1273, 1286, 1290, 1291, 1297, 1299) OR answer_id BETWEEN 1312 AND 1333;
INSERT INTO dialog_answer_costs (answer_id, kamas) VALUES
    (1273, 100), (1286, 20), (1290, 20), (1291, 20), (1297, 20), (1299, 40);

INSERT INTO dialog_answer_minigames (answer_id, scenario_id, arena_map_id, arena_cell_id, exit_map_id, exit_cell_id)
VALUES
    (1297, 21, 6864, 169, 3297, 410),
    (1290, 24, 6876, 284, 3334, 216),
    (1291, 27, 6876, 284, 3334, 216),
    (1286, 28, 6866, 422, 3452, 181),
    (1299, 25, NULL, NULL, NULL, NULL);
-- 1749 : jeton de la foire ; 2332 : bonbon de consolation.
INSERT INTO dialog_answer_minigame_prizes (answer_id, outcome, item_template_id, quantity) VALUES
    (1297, 2, 1749, 10), (1297, 3, 1749, 20),
    (1290, 1, 2332, 1), (1290, 2, 1749, 10), (1290, 3, 1749, 20),
    (1291, 1, 2332, 1), (1291, 2, 1749, 10), (1291, 3, 1749, 20),
    (1286, 1, 2332, 1), (1286, 2, 1749, 10), (1286, 3, 1749, 20),
    (1299, 1, 1749, 40);
INSERT INTO dialog_answer_jackpots (answer_id, one_in, lost_scenario_id, won_scenario_id, start_kamas, increase, final_cell_id)
VALUES (1273, 200, 30, 31, 13450, 50, 213);

-- Stand d'échange : « Désolé tu n'as pas assez de jetons » (1696) à qui ne peut pas payer.
INSERT INTO dialog_answer_costs (answer_id, kamas, refused_question_id) VALUES
    (1312, 0, 1696), (1313, 0, 1696), (1314, 0, 1696), (1315, 0, 1696), (1316, 0, 1696), (1317, 0, 1696),
    (1318, 0, 1696), (1319, 0, 1696), (1320, 0, 1696), (1321, 0, 1696), (1322, 0, 1696), (1323, 0, 1696),
    (1324, 0, 1696), (1325, 0, 1696), (1326, 0, 1696), (1327, 0, 1696), (1328, 0, 1696), (1329, 0, 1696),
    (1330, 0, 1696), (1331, 0, 1696), (1332, 0, 1696), (1333, 0, 1696);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (1312, 1749, 50, 1), (1313, 1749, 50, 1), (1314, 1749, 50, 1), (1315, 1749, 50, 1), (1316, 1749, 50, 1),
    (1317, 1749, 100, 1), (1318, 1749, 100, 1), (1319, 1749, 100, 1), (1320, 1749, 100, 1), (1321, 1749, 100, 1),
    (1322, 1749, 100, 1), (1323, 1749, 100, 1), (1324, 1749, 100, 1), (1325, 1749, 100, 1), (1326, 1749, 100, 1),
    (1327, 1749, 250, 1), (1328, 1749, 250, 1), (1329, 1749, 250, 1), (1330, 1749, 500, 1), (1331, 1749, 500, 1),
    (1332, 1749, 2000, 1), (1333, 1749, 2000, 1);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity) VALUES
    (1312, 0, 6603, 1), (1313, 0, 6617, 1), (1314, 0, 6618, 1), (1315, 0, 6619, 1), (1316, 0, 6626, 1),
    (1317, 0, 6606, 1), (1318, 0, 6607, 1), (1319, 0, 6608, 1), (1320, 0, 6610, 1), (1321, 0, 6611, 1),
    (1322, 0, 6612, 1), (1323, 0, 6613, 1), (1324, 0, 6614, 1), (1325, 0, 6615, 1), (1326, 0, 6616, 1),
    (1327, 0, 6620, 1), (1328, 0, 6621, 1), (1329, 0, 6658, 1), (1330, 0, 6605, 1), (1331, 0, 6624, 1),
    (1332, 0, 6622, 1), (1333, 0, 6625, 1);
