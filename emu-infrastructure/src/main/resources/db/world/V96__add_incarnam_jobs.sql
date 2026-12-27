-- Petits travaux d'Incarnam (EMU129-198), générés par tools/generate_quest_dialogs_migration.py incarnam_jobs.
-- Ne pas modifier à la main : relancer le générateur.

-- Métier qu'il faut exercer pour qu'un PNJ propose la quête.
CREATE TABLE quest_jobs (
    quest_id INTEGER NOT NULL PRIMARY KEY REFERENCES quests (id),
    job_id   INTEGER NOT NULL REFERENCES jobs (id)
);

DELETE FROM dialog_question_answers WHERE question_id IN (3589, 3590, 3591, 3592);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (3589, 0, 3174),
    (3589, 1, 3178),
    (3590, 0, 3175),
    (3590, 1, 3178),
    (3591, 0, 3176),
    (3591, 1, 3178),
    (3592, 0, 3177),
    (3592, 1, 3178);
DELETE FROM dialog_answer_cost_items WHERE answer_id IN (3174, 3175, 3176, 3177, 3178, 3195);
DELETE FROM dialog_answer_costs WHERE answer_id IN (3174, 3175, 3176, 3177, 3178, 3195);
DELETE FROM dialog_answer_effects WHERE answer_id IN (3174, 3175, 3176, 3177, 3178, 3195);
DELETE FROM dialog_answer_rewards WHERE answer_id IN (3174, 3175, 3176, 3177, 3178, 3195);
DELETE FROM dialog_answer_quests WHERE answer_id IN (3174, 3175, 3176, 3177, 3178, 3195);
DELETE FROM dialog_answer_fights WHERE answer_id IN (3174, 3175, 3176, 3177, 3178, 3195);
DELETE FROM dialog_answer_experience WHERE answer_id IN (3174, 3175, 3176, 3177, 3178, 3195);
DELETE FROM dialog_answer_jobs WHERE answer_id IN (3174, 3175, 3176, 3177, 3178, 3195);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (3174, 0, 'CLOSE', NULL, NULL, NULL),
    (3175, 0, 'CLOSE', NULL, NULL, NULL),
    (3176, 0, 'CLOSE', NULL, NULL, NULL),
    (3177, 0, 'CLOSE', NULL, NULL, NULL),
    (3178, 0, 'CLOSE', NULL, NULL, NULL),
    (3195, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES
    (3174, 0, 'START_QUEST', 175, NULL),
    (3175, 0, 'START_QUEST', 206, NULL),
    (3176, 0, 'START_QUEST', 207, NULL),
    (3177, 0, 'START_QUEST', 205, NULL),
    (3195, 0, 'START_NEXT_QUEST', 176, NULL),
    (3195, 1, 'START_NEXT_QUEST', 202, NULL),
    (3195, 2, 'START_NEXT_QUEST', 203, NULL),
    (3195, 3, 'START_NEXT_QUEST', 204, NULL);
DELETE FROM npc_quest_greetings WHERE npc_template_id IN (848, 849, 850);
DELETE FROM npc_quest_greetings WHERE quest_id IN (175, 176, 202, 203, 204, 205, 206, 207);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id, step_id, breed_id, min_level, item_template_id, map_id, finished_quest_id, expression) VALUES
    (848, 0, 180, 'VISITED', 3684, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (848, 1, 175, 'ONGOING', 3593, 335, NULL, NULL, NULL, NULL, NULL, NULL),
    (848, 2, 205, 'ONGOING', 3593, 381, NULL, NULL, NULL, NULL, NULL, NULL),
    (848, 3, 206, 'ONGOING', 3593, 382, NULL, NULL, NULL, NULL, NULL, NULL),
    (848, 4, 207, 'ONGOING', 3593, 383, NULL, NULL, NULL, NULL, NULL, NULL),
    (848, 5, 175, 'AVAILABLE', 3589, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (848, 6, 205, 'AVAILABLE', 3592, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (848, 7, 206, 'AVAILABLE', 3590, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (848, 8, 207, 'AVAILABLE', 3591, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (848, 9, 175, 'FINISHED', 3594, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (848, 10, 205, 'FINISHED', 3594, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (848, 11, 206, 'FINISHED', 3594, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (848, 12, 207, 'FINISHED', 3594, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (849, 0, 175, 'VISITED', 3605, NULL, NULL, NULL, NULL, NULL, 175, NULL),
    (849, 1, 205, 'VISITED', 3605, NULL, NULL, NULL, NULL, NULL, 205, NULL),
    (849, 2, 206, 'VISITED', 3605, NULL, NULL, NULL, NULL, NULL, 206, NULL),
    (849, 3, 207, 'VISITED', 3605, NULL, NULL, NULL, NULL, NULL, 207, NULL),
    (850, 0, 176, 'VISITED', 3608, NULL, NULL, NULL, NULL, NULL, 176, NULL),
    (850, 1, 202, 'VISITED', 3608, NULL, NULL, NULL, NULL, NULL, 202, NULL),
    (850, 2, 203, 'VISITED', 3608, NULL, NULL, NULL, NULL, NULL, 203, NULL),
    (850, 3, 204, 'VISITED', 3608, NULL, NULL, NULL, NULL, NULL, 204, NULL),
    (850, 4, 176, 'ONGOING', 3607, 352, NULL, NULL, NULL, NULL, NULL, NULL),
    (850, 5, 202, 'ONGOING', 3607, 378, NULL, NULL, NULL, NULL, NULL, NULL),
    (850, 6, 203, 'ONGOING', 3607, 379, NULL, NULL, NULL, NULL, NULL, NULL),
    (850, 7, 204, 'ONGOING', 3607, 380, NULL, NULL, NULL, NULL, NULL, NULL),
    (850, 8, 176, 'AVAILABLE', 3606, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (850, 9, 202, 'AVAILABLE', 3606, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (850, 10, 203, 'AVAILABLE', 3606, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (850, 11, 204, 'AVAILABLE', 3606, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (850, 12, 176, 'FINISHED', 3609, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (850, 13, 202, 'FINISHED', 3609, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (850, 14, 203, 'FINISHED', 3609, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (850, 15, 204, 'FINISHED', 3609, NULL, NULL, NULL, NULL, NULL, NULL, NULL);
INSERT INTO quest_repeats (quest_id, hours) VALUES
    (175, 1),
    (176, 1),
    (202, 1),
    (203, 1),
    (204, 1),
    (205, 1),
    (206, 1),
    (207, 1);
INSERT INTO quest_jobs (quest_id, job_id) VALUES
    (175, 2),
    (176, 2),
    (202, 26),
    (203, 28),
    (204, 36),
    (205, 26),
    (206, 28),
    (207, 36);
