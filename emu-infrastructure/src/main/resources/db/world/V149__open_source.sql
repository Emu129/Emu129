-- La Source (EMU129-288) : l'île, ses dons, les deux quêtes qui y mènent et le zaap de Sufokia. Les textes, les cartes,
-- les étapes et les dons viennent du Retro 1.50. Choisi, faute de source : l'enchaînement des réponses, la place et
-- l'allure des PNJ, le niveau demandé (50), les monstres qui attaquent Kebenil, les forces du combat du rêve et le
-- tirage au hasard des dons.

-- Un lieu à toucher : il remplit un objectif de quête, et accorde peut-être un don.
CREATE TABLE shrines (
    map_id       INTEGER NOT NULL REFERENCES maps (id),
    cell_id      INTEGER NOT NULL,
    objective_id INTEGER REFERENCES quest_objectives (id),
    PRIMARY KEY (map_id, cell_id)
);
CREATE TABLE shrine_gifts (
    map_id           INTEGER NOT NULL,
    cell_id          INTEGER NOT NULL,
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),
    PRIMARY KEY (map_id, cell_id, item_template_id),
    FOREIGN KEY (map_id, cell_id) REFERENCES shrines (map_id, cell_id)
);
-- Le monstre dont une incarnation donne la vie, les points et les forces ; les autres gardent ceux du porteur.
CREATE TABLE incarnation_bodies (
    item_template_id INTEGER NOT NULL PRIMARY KEY REFERENCES incarnations (item_template_id),
    monster_id       INTEGER NOT NULL,
    grade            INTEGER NOT NULL,
    FOREIGN KEY (monster_id, grade) REFERENCES monster_grades (monster_id, grade)
);
-- L'objet du sac qu'une réponse fait mettre au joueur.
CREATE TABLE dialog_answer_outfits (
    answer_id        INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id)
);

-- --- L'île et Sufokia ---

INSERT INTO map_exits (map_id, cell_id, target_map_id, target_cell_id) VALUES
    (12335, 240, 12334, 388),
    (12334, 403, 12335, 255),
    (12334, 103, 12333, 418),
    (12333, 433, 12334, 118),
    (12333, 18, 12332, 441),
    (12332, 456, 12333, 33);

INSERT INTO waypoints (map_id, arrival_cell_id) VALUES (1906, 311);
-- Le zaap du Duty Free mène à tous les autres.
INSERT INTO waypoint_links (map_id, target_map_id) VALUES (10114, 1906);

-- La statue et la fresque sont trop loin du sol où l'on marche : s'arrêter devant suffit, sans cliquer l'objet même.
INSERT INTO shrines (map_id, cell_id, objective_id) VALUES
    (12334, 138, 4690), (12334, 151, 4690), (12334, 166, 4690),
    (12332, 311, 4695), (12332, 325, 4695), (12332, 326, 4695);
INSERT INTO shrine_gifts (map_id, cell_id, item_template_id)
SELECT 12332, s.cell_id, i.id FROM shrines s, item_templates i
WHERE s.map_id = 12332 AND i.id BETWEEN 13813 AND 13818;

INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES
    (493, 268, 1551, 1),
    (177, 257, 1552, 1),
    (177, 243, 1555, 3),
    (179, 268, 1553, 1),
    (5242, 268, 1554, 1),
    (15240, 270, 1556, 3),
    (1911, 284, 1557, 1),
    (12335, 343, 1557, 3),
    (12332, 415, 1557, 3);

-- La corde à sauter ne se trouvait nulle part : Sû Benhir la vend à la foire du Trool.
UPDATE item_templates SET price = 500 WHERE id = 6626;

-- --- Le rêve du Père Stocar ---

-- L'épée se trouve dans le rêve et n'a de pouvoir que là : son porteur devient Hyrkul. Ni « Drainage » ni « Coup
-- Fatal », dont les effets n'existent pas en 1.29.
DELETE FROM item_template_effects WHERE template_id = 13637;
INSERT INTO incarnations (item_template_id, gfx_id, family) VALUES (13637, 9754, 'TORMENTOR');
INSERT INTO incarnation_spells (item_template_id, position, spell_id) VALUES
    (13637, 1, 101080), (13637, 2, 101081), (13637, 3, 101082), (13637, 4, 101084), (13637, 5, 101085),
    (13637, 6, 101077);
INSERT INTO incarnation_bodies (item_template_id, monster_id, grade) VALUES (13637, 3034, 1);

-- Le Retro le montre invulnérable (800 %) et le fait tomber sous « Coup Fatal » : ici, les coups d'Hyrkul suffisent.
UPDATE monster_grades SET resist_neutral = 0, resist_earth = 0, resist_fire = 10, resist_water = 0, resist_air = 0,
                          dodge_action_points = 100, dodge_movement_points = 100
WHERE monster_id = 3028;
INSERT INTO fixed_monster_groups (id, map_id, cell_id, motionless, return_seconds) VALUES (10373, 15224, 270, TRUE, 5);
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    (10373, 0, 3028, 1, 1);
INSERT INTO dungeon_rooms (map_id, position, target_map_id, target_cell_id) VALUES (15224, 0, 15240, 298);

-- --- Objectifs que l'on remplit autrement que ne le dit leur type ---

-- Fleurs, corde et fournitures se remettent par une réponse, pas en abordant le PNJ.
UPDATE quest_objectives SET type = 0 WHERE id IN (4671, 4677, 4683, 4684, 4685, 4686);
UPDATE quest_objectives SET type = 6, monster_id = 263, quantity = 1 WHERE id = 4693;
UPDATE quest_objectives SET found_item_id = 13637 WHERE id = 4678;
INSERT INTO quest_objective_maps (objective_id, map_id) VALUES
    (4674, 2109), (4678, 15224), (4689, 12334), (4691, 12332), (4693, 12332);

-- --- Dialogues ---

INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    -- Père Stocar
    (10048, 0, 10322),
    (10050, 0, 10324), (10051, 0, 10325), (10052, 0, 10326), (10053, 0, 10327),
    (10054, 0, 10328), (10055, 0, 10329), (10056, 0, 10330), (10056, 1, 10331),
    (10057, 0, 10332), (10058, 0, 10333), (10059, 0, 10334), (10060, 0, 10335), (10061, 0, 10336),
    (10062, 0, 10337), (10062, 1, 10366),
    (10063, 0, 10338), (10064, 0, 10339), (10065, 0, 10340),
    -- Yohav Don et son bouftou
    (10093, 0, 10341), (10068, 0, 10342),
    (10069, 0, 10343), (10070, 0, 10344), (10071, 0, 10345),
    (10072, 0, 10346), (10073, 0, 10347), (10074, 0, 10348), (10075, 0, 10349),
    -- Emma Don
    (10076, 0, 10350), (10077, 0, 10351), (10078, 0, 10352), (10079, 0, 10353),
    (10080, 0, 10354), (10080, 1, 10355), (10081, 0, 10356), (10082, 0, 10357), (10083, 0, 10358),
    -- Gardien Mitov Paffe
    (10084, 0, 10359), (10086, 0, 10360), (10087, 0, 10361),
    (10088, 0, 10362), (10089, 0, 10363), (10090, 0, 10364), (10091, 0, 10365),
    -- Chaferfu
    (10094, 0, 10367), (10095, 0, 10368), (10096, 0, 10369),
    -- Kebenil
    (10097, 0, 102951), (10097, 1, 102982), (10099, 0, 102952), (10100, 0, 102953), (10101, 0, 102954),
    (10102, 0, 102955), (10103, 0, 102956), (10104, 0, 102957), (10105, 0, 102958),
    (10106, 0, 102959), (10106, 1, 102958), (10107, 0, 102966), (10110, 0, 102960),
    (10111, 0, 102983), (10111, 1, 102961), (10112, 0, 102962),
    (10113, 0, 102963), (10113, 1, 102965),
    (10117, 0, 102968), (10118, 0, 102969), (10119, 0, 102970), (10120, 0, 102971), (10121, 0, 102972),
    (10122, 0, 102973), (10122, 1, 102980),
    (10123, 0, 102974), (10124, 0, 102975), (10125, 0, 102976), (10126, 0, 102977), (10127, 0, 102978),
    (10128, 0, 102979), (10129, 0, 102980), (10130, 0, 102981);

INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (10322, 0, 'ASK_QUESTION', 10049, NULL, NULL),
    (10324, 0, 'ASK_QUESTION', 10051, NULL, NULL),
    (10325, 0, 'ASK_QUESTION', 10052, NULL, NULL),
    (10326, 0, 'ASK_QUESTION', 10053, NULL, NULL),
    (10327, 0, 'CLOSE', NULL, NULL, NULL),
    (10328, 0, 'ASK_QUESTION', 10055, NULL, NULL),
    (10329, 0, 'CLOSE', NULL, NULL, NULL),
    (10330, 0, 'ASK_QUESTION', 10057, NULL, NULL),
    (10331, 0, 'CLOSE', NULL, NULL, NULL),
    (10332, 0, 'ASK_QUESTION', 10058, NULL, NULL),
    (10333, 0, 'ASK_QUESTION', 10059, NULL, NULL),
    (10334, 0, 'ASK_QUESTION', 10060, NULL, NULL),
    (10335, 0, 'ASK_QUESTION', 10061, NULL, NULL),
    (10336, 0, 'ASK_QUESTION', 10062, NULL, NULL),
    (10337, 0, 'TELEPORT', NULL, 15224, 357),
    (10366, 0, 'TELEPORT', NULL, 493, 283),
    (10338, 0, 'ASK_QUESTION', 10064, NULL, NULL),
    (10339, 0, 'ASK_QUESTION', 10065, NULL, NULL),
    (10340, 0, 'CLOSE', NULL, NULL, NULL),
    (10341, 0, 'ASK_QUESTION', 10068, NULL, NULL),
    (10342, 0, 'CLOSE', NULL, NULL, NULL),
    (10343, 0, 'ASK_QUESTION', 10070, NULL, NULL),
    (10344, 0, 'ASK_QUESTION', 10071, NULL, NULL),
    (10345, 0, 'CLOSE', NULL, NULL, NULL),
    (10346, 0, 'ASK_QUESTION', 10073, NULL, NULL),
    (10347, 0, 'ASK_QUESTION', 10074, NULL, NULL),
    (10348, 0, 'ASK_QUESTION', 10075, NULL, NULL),
    (10349, 0, 'CLOSE', NULL, NULL, NULL),
    (10350, 0, 'ASK_QUESTION', 10077, NULL, NULL),
    (10351, 0, 'ASK_QUESTION', 10078, NULL, NULL),
    (10352, 0, 'ASK_QUESTION', 10079, NULL, NULL),
    (10353, 0, 'CLOSE', NULL, NULL, NULL),
    (10354, 0, 'ASK_QUESTION', 10081, NULL, NULL),
    (10355, 0, 'CLOSE', NULL, NULL, NULL),
    (10356, 0, 'ASK_QUESTION', 10082, NULL, NULL),
    (10357, 0, 'ASK_QUESTION', 10083, NULL, NULL),
    (10358, 0, 'CLOSE', NULL, NULL, NULL),
    (10359, 0, 'ASK_QUESTION', 10086, NULL, NULL),
    (10360, 0, 'ASK_QUESTION', 10087, NULL, NULL),
    (10361, 0, 'CLOSE', NULL, NULL, NULL),
    (10362, 0, 'ASK_QUESTION', 10089, NULL, NULL),
    (10363, 0, 'ASK_QUESTION', 10090, NULL, NULL),
    (10364, 0, 'ASK_QUESTION', 10091, NULL, NULL),
    (10365, 0, 'CLOSE', NULL, NULL, NULL),
    (10367, 0, 'ASK_QUESTION', 10095, NULL, NULL),
    (10368, 0, 'ASK_QUESTION', 10096, NULL, NULL),
    (10369, 0, 'ASK_QUESTION', 674, NULL, NULL),
    (102951, 0, 'ASK_QUESTION', 10099, NULL, NULL),
    (102952, 0, 'ASK_QUESTION', 10100, NULL, NULL),
    (102953, 0, 'ASK_QUESTION', 10101, NULL, NULL),
    (102954, 0, 'ASK_QUESTION', 10102, NULL, NULL),
    (102955, 0, 'ASK_QUESTION', 10103, NULL, NULL),
    (102956, 0, 'ASK_QUESTION', 10104, NULL, NULL),
    (102957, 0, 'ASK_QUESTION', 10105, NULL, NULL),
    (102958, 0, 'CLOSE', NULL, NULL, NULL),
    (102959, 0, 'ASK_QUESTION', 10107, NULL, NULL),
    (102960, 0, 'ASK_QUESTION', 10111, NULL, NULL),
    (102961, 0, 'ASK_QUESTION', 10113, NULL, NULL),
    (102962, 0, 'TELEPORT', NULL, 12335, 357),
    (102963, 0, 'ASK_QUESTION', 10111, NULL, NULL),
    (102965, 0, 'ASK_QUESTION', 10115, NULL, NULL),
    (102966, 0, 'ASK_QUESTION', 10110, NULL, NULL),
    (102968, 0, 'ASK_QUESTION', 10118, NULL, NULL),
    (102969, 0, 'ASK_QUESTION', 10119, NULL, NULL),
    (102970, 0, 'ASK_QUESTION', 10120, NULL, NULL),
    (102971, 0, 'ASK_QUESTION', 10121, NULL, NULL),
    (102972, 0, 'CLOSE', NULL, NULL, NULL),
    (102973, 0, 'CLOSE', NULL, NULL, NULL),
    (102974, 0, 'ASK_QUESTION', 10124, NULL, NULL),
    (102976, 0, 'ASK_QUESTION', 10126, NULL, NULL),
    (102977, 0, 'CLOSE', NULL, NULL, NULL),
    (102978, 0, 'CLOSE', NULL, NULL, NULL),
    (102979, 0, 'TELEPORT', NULL, 12335, 357),
    (102980, 0, 'TELEPORT', NULL, 1911, 298),
    (102981, 0, 'TELEPORT', NULL, 12335, 357),
    (102982, 0, 'CLOSE', NULL, NULL, NULL),
    (102983, 0, 'ASK_QUESTION', 10112, NULL, NULL);

INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES
    (10327, 0, 'START_QUEST', 1187, NULL),
    (10329, 0, 'COMPLETE_OBJECTIVE', NULL, 4676),
    (10330, 0, 'COMPLETE_OBJECTIVE', NULL, 4677),
    (10340, 0, 'COMPLETE_OBJECTIVE', NULL, 4681),
    (10366, 0, 'COMPLETE_OBJECTIVE', NULL, 4680),
    (10342, 0, 'COMPLETE_OBJECTIVE', NULL, 4667),
    (10345, 0, 'COMPLETE_OBJECTIVE', NULL, 4668),
    (10349, 0, 'COMPLETE_OBJECTIVE', NULL, 4669),
    (10353, 0, 'COMPLETE_OBJECTIVE', NULL, 4670),
    (10354, 0, 'COMPLETE_OBJECTIVE', NULL, 4671),
    (10358, 0, 'COMPLETE_OBJECTIVE', NULL, 4682),
    (10361, 0, 'COMPLETE_OBJECTIVE', NULL, 4672),
    (10365, 0, 'COMPLETE_OBJECTIVE', NULL, 4675),
    (10368, 0, 'COMPLETE_OBJECTIVE', NULL, 4673),
    (102957, 0, 'START_QUEST', 1188, NULL),
    (102959, 0, 'COMPLETE_OBJECTIVE', NULL, 4683),
    (102959, 1, 'COMPLETE_OBJECTIVE', NULL, 4684),
    (102959, 2, 'COMPLETE_OBJECTIVE', NULL, 4685),
    (102959, 3, 'COMPLETE_OBJECTIVE', NULL, 4686),
    (102983, 0, 'COMPLETE_OBJECTIVE', NULL, 4688),
    (102972, 0, 'COMPLETE_OBJECTIVE', NULL, 4687),
    (102975, 0, 'COMPLETE_OBJECTIVE', NULL, 4692),
    (102977, 0, 'COMPLETE_OBJECTIVE', NULL, 4694),
    (102979, 0, 'COMPLETE_OBJECTIVE', NULL, 4696);

INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES
    (10337, 'PB!544'),
    (10366, 'PB=544'),
    (10341, 'Qa=1187&Qo!4667'),
    (10343, 'Qa=1187&Qo=4667'),
    (102951, 'PL>49'),
    (102982, 'PL<50'),
    (102983, 'PO=20278'),
    (102961, 'PO!20278');

-- En dessous du niveau demandé, le Père Stocar renvoie l'aventurier.
INSERT INTO dialog_question_redirects (question_id, position, expression, target_question_id) VALUES
    (10051, 0, 'PL<50', 10092);

INSERT INTO dialog_answer_costs (answer_id, kamas) VALUES (10330, 0), (10354, 0), (102959, 0), (102963, 5000);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (10330, 7904, 2, 1),
    (10354, 6626, 1, 1),
    (102959, 2584, 1, 1), (102959, 2278, 1, 1), (102959, 2283, 1, 1), (102959, 398, 5, 1);

-- Le bonnet vient avec les fournitures : même en coupant court au dialogue, on ne peut pas partir sans lui.
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity) VALUES
    (102959, 0, 20278, 1), (102963, 0, 20278, 1);
INSERT INTO dialog_answer_outfits (answer_id, item_template_id) VALUES (102983, 20278);

INSERT INTO dialog_answer_fights (answer_id, position, monster_id, grade) VALUES
    (102975, 0, 263, 1), (102975, 1, 261, 1), (102975, 2, 261, 1);

INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id, step_id, map_id,
                                 expression) VALUES
    (1551, 0, 1187, 'FINISHED', 10048, NULL, NULL, NULL),
    (1551, 1, 1187, 'ONGOING', 10063, 1791, NULL, 'Qo=4680'),
    (1551, 2, 1187, 'ONGOING', 10057, 1791, NULL, NULL),
    (1551, 3, 1187, 'ONGOING', 10056, 1790, NULL, 'Qo=4676'),
    (1551, 4, 1187, 'ONGOING', 10054, 1790, NULL, NULL),
    (1551, 5, 1187, 'ONGOING', 10053, NULL, NULL, NULL),
    (1552, 0, 1187, 'ONGOING', 10072, 1787, NULL, 'Qo=4668'),
    (1552, 1, 1187, 'ONGOING', 10068, 1787, NULL, 'Qo=4667'),
    (1553, 0, 1187, 'ONGOING', 10081, 1788, NULL, 'Qo=4671'),
    (1553, 1, 1187, 'ONGOING', 10080, 1788, NULL, 'Qo=4670'),
    (1554, 0, 1187, 'ONGOING', 10088, 1789, NULL, 'Qo=4673&Qo=4674'),
    (1554, 1, 1187, 'ONGOING', 10087, 1789, NULL, 'Qo=4672'),
    (1554, 2, 1187, 'ONGOING', 10084, 1789, NULL, NULL),
    (1556, 0, 1187, 'ONGOING', 10062, 1791, NULL, NULL),
    (175, 0, 1187, 'ONGOING', 10094, 1789, NULL, 'Qo=4672&Qo!4673'),
    (1557, 0, 1188, 'FINISHED', 10130, NULL, 1911, NULL),
    (1557, 1, 1188, 'FINISHED', 10129, NULL, NULL, NULL),
    (1557, 2, 1188, 'ONGOING', 10111, 1792, 1911, 'Qo=4683'),
    (1557, 3, 1188, 'ONGOING', 10106, 1792, 1911, NULL),
    (1557, 4, 1188, 'ONGOING', 10112, NULL, 1911, NULL),
    (1557, 5, 1188, 'ONGOING', 10128, 1794, NULL, 'Qo=4695'),
    (1557, 6, 1188, 'ONGOING', 10127, 1794, 12332, NULL),
    (1557, 7, 1188, 'ONGOING', 10117, 1793, 12335, 'Qo!4687'),
    (1557, 8, 1188, 'ONGOING', 10122, 1793, 12332, 'Qo=4694'),
    (1557, 9, 1188, 'ONGOING', 10125, 1793, 12332, 'Qo=4693'),
    (1557, 10, 1188, 'ONGOING', 10124, 1793, 12332, 'Qo=4692'),
    (1557, 11, 1188, 'ONGOING', 10123, 1793, 12332, NULL),
    (1557, 12, 1188, 'ONGOING', 10122, NULL, NULL, NULL);
