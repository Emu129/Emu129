-- Mariage des joueurs (EMU129-196), générés par tools/generate_quest_dialogs_migration.py weddings.
-- Ne pas modifier à la main : relancer le générateur.

-- Les services possibles sont ceux que connaît le serveur : MARRY et DIVORCE s'ajoutent.
CREATE TABLE new_dialog_answer_services (
    answer_id INTEGER     NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    service   VARCHAR(30) NOT NULL
);
INSERT INTO new_dialog_answer_services SELECT answer_id, service FROM dialog_answer_services;
DROP TABLE dialog_answer_services;
ALTER TABLE new_dialog_answer_services RENAME TO dialog_answer_services;

DELETE FROM dialog_question_answers WHERE question_id IN (659, 2951);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (659, 0, 562),
    (2951, 0, 2591),
    (2951, 1, 2592);
DELETE FROM dialog_answer_cost_items WHERE answer_id IN (518, 562, 2591);
DELETE FROM dialog_answer_costs WHERE answer_id IN (518, 562, 2591);
DELETE FROM dialog_answer_effects WHERE answer_id IN (518, 562, 2591);
DELETE FROM dialog_answer_rewards WHERE answer_id IN (518, 562, 2591);
DELETE FROM dialog_answer_quests WHERE answer_id IN (518, 562, 2591);
DELETE FROM dialog_answer_fights WHERE answer_id IN (518, 562, 2591);
DELETE FROM dialog_answer_experience WHERE answer_id IN (518, 562, 2591);
DELETE FROM dialog_answer_jobs WHERE answer_id IN (518, 562, 2591);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (518, 0, 'CLOSE', NULL, NULL, NULL),
    (562, 0, 'CLOSE', NULL, NULL, NULL),
    (2591, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_answer_costs (answer_id, kamas, unless_owned_item_id, refused_question_id, own_currency) VALUES
    (562, 1000, NULL, NULL, 0),
    (2591, 50000, NULL, NULL, 0);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed, from_level) VALUES
    (562, 313, 25, 1, 1);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity, kamas) VALUES
    (562, 0, 1501, 1, NULL);
INSERT INTO dialog_answer_services (answer_id, service) VALUES
    (518, 'MARRY'),
    (2591, 'DIVORCE');
