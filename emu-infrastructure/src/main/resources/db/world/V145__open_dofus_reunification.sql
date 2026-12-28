-- EMU129-286 : la réunification des six Dofus primordiaux, auprès de Jack Kitshan (Bordure de Feudala, [26,-47]).
-- Un fragment (ou le Bouclier des âmes) porté avec ses Dofus absorbe l'âme des monstres vaincus qui lui correspondent :
-- chacun compte pour son niveau. Estimé, faute de source : l'apparence de Jack, sa cellule, et la liste exacte des
-- espèces (le Retro ne publie que les donjons et les zones).

CREATE TABLE soul_vessels (
    item_template_id INTEGER NOT NULL PRIMARY KEY REFERENCES item_templates (id),
    capacity         INTEGER NOT NULL CHECK (capacity > 0)
);

CREATE TABLE soul_vessel_companions (
    item_template_id  INTEGER NOT NULL REFERENCES soul_vessels (item_template_id),
    dofus_template_id INTEGER NOT NULL REFERENCES item_templates (id),
    PRIMARY KEY (item_template_id, dofus_template_id)
);

CREATE TABLE soul_vessel_monsters (
    item_template_id INTEGER NOT NULL REFERENCES soul_vessels (item_template_id),
    monster_id       INTEGER NOT NULL REFERENCES monsters (id),
    PRIMARY KEY (item_template_id, monster_id)
);

-- Les objectifs de quête remplis en remettant l'objet plein à Jack, dans l'ordre.
CREATE TABLE soul_vessel_objectives (
    item_template_id INTEGER NOT NULL REFERENCES soul_vessels (item_template_id),
    position         INTEGER NOT NULL CHECK (position >= 0),
    objective_id     INTEGER NOT NULL REFERENCES quest_objectives (id),
    PRIMARY KEY (item_template_id, position)
);

INSERT INTO soul_vessels (item_template_id, capacity) VALUES
    (13081, 6000), (13082, 12000), (13083, 15000), (13084, 20000), (13085, 25000), (13086, 35000), (13093, 40000);

INSERT INTO soul_vessel_companions (item_template_id, dofus_template_id) VALUES
    (13081, 737), (13082, 694), (13083, 739), (13084, 7754), (13085, 7115), (13086, 7114),
    (13093, 737), (13093, 694), (13093, 739), (13093, 7754), (13093, 7115), (13093, 7114);

INSERT INTO soul_vessel_objectives (item_template_id, position, objective_id) VALUES
    (13081, 0, 3998), (13081, 1, 3990),
    (13082, 0, 3999), (13082, 1, 3991),
    (13083, 0, 4000), (13083, 1, 3992),
    (13084, 0, 4001), (13084, 1, 3993),
    (13085, 0, 4002), (13085, 1, 3994),
    (13086, 0, 4003), (13086, 1, 3995),
    (13093, 0, 3997), (13093, 1, 4004);

-- Émeraude : donjons des Bouftous (82), des Champs (306 à 312) et des Bworks (284 à 291).
INSERT INTO soul_vessel_monsters (item_template_id, monster_id)
SELECT 13081, m.id FROM monsters m WHERE m.id IN (
    SELECT g.monster_id FROM fixed_monster_group_members g
    JOIN fixed_monster_groups f ON f.id = g.group_id JOIN maps p ON p.id = f.map_id
    WHERE p.sub_area_id = 82 OR p.sub_area_id BETWEEN 306 AND 312 OR p.sub_area_id BETWEEN 284 AND 291)
-- Squelettes et cimetière, donjon des Forgerons, Bandits, Jorbak et Dark Vlad.
   OR m.id IN (54, 108, 110, 111, 124, 290, 291, 292, 396, 118, 119, 153, 155, 466, 1119, 1121, 2772, 107);

-- Pourpre : donjon Ensablé (336), labyrinthe du Minotoror (210) et Dopeuls.
INSERT INTO soul_vessel_monsters (item_template_id, monster_id)
SELECT 13082, m.id FROM monsters m WHERE m.id IN (
    SELECT g.monster_id FROM fixed_monster_group_members g
    JOIN fixed_monster_groups f ON f.id = g.group_id JOIN maps p ON p.id = f.map_id
    WHERE p.sub_area_id IN (336, 210))
   OR m.id BETWEEN 160 AND 169 OR m.id IN (455, 2691);

-- Turquoise : donjons des Champs, des Craqueleurs (243 à 252, 317), des Abraknydes (175), du Dragon Cochon (154 à 159,
-- 322 à 324) et des Canidés (212 à 222, 292 à 296 ; Mulou, Milimulou, Meulou, Kanigrou et Ouginak).
INSERT INTO soul_vessel_monsters (item_template_id, monster_id)
SELECT 13083, m.id FROM monsters m WHERE m.id IN (
    SELECT g.monster_id FROM fixed_monster_group_members g
    JOIN fixed_monster_groups f ON f.id = g.group_id JOIN maps p ON p.id = f.map_id
    WHERE p.sub_area_id BETWEEN 306 AND 312 OR p.sub_area_id BETWEEN 243 AND 252 OR p.sub_area_id IN (317, 175)
       OR p.sub_area_id BETWEEN 154 AND 159 OR p.sub_area_id BETWEEN 322 AND 324
       OR p.sub_area_id BETWEEN 212 AND 222 OR p.sub_area_id BETWEEN 292 AND 296)
   OR m.id IN (102, 159, 232, 287, 301);

-- Ocre : Otomaï (Kimbo 459, Hesque 460, Tynril 463, Rasboul 470, Kralamoure 471, cale de l'arche 474).
INSERT INTO soul_vessel_monsters (item_template_id, monster_id)
SELECT 13084, m.id FROM monsters m WHERE m.id IN (
    SELECT g.monster_id FROM fixed_monster_group_members g
    JOIN fixed_monster_groups f ON f.id = g.group_id JOIN maps p ON p.id = f.map_id
    WHERE p.sub_area_id IN (459, 460, 463, 470, 471, 474));

-- Ivoire : Craqueleurs, Blops (493), Rats (337 à 339), Maître Corbac (211), Canidés et Belvédère d'Ilyzaelle (497),
-- puis les monstres hors donjon : squelettes, Craqueleurs des plaines, Corbacs, Porkass, Trools, Vampires, Mineurs.
INSERT INTO soul_vessel_monsters (item_template_id, monster_id)
SELECT 13085, m.id FROM monsters m WHERE m.id IN (
    SELECT g.monster_id FROM fixed_monster_group_members g
    JOIN fixed_monster_groups f ON f.id = g.group_id JOIN maps p ON p.id = f.map_id
    WHERE p.sub_area_id BETWEEN 243 AND 252 OR p.sub_area_id IN (317, 493, 211, 497)
       OR p.sub_area_id BETWEEN 337 AND 339
       OR p.sub_area_id BETWEEN 212 AND 222 OR p.sub_area_id BETWEEN 292 AND 296)
   OR m.id IN (102, 159, 232, 287, 301, 273, 274, 275, 276, 1181, 1184, 1188, 54, 108, 110, 111, 124, 127, 290, 291,
               292, 396, 118, 281, 233, 343, 344);

-- Ébène : Bworks, Rats, Canidés, Bworker (94), Fungus (494) et Sanctuaire de Qu'Tan (496).
INSERT INTO soul_vessel_monsters (item_template_id, monster_id)
SELECT 13086, m.id FROM monsters m WHERE m.id IN (
    SELECT g.monster_id FROM fixed_monster_group_members g
    JOIN fixed_monster_groups f ON f.id = g.group_id JOIN maps p ON p.id = f.map_id
    WHERE p.sub_area_id BETWEEN 284 AND 291 OR p.sub_area_id BETWEEN 337 AND 339 OR p.sub_area_id IN (94, 494, 496)
       OR p.sub_area_id BETWEEN 212 AND 222 OR p.sub_area_id BETWEEN 292 AND 296)
   OR m.id IN (102, 159, 232, 287, 301);

-- Bouclier des âmes : Bulbes (124), Pandikazes (125 à 132, 153), Kitsounes (133 à 141), Firefoux (144 à 151) et
-- Sanctuaire de Pandala (540). Les Pandawushu des quêtes de Pandala n'en sont pas.
INSERT INTO soul_vessel_monsters (item_template_id, monster_id)
SELECT 13093, m.id FROM monsters m WHERE m.id IN (
    SELECT g.monster_id FROM fixed_monster_group_members g
    JOIN fixed_monster_groups f ON f.id = g.group_id JOIN maps p ON p.id = f.map_id
    WHERE p.sub_area_id BETWEEN 124 AND 141 OR p.sub_area_id BETWEEN 144 AND 151 OR p.sub_area_id IN (153, 540))
   OR m.id IN (523, 530, 531, 532, 568, 527, 528, 529, 537, 582, 605, 612);

-- L'archimonstre d'une espèce compte comme elle.
INSERT INTO soul_vessel_monsters (item_template_id, monster_id)
SELECT DISTINCT v.item_template_id, a.archmonster_id FROM soul_vessel_monsters v
JOIN archmonster_bases a ON a.base_monster_id = v.monster_id
WHERE NOT EXISTS (SELECT 1 FROM soul_vessel_monsters o
                  WHERE o.item_template_id = v.item_template_id AND o.monster_id = a.archmonster_id);

-- La Dofusteuse Éclatante est un objet vivant de cape, qui montre d'emblée ses six apparences et ne mange pas. Le
-- Retro lui donne en plus un titre et une aura, que notre client ne sait pas attacher à un objet.
DELETE FROM item_template_effects WHERE template_id = 13095;
INSERT INTO item_template_effects (template_id, position, effect_id, min_value, max_value) VALUES
    (13095, 0, 971, 1, 1), (13095, 1, 972, 1, 1), (13095, 2, 973, 17, 17), (13095, 3, 974, 60, 60);

-- --- Jack Kitshan ---

UPDATE npc_templates SET color_1 = 9603993, color_2 = 16777215, color_3 = 7361640, hat_gfx = 6958 WHERE id = 1485;
INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES (7893, 297, 1485, 1);

INSERT INTO dialog_question_parameters (question_id, position, parameter) VALUES
    (9869, 0, 'PLAYER_NAME'), (9891, 0, 'PLAYER_NAME'), (9901, 0, 'PLAYER_NAME'), (9905, 0, 'PLAYER_NAME'),
    (9910, 0, 'PLAYER_NAME'), (9917, 0, 'PLAYER_NAME');

-- Son récit passe en revue dix Dofus : la phrase change pour ceux que le joueur n'a pas.
INSERT INTO dialog_question_redirects (question_id, position, expression, target_question_id) VALUES
    (9929, 0, 'PL>59', 9869),
    (9874, 0, 'PO!7113', 9919),
    (9875, 0, 'PO!972', 9920),
    (9876, 0, 'PO!8072', 9921),
    (9877, 0, 'PO!737', 9922),
    (9878, 0, 'PO!694', 9923),
    (9879, 0, 'PO!739', 9924),
    (9880, 0, 'PO!7754', 9925),
    (9881, 0, 'PO!7115', 9926),
    (9882, 0, 'PO!6980', 9927),
    (9883, 0, 'PO!7114', 9928),
    (9884, 0, 'PO!737&PO!694&PO!739&PO!7754&PO!7115&PO!7114', 9886),
    (9884, 1, 'PO!737|PO!694|PO!739|PO!7754|PO!7115|PO!7114', 9885),
    (9893, 0, 'PL<60', 9892),
    (9894, 0, 'PL<90', 9892),
    (9895, 0, 'PL<120', 9892),
    (9896, 0, 'PL<140', 9892),
    (9897, 0, 'PL<160', 9892),
    (9898, 0, 'PL<180', 9892);

INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (9869, 0, 9904), (9869, 1, 9906),
    (9870, 0, 9908), (9870, 1, 9905),
    (9872, 0, 9909), (9872, 1, 9907),
    (9873, 0, 9910),
    (9874, 0, 9911), (9875, 0, 9912), (9876, 0, 9913), (9877, 0, 9914), (9878, 0, 9915), (9879, 0, 9916),
    (9880, 0, 9917), (9881, 0, 9918), (9882, 0, 9919), (9883, 0, 9920),
    (9919, 0, 9971), (9920, 0, 9972), (9921, 0, 9973), (9922, 0, 9974), (9923, 0, 9975), (9924, 0, 9976),
    (9925, 0, 9977), (9926, 0, 9978), (9927, 0, 9979), (9928, 0, 9980),
    (9884, 0, 9923), (9885, 0, 9924), (9886, 0, 9925),
    (9887, 0, 9926), (9888, 0, 9927), (9889, 0, 9928), (9890, 0, 9929),
    (9891, 0, 9930), (9891, 1, 9931), (9891, 2, 9932), (9891, 3, 9933), (9891, 4, 9934), (9891, 5, 9935),
    (9893, 0, 9937), (9893, 1, 9936),
    (9894, 0, 9938), (9894, 1, 9966),
    (9895, 0, 9939), (9895, 1, 9967),
    (9896, 0, 9940), (9896, 1, 9968),
    (9897, 0, 9941), (9897, 1, 9969),
    (9898, 0, 9942), (9898, 1, 9970),
    (9918, 0, 9943), (9918, 1, 9944),
    (9899, 0, 9944), (9900, 0, 9947),
    (9901, 0, 9945), (9901, 1, 9943), (9901, 2, 9944), (9901, 3, 9946),
    (9903, 0, 9948), (9904, 0, 9949),
    (9905, 0, 9950), (9905, 1, 9951), (9905, 2, 9952),
    (9906, 0, 9953), (9907, 0, 9954), (9908, 0, 9955), (9909, 0, 9956),
    (9910, 0, 9957), (9910, 1, 9958),
    (9912, 0, 9959), (9913, 0, 9960), (9914, 0, 9962), (9915, 0, 9961),
    (9916, 0, 9964), (9916, 1, 9963), (9917, 0, 9965);

INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id) VALUES
    (9904, 0, 'ASK_QUESTION', 9870), (9906, 0, 'ASK_QUESTION', 9870),
    (9905, 0, 'ASK_QUESTION', 9871), (9907, 0, 'ASK_QUESTION', 9871),
    (9908, 0, 'ASK_QUESTION', 9872), (9909, 0, 'ASK_QUESTION', 9873),
    (9910, 0, 'ASK_QUESTION', 9874),
    (9911, 0, 'ASK_QUESTION', 9875), (9971, 0, 'ASK_QUESTION', 9875),
    (9912, 0, 'ASK_QUESTION', 9876), (9972, 0, 'ASK_QUESTION', 9876),
    (9913, 0, 'ASK_QUESTION', 9877), (9973, 0, 'ASK_QUESTION', 9877),
    (9914, 0, 'ASK_QUESTION', 9878), (9974, 0, 'ASK_QUESTION', 9878),
    (9915, 0, 'ASK_QUESTION', 9879), (9975, 0, 'ASK_QUESTION', 9879),
    (9916, 0, 'ASK_QUESTION', 9880), (9976, 0, 'ASK_QUESTION', 9880),
    (9917, 0, 'ASK_QUESTION', 9881), (9977, 0, 'ASK_QUESTION', 9881),
    (9918, 0, 'ASK_QUESTION', 9882), (9978, 0, 'ASK_QUESTION', 9882),
    (9919, 0, 'ASK_QUESTION', 9883), (9979, 0, 'ASK_QUESTION', 9883),
    (9920, 0, 'ASK_QUESTION', 9884), (9980, 0, 'ASK_QUESTION', 9884),
    (9923, 0, 'ASK_QUESTION', 9887), (9924, 0, 'ASK_QUESTION', 9887), (9925, 0, 'ASK_QUESTION', 9887),
    (9926, 0, 'ASK_QUESTION', 9888), (9927, 0, 'ASK_QUESTION', 9889), (9928, 0, 'ASK_QUESTION', 9890),
    (9929, 0, 'ASK_QUESTION', 9891),
    (9930, 0, 'ASK_QUESTION', 9893), (9931, 0, 'ASK_QUESTION', 9894), (9932, 0, 'ASK_QUESTION', 9895),
    (9933, 0, 'ASK_QUESTION', 9896), (9934, 0, 'ASK_QUESTION', 9897), (9935, 0, 'ASK_QUESTION', 9898),
    (9936, 0, 'ASK_QUESTION', 9891), (9966, 0, 'ASK_QUESTION', 9891), (9967, 0, 'ASK_QUESTION', 9891),
    (9968, 0, 'ASK_QUESTION', 9891), (9969, 0, 'ASK_QUESTION', 9891), (9970, 0, 'ASK_QUESTION', 9891),
    (9937, 0, 'ASK_QUESTION', 9918), (9938, 0, 'ASK_QUESTION', 9918), (9939, 0, 'ASK_QUESTION', 9918),
    (9940, 0, 'ASK_QUESTION', 9918), (9941, 0, 'ASK_QUESTION', 9918), (9942, 0, 'ASK_QUESTION', 9918),
    (9943, 0, 'ASK_QUESTION', 9899), (9947, 0, 'ASK_QUESTION', 9899), (9944, 0, 'ASK_QUESTION', 9900),
    (9945, 0, 'ASK_QUESTION', 9903), (9946, 0, 'ASK_QUESTION', 9902),
    (9948, 0, 'ASK_QUESTION', 9904),
    (9950, 0, 'ASK_QUESTION', 9907), (9951, 0, 'ASK_QUESTION', 9906), (9952, 0, 'ASK_QUESTION', 9907),
    (9953, 0, 'ASK_QUESTION', 9907), (9954, 0, 'ASK_QUESTION', 9908), (9955, 0, 'ASK_QUESTION', 9909),
    (9957, 0, 'ASK_QUESTION', 9912), (9958, 0, 'ASK_QUESTION', 9911),
    (9959, 0, 'ASK_QUESTION', 9913), (9960, 0, 'ASK_QUESTION', 9914), (9962, 0, 'ASK_QUESTION', 9915),
    (9961, 0, 'ASK_QUESTION', 9916), (9963, 0, 'ASK_QUESTION', 9915), (9964, 0, 'ASK_QUESTION', 9917);
INSERT INTO dialog_answer_effects (answer_id, position, effect) VALUES
    (9949, 0, 'CLOSE'), (9956, 0, 'CLOSE'), (9965, 0, 'CLOSE');

-- On ne choisit qu'un fragment dont on a le Dofus, et qu'on n'a pas déjà ravivé.
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES
    (9930, 'PO=737&Qf!557'), (9931, 'PO=694&Qf!558'), (9932, 'PO=739&Qf!559'),
    (9933, 'PO=7754&Qf!560'), (9934, 'PO=7115&Qf!561'), (9935, 'PO=7114&Qf!562'),
    (9945, 'SF=13081|SF=13082|SF=13083|SF=13084|SF=13085|SF=13086'),
    (9957, 'SF=13093');

INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES
    (9929, 0, 'START_QUEST', 556, NULL),
    (9937, 0, 'START_QUEST', 557, NULL), (9938, 0, 'START_QUEST', 558, NULL), (9939, 0, 'START_QUEST', 559, NULL),
    (9940, 0, 'START_QUEST', 560, NULL), (9941, 0, 'START_QUEST', 561, NULL), (9942, 0, 'START_QUEST', 562, NULL),
    (9956, 0, 'COMPLETE_OBJECTIVE', NULL, 3996);

INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity) VALUES
    (9937, 0, 13081, 1), (9938, 0, 13082, 1), (9939, 0, 13083, 1), (9940, 0, 13084, 1), (9941, 0, 13085, 1),
    (9942, 0, 13086, 1), (9956, 0, 13093, 1);

INSERT INTO dialog_answer_services (answer_id, service) VALUES
    (9949, 'HAND_OVER_SOUL_VESSEL'), (9959, 'HAND_OVER_SOUL_VESSEL');

-- Un fragment (ou le bouclier) perdu en cours de quête se redemande, vide.
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id, step_id, expression) VALUES
    (1485, 0, 556, 'FINISHED', 9917, NULL, NULL),
    (1485, 1, 556, 'ONGOING', 9909, 1257, 'PO!13093'),
    (1485, 2, 556, 'ONGOING', 9910, 1257, NULL),
    (1485, 3, 556, 'ONGOING', 9905, 1250, 'Qf=557&Qf=558&Qf=559&Qf=560&Qf=561&Qf=562'),
    (1485, 4, 557, 'ONGOING', 9893, NULL, 'PO!13081'),
    (1485, 5, 558, 'ONGOING', 9894, NULL, 'PO!13082'),
    (1485, 6, 559, 'ONGOING', 9895, NULL, 'PO!13083'),
    (1485, 7, 560, 'ONGOING', 9896, NULL, 'PO!13084'),
    (1485, 8, 561, 'ONGOING', 9897, NULL, 'PO!13085'),
    (1485, 9, 562, 'ONGOING', 9898, NULL, 'PO!13086'),
    (1485, 10, 557, 'ONGOING', 9901, NULL, NULL),
    (1485, 11, 558, 'ONGOING', 9901, NULL, NULL),
    (1485, 12, 559, 'ONGOING', 9901, NULL, NULL),
    (1485, 13, 560, 'ONGOING', 9901, NULL, NULL),
    (1485, 14, 561, 'ONGOING', 9901, NULL, NULL),
    (1485, 15, 562, 'ONGOING', 9901, NULL, NULL),
    (1485, 16, 556, 'ONGOING', 9891, NULL, NULL);
