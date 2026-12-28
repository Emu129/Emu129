-- Ganos, les huit Évadés d'Otomaï et la loterie du donjon des Forgerons (EMU129-290).

-- Avis de recherche de Ganos : comme les autres hors-la-loi (V76), il attend sur une carte de la région que cite son avis.
-- Le Retro donne ses caractéristiques de fiche, ses sorts et ses butins ; sa carte et ses trois sangliers sont estimés.
INSERT INTO documents (id, version, title, quest_id) VALUES
    (148, '2509111438', 'On recherche Ganos', 1186);
INSERT INTO map_documents (map_id, cell_id, document_id) VALUES
    (7460, 330, 148);
-- La carte redessinée ferme cette case ; la porte voisine (252) mène au même endroit.
DELETE FROM map_exits WHERE map_id = 7460 AND cell_id = 238;

INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability, drop_condition,
                           condition_value) VALUES
    (3018, 13348, 100, 0, 1, 'PERMANENT', 'ONGOING_QUEST', 1186);
UPDATE quest_objectives SET type = 7, monster_id = 3018 WHERE id = 4660;
UPDATE quest_objectives SET type = 10 WHERE id = 4659;
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (2450, 12, 10265);
INSERT INTO dialog_answer_costs (answer_id, kamas) VALUES
    (10265, 0);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (10265, 13348, 1, 1);
INSERT INTO dialog_answer_quests (answer_id, position, action, objective_id) VALUES
    (10265, 0, 'COMPLETE_OBJECTIVE', 4660),
    (10265, 1, 'COMPLETE_OBJECTIVE', 4659);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id) VALUES
    (10265, 0, 'ASK_QUESTION', 2906);

-- Évadés : chacun a la vie et les sorts de l'archimonstre dont il porte le nom, les caractéristiques de son espèce, et
-- suit son vainqueur jusqu'à Otomaï. Le Retro donne leur région et ce qu'en dit Otomaï. Estimé : la carte, le retour au
-- bout de six heures et la récompense (cent kamas par niveau, et autant d'expérience que l'archimonstre).
INSERT INTO fixed_monster_groups (id, map_id, cell_id, return_seconds) VALUES
    (10374, 4108, 286, NULL),
    (10375, 10574, 180, 21600),
    (10376, 11059, 239, 21600),
    (10377, 10597, 240, 21600),
    (10378, 10667, 196, 21600),
    (10379, 10701, 300, 21600),
    (10380, 10466, 282, 21600),
    (10381, 10822, 286, 21600),
    (10382, 11124, 238, 21600);
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    (10374, 0, 3018, 1, 5),
    (10374, 1, 297, 1, 5),
    (10374, 2, 297, 1, 5),
    (10374, 3, 297, 1, 5),
    (10375, 0, 3040, 1, 5),
    (10376, 0, 3041, 1, 5),
    (10377, 0, 3042, 1, 5),
    (10378, 0, 3043, 1, 5),
    (10379, 0, 3044, 1, 5),
    (10380, 0, 3045, 1, 5),
    (10381, 0, 3046, 1, 5),
    (10382, 0, 3047, 1, 5);
INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability, drop_condition,
                           condition_value) VALUES
    (3040, 13669, 100, 0, 1, 'PERMANENT', 'NONE', NULL),
    (3041, 13668, 100, 0, 1, 'PERMANENT', 'NONE', NULL),
    (3042, 13667, 100, 0, 1, 'PERMANENT', 'NONE', NULL),
    (3043, 13666, 100, 0, 1, 'PERMANENT', 'NONE', NULL),
    (3044, 13665, 100, 0, 1, 'PERMANENT', 'NONE', NULL),
    (3045, 13664, 100, 0, 1, 'PERMANENT', 'NONE', NULL),
    (3046, 13663, 100, 0, 1, 'PERMANENT', 'NONE', NULL),
    (3047, 13662, 100, 0, 1, 'PERMANENT', 'NONE', NULL);

-- Une réponse par Évadé, au même texte : seules celles dont on amène le monstre s'affichent.
INSERT INTO dialog_answers (id, text) VALUES
    (20313, 'Lui donner l''Archimonstre évadé'),
    (20314, 'Lui donner l''Archimonstre évadé'),
    (20315, 'Lui donner l''Archimonstre évadé'),
    (20316, 'Lui donner l''Archimonstre évadé'),
    (20317, 'Lui donner l''Archimonstre évadé'),
    (20318, 'Lui donner l''Archimonstre évadé'),
    (20319, 'Lui donner l''Archimonstre évadé');
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (10040, 0, 10313),
    (10040, 1, 20313),
    (10040, 2, 20314),
    (10040, 3, 20315),
    (10040, 4, 20316),
    (10040, 5, 20317),
    (10040, 6, 20318),
    (10040, 7, 20319);
INSERT INTO dialog_question_redirects (question_id, position, expression, target_question_id) VALUES
    (4058, 0, 'PO=13669', 10040),
    (4058, 1, 'PO=13668', 10040),
    (4058, 2, 'PO=13667', 10040),
    (4058, 3, 'PO=13666', 10040),
    (4058, 4, 'PO=13665', 10040),
    (4058, 5, 'PO=13664', 10040),
    (4058, 6, 'PO=13663', 10040),
    (4058, 7, 'PO=13662', 10040);
INSERT INTO dialog_answer_costs (answer_id, kamas) VALUES
    (10313, 0),
    (20313, 0),
    (20314, 0),
    (20315, 0),
    (20316, 0),
    (20317, 0),
    (20318, 0),
    (20319, 0);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (10313, 13669, 1, 1),
    (20313, 13668, 1, 1),
    (20314, 13667, 1, 1),
    (20315, 13666, 1, 1),
    (20316, 13665, 1, 1),
    (20317, 13664, 1, 1),
    (20318, 13663, 1, 1),
    (20319, 13662, 1, 1);
INSERT INTO dialog_answer_rewards (answer_id, position, kamas) VALUES
    (10313, 0, 4800),
    (20313, 0, 8000),
    (20314, 0, 5800),
    (20315, 0, 5800),
    (20316, 0, 8800),
    (20317, 0, 7500),
    (20318, 0, 8000),
    (20319, 0, 11000);
INSERT INTO dialog_answer_experience (answer_id, experience) VALUES
    (10313, 20000),
    (20313, 44000),
    (20314, 30000),
    (20315, 22000),
    (20316, 48000),
    (20317, 34000),
    (20318, 10000),
    (20319, 76000);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id) VALUES
    (10313, 1, 'ASK_QUESTION', 10041),
    (20313, 1, 'ASK_QUESTION', 10041),
    (20314, 1, 'ASK_QUESTION', 10041),
    (20315, 1, 'ASK_QUESTION', 10041),
    (20316, 1, 'ASK_QUESTION', 10041),
    (20317, 1, 'ASK_QUESTION', 10041),
    (20318, 1, 'ASK_QUESTION', 10041),
    (20319, 1, 'ASK_QUESTION', 10041);

-- Donjon des Forgerons : depuis la version 1.35 du Retro, le Coffre au trésor ne donne plus rien ; sa défaite ouvre une salle
-- où l'on choisit un coffre parmi quatre. Estimé : la salle et le contenu. Chaque coffre donne le Manuel du Tailleur que
-- donnait le Coffre, cinq minerais à lui, et un lot au hasard : sa pierre, un alliage ou l'Hormone de Shushu de Rushu.
DELETE FROM monster_drops WHERE monster_id = 252;
UPDATE monsters SET min_kamas = 0, max_kamas = 0 WHERE id = 252;
UPDATE dungeon_rooms SET target_map_id = 2103, target_cell_id = 382 WHERE map_id = 2163;
INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES
    (2103, 166, 1278, 1),
    (2103, 168, 1279, 1),
    (2103, 170, 1280, 1),
    (2103, 172, 1281, 1);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (7674, 0, 7695),
    (7674, 1, 7696),
    (7675, 0, 7697),
    (7675, 1, 7698),
    (7676, 0, 7699),
    (7676, 1, 7700),
    (7677, 0, 7701),
    (7677, 1, 7702);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity) VALUES
    (7695, 0, 966, 1),
    (7695, 1, 441, 5),
    (7697, 0, 966, 1),
    (7697, 1, 443, 5),
    (7699, 0, 966, 1),
    (7699, 1, 444, 5),
    (7701, 0, 966, 1),
    (7701, 1, 442, 5);
INSERT INTO dialog_answer_lots (answer_id, item_template_id) VALUES
    (7695, 547),
    (7695, 746),
    (7695, 747),
    (7695, 748),
    (7695, 749),
    (7695, 750),
    (7695, 10748),
    (7697, 546),
    (7697, 746),
    (7697, 747),
    (7697, 748),
    (7697, 749),
    (7697, 750),
    (7697, 10748),
    (7699, 544),
    (7699, 746),
    (7699, 747),
    (7699, 748),
    (7699, 749),
    (7699, 750),
    (7699, 10748),
    (7701, 463),
    (7701, 746),
    (7701, 747),
    (7701, 748),
    (7701, 749),
    (7701, 750),
    (7701, 10748);
INSERT INTO dialog_answer_effects (answer_id, position, effect, map_id, cell_id) VALUES
    (7695, 2, 'TELEPORT', 1113, 199),
    (7696, 2, 'TELEPORT', 1113, 199),
    (7697, 2, 'TELEPORT', 1113, 199),
    (7698, 2, 'TELEPORT', 1113, 199),
    (7699, 2, 'TELEPORT', 1113, 199),
    (7700, 2, 'TELEPORT', 1113, 199),
    (7701, 2, 'TELEPORT', 1113, 199),
    (7702, 2, 'TELEPORT', 1113, 199);
