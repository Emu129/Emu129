-- Quêtes 1.29 importées (EMU129-6), générées par tools/generate_quest_migrations.py.
-- Noms, étapes, objectifs et récompenses : fichier lang du client (quests_fr) ; ordre des étapes,
-- étape de chaque objectif, réponses qui donnent une quête et accueils selon la quête : base publique
-- StarLoco. Ne pas modifier à la main : relancer le générateur.

-- 3 La discorde végétale
INSERT INTO quests (id, name) VALUES (3, 'La discorde végétale');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (2, 3, 0, 'L''arroseur arrosant ', 3000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2, 2, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (32, 2, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (177, 2, 2, 9, 449, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (3, 3, 1, 'L''epyss s''enlise', 6000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3, 3, 0, 3, 449, 306, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (4, 3, 2, 'Mais quel herbier !', 6500, 500);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (287, 4, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (178, 4, 1, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (286, 4, 2, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (179, 4, 3, 9, 449, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (5, 3, 3, 'L''aphone et la flore', 12500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (26, 5, 0, 1, 488, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (284, 5, 1, 5, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (288, 5, 2, 3, 449, 6864, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (32, 3, 4, 'Qui sème le vhan, récolte l''Artempeth', 15000, 2500);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (148, 32, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (315, 32, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (304, 32, 2, 6, NULL, NULL, 482, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (314, 32, 3, 9, 449, NULL, NULL, 1);

-- 4 La complainte du chacha
INSERT INTO quests (id, name) VALUES (4, 'La complainte du chacha');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (6, 4, 0, 'Du lailait pour un chacha', 1220, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (34, 6, 0, 3, 457, 6765, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (7, 4, 1, 'De la boubouffe', 1220, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (35, 7, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (8, 4, 2, 'Promenade chacrée', 1500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (36, 8, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (37, 8, 1, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (38, 8, 2, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (40, 8, 3, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (41, 8, 4, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (9, 4, 3, 'Chacha héros ?', 3060, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (39, 9, 0, 0, NULL, NULL, NULL, 1);

-- 5 De la difficulté à être Bijoutier
INSERT INTO quests (id, name) VALUES (5, 'De la difficulté à être Bijoutier');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (10, 5, 0, 'Une amulette velue ?', 1700, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (10, 0, 6773, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (42, 10, 0, 3, 462, 365, NULL, 10);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (11, 5, 1, 'Recyclage d''eau puante', 1700, 200);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (43, 11, 0, 3, 462, 385, NULL, 10);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (12, 5, 2, 'Un peu de piquant', 2600, 250);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (44, 12, 0, 3, 462, 377, NULL, 6);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (13, 5, 3, 'Anneau cédé', 11000, 1200);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (13, 0, 6793, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (45, 13, 0, 6, NULL, NULL, 47, 1);

-- 8 Du sang froid !
INSERT INTO quests (id, name) VALUES (8, 'Du sang froid !');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (21, 8, 0, 'Ca va saigner !', 600, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (48, 21, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (72, 21, 1, 1, 472, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (25, 8, 1, 'Ca sang le roussis !', 1200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (73, 25, 0, 1, 486, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (74, 25, 1, 6, NULL, NULL, 458, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (75, 25, 2, 3, 486, 6816, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (118, 25, 3, 3, 486, 6815, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (204, 25, 4, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (41, 8, 2, 'Stupides Enutrofs !', 1200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (76, 41, 0, 1, 481, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (176, 41, 1, 9, 472, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (285, 41, 2, 9, 472, NULL, NULL, 1);

-- 9 Grain de folie à Astrub
INSERT INTO quests (id, name) VALUES (9, 'Grain de folie à Astrub');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (23, 9, 0, 'L''appel du fou', 4000, 50);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (50, 23, 0, 3, 448, 151, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (27, 9, 1, 'Du pain sur la planche', 8000, 450);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (57, 27, 0, 3, 448, 6868, NULL, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (58, 27, 1, 3, 448, 468, NULL, 3);

-- 10 Problème de livraison
INSERT INTO quests (id, name) VALUES (10, 'Problème de livraison');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (26, 10, 0, 'Recherche Jambes rapides', 1000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (53, 26, 0, 3, 464, 6788, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (54, 26, 1, 3, 467, 6788, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (55, 26, 2, 3, 482, 6788, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (56, 26, 3, 3, 453, 6788, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (63, 26, 4, 1, 463, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (28, 10, 1, 'Un livreur dragueur', 2000, 500);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (59, 28, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (62, 28, 1, 1, 463, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (29, 10, 2, 'A la recherche du nouveau livreur', 2000, 250);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (60, 29, 0, 3, 463, 6787, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (267, 29, 1, 1, 463, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (30, 10, 3, 'Une derniere livraison', 5000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (61, 30, 0, 3, 477, 6788, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (64, 30, 1, 1, 463, NULL, NULL, 1);

-- 11 Pleur Nycheuz
INSERT INTO quests (id, name) VALUES (11, 'Pleur Nycheuz');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (31, 11, 0, 'Les bandits manchots', 2000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (71, 31, 0, 3, 451, 6852, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (192, 31, 1, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (33, 11, 1, 'Le bouquet de lin', 2000, 200);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (193, 33, 0, 3, 451, 421, NULL, 4);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (103, 11, 2, 'La maison de Nycheuz', 5750, 250);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (198, 103, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (316, 103, 1, 1, 451, NULL, NULL, 1);

-- 12 (next) Livraison de Pizaille
INSERT INTO quests (id, name) VALUES (12, '(next) Livraison de Pizaille');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (38, 12, 0, 'Livraison de Erty Trapchett', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (70, 38, 0, 3, 449, 6850, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (278, 38, 1, 9, 487, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (39, 12, 1, 'Livraison de Podbra Manchot', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (276, 39, 0, 3, 449, 6850, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (279, 39, 1, 9, 487, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (40, 12, 2, 'Livraison de la mine', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (277, 40, 0, 3, 449, 6850, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (280, 40, 1, 9, 487, NULL, NULL, 1);

-- 13 Un ours dans la bouftonerie
INSERT INTO quests (id, name) VALUES (13, 'Un ours dans la bouftonerie');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (34, 13, 0, 'La bête poilue', 750, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (65, 34, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (35, 13, 1, 'Compte rendu Osamodas', 3000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (66, 35, 0, 1, 468, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (36, 13, 2, 'Sur la piste de l''Ours', 3000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (67, 36, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (37, 13, 3, 'En garde Homme Ours ', 9000, 2500);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (68, 37, 0, 3, 497, 6862, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (69, 37, 1, 9, 468, NULL, NULL, 1);

-- 14 La dernière mode
INSERT INTO quests (id, name) VALUES (14, 'La dernière mode');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (52, 14, 0, 'Besoin de laine', 2500, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (52, 0, 6800, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (88, 52, 0, 3, 467, 881, NULL, 5);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (89, 52, 1, 3, 467, 885, NULL, 5);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (53, 14, 1, 'Doublure puante', 3500, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (53, 0, 6801, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (90, 53, 0, 3, 467, 384, NULL, 5);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (91, 53, 1, 3, 467, 6800, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (54, 14, 2, 'Tout ça pour un cache oreille !', 11000, 500);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (54, 0, 6802, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (92, 54, 0, 3, 467, 387, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (93, 54, 1, 3, 467, 388, NULL, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (95, 54, 2, 3, 467, 1690, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (96, 54, 3, 3, 467, 407, NULL, 2);

-- 15 Une taupe de trop dans mon Astrub
INSERT INTO quests (id, name) VALUES (15, 'Une taupe de trop dans mon Astrub');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (45, 15, 0, 'Besoin de main-d''oeuvre', 600, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (82, 45, 0, 1, 489, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (49, 15, 1, 'Besoin de renforts', 1200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (85, 49, 0, 1, 474, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (103, 49, 1, 1, 493, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (51, 15, 2, 'Besoin d''une pelle', 1200, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (51, 0, 6786, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (87, 51, 0, 9, 481, NULL, NULL, 1);

-- 16 Et une baguette de Dzibi, une !
INSERT INTO quests (id, name) VALUES (16, 'Et une baguette de Dzibi, une !');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (44, 16, 0, 'Fleur de Dzibi', 600, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (44, 0, 6798, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (78, 44, 0, 1, 492, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (46, 16, 1, 'Extrait de Dzibi', 1200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (79, 46, 0, 3, 486, 6798, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (47, 16, 2, 'Livraison express', 1200, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (47, 0, 6781, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (84, 47, 0, 3, 479, 6803, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (275, 47, 1, 3, 492, 6803, NULL, 1);

-- 19 (next) La Maison Fantome
INSERT INTO quests (id, name) VALUES (19, '(next) La Maison Fantome');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (56, 19, 0, 'Enquête sur une disparition... de Maison', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (97, 56, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (98, 56, 1, 3, 452, 6806, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (99, 56, 2, 3, 452, 6808, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (100, 56, 3, 3, 452, 6809, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (101, 56, 4, 3, 452, 6810, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (60, 19, 1, 'Bon sang, mais c''est bien sûr!', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (106, 60, 0, 3, 452, 6814, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (107, 60, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (108, 60, 2, 1, 452, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (109, 60, 3, 1, 453, NULL, NULL, 1);

-- 20 Epée : mode d'emploi
INSERT INTO quests (id, name) VALUES (20, 'Epée : mode d''emploi');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (67, 20, 0, 'Comment forger une épée'' pour les nuls', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (121, 67, 0, 1, 482, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (68, 20, 1, 'L''utilité d''une bonne poignée d''épée', 1200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (122, 68, 0, 1, 484, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (123, 68, 1, 9, 482, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (69, 20, 2, 'L''importance des finitions', 900, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (69, 0, 6780, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (124, 69, 0, 1, 494, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (76, 20, 3, 'La nécessité de savoir s''en servir', 900, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (137, 76, 0, 6, NULL, NULL, 52, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (139, 76, 1, 9, 494, NULL, NULL, 1);

-- 21 Forgée sur un pari. A l'Ecaflip simplement
INSERT INTO quests (id, name) VALUES (21, 'Forgée sur un pari. A l''Ecaflip simplement');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (61, 21, 0, 'Un métal douteux', 600, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (110, 61, 0, 3, 482, 6833, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (111, 61, 1, 3, 486, 6833, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (62, 21, 1, 'Affinement douteux', 1200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (112, 62, 0, 3, 486, 6836, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (113, 62, 1, 3, 482, 6835, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (63, 21, 2, '... doute !', 1200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (114, 63, 0, 3, 495, 6838, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (181, 63, 1, 3, 495, 6837, NULL, 1);

-- 24 Vol...Age ?
INSERT INTO quests (id, name) VALUES (24, 'Vol...Age ?');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (70, 24, 0, 'Echange metaria contre rendez-vous', 1500, 500);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (125, 70, 0, 1, 455, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (126, 70, 1, 3, 454, 6818, NULL, 2);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (71, 24, 1, 'A la recherche des petits cailloux', 1500, 250);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (127, 71, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (128, 71, 1, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (129, 71, 2, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (131, 71, 3, 9, 454, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (72, 24, 2, 'Voleur de coeur', 4000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (132, 72, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (259, 72, 1, 6, NULL, NULL, 470, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (150, 24, 3, 'La récompense', 5000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (150, 0, 1519, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (317, 150, 0, 9, 454, NULL, NULL, 1);

-- 25 Savoir de Crâ
INSERT INTO quests (id, name) VALUES (25, 'Savoir de Crâ');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (73, 25, 0, 'Cours Forest !', 600, 50);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (134, 73, 0, 1, 480, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (135, 73, 1, 6, NULL, NULL, 472, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (155, 73, 2, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (75, 25, 1, 'Arc-Crâ-Daba-Gras', 1200, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (75, 0, 6783, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (136, 75, 0, 1, 483, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (140, 75, 1, 1, 484, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (141, 75, 2, 1, 471, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (142, 75, 3, 3, 503, 6853, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (168, 75, 4, 9, 480, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (182, 75, 5, 9, 503, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (246, 75, 6, 9, 483, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (249, 75, 7, 3, 483, 384, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (250, 75, 8, 3, 483, 88, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (281, 75, 9, 9, 480, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (78, 25, 2, 'Crâtastrophe', 1200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (143, 78, 0, 3, 486, 6783, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (144, 78, 1, 1, 483, NULL, NULL, 1);

-- 26 Manuscrit de Terra Cogita
INSERT INTO quests (id, name) VALUES (26, 'Manuscrit de Terra Cogita');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (74, 26, 0, 'Le sous-sol de la Bibliothèque', 2500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (133, 74, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (330, 74, 1, 1, 447, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (80, 26, 1, 'Souterrain ténébreux', 2500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (146, 80, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (331, 80, 1, 1, 447, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (81, 26, 2, 'Souterrain mystérieux', 2500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (147, 81, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (332, 81, 1, 1, 447, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (163, 26, 3, 'Souterrain impénétrable', 2500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (333, 163, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (334, 163, 1, 1, 447, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (164, 26, 4, 'Souterrain hasardeux', 2500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (335, 164, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (336, 164, 1, 1, 447, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (211, 26, 5, 'Souterrain rigoureux', 5000, 1000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (446, 211, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (447, 211, 1, 1, 447, NULL, NULL, 1);

-- 28 Le monocle de Wally
INSERT INTO quests (id, name) VALUES (28, 'Le monocle de Wally');

-- 29 Retrouver Padgref Demoël
INSERT INTO quests (id, name) VALUES (29, 'Retrouver Padgref Demoël');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (121, 29, 0, 'Trouver et escorter le hors-la-loi', 0, 84500);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (215, 121, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (216, 121, 1, 10, NULL, NULL, NULL, 1);

-- 30 Retrouver Frakacia Leukocytine
INSERT INTO quests (id, name) VALUES (30, 'Retrouver Frakacia Leukocytine');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (119, 30, 0, 'Trouver la hors-la-loi', 0, 2000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (213, 119, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (214, 119, 1, 10, NULL, NULL, NULL, 1);

-- 31 Retrouver Nervoes Brakdoun
INSERT INTO quests (id, name) VALUES (31, 'Retrouver Nervoes Brakdoun');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (116, 31, 0, 'Trouver le hors-la-loi', 0, 12005);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (211, 116, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (212, 116, 1, 10, NULL, NULL, NULL, 1);

-- 32 Retrouver Qil Bil
INSERT INTO quests (id, name) VALUES (32, 'Retrouver Qil Bil');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (115, 32, 0, 'Trouver le hors-la-loi', 0, 19200);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (310, 115, 0, 6, NULL, NULL, 481, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (312, 115, 1, 10, NULL, NULL, NULL, 1);

-- 33 Retrouver Brumen Tinctorias
INSERT INTO quests (id, name) VALUES (33, 'Retrouver Brumen Tinctorias');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (113, 33, 0, 'Trouver le hors-la-loi', 0, 33600);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (209, 113, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (210, 113, 1, 10, NULL, NULL, NULL, 1);

-- 34 Retrouver Fouduglen L'écureuil
INSERT INTO quests (id, name) VALUES (34, 'Retrouver Fouduglen L''écureuil');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (111, 34, 0, 'Trouver le hors-la-loi', 0, 245);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (207, 111, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (208, 111, 1, 10, NULL, NULL, NULL, 1);

-- 35 Retrouver Ogivol Scalarcin
INSERT INTO quests (id, name) VALUES (35, 'Retrouver Ogivol Scalarcin');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (109, 35, 0, 'Trouver le hors-la-loi', 0, 32000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (313, 109, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (205, 109, 1, 10, NULL, NULL, NULL, 1);

-- 36 Bière en danger
INSERT INTO quests (id, name) VALUES (36, 'Bière en danger');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (87, 36, 0, 'Escorte de Mélange', 2000, 500);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (164, 87, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (166, 87, 1, 1, 490, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (88, 36, 1, 'Une fin pour l''oppression ?', 4000, 3000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (165, 88, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (167, 88, 1, 1, 464, NULL, NULL, 1);

-- 37 Futuramakna
INSERT INTO quests (id, name) VALUES (37, 'Futuramakna');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (90, 37, 0, 'Kit de vision', 600, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (169, 90, 0, 1, 486, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (170, 90, 1, 1, 487, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (171, 90, 2, 1, 484, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (172, 90, 3, 9, 473, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (91, 37, 1, 'Le futur c''est l''aventure !', 1200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (175, 91, 0, 6, NULL, NULL, 31, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (92, 37, 2, 'L''avenir ça fait pas rire !', 1200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (180, 92, 0, 9, 473, NULL, NULL, 1);

-- 38 Les Enutrofs sont nos amis, il faut...
INSERT INTO quests (id, name) VALUES (38, 'Les Enutrofs sont nos amis, il faut...');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (93, 38, 0, 'Suborhube...', 1200, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (93, 0, 6849, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (183, 93, 0, 1, 479, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (94, 38, 1, 'Livraison', 1800, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (94, 0, 6785, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (184, 94, 0, 3, 485, 6849, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (185, 94, 1, 1, 497, NULL, NULL, 1);

-- 39 Initiation à la nature... des Sadidas.
INSERT INTO quests (id, name) VALUES (39, 'Initiation à la nature... des Sadidas.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (102, 39, 0, 'Bois d''Arash', 1200, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (102, 0, 6853, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (194, 102, 0, 1, 484, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (195, 102, 1, 1, 485, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (104, 39, 1, 'Rituel', 1800, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (104, 0, 6782, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (196, 104, 0, 1, 496, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (197, 104, 1, 3, 492, 6853, NULL, 1);

-- 40 Le Donjon de la reflexion
INSERT INTO quests (id, name) VALUES (40, 'Le Donjon de la reflexion');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (106, 40, 0, 'Première salle', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (200, 106, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (202, 106, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (107, 40, 1, 'Deuxième Salle', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (201, 107, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (203, 107, 1, 0, NULL, NULL, NULL, 1);

-- 42 Fecaffe à mon troupeau
INSERT INTO quests (id, name) VALUES (42, 'Fecaffe à mon troupeau');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (118, 42, 0, 'On a faim !', 600, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (217, 118, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (253, 118, 1, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (268, 118, 2, 3, 532, 6857, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (269, 118, 3, 3, 530, 6857, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (270, 118, 4, 3, 533, 6857, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (271, 118, 5, 3, 531, 6857, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (272, 118, 6, 3, 529, 6857, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (127, 42, 1, 'Boudin Bouilli de Bouftou', 1200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (227, 127, 0, 9, 471, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (254, 127, 1, 3, 471, 1736, NULL, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (255, 127, 2, 1, 472, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (256, 127, 3, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (258, 127, 4, 3, 471, 2041, NULL, 4);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (132, 42, 2, 'Bats toi si t''es une Feca', 1200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (260, 132, 0, 9, 471, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (261, 132, 1, 9, 471, NULL, NULL, 1);

-- 43 Chasse à l'écureuil
INSERT INTO quests (id, name) VALUES (43, 'Chasse à l''écureuil');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (131, 43, 0, 'Tac Tic !', 2500, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (301, 131, 0, 6, NULL, NULL, 469, 3);

-- 44 Ne pas vendre la mèche avant de l'avoir tuée
INSERT INTO quests (id, name) VALUES (44, 'Ne pas vendre la mèche avant de l''avoir tuée');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (133, 44, 0, 'Une belle paire...', 2000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (302, 133, 0, 1, 482, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (303, 133, 1, 3, 482, 312, NULL, 3);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (145, 44, 1, '... de ciseaux', 1750, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (262, 145, 0, 3, 470, 6859, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (134, 44, 2, 'Des cheveux... toujours des cheveux...', 3000, 150);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (263, 134, 0, 0, NULL, NULL, NULL, 1);

-- 47 Sandwich d'Araknée
INSERT INTO quests (id, name) VALUES (47, 'Sandwich d''Araknée');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (139, 47, 0, 'Le début de la fortune', 1000, 400);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (282, 139, 0, 3, 543, 365, NULL, 10);

-- 48 Tofu sous microscope
INSERT INTO quests (id, name) VALUES (48, 'Tofu sous microscope');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (140, 48, 0, 'Plumes malades', 1000, 50);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (283, 140, 0, 3, 543, 301, NULL, 10);

-- 49 Plus de Nageant-infecte-cieux !
INSERT INTO quests (id, name) VALUES (49, 'Plus de Nageant-infecte-cieux !');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (141, 49, 0, 'Les oeufs peuvent-ils nager ?', 2500, 375);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (289, 141, 0, 3, 543, 367, NULL, 10);

-- 50 Flêches Cra-rakneene
INSERT INTO quests (id, name) VALUES (50, 'Flêches Cra-rakneene');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (142, 50, 0, 'Encore de la collecte...', 750, 75);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (290, 142, 0, 3, 543, 365, NULL, 10);

-- 51 Dératisation !
INSERT INTO quests (id, name) VALUES (51, 'Dératisation !');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (143, 51, 0, 'Chasse sauvage', 5000, 750);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (291, 143, 0, 6, NULL, NULL, 475, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (293, 143, 1, 6, NULL, NULL, 475, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (294, 143, 2, 6, NULL, NULL, 475, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (295, 143, 3, 6, NULL, NULL, 475, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (296, 143, 4, 6, NULL, NULL, 475, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (297, 143, 5, 6, NULL, NULL, 475, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (298, 143, 6, 6, NULL, NULL, 475, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (299, 143, 7, 6, NULL, NULL, 475, 3);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (300, 143, 8, 9, 543, NULL, NULL, 1);

-- 52 Aiguilles de rats...
INSERT INTO quests (id, name) VALUES (52, 'Aiguilles de rats...');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (144, 52, 0, '... ou crocs de Xelors.', 3000, 500);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (292, 144, 0, 3, 543, 2322, NULL, 10);

-- 53 Pauvre Kwikwi
INSERT INTO quests (id, name) VALUES (53, 'Pauvre Kwikwi');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (147, 53, 0, 'La cave infestée', 10, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (307, 147, 0, 6, NULL, NULL, 480, 8);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (148, 53, 1, 'Récompense méritée', 40, 30);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (308, 148, 0, 9, 477, NULL, NULL, 1);

-- 55 Entraînement avec Tarche
INSERT INTO quests (id, name) VALUES (55, 'Entraînement avec Tarche');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (679, 55, 0, 'Battre le milicien.', 50, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1480, 679, 0, 0, NULL, NULL, NULL, 1);

-- 56 La tenancière Dame Cloude
INSERT INTO quests (id, name) VALUES (56, 'La tenancière Dame Cloude');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (680, 56, 0, 'Interroger la Dame.', 125, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1481, 680, 0, 1, 185, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1482, 680, 1, 2, 180, 1727, NULL, 1);

-- 57 Du pain pour les braves
INSERT INTO quests (id, name) VALUES (57, 'Du pain pour les braves');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (681, 57, 0, 'Donner des pains.', 250, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1483, 681, 0, 0, NULL, NULL, NULL, 1);

-- 58 Ned le dentiste
INSERT INTO quests (id, name) VALUES (58, 'Ned le dentiste');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (682, 58, 0, 'Les dents de Bouftou.', 500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1484, 682, 0, 0, NULL, NULL, NULL, 1);

-- 59 Entraînement avec Torche
INSERT INTO quests (id, name) VALUES (59, 'Entraînement avec Torche');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (683, 59, 0, 'Une tatanne pour le frérot.', 1000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1485, 683, 0, 0, NULL, NULL, NULL, 1);

-- 61 On a volé le collier de la fille du maire
INSERT INTO quests (id, name) VALUES (61, 'On a volé le collier de la fille du maire');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (685, 61, 0, 'Retrouver le Corbac.', 2000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1488, 685, 0, 0, NULL, NULL, NULL, 1);

-- 62 Pas de fainéants dans les rangs !
INSERT INTO quests (id, name) VALUES (62, 'Pas de fainéants dans les rangs !');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (686, 62, 0, 'Traquer les buveurs.', 2500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1489, 686, 0, 0, NULL, NULL, NULL, 1);

-- 63 Première visite à Brâkmar
INSERT INTO quests (id, name) VALUES (63, 'Première visite à Brâkmar');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (687, 63, 0, 'Trouver la faille.', 3000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1490, 687, 0, 0, NULL, NULL, NULL, 1);

-- 64 Un sanglier un peu trop agressif...
INSERT INTO quests (id, name) VALUES (64, 'Un sanglier un peu trop agressif...');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (688, 64, 0, 'Chasse au sanglier.', 3500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1491, 688, 0, 0, NULL, NULL, NULL, 1);

-- 65 Du repos mais pas trop...
INSERT INTO quests (id, name) VALUES (65, 'Du repos mais pas trop...');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (689, 65, 0, 'Entraînement au bâton.', 4000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1492, 689, 0, 0, NULL, NULL, NULL, 1);

-- 66 Recouvrement de dette à la Tabasse
INSERT INTO quests (id, name) VALUES (66, 'Recouvrement de dette à la Tabasse');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (690, 66, 0, 'Tabasser le mauvais payeur.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1493, 690, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (691, 66, 1, 'La réparation du katana.', 4600, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1494, 691, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1595, 691, 1, 1, 180, NULL, NULL, 1);

-- 67 Pot l'agent double
INSERT INTO quests (id, name) VALUES (67, 'Pot l''agent double');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (692, 67, 0, 'Communiquer avec l''espion.', 5200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1495, 692, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1496, 692, 1, 0, NULL, NULL, NULL, 1);

-- 68 De la poudre aux yeux de Brâkmar
INSERT INTO quests (id, name) VALUES (68, 'De la poudre aux yeux de Brâkmar');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (693, 68, 0, 'Apporter la poudre.', 5800, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1497, 693, 0, 0, NULL, NULL, NULL, 1);

-- 69 Une brèche à Bonta
INSERT INTO quests (id, name) VALUES (69, 'Une brèche à Bonta');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (694, 69, 0, 'Colmater la brèche.', 6400, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1498, 694, 0, 0, NULL, NULL, NULL, 1);

-- 70 Quatre caisses à pied, ça use...
INSERT INTO quests (id, name) VALUES (70, 'Quatre caisses à pied, ça use...');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (695, 70, 0, 'Transport de caisses.', 7000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1499, 695, 0, 0, NULL, NULL, NULL, 1);

-- 71 L'élite squelettique
INSERT INTO quests (id, name) VALUES (71, 'L''élite squelettique');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (696, 71, 0, 'Collection de casques.', 7600, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1500, 696, 0, 0, NULL, NULL, NULL, 1);

-- 72 La foire du Trool suspectée
INSERT INTO quests (id, name) VALUES (72, 'La foire du Trool suspectée');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (697, 72, 0, 'Enquête sur la foire.', 8200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1501, 697, 0, 1, 233, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1502, 697, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1503, 697, 2, 0, NULL, NULL, NULL, 1);

-- 73 Le Tabi d'Amayiro
INSERT INTO quests (id, name) VALUES (73, 'Le Tabi d''Amayiro');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (698, 73, 0, 'De la bouillie pour le Tabi.', 8800, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1504, 698, 0, 0, NULL, NULL, NULL, 1);

-- 74 Le fantôme de Tsog
INSERT INTO quests (id, name) VALUES (74, 'Le fantôme de Tsog');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (699, 74, 0, 'Les informations du capitaine.', 9400, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1505, 699, 0, 0, NULL, NULL, NULL, 1);

-- 75 Des anneaux sur le bout des doigts
INSERT INTO quests (id, name) VALUES (75, 'Des anneaux sur le bout des doigts');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (700, 75, 0, 'De l''agilité pour Amayiro.', 10000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1506, 700, 0, 0, NULL, NULL, NULL, 1);

-- 76 La fureur du Holbaïd
INSERT INTO quests (id, name) VALUES (76, 'La fureur du Holbaïd');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (701, 76, 0, 'L''invocation inconnue.', 10700, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1507, 701, 0, 1, 42, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1508, 701, 1, 0, NULL, NULL, NULL, 1);

-- 77 Des capes Bontariennes
INSERT INTO quests (id, name) VALUES (77, 'Des capes Bontariennes');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (702, 77, 0, 'Amener les capes.', 11400, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1509, 702, 0, 0, NULL, NULL, NULL, 1);

-- 78 Corvée de patate
INSERT INTO quests (id, name) VALUES (78, 'Corvée de patate');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (703, 78, 0, 'Patate chaude.', 12100, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1510, 703, 0, 0, NULL, NULL, NULL, 1);

-- 79 Lyeno, Abraknyde malgré lui
INSERT INTO quests (id, name) VALUES (79, 'Lyeno, Abraknyde malgré lui');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (704, 79, 0, 'A la rescousse de Lyeno.', 12800, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1511, 704, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1512, 704, 1, 0, NULL, NULL, NULL, 1);

-- 80 Au service de Danathor
INSERT INTO quests (id, name) VALUES (80, 'Au service de Danathor');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (705, 80, 0, '21 heures.', 13500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1513, 705, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1517, 705, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1727, 705, 2, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (707, 80, 1, 'Assassinat refusé.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1515, 707, 0, 1, 180, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (708, 80, 2, 'De la viande pour le cuisinier.', 13500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1516, 708, 0, 0, NULL, NULL, NULL, 1);

-- 81 Amayiro à l'ombre du Champo
INSERT INTO quests (id, name) VALUES (81, 'Amayiro à l''ombre du Champo');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (709, 81, 0, 'Un champo pour Amayiro.', 14200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1518, 709, 0, 0, NULL, NULL, NULL, 1);

-- 82 Le décès de Rimaraf
INSERT INTO quests (id, name) VALUES (82, 'Le décès de Rimaraf');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (710, 82, 0, 'Trouver le coupable.', 14900, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1519, 710, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (711, 82, 1, 'Fausses preuves.', 14900, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1520, 711, 0, 0, NULL, NULL, NULL, 1);

-- 83 Poison de scorbute pour la prison
INSERT INTO quests (id, name) VALUES (83, 'Poison de scorbute pour la prison');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (712, 83, 0, 'Amener le venin.', 15600, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1521, 712, 0, 0, NULL, NULL, NULL, 1);

-- 84 Dike Tarak, la menace
INSERT INTO quests (id, name) VALUES (84, 'Dike Tarak, la menace');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (713, 84, 0, 'Combat... pour rire.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1522, 713, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (714, 84, 1, 'Combat... pour rire ?', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1523, 714, 0, 0, NULL, NULL, NULL, 1);

-- 85 Des combats pas très légaux...
INSERT INTO quests (id, name) VALUES (85, 'Des combats pas très légaux...');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (715, 85, 0, 'Activités illicites.', 17000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1524, 715, 0, 0, NULL, NULL, NULL, 1);

-- 86 Mission de reconnaissance au cimetière
INSERT INTO quests (id, name) VALUES (86, 'Mission de reconnaissance au cimetière');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (716, 86, 0, 'Trouver une faille.', 19000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1525, 716, 0, 0, NULL, NULL, NULL, 1);

-- 87 Extension du bâtiment de la milice
INSERT INTO quests (id, name) VALUES (87, 'Extension du bâtiment de la milice');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (717, 87, 0, 'Travail au choix.', 21000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1526, 717, 0, 0, NULL, NULL, NULL, 1);

-- 89 Danathor a-t-il tort ?
INSERT INTO quests (id, name) VALUES (89, 'Danathor a-t-il tort ?');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (720, 89, 0, 'Le tabi de Grace.', 25000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1533, 720, 0, 1, 217, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1534, 720, 1, 0, NULL, NULL, NULL, 1);

-- 90 Dix badges pour la bonne cause
INSERT INTO quests (id, name) VALUES (90, 'Dix badges pour la bonne cause');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (721, 90, 0, 'Raid chez Brâkmar.', 28000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1535, 721, 0, 0, NULL, NULL, NULL, 1);

-- 91 Leçon de cuisine
INSERT INTO quests (id, name) VALUES (91, 'Leçon de cuisine');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (722, 91, 0, 'Une autre demande du cuistot.', 31000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1536, 722, 0, 1, 319, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1537, 722, 1, 0, NULL, NULL, NULL, 1);

-- 92 Ras le bol de Lenglad
INSERT INTO quests (id, name) VALUES (92, 'Ras le bol de Lenglad');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (723, 92, 0, 'Une leçon à donner.', 34000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1538, 723, 0, 0, NULL, NULL, NULL, 1);

-- 93 Dapyus n'est pas doué
INSERT INTO quests (id, name) VALUES (93, 'Dapyus n''est pas doué');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (724, 93, 0, 'Dans les geôles de Brâkmar.', 37000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1539, 724, 0, 0, NULL, NULL, NULL, 1);

-- 94 Les rats d'Hyoactif
INSERT INTO quests (id, name) VALUES (94, 'Les rats d''Hyoactif');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (725, 94, 0, 'Le sang des rats.', 40000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1540, 725, 0, 0, NULL, NULL, NULL, 1);

-- 95 Pandala : une île pas comme les autres
INSERT INTO quests (id, name) VALUES (95, 'Pandala : une île pas comme les autres');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (153, 95, 0, 'Y''a du soleil à Pandala !', 1000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (320, 153, 0, 1, 622, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (154, 95, 1, 'Pandrista à gogo !', 1000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (321, 154, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (155, 95, 2, 'Ma première Shaman Party', 4700, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (322, 155, 0, 1, 623, NULL, NULL, 1);

-- 96 Plongée sous-marine
INSERT INTO quests (id, name) VALUES (96, 'Plongée sous-marine');

-- 97 Pandala : Sa Déesse...
INSERT INTO quests (id, name) VALUES (97, 'Pandala : Sa Déesse...');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (156, 97, 0, 'Le Grandapan : Un pandawa sympa', 500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (323, 156, 0, 3, 632, 7044, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (157, 97, 1, 'La statue de la déesse', 750, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (324, 157, 0, 1, 632, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (325, 157, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (410, 157, 2, 1, 630, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (158, 97, 2, 'Libations pour la déesse', 750, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (326, 158, 0, 3, 630, 7055, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (327, 158, 1, 1, 631, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (349, 158, 2, 1, 630, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (159, 97, 3, 'Le sage Lenald', 1000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (348, 159, 0, 1, 633, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (160, 97, 4, 'Un tiens vaut mieux que deux tu boiras', 9000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (370, 160, 0, 3, 634, 7060, NULL, 1);

-- 100 Pandala, son air pur...
INSERT INTO quests (id, name) VALUES (100, 'Pandala, son air pur...');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (169, 100, 0, 'Zero Dofus', 2000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (355, 169, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (356, 169, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (171, 100, 1, 'S''évader c''est la santé', 10000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (357, 171, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (361, 171, 1, 1, 633, NULL, NULL, 1);

-- 102 Pandawa et fier de l'être
INSERT INTO quests (id, name) VALUES (102, 'Pandawa et fier de l''être');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (177, 102, 0, 'A la santé de la déesse !', 500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (371, 177, 0, 1, 631, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (179, 102, 1, 'Shaman connexion', 3000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (403, 179, 0, 1, 630, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (404, 179, 1, 1, 623, NULL, NULL, 1);

-- 104 Disciple Pandawushuka
INSERT INTO quests (id, name) VALUES (104, 'Disciple Pandawushuka');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (187, 104, 0, 'Début entrainement', 0, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (187, 0, 7313, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (382, 187, 0, 1, 623, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (383, 187, 1, 1, 664, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (180, 104, 1, 'Passage de grade Ikwa', 5000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (381, 180, 0, 6, NULL, NULL, 506, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (181, 104, 2, 'Passage de grade Nikwa', 10000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (380, 181, 0, 1, 664, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (182, 104, 3, 'Passage de grade Sankwa', 15000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (379, 182, 0, 6, NULL, NULL, 567, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (183, 104, 4, 'Passage de grade Yonkwa', 20000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (378, 183, 0, 1, 664, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (184, 104, 5, 'Passage de grade Gokwa', 30000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (376, 184, 0, 11, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (377, 184, 1, 1, 664, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (185, 104, 6, 'Passage de grade Rokwa', 30000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (372, 185, 0, 11, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (374, 185, 1, 1, 664, NULL, NULL, 1);

-- 105 Pratiquant Pandawushuka
INSERT INTO quests (id, name) VALUES (105, 'Pratiquant Pandawushuka');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (186, 105, 0, 'Shodanwa', 30000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (417, 186, 0, 1, 664, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (445, 186, 1, 11, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (189, 105, 1, 'Nidanwa', 40000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (418, 189, 0, 1, 664, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (190, 105, 2, 'Sandanwa', 50000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (419, 190, 0, 1, 664, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (191, 105, 3, 'Yondanwa', 60000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (420, 191, 0, 1, 664, NULL, NULL, 1);

-- 106 Legende Lenalde
INSERT INTO quests (id, name) VALUES (106, 'Legende Lenalde');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (175, 106, 0, 'Legende Lenalde', 7500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (362, 175, 0, 1, 134, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (363, 175, 1, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (364, 175, 2, 1, 640, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (402, 175, 3, 1, 668, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (188, 106, 1, 'Dans le temple de votre dieu', 7500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (386, 188, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (387, 188, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (388, 188, 2, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (389, 188, 3, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (390, 188, 4, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (391, 188, 5, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (392, 188, 6, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (393, 188, 7, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (394, 188, 8, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (395, 188, 9, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (396, 188, 10, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (397, 188, 11, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (398, 188, 12, 6, NULL, NULL, 505, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (399, 188, 13, 1, 447, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (400, 188, 14, 1, 88, NULL, NULL, 1);

-- 112 Apprentissage : Surineur
INSERT INTO quests (id, name) VALUES (112, 'Apprentissage : Surineur');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (200, 112, 0, 'Brâkmariens bras cassés.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (416, 200, 0, 1, 1042, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1628, 200, 1, 1, 310, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2949, 200, 2, 1, 1042, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2950, 200, 3, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2951, 200, 4, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2952, 200, 5, 12, 558, NULL, 799, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (782, 112, 1, 'Agriculture à haut risque.', 50000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1629, 782, 0, 3, 310, 2150, NULL, 20);

-- 113 Apprentissage : Espion Sombre
INSERT INTO quests (id, name) VALUES (113, 'Apprentissage : Espion Sombre');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (198, 113, 0, 'Inquiétudes brâkmariennes.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (414, 198, 0, 1, 188, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1630, 198, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1631, 198, 2, 1, 683, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1680, 198, 3, 3, 683, 1461, NULL, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2953, 198, 4, 3, 683, 1687, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (783, 113, 1, 'Intoxication alimentaire.', 50000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1632, 783, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1633, 783, 1, 1, 683, NULL, NULL, 1);

-- 115 Retrouver Rok Gnorok
INSERT INTO quests (id, name) VALUES (115, 'Retrouver Rok Gnorok');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (201, 115, 0, 'Trouver le hors-la-loi', 0, 6250);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (421, 201, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (422, 201, 1, 10, NULL, NULL, NULL, 1);

-- 116 Retrouver Musha l'Oni
INSERT INTO quests (id, name) VALUES (116, 'Retrouver Musha l''Oni');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (202, 116, 0, 'Trouver le hors-la-loi', 0, 64000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (423, 202, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (424, 202, 1, 10, NULL, NULL, NULL, 1);

-- 117 Retrouver Marzwel le Gobelin
INSERT INTO quests (id, name) VALUES (117, 'Retrouver Marzwel le Gobelin');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (203, 117, 0, 'Trouver le hors-la-loi', 0, 25000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (425, 203, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (426, 203, 1, 10, NULL, NULL, NULL, 1);

-- 118 Retrouver Zatoïshwan
INSERT INTO quests (id, name) VALUES (118, 'Retrouver Zatoïshwan');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (204, 118, 0, 'Trouver le hors-la-loi', 0, 112500);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (428, 204, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (429, 204, 1, 10, NULL, NULL, NULL, 1);

-- 119 Aermyne 'Braco' Scalptaras
INSERT INTO quests (id, name) VALUES (119, 'Aermyne ''Braco'' Scalptaras');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (206, 119, 0, 'Trouver la hors-la-loi', 0, 16000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (431, 206, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (432, 206, 1, 10, NULL, NULL, NULL, 1);

-- 120 Apprentissage : Chevalier de l'Espoir
INSERT INTO quests (id, name) VALUES (120, 'Apprentissage : Chevalier de l''Espoir');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (784, 120, 0, 'A coeur vaillant, rien d''impossible.', 200000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1654, 784, 0, 1, 41, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1655, 784, 1, 3, 41, 745, NULL, 5);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1656, 784, 2, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1657, 784, 3, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1658, 784, 4, 10, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2962, 784, 5, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2963, 784, 6, 10, NULL, NULL, NULL, 1);

-- 121 Apprentissage : Adepte des Ecrits
INSERT INTO quests (id, name) VALUES (121, 'Apprentissage : Adepte des Ecrits');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (785, 121, 0, 'Interro surprise.', 200000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1659, 785, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1660, 785, 1, 1, 680, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1661, 785, 2, 1, 1045, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1662, 785, 3, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1663, 785, 4, 1, 680, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2954, 785, 5, 1, 680, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2955, 785, 6, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2956, 785, 7, 0, NULL, NULL, NULL, 1);

-- 122 Apprentissage : Chasseur de Renégats
INSERT INTO quests (id, name) VALUES (122, 'Apprentissage : Chasseur de Renégats');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (786, 122, 0, 'La chasse aux renégats est ouverte.', 200000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1667, 786, 0, 1, 255, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1668, 786, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1669, 786, 2, 6, NULL, NULL, 1233, 3);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1670, 786, 3, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1671, 786, 4, 6, NULL, NULL, 1233, 3);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1672, 786, 5, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1673, 786, 6, 6, NULL, NULL, 2670, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2967, 786, 7, 3, 679, 9539, NULL, 1);

-- 123 Apprentissage : Chevalier du Désespoir
INSERT INTO quests (id, name) VALUES (123, 'Apprentissage : Chevalier du Désespoir');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (210, 123, 0, 'A coeur saignant, rien d''impossible.', 200000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (435, 210, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (436, 210, 1, 1, 310, NULL, NULL, 1);

-- 125 Apprentissage : Chasseur d'Âmes
INSERT INTO quests (id, name) VALUES (125, 'Apprentissage : Chasseur d''Âmes');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (208, 125, 0, 'Le pont vers Terra Tibya.', 200000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (433, 208, 0, 3, 41, 745, NULL, 5);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1674, 208, 1, 3, 41, 2252, NULL, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1675, 208, 2, 3, 41, 397, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1676, 208, 3, 1, 683, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1677, 208, 4, 1, 684, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1678, 208, 5, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1679, 208, 6, 1, 683, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2957, 208, 7, 3, 684, 7334, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2958, 208, 8, 3, 684, 2455, NULL, 4);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2959, 208, 9, 3, 684, 7537, NULL, 4);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2960, 208, 10, 3, 684, 2331, NULL, 4);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2961, 208, 11, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2972, 208, 12, 0, NULL, NULL, NULL, 1);

-- 126 L'arche de Nowa
INSERT INTO quests (id, name) VALUES (126, 'L''arche de Nowa');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (212, 126, 0, 'Des oeufs de Tofu pour Nowa', 1000, 5);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (448, 212, 0, 3, 725, 367, NULL, 2);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (213, 126, 1, 'Parler au Mage Ax', 1000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (449, 213, 0, 1, 726, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (214, 126, 2, 'Parler à Badufron, Chef Mercenaire d''Astrub', 1000, 45);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (214, 0, 7929, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (450, 214, 0, 1, 727, NULL, NULL, 1);

-- 127 Le livre d'Acidrik Fenlapanse
INSERT INTO quests (id, name) VALUES (127, 'Le livre d''Acidrik Fenlapanse');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (215, 127, 0, 'Apporter une bière à Acidrik', 500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (451, 215, 0, 3, 729, 6857, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (216, 127, 1, 'Obtenir le faux livre d''Acidrik', 1000, 200);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (452, 216, 0, 3, 729, 7931, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (217, 127, 2, 'Rapporter une plume de Piou violet à Acidrik', 1500, 100);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (217, 0, 7930, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (453, 217, 0, 3, 729, 6898, NULL, 1);

-- 128 Le prêtre et la tête de Menalt
INSERT INTO quests (id, name) VALUES (128, 'Le prêtre et la tête de Menalt');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (218, 128, 0, 'Découvrir la statue du dieu Xélor ', 500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (454, 218, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (234, 128, 1, 'Symbole et symbolisme', 1000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (484, 234, 0, 1, 732, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (219, 128, 2, 'Se rendre là où l''Infini et le Néant se rejoignent', 1500, 50);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (219, 0, 7934, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (455, 219, 0, 1, 733, NULL, NULL, 1);

-- 130 Les prisonniers d'Astrub
INSERT INTO quests (id, name) VALUES (130, 'Les prisonniers d''Astrub');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (221, 130, 0, 'Un coup d''oeil aux forçats', 1000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (221, 0, 133, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (468, 221, 0, 6, NULL, NULL, 776, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (233, 130, 1, 'Un coup d''pompe aux forçats', 1000, 50);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (485, 233, 0, 1, 736, NULL, NULL, 1);

-- 131 Visite guidée au château d'Allister
INSERT INTO quests (id, name) VALUES (131, 'Visite guidée au château d''Allister');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (222, 131, 0, 'Visite du château d''Allister', 7000, 50);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (459, 222, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (460, 222, 1, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (462, 222, 2, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (463, 222, 3, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (464, 222, 4, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (465, 222, 5, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (466, 222, 6, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (467, 222, 7, 1, 747, NULL, NULL, 1);

-- 132 Gros oeuvres au château d'Allister
INSERT INTO quests (id, name) VALUES (132, 'Gros oeuvres au château d''Allister');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (224, 132, 0, 'Des planches pour la charpente', 3000, 876);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (469, 224, 0, 3, 739, 459, NULL, 6);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (225, 132, 1, 'Des cailloux pour boucher les trous', 3500, 1022);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (470, 225, 0, 3, 739, 448, NULL, 6);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (226, 132, 2, 'Du blé pour les ouvriers', 3500, 599);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (471, 226, 0, 3, 739, 289, NULL, 12);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (227, 132, 3, 'De la chair de larve', 10000, 1012);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (472, 227, 0, 3, 739, 1898, NULL, 10);

-- 134 Les Dents de la Mère Verumacha
INSERT INTO quests (id, name) VALUES (134, 'Les Dents de la Mère Verumacha');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (235, 134, 0, 'Le sillage', 2100, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (488, 235, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (489, 235, 1, 9, 743, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (236, 134, 1, 'Le vrai requin', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (491, 236, 0, 1, 745, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (237, 134, 2, 'Les dents longues de la corruption', 10500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (492, 237, 0, 9, 743, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (493, 237, 1, 9, 745, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (494, 237, 2, 9, 743, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (238, 134, 3, 'Dents de lait', 12600, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (238, 0, 992, 8);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (238, 1, 989, 8);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (238, 2, 991, 4);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (495, 238, 0, 3, 743, 2266, NULL, 6);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (239, 134, 4, 'Le sourire du requin', 4800, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (496, 239, 0, 9, 745, NULL, NULL, 1);

-- 136 Comment mettre un requin en bière
INSERT INTO quests (id, name) VALUES (136, 'Comment mettre un requin en bière');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (245, 136, 0, 'Un peu de bière', 1000, 30);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (515, 245, 0, 3, 744, 351, NULL, 3);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (243, 136, 1, 'Brasser la mousse', 7000, 30);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (509, 243, 0, 3, 744, 1895, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (510, 243, 1, 3, 744, 2044, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (511, 243, 2, 3, 744, 2086, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (512, 243, 3, 3, 744, 2090, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (513, 243, 4, 3, 744, 6857, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (244, 136, 2, 'De l''eau dans le houblon', 2000, 40);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (514, 244, 0, 3, 744, 311, NULL, 10);

-- 138 Pauvre pomme (de terre)
INSERT INTO quests (id, name) VALUES (138, 'Pauvre pomme (de terre)');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (250, 138, 0, 'Trafic de patates', 2000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (523, 250, 0, 3, 746, 8923, NULL, 9);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (251, 138, 1, 'Une pelle à patates', 3000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (251, 0, 538, 12);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (524, 251, 0, 3, 746, 151, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (252, 138, 2, 'Pauvre pomme', 2500, 1200);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (525, 252, 0, 1, 741, NULL, NULL, 1);

-- 139 De la viande de Dragodinde pour la tablée d'Allister
INSERT INTO quests (id, name) VALUES (139, 'De la viande de Dragodinde pour la tablée d''Allister');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (253, 139, 0, 'Steaks de Dragodinde', 5000, 2500);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (253, 0, 10384, 15);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (526, 253, 0, 3, 740, 2014, NULL, 25);

-- 141 Culture et élevage
INSERT INTO quests (id, name) VALUES (141, 'Culture et élevage');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (256, 141, 0, 'Visiter la bibliothèque', 5000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (256, 0, 7805, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (537, 256, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (538, 256, 1, 1, 801, NULL, NULL, 1);

-- 142 La plume est plus forte... parfois
INSERT INTO quests (id, name) VALUES (142, 'La plume est plus forte... parfois');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (258, 142, 0, 'Visiter la bibliothèque', 5000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (258, 0, 7805, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (539, 258, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (540, 258, 1, 1, 802, NULL, NULL, 1);

-- 143 Allez hue !
INSERT INTO quests (id, name) VALUES (143, 'Allez hue !');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (259, 143, 0, 'Au service du roi', 75000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (541, 259, 0, 3, 803, 7807, NULL, 1);

-- 144 Chargez !
INSERT INTO quests (id, name) VALUES (144, 'Chargez !');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (260, 144, 0, 'Cavalerie légère', 75000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (543, 260, 0, 3, 804, 7809, NULL, 1);

-- 145 Piétine titine
INSERT INTO quests (id, name) VALUES (145, 'Piétine titine');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (261, 145, 0, 'Des bourrins pour les bourrins', 75000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (544, 261, 0, 3, 805, 7809, NULL, 1);

-- 146 Visite non guidée
INSERT INTO quests (id, name) VALUES (146, 'Visite non guidée');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (262, 146, 0, 'Cartographier la région des montagnes Koalak', 12000, 50);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (262, 0, 7934, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (545, 262, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (546, 262, 1, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (547, 262, 2, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (548, 262, 3, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (549, 262, 4, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (550, 262, 5, 1, 806, NULL, NULL, 1);

-- 147 Des fleurs épineuses
INSERT INTO quests (id, name) VALUES (147, 'Des fleurs épineuses');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (263, 147, 0, 'Une récolte facile', 7500, 4000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (551, 263, 0, 3, 807, 593, NULL, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (552, 263, 1, 9, 807, NULL, NULL, 1);

-- 151 Tire laine
INSERT INTO quests (id, name) VALUES (151, 'Tire laine');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (267, 151, 0, 'La clef du donj''', 7500, 200);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (267, 0, 1568, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (566, 267, 0, 6, NULL, NULL, 31, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (567, 267, 1, 6, NULL, NULL, 61, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (568, 267, 2, 6, NULL, NULL, 104, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (569, 267, 3, 9, 810, NULL, NULL, 1);

-- 152 Le tour du monde
INSERT INTO quests (id, name) VALUES (152, 'Le tour du monde');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (268, 152, 0, 'Le tour du monde', 5000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (570, 268, 0, 6, NULL, NULL, 47, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (571, 268, 1, 6, NULL, NULL, 344, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (572, 268, 2, 6, NULL, NULL, 343, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (573, 268, 3, 9, 811, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (281, 152, 1, 'Aller voir le Maître', 10000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (596, 281, 0, 1, 813, NULL, NULL, 1);

-- 153 Le maître des clefs
INSERT INTO quests (id, name) VALUES (153, 'Le maître des clefs');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (269, 153, 0, 'Combattre dans le premier donjon', 15000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (574, 269, 0, 6, NULL, NULL, 799, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (575, 269, 1, 9, 813, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (270, 153, 1, 'Poursuivre l''aventure', 30000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (576, 270, 0, 6, NULL, NULL, 147, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (577, 270, 1, 9, 813, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (271, 153, 2, 'Poursuivre l''aventure', 30000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (578, 271, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (579, 271, 1, 9, 813, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (272, 153, 3, 'Poursuivre l''aventure', 40000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (580, 272, 0, 6, NULL, NULL, 800, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (581, 272, 1, 9, 813, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (280, 153, 4, 'Passer à la suite', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (595, 280, 0, 1, 814, NULL, NULL, 1);

-- 154 Les sbires du maître
INSERT INTO quests (id, name) VALUES (154, 'Les sbires du maître');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (273, 154, 0, 'Pour le titre', 45000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (582, 273, 0, 6, NULL, NULL, 797, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (583, 273, 1, 9, 814, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (274, 154, 1, 'Pour le titre', 45000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (584, 274, 0, 6, NULL, NULL, 252, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (585, 274, 1, 9, 814, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (275, 154, 2, 'Pour le titre', 45000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (586, 275, 0, 6, NULL, NULL, 792, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (587, 275, 1, 9, 814, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (276, 154, 3, 'Pour le titre', 55000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (588, 276, 0, 6, NULL, NULL, 457, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (589, 276, 1, 9, 814, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (277, 154, 4, 'Pour le titre', 65000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (590, 277, 0, 6, NULL, NULL, 519, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (591, 277, 1, 9, 814, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (278, 154, 5, 'Pour le titre', 75000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (592, 278, 0, 6, NULL, NULL, 173, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (593, 278, 1, 9, 814, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (279, 154, 6, 'Passer à la suite', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (594, 279, 0, 1, 815, NULL, NULL, 1);

-- 155 Un juge hystérique
INSERT INTO quests (id, name) VALUES (155, 'Un juge hystérique');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (282, 155, 0, 'Allez voir ailleurs', 125000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (597, 282, 0, 6, NULL, NULL, 669, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (598, 282, 1, 9, 815, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (283, 155, 1, 'Ne pas traîner', 135000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (599, 283, 0, 6, NULL, NULL, 568, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (600, 283, 1, 9, 815, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (284, 155, 2, 'Vite vite vite', 145000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (601, 284, 0, 6, NULL, NULL, 670, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (602, 284, 1, 9, 815, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (285, 155, 3, 'Un vrai défi', 155000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (603, 285, 0, 6, NULL, NULL, 232, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (604, 285, 1, 9, 815, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (286, 155, 4, 'Encore un', 165000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (605, 286, 0, 6, NULL, NULL, 612, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (606, 286, 1, 9, 815, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (287, 155, 5, 'La der des der ?', 175000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (607, 287, 0, 6, NULL, NULL, 121, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (608, 287, 1, 9, 815, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (288, 155, 6, 'Une simple étape', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (609, 288, 0, 1, 817, NULL, NULL, 1);

-- 156 Des donjons, encore des donjons
INSERT INTO quests (id, name) VALUES (156, 'Des donjons, encore des donjons');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (289, 156, 0, 'Un message très clair.', 250000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (610, 289, 0, 6, NULL, NULL, 113, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (611, 289, 1, 9, 817, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (290, 156, 1, 'Des problèmes ?', 300000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (612, 290, 0, 6, NULL, NULL, 382, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (613, 290, 1, 9, 817, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (291, 156, 2, 'Défaillance technique.', 350000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (614, 291, 0, 6, NULL, NULL, 289, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (615, 291, 1, 9, 817, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (295, 156, 3, 'Il manque un boulon', 400000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (616, 295, 0, 6, NULL, NULL, 605, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (617, 295, 1, 9, 817, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (296, 156, 4, 'La dernière clef.', 450000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (618, 296, 0, 6, NULL, NULL, 854, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (619, 296, 1, 9, 817, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (297, 156, 5, 'Consécration ?', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (620, 297, 0, 1, 813, NULL, NULL, 1);

-- 157 La voie du guerrier
INSERT INTO quests (id, name) VALUES (157, 'La voie du guerrier');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (298, 157, 0, 'Le maître à rubans', 500000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (621, 298, 0, 6, NULL, NULL, 780, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (622, 298, 1, 9, 813, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (306, 157, 1, 'Le maître ou ne pas mettre', 575000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (631, 306, 0, 6, NULL, NULL, 940, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (632, 306, 1, 9, 813, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (307, 157, 2, 'Le maître du jeu', 650000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (633, 307, 0, 6, NULL, NULL, 939, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (634, 307, 1, 9, 813, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (299, 157, 3, 'Le maître étalon', 725000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (623, 299, 0, 6, NULL, NULL, 827, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (624, 299, 1, 9, 813, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (300, 157, 4, 'Le maître aux normes', 800000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (625, 300, 0, 6, NULL, NULL, 257, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (626, 300, 1, 9, 813, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (301, 157, 5, 'Le maître décolle.', 875000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (627, 301, 0, 6, NULL, NULL, 478, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (628, 301, 1, 9, 813, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (302, 157, 6, 'Enfin !', 1000000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (629, 302, 0, 1, 811, NULL, NULL, 1);

-- 161 Pinta Gone veut se remplir de bière Bwork
INSERT INTO quests (id, name) VALUES (161, 'Pinta Gone veut se remplir de bière Bwork');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (319, 161, 0, 'Trouver la recette de la bière Bwork', 2500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (665, 319, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (666, 319, 1, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (931, 319, 2, 1, 833, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (327, 161, 1, 'Pinta Gone veut lire la recette', 7500, 5000);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (327, 0, 8145, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (688, 327, 0, 3, 839, 8509, NULL, 1);

-- 162 Un avenir de krotte de Trooll
INSERT INTO quests (id, name) VALUES (162, 'Un avenir de krotte de Trooll');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (320, 162, 0, 'Jeu Trooll règles avancées', 30000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (320, 0, 2562, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (668, 320, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (669, 320, 1, 6, NULL, NULL, 233, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (698, 320, 2, 9, 835, NULL, NULL, 1);

-- 163 Les Gobelins de la Manufacture 
INSERT INTO quests (id, name) VALUES (163, 'Les Gobelins de la Manufacture ');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (321, 163, 0, 'Tuer du Bwork', 20000, 1000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (670, 321, 0, 6, NULL, NULL, 876, 3);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (671, 321, 1, 6, NULL, NULL, 74, 4);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (672, 321, 2, 6, NULL, NULL, 876, 4);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (673, 321, 3, 6, NULL, NULL, 53, 3);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (695, 321, 4, 1, 834, NULL, NULL, 1);

-- 165 Bworkidais le paxifik
INSERT INTO quests (id, name) VALUES (165, 'Bworkidais le paxifik');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (323, 165, 0, 'Bworkidais le paxifik', 15000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (675, 323, 0, 6, NULL, NULL, 951, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (696, 323, 1, 9, 832, NULL, NULL, 1);

-- 166 Manque de moule
INSERT INTO quests (id, name) VALUES (166, 'Manque de moule');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (324, 166, 0, 'Un scalpel utile', 120000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (676, 324, 0, 3, 833, 2264, NULL, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (677, 324, 1, 3, 833, 6688, NULL, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (678, 324, 2, 3, 833, 8515, NULL, 10);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (325, 166, 1, 'A découper en suivant les pointillés', 150000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (680, 325, 0, 3, 833, 417, NULL, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (681, 325, 1, 3, 833, 2552, NULL, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (682, 325, 2, 3, 833, 8514, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (683, 325, 3, 3, 833, 8516, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (326, 166, 2, 'Ne pas oublier l''essentiel : la moule !', 230000, 5000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (685, 326, 0, 3, 833, 8517, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (687, 326, 1, 3, 833, 8513, NULL, 1);

-- 168 Manque de peaux
INSERT INTO quests (id, name) VALUES (168, 'Manque de peaux');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (330, 168, 0, 'Des peaux vertes', 45000, 30000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (699, 330, 0, 3, 842, 2264, NULL, 22);

-- 169 Une baguette pour Chef Bworkestre
INSERT INTO quests (id, name) VALUES (169, 'Une baguette pour Chef Bworkestre');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (331, 169, 0, 'Une baguette et une panoplie', 45000, 35000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (714, 331, 0, 3, 844, 6926, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (715, 331, 1, 3, 844, 6927, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (716, 331, 2, 3, 844, 6928, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (717, 331, 3, 3, 844, 6929, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (718, 331, 4, 3, 844, 334, NULL, 1);

-- 170 Ange de Gobriel
INSERT INTO quests (id, name) VALUES (170, 'Ange de Gobriel');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (334, 170, 0, 'Ailes en kit', 30000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (725, 334, 0, 2, 845, 1021, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (726, 334, 1, 2, 845, 1455, NULL, 7);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (727, 334, 2, 2, 845, 8141, NULL, 7);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (728, 334, 3, 9, 845, NULL, NULL, 1);

-- 173 Soyez Aouaire !
INSERT INTO quests (id, name) VALUES (173, 'Soyez Aouaire !');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (332, 173, 0, 'Tonte matinale', 120, 150);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (720, 332, 0, 3, 846, 384, NULL, 3);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (346, 173, 1, 'Arietta Fiolle', 25, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (750, 346, 0, 4, NULL, NULL, NULL, 1);

-- 174 Instincts primaires.
INSERT INTO quests (id, name) VALUES (174, 'Instincts primaires.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (333, 174, 0, 'Montrer ses talents', 370, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (333, 0, 8536, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (721, 333, 0, 6, NULL, NULL, 976, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (722, 333, 1, 6, NULL, NULL, 974, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (723, 333, 2, 6, NULL, NULL, 971, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (724, 333, 3, 9, 847, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (807, 333, 4, 6, NULL, NULL, 980, 1);

-- 175 Allez, au turbin.
INSERT INTO quests (id, name) VALUES (175, 'Allez, au turbin.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (335, 175, 0, 'Au travail', 250, 250);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (729, 335, 0, 3, 849, 303, NULL, 10);

-- 176 Manufacture.
INSERT INTO quests (id, name) VALUES (176, 'Manufacture.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (352, 176, 0, 'Transformation', 50, 15);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (761, 352, 0, 3, 850, 459, NULL, 1);

-- 177 Gobmichet vibre pour Gobrose
INSERT INTO quests (id, name) VALUES (177, 'Gobmichet vibre pour Gobrose');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (336, 177, 0, 'Trouver la tanière de Bworkcine', 1000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (734, 336, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (735, 336, 1, 1, 851, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (337, 177, 1, 'Se remplir la panse', 12000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (736, 337, 0, 3, 851, 8145, NULL, 97);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (338, 177, 2, 'Accorder le prétendant', 0, 3000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (737, 338, 0, 1, 852, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (738, 338, 1, 1, 853, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (339, 177, 3, 'Plumer Gobrose', 3000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (739, 339, 0, 1, 851, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (740, 339, 1, 6, NULL, NULL, 993, 8);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (743, 339, 2, 3, 851, 8525, NULL, 8);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (340, 177, 4, 'Encore quelques palabres', 20000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (741, 340, 0, 1, 852, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (742, 340, 1, 1, 853, NULL, NULL, 1);

-- 178 Service commandé.
INSERT INTO quests (id, name) VALUES (178, 'Service commandé.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (354, 178, 0, 'Combattre pour la garde.', 195, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (765, 354, 0, 6, NULL, NULL, 998, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (766, 354, 1, 6, NULL, NULL, 983, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (771, 354, 2, 9, 854, NULL, NULL, 1);

-- 179 Par Monts et par vaux.
INSERT INTO quests (id, name) VALUES (179, 'Par Monts et par vaux.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (345, 179, 0, 'Relève de la garde', 230, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (747, 345, 0, 1, 860, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (748, 345, 1, 1, 861, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (749, 345, 2, 1, 862, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (751, 345, 3, 9, 855, NULL, NULL, 1);

-- 180 Milice populaire.
INSERT INTO quests (id, name) VALUES (180, 'Milice populaire.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (347, 180, 0, 'Je fais du social', 150, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (347, 0, 8535, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (752, 347, 0, 1, 858, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (753, 347, 1, 1, 859, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (754, 347, 2, 1, 848, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (755, 347, 3, 9, 855, NULL, NULL, 1);

-- 181 Papotage.
INSERT INTO quests (id, name) VALUES (181, 'Papotage.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (343, 181, 0, 'Trouver un petit boulot', 50, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (745, 343, 0, 1, 857, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (342, 181, 1, 'Une recette pour Pipelette', 0, 75);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (744, 342, 0, 3, 858, 8528, NULL, 1);

-- 182 Zaap de là !
INSERT INTO quests (id, name) VALUES (182, 'Zaap de là !');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (344, 182, 0, 'Encore une livraison', 150, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (746, 344, 0, 3, 859, 8529, NULL, 1);

-- 185 Eau du bain.
INSERT INTO quests (id, name) VALUES (185, 'Eau du bain.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (350, 185, 0, 'Histoire d''eau', 75, 25);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (758, 350, 0, 3, 870, 311, NULL, 4);

-- 186 Ca va couper, chérie.
INSERT INTO quests (id, name) VALUES (186, 'Ca va couper, chérie.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (351, 186, 0, 'Le fil de l''histoire.', 75, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (759, 351, 0, 1, 870, NULL, NULL, 1);

-- 188 Battre le blé.
INSERT INTO quests (id, name) VALUES (188, 'Battre le blé.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (358, 188, 0, 'Entraînement', 25, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (778, 358, 0, 6, NULL, NULL, 999, 1);

-- 189 Salut les copains.
INSERT INTO quests (id, name) VALUES (189, 'Salut les copains.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (361, 189, 0, 'Carnets d''adresse', 20, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (782, 361, 0, 1, 879, NULL, NULL, 1);

-- 190 Un décès temporaire.
INSERT INTO quests (id, name) VALUES (190, 'Un décès temporaire.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (362, 190, 0, 'Reprendre forme', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (783, 362, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (784, 362, 1, 9, 878, NULL, NULL, 1);

-- 191 Oser défier un Osa.
INSERT INTO quests (id, name) VALUES (191, 'Oser défier un Osa.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (363, 191, 0, 'Osons l''Osa !', 500, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (363, 0, 8534, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (786, 363, 0, 6, NULL, NULL, 1002, 1);

-- 192 Marché équitable.
INSERT INTO quests (id, name) VALUES (192, 'Marché équitable.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (364, 192, 0, 'Conditions d''échange', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (787, 364, 0, 3, 874, 8546, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (788, 364, 1, 3, 874, 421, NULL, 5);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (789, 364, 2, 3, 874, 303, NULL, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (790, 364, 3, 3, 874, 1782, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (791, 364, 4, 3, 874, 289, NULL, 10);

-- 193 La clef du donjon.
INSERT INTO quests (id, name) VALUES (193, 'La clef du donjon.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (365, 193, 0, 'La clef entre les dents', 55, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (365, 0, 8545, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (793, 365, 0, 6, NULL, NULL, 984, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (794, 365, 1, 9, 884, NULL, NULL, 1);

-- 194 Restauration.
INSERT INTO quests (id, name) VALUES (194, 'Restauration.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (366, 194, 0, 'Se mettre en bière', 15, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (795, 366, 0, 1, 872, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (367, 194, 1, 'Licence quatre', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (796, 367, 0, 3, 878, 8543, NULL, 1);

-- 195 Service commandé.
INSERT INTO quests (id, name) VALUES (195, 'Service commandé.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (368, 195, 0, 'Combattre pour la garde.', 195, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (797, 368, 0, 6, NULL, NULL, 979, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (798, 368, 1, 6, NULL, NULL, 980, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (799, 368, 2, 6, NULL, NULL, 981, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (800, 368, 3, 9, 854, NULL, NULL, 1);

-- 196 Service commandé.
INSERT INTO quests (id, name) VALUES (196, 'Service commandé.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (369, 196, 0, 'Combattre pour la garde.', 195, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (801, 369, 0, 6, NULL, NULL, 976, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (802, 369, 1, 6, NULL, NULL, 977, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (803, 369, 2, 6, NULL, NULL, 975, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (804, 369, 3, 9, 854, NULL, NULL, 1);

-- 197 Service commandé.
INSERT INTO quests (id, name) VALUES (197, 'Service commandé.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (370, 197, 0, 'Combattre pour la garde.', 195, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (805, 370, 0, 6, NULL, NULL, 996, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (806, 370, 1, 9, 854, NULL, NULL, 1);

-- 198 Spéléologie.
INSERT INTO quests (id, name) VALUES (198, 'Spéléologie.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (371, 198, 0, 'Il est à qui le Kiki ?', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (808, 371, 0, 6, NULL, NULL, 1001, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (809, 371, 1, 1, 886, NULL, NULL, 1);

-- 199 Les beaux arts.
INSERT INTO quests (id, name) VALUES (199, 'Les beaux arts.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (372, 199, 0, 'Trouver de la ouache.', 75, 75);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (810, 372, 0, 3, 887, 884, NULL, 2);

-- 200 La complainte de Lykhen
INSERT INTO quests (id, name) VALUES (200, 'La complainte de Lykhen');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (373, 200, 0, 'Lykhen radote', 10, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (811, 373, 0, 1, 891, NULL, NULL, 1);

-- 202 Manufacture.
INSERT INTO quests (id, name) VALUES (202, 'Manufacture.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (378, 202, 0, 'Transformation', 50, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (820, 378, 0, 3, 850, 1182, NULL, 1);

-- 203 Manufacture.
INSERT INTO quests (id, name) VALUES (203, 'Manufacture.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (379, 203, 0, 'Transformation', 50, 15);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (821, 379, 0, 3, 850, 285, NULL, 5);

-- 204 Manufacture.
INSERT INTO quests (id, name) VALUES (204, 'Manufacture.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (380, 204, 0, 'Transformation', 50, 15);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (822, 380, 0, 3, 850, 1783, NULL, 1);

-- 205 Allez, au turbin.
INSERT INTO quests (id, name) VALUES (205, 'Allez, au turbin.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (381, 205, 0, 'Au travail', 250, 250);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (823, 381, 0, 3, 849, 421, NULL, 10);

-- 206 Allez, au turbin.
INSERT INTO quests (id, name) VALUES (206, 'Allez, au turbin.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (382, 206, 0, 'Au travail', 250, 250);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (824, 382, 0, 3, 849, 289, NULL, 10);

-- 207 Allez, au turbin.
INSERT INTO quests (id, name) VALUES (207, 'Allez, au turbin.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (383, 207, 0, 'Au travail', 250, 250);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (825, 383, 0, 3, 849, 1782, NULL, 2);

-- 208 Le Guide du Roublard
INSERT INTO quests (id, name) VALUES (208, 'Le Guide du Roublard');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (384, 208, 0, 'Trouver le Sram.', 1000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (826, 384, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (827, 384, 1, 9, 893, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (385, 208, 1, 'Trouver le repaire des Roublards.', 9000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (828, 385, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (829, 385, 1, 9, 893, NULL, NULL, 1);

-- 211 Traître ou pas traître, telle est la question...
INSERT INTO quests (id, name) VALUES (211, 'Traître ou pas traître, telle est la question...');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (390, 211, 0, 'Dilemme dilemme..', 2000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (842, 390, 0, 0, NULL, NULL, NULL, 1);

-- 215 Emissaire du roi
INSERT INTO quests (id, name) VALUES (215, 'Emissaire du roi');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (394, 215, 0, 'Trouver le prétendant.', 15000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (849, 394, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (860, 394, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (927, 394, 2, 1, 897, NULL, NULL, 1);

-- 217 Usuwpation d'identité
INSERT INTO quests (id, name) VALUES (217, 'Usuwpation d''identité');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (399, 217, 0, 'Wabbit powa', 10000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (861, 399, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (400, 217, 1, 'Et une formule, une!', 15000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (862, 400, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (863, 400, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (864, 400, 2, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (872, 400, 3, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (401, 217, 2, 'Après la recette, les ingrédients.', 25000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (865, 401, 0, 3, 166, 336, NULL, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (866, 401, 1, 3, 166, 360, NULL, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (867, 401, 2, 3, 166, 361, NULL, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (868, 401, 3, 3, 166, 406, NULL, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (869, 401, 4, 3, 166, 428, NULL, 50);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (870, 401, 5, 3, 166, 2288, NULL, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (929, 401, 6, 1, 166, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (402, 217, 3, 'Fausse identité', 50000, 25000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (873, 402, 0, 0, NULL, NULL, NULL, 1);

-- 220 Trouble-fête
INSERT INTO quests (id, name) VALUES (220, 'Trouble-fête');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (407, 220, 0, 'Trouble-fête', 140000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (881, 407, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (926, 407, 1, 0, NULL, NULL, NULL, 1);

-- 221 Le Pwince Monseigneuw
INSERT INTO quests (id, name) VALUES (221, 'Le Pwince Monseigneuw');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (408, 221, 0, 'Sus au tofu!', 100000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (883, 408, 0, 6, NULL, NULL, 1012, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (884, 408, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (885, 408, 2, 6, NULL, NULL, 1011, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (886, 408, 3, 1, 904, NULL, NULL, 1);

-- 222 Suite Woyale
INSERT INTO quests (id, name) VALUES (222, 'Suite Woyale');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (409, 222, 0, 'Qui m''aime me suive!', 45000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (887, 409, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (888, 409, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (889, 409, 2, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (890, 409, 3, 0, NULL, NULL, NULL, 1);

-- 225 Qui veut la peau du Wabbit?
INSERT INTO quests (id, name) VALUES (225, 'Qui veut la peau du Wabbit?');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (415, 225, 0, 'Au meurtre!', 5000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (913, 415, 0, 6, NULL, NULL, 1014, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (914, 415, 1, 9, 904, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (416, 225, 1, 'Bunny suit', 15000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (915, 416, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (916, 416, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (917, 416, 2, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (417, 225, 2, 'Courses', 120000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (918, 417, 0, 3, 166, 2288, NULL, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (919, 417, 1, 3, 166, 305, NULL, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (920, 417, 2, 3, 166, 336, NULL, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (921, 417, 3, 3, 166, 360, NULL, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (922, 417, 4, 3, 166, 361, NULL, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (923, 417, 5, 3, 166, 406, NULL, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (924, 417, 6, 3, 166, 428, NULL, 50);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (930, 417, 7, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (932, 417, 8, 0, NULL, NULL, NULL, 1);

-- 226 Quete test
INSERT INTO quests (id, name) VALUES (226, 'Quete test');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (418, 226, 0, '1er étape', 0, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (418, 0, 8359, 10);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (418, 1, 376, 10);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (418, 2, 8141, 10);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (418, 3, 8141, 10);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (418, 4, 2087, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (925, 418, 0, 6, NULL, NULL, 198, 3);

-- 229 Le déguisement du Koalak
INSERT INTO quests (id, name) VALUES (229, 'Le déguisement du Koalak');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (420, 229, 0, 'Un déguisement pour Emeraude', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (933, 420, 0, 3, 762, 8003, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (934, 420, 1, 3, 762, 8004, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (935, 420, 2, 3, 762, 8005, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (936, 420, 3, 3, 762, 8006, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (937, 420, 4, 3, 762, 8007, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (938, 420, 5, 3, 762, 8008, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (939, 420, 6, 3, 762, 8009, NULL, 1);

-- 230 Le Gardien du Pont de la Mort
INSERT INTO quests (id, name) VALUES (230, 'Le Gardien du Pont de la Mort');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (421, 230, 0, 'Répondre au questionnaire', 30000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (940, 421, 0, 0, NULL, NULL, NULL, 1);

-- 231 Le nouveau monde
INSERT INTO quests (id, name) VALUES (231, 'Le nouveau monde');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (422, 231, 0, 'Bien préparer son voyage', 30000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (941, 422, 0, 3, 925, 429, NULL, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (942, 422, 1, 3, 925, 2553, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (943, 422, 2, 3, 925, 2551, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (944, 422, 3, 3, 925, 399, NULL, 1);

-- 232 L'île des naufragés
INSERT INTO quests (id, name) VALUES (232, 'L''île des naufragés');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (423, 232, 0, 'Le Coffret Maudit du Flib', 30000, 2500);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (945, 423, 0, 3, 925, 1002, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (946, 423, 1, 3, 925, 8759, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (947, 423, 2, 3, 925, 2618, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (948, 423, 3, 3, 925, 997, NULL, 1);

-- 233 Le Chevalier Noir et Rose
INSERT INTO quests (id, name) VALUES (233, 'Le Chevalier Noir et Rose');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (424, 233, 0, 'Vous ne passerez pas !', 45000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (949, 424, 0, 6, NULL, NULL, 1093, 1);

-- 234 La Potion Bulbique
INSERT INTO quests (id, name) VALUES (234, 'La Potion Bulbique');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (425, 234, 0, 'Une potion pour le professeur', 30000, 1000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (950, 425, 0, 3, 926, 8913, NULL, 1);

-- 235 Polka Merer a besoin de vous
INSERT INTO quests (id, name) VALUES (235, 'Polka Merer a besoin de vous');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (426, 235, 0, 'Les machines d''élevage', 30000, 2000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (951, 426, 0, 3, 929, 7590, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (952, 426, 1, 3, 929, 7607, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (953, 426, 2, 3, 929, 7759, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (954, 426, 3, 3, 929, 7775, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (955, 426, 4, 3, 929, 459, NULL, 1);

-- 236 Paulette Pain-bèche la boulangère
INSERT INTO quests (id, name) VALUES (236, 'Paulette Pain-bèche la boulangère');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (427, 236, 0, 'Une histoire de farines', 30000, 1500);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (956, 427, 0, 3, 931, 285, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (957, 427, 1, 3, 931, 529, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (958, 427, 2, 3, 931, 530, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (959, 427, 3, 3, 931, 531, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (960, 427, 4, 3, 931, 534, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (961, 427, 5, 3, 931, 535, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (962, 427, 6, 3, 931, 582, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (963, 427, 7, 3, 931, 583, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (964, 427, 8, 3, 931, 586, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (965, 427, 9, 3, 931, 587, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (966, 427, 10, 3, 931, 690, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (967, 427, 11, 3, 931, 6672, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (968, 427, 12, 3, 931, 7068, NULL, 1);

-- 238 La femme perdue
INSERT INTO quests (id, name) VALUES (238, 'La femme perdue');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (429, 238, 0, 'Le docteur est morose', 30000, 1000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (971, 429, 0, 1, 934, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (972, 429, 1, 1, 933, NULL, NULL, 1);

-- 239 Scaéroplane à très grande vitesse
INSERT INTO quests (id, name) VALUES (239, 'Scaéroplane à très grande vitesse');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (430, 239, 0, 'L''équipement amélioré', 30000, 4000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (973, 430, 0, 3, 935, 8919, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (974, 430, 1, 3, 935, 8918, NULL, 1);

-- 240 Un autre moyen de transport
INSERT INTO quests (id, name) VALUES (240, 'Un autre moyen de transport');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (431, 240, 0, 'Deux Dragodindes pour Flip Flap', 30000, 30000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (975, 431, 0, 3, 936, 7811, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (976, 431, 1, 3, 936, 7819, NULL, 1);

-- 241 Les Chasses de Crocodaille Dandi
INSERT INTO quests (id, name) VALUES (241, 'Les Chasses de Crocodaille Dandi');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (432, 241, 0, 'Chasse sur la plage', 50000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (977, 432, 0, 6, NULL, NULL, 1022, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (978, 432, 1, 6, NULL, NULL, 1060, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (979, 432, 2, 6, NULL, NULL, 1061, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (980, 432, 3, 6, NULL, NULL, 1063, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (981, 432, 4, 6, NULL, NULL, 1062, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (982, 432, 5, 6, NULL, NULL, 1064, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (983, 432, 6, 6, NULL, NULL, 1065, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (984, 432, 7, 6, NULL, NULL, 1067, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (985, 432, 8, 6, NULL, NULL, 1066, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (433, 241, 1, 'Chasse dans les Plaines', 150000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (986, 433, 0, 6, NULL, NULL, 1019, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (987, 433, 1, 6, NULL, NULL, 1026, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (988, 433, 2, 6, NULL, NULL, 1025, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (989, 433, 3, 6, NULL, NULL, 1069, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (990, 433, 4, 6, NULL, NULL, 1070, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (991, 433, 5, 6, NULL, NULL, 1068, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (434, 241, 2, 'Chasse dans la Tourbière sans fond', 250000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (993, 434, 0, 6, NULL, NULL, 1059, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (994, 434, 1, 6, NULL, NULL, 1057, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (995, 434, 2, 6, NULL, NULL, 1058, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (435, 241, 3, 'Chasse dans la Jungle Sombre', 250000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (996, 435, 0, 6, NULL, NULL, 1077, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (997, 435, 1, 6, NULL, NULL, 1041, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (998, 435, 2, 6, NULL, NULL, 1073, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (999, 435, 3, 6, NULL, NULL, 1076, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1000, 435, 4, 6, NULL, NULL, 1029, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1001, 435, 5, 6, NULL, NULL, 1075, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1002, 435, 6, 6, NULL, NULL, 1074, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (436, 241, 4, 'Chasse dans l''Arbre Hakam', 500000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1003, 436, 0, 6, NULL, NULL, 1047, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1004, 436, 1, 6, NULL, NULL, 1020, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1005, 436, 2, 6, NULL, NULL, 1044, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1006, 436, 3, 6, NULL, NULL, 1046, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1007, 436, 4, 6, NULL, NULL, 1043, 1);

-- 242 La vengeance du Kito
INSERT INTO quests (id, name) VALUES (242, 'La vengeance du Kito');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (437, 242, 0, 'Un exemple pour les Pirates', 30000, 1000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1008, 437, 0, 6, NULL, NULL, 1049, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1009, 437, 1, 6, NULL, NULL, 1050, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1010, 437, 2, 6, NULL, NULL, 1048, 1);

-- 243 La vengeance de Peggy la Porkass
INSERT INTO quests (id, name) VALUES (243, 'La vengeance de Peggy la Porkass');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (438, 243, 0, 'Le Chevalier Noir et Rose', 30000, 2000);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1011, 438, 0, 6, NULL, NULL, 1093, 1);

-- 245 La faux Maudite
INSERT INTO quests (id, name) VALUES (245, 'La faux Maudite');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (440, 245, 0, 'L''échange maudit', 0, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (440, 0, 8992, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1013, 440, 0, 3, 53, 8993, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1014, 440, 1, 3, 53, 7183, NULL, 1);

-- 253 Cambriolage.
INSERT INTO quests (id, name) VALUES (253, 'Cambriolage.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (456, 253, 0, 'Vite, vite !', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1041, 456, 0, 1, 277, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1043, 456, 1, 1, 277, NULL, NULL, 1);

-- 258 Les Ecas ne flippent pas.
INSERT INTO quests (id, name) VALUES (258, 'Les Ecas ne flippent pas.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (463, 258, 0, 'Tournée des tavernes.', 65000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1052, 463, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1053, 463, 1, 1, 180, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2752, 463, 2, 1, 187, NULL, NULL, 1);

-- 259 Plaine de chats.
INSERT INTO quests (id, name) VALUES (259, 'Plaine de chats.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (464, 259, 0, 'Repaire pépère.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1054, 464, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2904, 464, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (465, 259, 1, 'Jolie minette.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1055, 465, 0, 1, 192, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (915, 259, 2, 'La valse des rocheuses.', 70000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2753, 915, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2754, 915, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2755, 915, 2, 1, 180, NULL, NULL, 1);

-- 261 Dans la gueule du chat.
INSERT INTO quests (id, name) VALUES (261, 'Dans la gueule du chat.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (916, 261, 0, 'Minou minou.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2769, 916, 0, 1, 192, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2770, 916, 1, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2771, 916, 2, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2772, 916, 3, 1, 215, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2773, 916, 4, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2774, 916, 5, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2945, 916, 6, 1, 180, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (917, 261, 1, 'Clef, sans molette.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2775, 917, 0, 1, 765, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2776, 917, 1, 3, 765, 7660, NULL, 5);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (919, 261, 2, 'Un Eca ça flippe énormément.', 80000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2777, 919, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2778, 919, 1, 3, 180, 10005, NULL, 1);

-- 262 Alimentaire mon cher.
INSERT INTO quests (id, name) VALUES (262, 'Alimentaire mon cher.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (472, 262, 0, 'Pour vivre, il faut des vivres.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1064, 472, 0, 3, 187, 1967, NULL, 3);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2779, 472, 1, 3, 188, 1967, NULL, 3);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2780, 472, 2, 3, 189, 1967, NULL, 3);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2781, 472, 3, 3, 233, 734, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (920, 262, 1, 'Rapport protégé.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2782, 920, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (921, 262, 2, 'Vol à la tour.', 85000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2783, 921, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2784, 921, 1, 1, 233, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2785, 921, 2, 1, 201, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2786, 921, 3, 3, 180, 10006, NULL, 1);

-- 263 Bouc à misère.
INSERT INTO quests (id, name) VALUES (263, 'Bouc à misère.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (473, 263, 0, 'Une bonne Rigalade', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1065, 473, 0, 1, 45, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (474, 263, 1, 'Il est frais mon poison.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1067, 474, 0, 1, 255, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2787, 474, 1, 1, 259, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2788, 474, 2, 3, 259, 466, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (922, 263, 2, 'Complicité accrue.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2789, 922, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (923, 263, 3, 'L''alchimie pour les nuls.', 90000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2790, 923, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2791, 923, 1, 3, 45, 10007, NULL, 10);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2792, 923, 2, 3, 45, 10008, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2793, 923, 3, 1, 180, NULL, NULL, 1);

-- 264 Flagrant délire.
INSERT INTO quests (id, name) VALUES (264, 'Flagrant délire.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (475, 264, 0, 'Affaire louche.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1068, 475, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1069, 475, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (924, 264, 1, 'A la tour.', 95000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2794, 924, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2795, 924, 1, 1, 180, NULL, NULL, 1);

-- 266 La capture.
INSERT INTO quests (id, name) VALUES (266, 'La capture.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (925, 266, 0, 'Pas d''issue pour les traîtres.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2798, 925, 0, 1, 212, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2799, 925, 1, 1, 189, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2800, 925, 2, 1, 213, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2801, 925, 3, 1, 218, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (478, 266, 1, 'Attrape-nigaud.', 105000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1073, 478, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1074, 478, 1, 0, NULL, NULL, NULL, 1);

-- 271 Un maître ès pion.
INSERT INTO quests (id, name) VALUES (271, 'Un maître ès pion.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (487, 271, 0, 'Pénétrer dans la bibliothèque.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1087, 487, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (486, 271, 1, 'Assassinat.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1086, 486, 0, 0, NULL, NULL, NULL, 1);

-- 280 Le port salue.
INSERT INTO quests (id, name) VALUES (280, 'Le port salue.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (496, 280, 0, 'Escarmouche.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1101, 496, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (497, 280, 1, 'Au rapport.', 110000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1102, 497, 0, 1, 180, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2808, 497, 1, 1, 305, NULL, NULL, 1);

-- 284 La tactique des gens d'armes.
INSERT INTO quests (id, name) VALUES (284, 'La tactique des gens d''armes.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (502, 284, 0, 'Lenglad en prend pour son grade.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1110, 502, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2833, 502, 1, 1, 305, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (929, 284, 1, 'Tac et Tic.', 134000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2834, 929, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2835, 929, 1, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2836, 929, 2, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2837, 929, 3, 1, 180, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2979, 929, 4, 1, 305, NULL, NULL, 1);

-- 286 Ambition ambigüe.
INSERT INTO quests (id, name) VALUES (286, 'Ambition ambigüe.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (504, 286, 0, 'Danathor, qu''est-ce que tu nous mijotes encore ?', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1112, 504, 0, 1, 318, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2845, 504, 1, 1, 201, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2846, 504, 2, 1, 43, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (930, 286, 1, 'Bwork, quelle odeur !', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2847, 930, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (931, 286, 2, 'Génialissime.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2848, 931, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2849, 931, 1, 3, 1120, 10019, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2850, 931, 2, 1, 807, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2851, 931, 3, 3, 807, 642, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2852, 931, 4, 3, 807, 7494, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2853, 931, 5, 3, 807, 2249, NULL, 5);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2854, 931, 6, 3, 807, 884, NULL, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2855, 931, 7, 3, 807, 10020, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2993, 931, 8, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2994, 931, 9, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2995, 931, 10, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2996, 931, 11, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2997, 931, 12, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (932, 286, 3, 'La poupée enchantée.', 146000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2856, 932, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2857, 932, 1, 1, 318, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2980, 932, 2, 4, NULL, NULL, NULL, 1);

-- 289 La Grafioze.
INSERT INTO quests (id, name) VALUES (289, 'La Grafioze.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (508, 289, 0, 'Sadikoi ?', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1117, 508, 0, 1, 318, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1118, 508, 1, 1, 492, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (933, 289, 1, 'Sadidarne.', 158000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2863, 933, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2864, 933, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2865, 933, 2, 3, 318, 10024, NULL, 1);

-- 291 Attaque à retardement.
INSERT INTO quests (id, name) VALUES (291, 'Attaque à retardement.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (510, 291, 0, 'Plan d''attaque.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1121, 510, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (956, 291, 1, 'Ordre ou contrordre ?', 164000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1122, 956, 0, 3, 180, 10092, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2981, 956, 1, 1, 1012, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2982, 956, 2, 1, 259, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2983, 956, 3, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2998, 956, 4, 1, 326, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2999, 956, 5, 1, 683, NULL, NULL, 1);

-- 293 Une rumeur intéressante.
INSERT INTO quests (id, name) VALUES (293, 'Une rumeur intéressante.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (512, 293, 0, 'Sufokia.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1126, 512, 0, 1, 711, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (513, 293, 1, 'Carapaces de tortue.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1127, 513, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (934, 293, 2, 'Une corne à la mer.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2866, 934, 0, 1, 127, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2867, 934, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (935, 293, 3, 'Kokoboy.', 170000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1128, 935, 0, 1, 180, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2868, 935, 1, 0, NULL, NULL, NULL, 1);

-- 294 Investigations à Moon.
INSERT INTO quests (id, name) VALUES (294, 'Investigations à Moon.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (514, 294, 0, 'C''est l''or, Moon.', 177000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1129, 514, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1130, 514, 1, 1, 180, NULL, NULL, 1);

-- 296 Histoires de tortues.
INSERT INTO quests (id, name) VALUES (296, 'Histoires de tortues.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (936, 296, 0, 'Nos amies les bêtes.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2870, 936, 0, 1, 297, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2871, 936, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2872, 936, 2, 1, 297, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (516, 296, 1, 'Lenseignements auplès des Lenalds.', 191000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1133, 516, 0, 1, 145, NULL, NULL, 1);

-- 298 Course-poursuite.
INSERT INTO quests (id, name) VALUES (298, 'Course-poursuite.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (519, 298, 0, 'L''espion blessé.', 205000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1138, 519, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1139, 519, 1, 0, NULL, NULL, NULL, 1);

-- 308 Retour aux origines.
INSERT INTO quests (id, name) VALUES (308, 'Retour aux origines.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (531, 308, 0, 'L''ami des bêtes.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1159, 531, 0, 1, 297, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2728, 531, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2729, 531, 2, 1, 297, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (913, 308, 1, 'Le wabbit et la tortue.', 191000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2730, 913, 0, 1, 1103, NULL, NULL, 1);

-- 310 Les documents avant tout.
INSERT INTO quests (id, name) VALUES (310, 'Les documents avant tout.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (533, 310, 0, 'Retrouver l''espion.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1161, 533, 0, 4, NULL, NULL, NULL, 1);

-- 375 Cliquetis fou.
INSERT INTO quests (id, name) VALUES (375, 'Cliquetis fou.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (726, 375, 0, 'Désosser Mak.', 50, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1541, 726, 0, 0, NULL, NULL, NULL, 1);

-- 376 Le professionnel.
INSERT INTO quests (id, name) VALUES (376, 'Le professionnel.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (727, 376, 0, 'Offre d''emploi.', 125, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1542, 727, 0, 0, NULL, NULL, NULL, 1);

-- 377 Un coup de fouet.
INSERT INTO quests (id, name) VALUES (377, 'Un coup de fouet.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (728, 377, 0, 'Des potions énergétisantes.', 250, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1543, 728, 0, 0, NULL, NULL, NULL, 1);

-- 378 Le dentiste dément.
INSERT INTO quests (id, name) VALUES (378, 'Le dentiste dément.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (729, 378, 0, 'Un nouveau dentier.', 500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1544, 729, 0, 0, NULL, NULL, NULL, 1);

-- 379 La revanche de Mak.
INSERT INTO quests (id, name) VALUES (379, 'La revanche de Mak.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (730, 379, 0, 'Redésosser Mak Gahan.', 1000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1545, 730, 0, 0, NULL, NULL, NULL, 1);

-- 380 La noirceur des armes blanches.
INSERT INTO quests (id, name) VALUES (380, 'La noirceur des armes blanches.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (731, 380, 0, 'Amener les caisses.', 1500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1546, 731, 0, 0, NULL, NULL, NULL, 1);

-- 381 La mise à mort.
INSERT INTO quests (id, name) VALUES (381, 'La mise à mort.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (732, 381, 0, 'Une clé sur un écureuil.', 2000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1547, 732, 0, 0, NULL, NULL, NULL, 1);

-- 382 Les gardes d'honneur... à punir.
INSERT INTO quests (id, name) VALUES (382, 'Les gardes d''honneur... à punir.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (733, 382, 0, 'Enquête importante.', 2500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1548, 733, 0, 0, NULL, NULL, NULL, 1);

-- 383 Un oubli regrettable.
INSERT INTO quests (id, name) VALUES (383, 'Un oubli regrettable.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (734, 383, 0, 'Tabasser les Bontariens.', 3000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1549, 734, 0, 0, NULL, NULL, NULL, 1);

-- 384 Le con tondant.
INSERT INTO quests (id, name) VALUES (384, 'Le con tondant.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (735, 384, 0, 'Entraînement au marteau.', 3500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1550, 735, 0, 0, NULL, NULL, NULL, 1);

-- 385 Sombres échanges.
INSERT INTO quests (id, name) VALUES (385, 'Sombres échanges.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (736, 385, 0, 'Un message à faire passer.', 4000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1551, 736, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1552, 736, 1, 0, NULL, NULL, NULL, 1);

-- 386 Mais si, ce sont des vitamines...
INSERT INTO quests (id, name) VALUES (386, 'Mais si, ce sont des vitamines...');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (737, 386, 0, 'La récolte de poison.', 4600, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1553, 737, 0, 0, NULL, NULL, NULL, 1);

-- 387 Agent double et demi.
INSERT INTO quests (id, name) VALUES (387, 'Agent double et demi.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (738, 387, 0, 'Le rapport de l''espion.', 5200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1554, 738, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1555, 738, 1, 0, NULL, NULL, NULL, 1);

-- 388 Livreur de mauvaise nouvelle.
INSERT INTO quests (id, name) VALUES (388, 'Livreur de mauvaise nouvelle.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (739, 388, 0, 'La relève.', 5800, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1556, 739, 0, 0, NULL, NULL, NULL, 1);

-- 389 Une collection digne de Xilébo.
INSERT INTO quests (id, name) VALUES (389, 'Une collection digne de Xilébo.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (740, 389, 0, 'Les casques de Chafer.', 6400, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1557, 740, 0, 0, NULL, NULL, NULL, 1);

-- 390 La chasse, tout un art...
INSERT INTO quests (id, name) VALUES (390, 'La chasse, tout un art...');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (741, 390, 0, 'Chasse au loup.', 7000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1558, 741, 0, 0, NULL, NULL, NULL, 1);

-- 391 Le tabi mangeur de blops.
INSERT INTO quests (id, name) VALUES (391, 'Le tabi mangeur de blops.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (742, 391, 0, 'La bouillie de blops.', 7600, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1559, 742, 0, 0, NULL, NULL, NULL, 1);

-- 392 Alchimie malfaisante.
INSERT INTO quests (id, name) VALUES (392, 'Alchimie malfaisante.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (743, 392, 0, 'A la recherche de poison magique.', 8200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1560, 743, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1562, 743, 1, 0, NULL, NULL, NULL, 1);

-- 393 Des capes typiques.
INSERT INTO quests (id, name) VALUES (393, 'Des capes typiques.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (744, 393, 0, 'Les capes brâkmariennes.', 8800, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1561, 744, 0, 0, NULL, NULL, NULL, 1);

-- 394 Le testament du papa.
INSERT INTO quests (id, name) VALUES (394, 'Le testament du papa.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (745, 394, 0, 'Trouver le testament.', 9400, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1563, 745, 0, 0, NULL, NULL, NULL, 1);

-- 395 Amadouer ou corrompre ?
INSERT INTO quests (id, name) VALUES (395, 'Amadouer ou corrompre ?');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (746, 395, 0, 'La dèche d''Oto.', 10000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1564, 746, 0, 0, NULL, NULL, NULL, 1);

-- 396 Taxe gratuite.
INSERT INTO quests (id, name) VALUES (396, 'Taxe gratuite.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (747, 396, 0, 'Récolter la taxe.', 10700, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1565, 747, 0, 0, NULL, NULL, NULL, 1);

-- 397 Par la force ou par la finesse ?
INSERT INTO quests (id, name) VALUES (397, 'Par la force ou par la finesse ?');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (748, 397, 0, 'Voler le Poumon.', 11400, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1566, 748, 0, 0, NULL, NULL, NULL, 1);

-- 398 Le dur travail d'éplucheur de patates.
INSERT INTO quests (id, name) VALUES (398, 'Le dur travail d''éplucheur de patates.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (749, 398, 0, 'Le grand épluchage.', 12100, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1567, 749, 0, 0, NULL, NULL, NULL, 1);

-- 399 Cruel, mais à quel point ?
INSERT INTO quests (id, name) VALUES (399, 'Cruel, mais à quel point ?');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (750, 399, 0, 'Humilier Sbab ?', 12800, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1568, 750, 0, 0, NULL, NULL, NULL, 1);

-- 400 Activités volcaniques.
INSERT INTO quests (id, name) VALUES (400, 'Activités volcaniques.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (751, 400, 0, 'Aider Raaga.', 13500, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1569, 751, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1570, 751, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1571, 751, 2, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1572, 751, 3, 0, NULL, NULL, NULL, 1);

-- 401 Chasse à l'espion.
INSERT INTO quests (id, name) VALUES (401, 'Chasse à l''espion.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (752, 401, 0, 'Retrouver l''espion.', 14200, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1573, 752, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1574, 752, 1, 0, NULL, NULL, NULL, 1);

-- 402 Un petit oubli.
INSERT INTO quests (id, name) VALUES (402, 'Un petit oubli.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (753, 402, 0, 'Retrouver les documents.', 14900, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1575, 753, 0, 0, NULL, NULL, NULL, 1);

-- 403 Le défi du maître guerrier.
INSERT INTO quests (id, name) VALUES (403, 'Le défi du maître guerrier.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (754, 403, 0, 'Défier Puja.', 15600, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1576, 754, 0, 0, NULL, NULL, NULL, 1);

-- 404 Bois de chauffage.
INSERT INTO quests (id, name) VALUES (404, 'Bois de chauffage.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (755, 404, 0, 'Du bois pour Oto.', 16300, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1577, 755, 0, 0, NULL, NULL, NULL, 1);

-- 405 L'équipement du traine-savate standard.
INSERT INTO quests (id, name) VALUES (405, 'L''équipement du traine-savate standard.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (756, 405, 0, 'Acheter l''équipement.', 17000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1578, 756, 0, 0, NULL, NULL, NULL, 1);

-- 406 L'espionnage nouveau.
INSERT INTO quests (id, name) VALUES (406, 'L''espionnage nouveau.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (757, 406, 0, 'Un autre rapport.', 19000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1579, 757, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1580, 757, 1, 0, NULL, NULL, NULL, 1);

-- 407 Un assassin... chez Bonta ?
INSERT INTO quests (id, name) VALUES (407, 'Un assassin... chez Bonta ?');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (758, 407, 0, 'Trouver un Bontarien pas net.', 21000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1581, 758, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1582, 758, 1, 0, NULL, NULL, NULL, 1);

-- 408 Pauvre larve.
INSERT INTO quests (id, name) VALUES (408, 'Pauvre larve.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (759, 408, 0, 'Leçon d''humilité.', 23000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1583, 759, 0, 0, NULL, NULL, NULL, 1);

-- 409 Pauvre larve... dorée.
INSERT INTO quests (id, name) VALUES (409, 'Pauvre larve... dorée.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (760, 409, 0, 'Se débarrasser de la larve dorée.', 25000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1584, 760, 0, 0, NULL, NULL, NULL, 1);

-- 410 Un dentier pour l'ami Mak.
INSERT INTO quests (id, name) VALUES (410, 'Un dentier pour l''ami Mak.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (761, 410, 0, '32 dents en or !', 28000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1585, 761, 0, 0, NULL, NULL, NULL, 1);

-- 411 Humiliation sans précédent.
INSERT INTO quests (id, name) VALUES (411, 'Humiliation sans précédent.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (762, 411, 0, 'Récolte de caleçons.', 31000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1586, 762, 0, 0, NULL, NULL, NULL, 1);

-- 412 Un choix difficile.
INSERT INTO quests (id, name) VALUES (412, 'Un choix difficile.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (763, 412, 0, 'L''entretien.', 17000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1587, 763, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1588, 763, 1, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1589, 763, 2, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (764, 412, 1, 'Du vin pour Oto.', 17000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1590, 764, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (765, 412, 2, 'Anéantir les tortues.', 17000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1591, 765, 0, 0, NULL, NULL, NULL, 1);

-- 413 Au combat !
INSERT INTO quests (id, name) VALUES (413, 'Au combat !');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (766, 413, 0, 'L''attaque bontarienne.', 37000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1592, 766, 0, 0, NULL, NULL, NULL, 1);

-- 414 A la rescousse d'un incapable.
INSERT INTO quests (id, name) VALUES (414, 'A la rescousse d''un incapable.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (767, 414, 0, 'Sortie de prison.', 40000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1593, 767, 0, 0, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1594, 767, 1, 0, NULL, NULL, NULL, 1);

-- 433 Apprentissage : Disciple de Ménalt
INSERT INTO quests (id, name) VALUES (433, 'Apprentissage : Disciple de Ménalt');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (792, 433, 0, 'A la recherche du greffier déprimé.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1703, 792, 0, 0, NULL, NULL, NULL, 1);

-- 434 Apprentissage : Disciple de Jiva
INSERT INTO quests (id, name) VALUES (434, 'Apprentissage : Disciple de Jiva');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (793, 434, 0, 'A la recherche de la greffière.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1704, 793, 0, 0, NULL, NULL, NULL, 1);

-- 435 Apprentissage : Disciple de Silvosse
INSERT INTO quests (id, name) VALUES (435, 'Apprentissage : Disciple de Silvosse');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (794, 435, 0, 'A la recherche du greffier attristé.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1705, 794, 0, 0, NULL, NULL, NULL, 1);

-- 436 Apprentissage : Disciple de Djaul
INSERT INTO quests (id, name) VALUES (436, 'Apprentissage : Disciple de Djaul');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (795, 436, 0, 'Os de coeur.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1706, 795, 0, 3, 310, 310, NULL, 1);

-- 437 Apprentissage : Disciple d'Hécate
INSERT INTO quests (id, name) VALUES (437, 'Apprentissage : Disciple d''Hécate');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (796, 437, 0, 'Poils au menton.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1707, 796, 0, 3, 684, 409, NULL, 1);

-- 438 Apprentissage : Disciple de Brumaire
INSERT INTO quests (id, name) VALUES (438, 'Apprentissage : Disciple de Brumaire');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (797, 438, 0, 'Mauvais oeil.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1708, 797, 0, 3, 683, 2056, NULL, 1);

-- 439 L'éternelle moisson.
INSERT INTO quests (id, name) VALUES (439, 'L''éternelle moisson.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (847, 439, 0, 'L''éternelle moisson.', 10000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (847, 0, 9686, 19);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (847, 1, 9687, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1964, 847, 0, 12, 1077, NULL, 126, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1965, 847, 1, 12, 1077, NULL, 61, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1966, 847, 2, 12, 1077, NULL, 52, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1967, 847, 3, 12, 1077, NULL, 134, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1968, 847, 4, 12, 1077, NULL, 149, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1969, 847, 5, 12, 1077, NULL, 111, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1970, 847, 6, 12, 1077, NULL, 474, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1971, 847, 7, 12, 1077, NULL, 491, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1972, 847, 8, 12, 1077, NULL, 493, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1973, 847, 9, 12, 1077, NULL, 489, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1974, 847, 10, 12, 1077, NULL, 490, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1975, 847, 11, 12, 1077, NULL, 236, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1976, 847, 12, 12, 1077, NULL, 245, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1977, 847, 13, 12, 1077, NULL, 243, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1978, 847, 14, 12, 1077, NULL, 242, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1979, 847, 15, 12, 1077, NULL, 244, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1980, 847, 16, 12, 1077, NULL, 31, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1981, 847, 17, 12, 1077, NULL, 63, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1982, 847, 18, 12, 1077, NULL, 492, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1983, 847, 19, 12, 1077, NULL, 98, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (848, 439, 1, 'L''éternelle moisson.', 54500, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (848, 0, 9686, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1984, 848, 0, 12, 1077, NULL, 473, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1985, 848, 1, 12, 1077, NULL, 59, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1986, 848, 2, 12, 1077, NULL, 79, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1987, 848, 3, 12, 1077, NULL, 255, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1988, 848, 4, 12, 1077, NULL, 466, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1989, 848, 5, 12, 1077, NULL, 78, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1990, 848, 6, 12, 1077, NULL, 55, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1991, 848, 7, 12, 1077, NULL, 154, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1992, 848, 8, 12, 1077, NULL, 34, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1993, 848, 9, 12, 1077, NULL, 101, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1994, 848, 10, 12, 1077, NULL, 300, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1995, 848, 11, 12, 1077, NULL, 56, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1996, 848, 12, 12, 1077, NULL, 46, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1997, 848, 13, 12, 1077, NULL, 153, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1998, 848, 14, 12, 1077, NULL, 68, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (1999, 848, 15, 12, 1077, NULL, 96, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2000, 848, 16, 12, 1077, NULL, 72, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2001, 848, 17, 12, 1077, NULL, 48, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2002, 848, 18, 12, 1077, NULL, 155, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2003, 848, 19, 12, 1077, NULL, 178, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (849, 439, 2, 'L''éternelle moisson.', 152000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (849, 0, 9686, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2004, 849, 0, 12, 1077, NULL, 218, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2005, 849, 1, 12, 1077, NULL, 208, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2006, 849, 2, 12, 1077, NULL, 215, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2007, 849, 3, 12, 1077, NULL, 104, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2008, 849, 4, 12, 1077, NULL, 652, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2009, 849, 5, 12, 1077, NULL, 207, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2010, 849, 6, 12, 1077, NULL, 127, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2011, 849, 7, 12, 1077, NULL, 278, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2012, 849, 8, 12, 1077, NULL, 279, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2013, 849, 9, 12, 1077, NULL, 277, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2014, 849, 10, 12, 1077, NULL, 280, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2015, 849, 11, 12, 1077, NULL, 62, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2016, 849, 12, 12, 1077, NULL, 475, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2017, 849, 13, 12, 1077, NULL, 112, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2018, 849, 14, 12, 1077, NULL, 103, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2019, 849, 15, 12, 1077, NULL, 123, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2020, 849, 16, 12, 1077, NULL, 223, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2021, 849, 17, 12, 1077, NULL, 64, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2022, 849, 18, 12, 1077, NULL, 148, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2023, 849, 19, 12, 1077, NULL, 344, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (850, 439, 3, 'L''éternelle moisson.', 220000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (850, 0, 9686, 17);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (850, 1, 9687, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2024, 850, 0, 12, 1077, NULL, 299, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2025, 850, 1, 12, 1077, NULL, 548, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2026, 850, 2, 12, 1077, NULL, 221, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2027, 850, 3, 12, 1077, NULL, 281, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2028, 850, 4, 12, 1077, NULL, 927, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2029, 850, 5, 12, 1077, NULL, 922, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2030, 850, 6, 12, 1077, NULL, 921, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2031, 850, 7, 12, 1077, NULL, 920, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2032, 850, 8, 12, 1077, NULL, 923, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2033, 850, 9, 12, 1077, NULL, 524, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2034, 850, 10, 12, 1077, NULL, 220, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2035, 850, 11, 12, 1077, NULL, 124, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2036, 850, 12, 12, 1077, NULL, 834, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2037, 850, 13, 12, 1077, NULL, 150, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2038, 850, 14, 12, 1077, NULL, 159, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2039, 850, 15, 12, 1077, NULL, 217, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2040, 850, 16, 12, 1077, NULL, 515, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2041, 850, 17, 12, 1077, NULL, 222, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2042, 850, 18, 12, 1077, NULL, 53, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2043, 850, 19, 12, 1077, NULL, 397, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (851, 439, 4, 'L''éternelle moisson.', 320000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (851, 0, 9686, 18);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (851, 1, 9687, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2044, 851, 0, 12, 1077, NULL, 467, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2045, 851, 1, 12, 1077, NULL, 65, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2046, 851, 2, 12, 1077, NULL, 118, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2047, 851, 3, 12, 1077, NULL, 74, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2048, 851, 4, 12, 1077, NULL, 654, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2049, 851, 5, 12, 1077, NULL, 655, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2050, 851, 6, 12, 1077, NULL, 653, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2051, 851, 7, 12, 1077, NULL, 483, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2053, 851, 8, 12, 1077, NULL, 835, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2054, 851, 9, 12, 1077, NULL, 523, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2055, 851, 10, 12, 1077, NULL, 498, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2056, 851, 11, 12, 1077, NULL, 171, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2057, 851, 12, 12, 1077, NULL, 57, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2058, 851, 13, 12, 1077, NULL, 179, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2059, 851, 14, 12, 1077, NULL, 110, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2060, 851, 15, 12, 1077, NULL, 106, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2061, 851, 16, 12, 1077, NULL, 876, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2062, 851, 17, 12, 1077, NULL, 47, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2063, 851, 18, 12, 1077, NULL, 836, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (852, 439, 5, 'L''éternelle moisson.', 550000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (852, 0, 9686, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2064, 852, 0, 12, 1077, NULL, 241, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2065, 852, 1, 12, 1077, NULL, 198, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2066, 852, 2, 12, 1077, NULL, 194, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2067, 852, 3, 12, 1077, NULL, 240, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2068, 852, 4, 12, 1077, NULL, 108, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2069, 852, 5, 12, 1077, NULL, 273, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2070, 852, 6, 12, 1077, NULL, 275, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2071, 852, 7, 12, 1077, NULL, 274, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2072, 852, 8, 12, 1077, NULL, 276, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2073, 852, 9, 12, 1077, NULL, 603, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2074, 852, 10, 12, 1077, NULL, 830, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2075, 852, 11, 12, 1077, NULL, 228, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2076, 852, 12, 12, 1077, NULL, 256, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2077, 852, 13, 12, 1077, NULL, 396, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2078, 852, 14, 12, 1077, NULL, 924, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2079, 852, 15, 12, 1077, NULL, 650, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2080, 852, 16, 12, 1077, NULL, 54, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2081, 852, 17, 12, 1077, NULL, 261, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2082, 852, 18, 12, 1077, NULL, 465, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2083, 852, 19, 12, 1077, NULL, 298, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (853, 439, 6, 'L''éternelle moisson.', 655000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (853, 0, 9686, 19);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (853, 1, 9687, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2084, 853, 0, 12, 1077, NULL, 200, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2085, 853, 1, 12, 1077, NULL, 119, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2086, 853, 2, 12, 1077, NULL, 1060, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2087, 853, 3, 12, 1077, NULL, 1061, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2088, 853, 4, 12, 1077, NULL, 1063, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2089, 853, 5, 12, 1077, NULL, 1062, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2090, 853, 6, 12, 1077, NULL, 518, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2091, 853, 7, 12, 1077, NULL, 259, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2092, 853, 8, 12, 1077, NULL, 520, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2093, 853, 9, 12, 1077, NULL, 99, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2094, 853, 10, 12, 1077, NULL, 97, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2095, 853, 11, 12, 1077, NULL, 343, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2096, 853, 12, 12, 1077, NULL, 384, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2097, 853, 13, 12, 1077, NULL, 385, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2098, 853, 14, 12, 1077, NULL, 386, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2099, 853, 15, 12, 1077, NULL, 387, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2100, 853, 16, 12, 1077, NULL, 388, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2101, 853, 17, 12, 1077, NULL, 389, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2102, 853, 18, 12, 1077, NULL, 390, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2103, 853, 19, 12, 1077, NULL, 391, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (854, 439, 7, 'L''éternelle moisson.', 874000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (854, 0, 9687, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2104, 854, 0, 12, 1077, NULL, 392, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2105, 854, 1, 12, 1077, NULL, 393, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2106, 854, 2, 12, 1077, NULL, 209, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2107, 854, 3, 12, 1077, NULL, 291, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2108, 854, 4, 12, 1077, NULL, 290, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2109, 854, 5, 12, 1077, NULL, 747, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2110, 854, 6, 12, 1077, NULL, 748, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2111, 854, 7, 12, 1077, NULL, 668, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2112, 854, 8, 12, 1077, NULL, 447, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2113, 854, 9, 12, 1077, NULL, 1096, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2114, 854, 10, 12, 1077, NULL, 495, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2115, 854, 11, 12, 1077, NULL, 496, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2116, 854, 12, 12, 1077, NULL, 1065, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2117, 854, 13, 12, 1077, NULL, 1067, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2118, 854, 14, 12, 1077, NULL, 1066, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2119, 854, 15, 12, 1077, NULL, 297, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2120, 854, 16, 12, 1077, NULL, 254, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2121, 854, 17, 12, 1077, NULL, 293, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2122, 854, 18, 12, 1077, NULL, 517, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2123, 854, 19, 12, 1077, NULL, 292, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (855, 439, 8, 'L''éternelle moisson.', 1080000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (855, 0, 9687, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2124, 855, 0, 12, 1077, NULL, 371, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2125, 855, 1, 12, 1077, NULL, 1026, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2126, 855, 2, 12, 1077, NULL, 566, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2127, 855, 3, 12, 1077, NULL, 211, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2128, 855, 4, 12, 1077, NULL, 213, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2129, 855, 5, 12, 1077, NULL, 214, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2130, 855, 6, 12, 1077, NULL, 212, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2131, 855, 7, 12, 1077, NULL, 547, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2132, 855, 8, 12, 1077, NULL, 442, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2133, 855, 9, 12, 1077, NULL, 1064, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2134, 855, 10, 12, 1077, NULL, 301, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2135, 855, 11, 12, 1077, NULL, 90, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2136, 855, 12, 12, 1077, NULL, 75, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2137, 855, 13, 12, 1077, NULL, 82, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2138, 855, 14, 12, 1077, NULL, 170, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2139, 855, 15, 12, 1077, NULL, 885, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2140, 855, 16, 12, 1077, NULL, 886, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2141, 855, 17, 12, 1077, NULL, 848, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2142, 855, 18, 12, 1077, NULL, 884, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2143, 855, 19, 12, 1077, NULL, 535, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (856, 439, 9, 'L''éternelle moisson.', 1550000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (856, 0, 9687, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2144, 856, 0, 12, 1077, NULL, 829, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2145, 856, 1, 12, 1077, NULL, 1022, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2146, 856, 2, 12, 1077, NULL, 531, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2147, 856, 3, 12, 1077, NULL, 926, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2148, 856, 4, 12, 1077, NULL, 534, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2149, 856, 5, 12, 1077, NULL, 522, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2150, 856, 6, 12, 1077, NULL, 158, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2151, 856, 7, 12, 1077, NULL, 231, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2152, 856, 8, 12, 1077, NULL, 229, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2153, 856, 9, 12, 1077, NULL, 600, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2154, 856, 10, 12, 1077, NULL, 76, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2155, 856, 11, 12, 1077, NULL, 87, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2156, 856, 12, 12, 1077, NULL, 89, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2157, 856, 13, 12, 1077, NULL, 88, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2158, 856, 14, 12, 1077, NULL, 752, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2159, 856, 15, 12, 1077, NULL, 753, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2160, 856, 16, 12, 1077, NULL, 751, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2161, 856, 17, 12, 1077, NULL, 754, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2162, 856, 18, 12, 1077, NULL, 449, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2163, 856, 19, 12, 1077, NULL, 1048, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (857, 439, 10, 'L''éternelle moisson.', 1830000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (857, 0, 9687, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2164, 857, 0, 12, 1077, NULL, 1076, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2165, 857, 1, 12, 1077, NULL, 932, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2166, 857, 2, 12, 1077, NULL, 378, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2167, 857, 3, 12, 1077, NULL, 380, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2168, 857, 4, 12, 1077, NULL, 379, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2169, 857, 5, 12, 1077, NULL, 601, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2170, 857, 6, 12, 1077, NULL, 1049, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2171, 857, 7, 12, 1077, NULL, 1050, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2172, 857, 8, 12, 1077, NULL, 1074, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2173, 857, 9, 12, 1077, NULL, 263, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2174, 857, 10, 12, 1077, NULL, 288, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2175, 857, 11, 12, 1077, NULL, 287, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2176, 857, 12, 12, 1077, NULL, 1019, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2177, 857, 13, 12, 1077, NULL, 1025, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2178, 857, 14, 12, 1077, NULL, 1068, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2179, 857, 15, 12, 1077, NULL, 102, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2180, 857, 16, 12, 1077, NULL, 549, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2181, 857, 17, 12, 1077, NULL, 1069, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2182, 857, 18, 12, 1077, NULL, 1070, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2183, 857, 19, 12, 1077, NULL, 93, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (858, 439, 11, 'L''éternelle moisson.', 2570000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (858, 0, 9688, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2184, 858, 0, 12, 1077, NULL, 94, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2185, 858, 1, 12, 1077, NULL, 91, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2186, 858, 2, 12, 1077, NULL, 95, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2187, 858, 3, 12, 1077, NULL, 855, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2188, 858, 4, 12, 1077, NULL, 749, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2189, 858, 5, 12, 1077, NULL, 525, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2190, 858, 6, 12, 1077, NULL, 249, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2191, 858, 7, 12, 1077, NULL, 746, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2192, 858, 8, 12, 1077, NULL, 530, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2193, 858, 9, 12, 1077, NULL, 253, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2194, 858, 10, 12, 1077, NULL, 519, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2195, 858, 11, 12, 1077, NULL, 761, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2196, 858, 12, 12, 1077, NULL, 785, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2197, 858, 13, 12, 1077, NULL, 784, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2198, 858, 14, 12, 1077, NULL, 786, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2199, 858, 15, 12, 1077, NULL, 216, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2200, 858, 16, 12, 1077, NULL, 651, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2201, 858, 17, 12, 1077, NULL, 666, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2202, 858, 18, 12, 1077, NULL, 759, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2203, 858, 19, 12, 1077, NULL, 1046, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (859, 439, 12, 'L''éternelle moisson.', 3440000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (859, 0, 9688, 18);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2204, 859, 0, 12, 1077, NULL, 546, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2205, 859, 1, 12, 1077, NULL, 853, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2206, 859, 2, 12, 1077, NULL, 862, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2207, 859, 3, 12, 1077, NULL, 894, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2208, 859, 4, 12, 1077, NULL, 895, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2209, 859, 5, 12, 1077, NULL, 893, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2210, 859, 6, 12, 1077, NULL, 892, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2211, 859, 7, 12, 1077, NULL, 1055, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2212, 859, 8, 12, 1077, NULL, 1073, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2213, 859, 9, 12, 1077, NULL, 744, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2214, 859, 10, 12, 1077, NULL, 1041, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2215, 859, 11, 12, 1077, NULL, 1029, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2216, 859, 12, 12, 1077, NULL, 1075, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2217, 859, 13, 12, 1077, NULL, 756, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2218, 859, 14, 12, 1077, NULL, 755, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2219, 859, 15, 12, 1077, NULL, 760, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2220, 859, 16, 12, 1077, NULL, 1059, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2221, 859, 17, 12, 1077, NULL, 745, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2222, 859, 18, 12, 1077, NULL, 1053, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2223, 859, 19, 12, 1077, NULL, 1054, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (860, 439, 13, 'L''éternelle moisson.', 4780000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (860, 0, 9689, 19);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (860, 1, 9690, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2224, 860, 0, 12, 1077, NULL, 1058, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2225, 860, 1, 12, 1077, NULL, 1077, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2226, 860, 2, 12, 1077, NULL, 878, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2227, 860, 3, 12, 1077, NULL, 879, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2228, 860, 4, 12, 1077, NULL, 858, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2229, 860, 5, 12, 1077, NULL, 905, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2230, 860, 6, 12, 1077, NULL, 528, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2231, 860, 7, 12, 1077, NULL, 532, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2232, 860, 8, 12, 1077, NULL, 529, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2233, 860, 9, 12, 1077, NULL, 763, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2234, 860, 10, 12, 1077, NULL, 783, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2235, 860, 11, 12, 1077, NULL, 758, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2236, 860, 12, 12, 1077, NULL, 1043, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2237, 860, 13, 12, 1077, NULL, 902, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2238, 860, 14, 12, 1077, NULL, 903, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2239, 860, 15, 12, 1077, NULL, 904, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2240, 860, 16, 12, 1077, NULL, 877, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2243, 860, 17, 12, 1077, NULL, 233, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (861, 439, 14, 'L''éternelle moisson.', 12852000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (861, 0, 9690, 2);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2244, 861, 0, 12, 1077, NULL, 1056, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2245, 861, 1, 12, 1077, NULL, 1044, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2246, 861, 2, 12, 1077, NULL, 1020, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2247, 861, 3, 12, 1077, NULL, 1047, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2248, 861, 4, 12, 1077, NULL, 1052, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2249, 861, 5, 12, 1077, NULL, 1154, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2250, 861, 6, 12, 1077, NULL, 527, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2251, 861, 7, 12, 1077, NULL, 1153, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2252, 861, 8, 12, 1077, NULL, 1155, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2253, 861, 9, 12, 1077, NULL, 586, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2254, 861, 10, 12, 1077, NULL, 583, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2255, 861, 11, 12, 1077, NULL, 1157, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2256, 861, 12, 12, 1077, NULL, 1158, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2257, 861, 13, 12, 1077, NULL, 1156, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2258, 861, 14, 12, 1077, NULL, 589, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2259, 861, 15, 12, 1077, NULL, 585, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2260, 861, 16, 12, 1077, NULL, 537, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2261, 861, 17, 12, 1077, NULL, 1057, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2262, 861, 18, 12, 1077, NULL, 584, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2263, 861, 19, 12, 1077, NULL, 587, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (862, 439, 15, 'L''éternelle moisson.', 8700000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (862, 0, 9688, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2264, 862, 0, 12, 1077, NULL, 597, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2265, 862, 1, 12, 1077, NULL, 588, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (863, 439, 16, 'L''éternelle moisson.', 5150000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (863, 0, 9689, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2266, 863, 0, 12, 1077, NULL, 928, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2267, 863, 1, 12, 1077, NULL, 147, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2268, 863, 2, 12, 1077, NULL, 799, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2269, 863, 3, 12, 1077, NULL, 58, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2270, 863, 4, 12, 1077, NULL, 457, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2271, 863, 5, 12, 1077, NULL, 182, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2272, 863, 6, 12, 1077, NULL, 797, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2273, 863, 7, 12, 1077, NULL, 792, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2274, 863, 8, 12, 1077, NULL, 113, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2275, 863, 9, 12, 1077, NULL, 831, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2276, 863, 10, 12, 1077, NULL, 832, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2277, 863, 11, 12, 1077, NULL, 85, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2278, 863, 12, 12, 1077, NULL, 382, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2279, 863, 13, 12, 1077, NULL, 1184, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2280, 863, 14, 12, 1077, NULL, 1185, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2281, 863, 15, 12, 1077, NULL, 1186, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2282, 863, 16, 12, 1077, NULL, 1187, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2283, 863, 17, 12, 1077, NULL, 939, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2284, 863, 18, 12, 1077, NULL, 940, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2285, 863, 19, 12, 1077, NULL, 121, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (864, 439, 17, 'L''éternelle moisson.', 19836000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (864, 0, 9690, 12);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2286, 864, 0, 12, 1077, NULL, 107, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2287, 864, 1, 12, 1077, NULL, 568, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2288, 864, 2, 12, 1077, NULL, 669, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2289, 864, 3, 12, 1077, NULL, 450, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2290, 864, 4, 12, 1077, NULL, 86, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2291, 864, 5, 12, 1077, NULL, 289, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2292, 864, 6, 12, 1077, NULL, 1188, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2293, 864, 7, 12, 1077, NULL, 1027, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2294, 864, 8, 12, 1077, NULL, 1051, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2295, 864, 9, 12, 1077, NULL, 232, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2296, 864, 10, 12, 1077, NULL, 180, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2297, 864, 11, 12, 1077, NULL, 226, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2298, 864, 12, 12, 1077, NULL, 670, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2299, 864, 13, 12, 1077, NULL, 780, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2300, 864, 14, 12, 1077, NULL, 173, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2301, 864, 15, 12, 1077, NULL, 612, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2302, 864, 16, 12, 1077, NULL, 1087, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2303, 864, 17, 12, 1077, NULL, 1072, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2304, 864, 18, 12, 1077, NULL, 1085, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2305, 864, 19, 12, 1077, NULL, 1086, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (865, 439, 18, 'L''éternelle moisson.', 42923000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (865, 0, 9686, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2306, 865, 0, 12, 1077, NULL, 430, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2307, 865, 1, 12, 1077, NULL, 582, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2308, 865, 2, 12, 1077, NULL, 478, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2309, 865, 3, 12, 1077, NULL, 943, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2310, 865, 4, 12, 1077, NULL, 827, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2311, 865, 5, 12, 1077, NULL, 1071, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2312, 865, 6, 12, 1077, NULL, 854, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2313, 865, 7, 12, 1077, NULL, 605, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2314, 865, 8, 12, 1077, NULL, 257, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2315, 865, 9, 12, 1077, NULL, 1159, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2316, 865, 10, 12, 1077, NULL, 1045, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (866, 439, 19, 'L''éternelle moisson.', 46740, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (866, 0, 9686, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2317, 866, 0, 12, 1077, NULL, 2354, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2318, 866, 1, 12, 1077, NULL, 2336, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2319, 866, 2, 12, 1077, NULL, 2310, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2320, 866, 3, 12, 1077, NULL, 2315, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2321, 866, 4, 12, 1077, NULL, 2316, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2322, 866, 5, 12, 1077, NULL, 2357, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2323, 866, 6, 12, 1077, NULL, 2312, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2324, 866, 7, 12, 1077, NULL, 2341, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2325, 866, 8, 12, 1077, NULL, 2342, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2326, 866, 9, 12, 1077, NULL, 2344, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2327, 866, 10, 12, 1077, NULL, 2345, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2328, 866, 11, 12, 1077, NULL, 2347, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2329, 866, 12, 12, 1077, NULL, 2327, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2330, 866, 13, 12, 1077, NULL, 2574, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2331, 866, 14, 12, 1077, NULL, 2343, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2332, 866, 15, 12, 1077, NULL, 2355, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2333, 866, 16, 12, 1077, NULL, 2356, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2334, 866, 17, 12, 1077, NULL, 2323, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2335, 866, 18, 12, 1077, NULL, 2348, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2336, 866, 19, 12, 1077, NULL, 2393, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (867, 439, 20, 'L''éternelle moisson.', 263000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (867, 0, 9686, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2337, 867, 0, 12, 1077, NULL, 2313, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2338, 867, 1, 12, 1077, NULL, 2352, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2339, 867, 2, 12, 1077, NULL, 2487, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2340, 867, 3, 12, 1077, NULL, 2522, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2341, 867, 4, 12, 1077, NULL, 2332, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2342, 867, 5, 12, 1077, NULL, 2317, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2343, 867, 6, 12, 1077, NULL, 2520, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2344, 867, 7, 12, 1077, NULL, 2371, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2345, 867, 8, 12, 1077, NULL, 2331, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2346, 867, 9, 12, 1077, NULL, 2286, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2347, 867, 10, 12, 1077, NULL, 2402, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2348, 867, 11, 12, 1077, NULL, 2318, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2349, 867, 12, 12, 1077, NULL, 2293, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2350, 867, 13, 12, 1077, NULL, 2294, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2351, 867, 14, 12, 1077, NULL, 2358, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2352, 867, 15, 12, 1077, NULL, 2314, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2353, 867, 16, 12, 1077, NULL, 2494, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2354, 867, 17, 12, 1077, NULL, 2541, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2355, 867, 18, 12, 1077, NULL, 2292, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2356, 867, 19, 12, 1077, NULL, 2301, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (868, 439, 21, 'L''éternelle moisson.', 646000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (868, 0, 9686, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2357, 868, 0, 12, 1077, NULL, 2353, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2358, 868, 1, 12, 1077, NULL, 2427, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2359, 868, 2, 12, 1077, NULL, 2431, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2360, 868, 3, 12, 1077, NULL, 2302, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2361, 868, 4, 12, 1077, NULL, 2399, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2362, 868, 5, 12, 1077, NULL, 2400, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2363, 868, 6, 12, 1077, NULL, 2396, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2364, 868, 7, 12, 1077, NULL, 2401, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2365, 868, 8, 12, 1077, NULL, 2430, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2366, 868, 9, 12, 1077, NULL, 2334, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2367, 868, 10, 12, 1077, NULL, 2549, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2368, 868, 11, 12, 1077, NULL, 2349, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2369, 868, 12, 12, 1077, NULL, 2325, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2370, 868, 13, 12, 1077, NULL, 2298, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2371, 868, 14, 12, 1077, NULL, 2304, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2372, 868, 15, 12, 1077, NULL, 2397, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2373, 868, 16, 12, 1077, NULL, 2411, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2374, 868, 17, 12, 1077, NULL, 2324, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2375, 868, 18, 12, 1077, NULL, 2378, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2376, 868, 19, 12, 1077, NULL, 2295, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (869, 439, 22, 'L''éternelle moisson.', 882000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (869, 0, 9686, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2377, 869, 0, 12, 1077, NULL, 2548, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2378, 869, 1, 12, 1077, NULL, 2437, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2379, 869, 2, 12, 1077, NULL, 2346, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2380, 869, 3, 12, 1077, NULL, 2338, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2381, 869, 4, 12, 1077, NULL, 2340, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2382, 869, 5, 12, 1077, NULL, 2272, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2383, 869, 6, 12, 1077, NULL, 2297, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2384, 869, 7, 12, 1077, NULL, 2532, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2385, 869, 8, 12, 1077, NULL, 2413, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2386, 869, 9, 12, 1077, NULL, 2484, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2387, 869, 10, 12, 1077, NULL, 2333, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2388, 869, 11, 12, 1077, NULL, 2533, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2389, 869, 12, 12, 1077, NULL, 2542, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2390, 869, 13, 12, 1077, NULL, 2296, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2391, 869, 14, 12, 1077, NULL, 2418, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2392, 869, 15, 12, 1077, NULL, 2403, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2393, 869, 16, 12, 1077, NULL, 2440, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2394, 869, 17, 12, 1077, NULL, 2277, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2395, 869, 18, 12, 1077, NULL, 2335, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2396, 869, 19, 12, 1077, NULL, 2417, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (870, 439, 23, 'L''éternelle moisson.', 1477000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (870, 0, 9686, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2397, 870, 0, 12, 1077, NULL, 2424, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2398, 870, 1, 12, 1077, NULL, 2425, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2399, 870, 2, 12, 1077, NULL, 2426, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2400, 870, 3, 12, 1077, NULL, 2326, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2401, 870, 4, 12, 1077, NULL, 2529, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2402, 870, 5, 12, 1077, NULL, 2329, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2403, 870, 6, 12, 1077, NULL, 2486, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2404, 870, 7, 12, 1077, NULL, 2379, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2405, 870, 8, 12, 1077, NULL, 2376, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2406, 870, 9, 12, 1077, NULL, 2305, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2407, 870, 10, 12, 1077, NULL, 2321, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2408, 870, 11, 12, 1077, NULL, 2436, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2409, 870, 12, 12, 1077, NULL, 2416, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2410, 870, 13, 12, 1077, NULL, 2309, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2411, 870, 14, 12, 1077, NULL, 2521, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2412, 870, 15, 12, 1077, NULL, 2280, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2413, 870, 16, 12, 1077, NULL, 2281, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2414, 870, 17, 12, 1077, NULL, 2282, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2415, 870, 18, 12, 1077, NULL, 2283, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2416, 870, 19, 12, 1077, NULL, 2276, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (871, 439, 24, 'L''éternelle moisson.', 2280000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (871, 0, 9686, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2417, 871, 0, 12, 1077, NULL, 2404, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2418, 871, 1, 12, 1077, NULL, 2405, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2419, 871, 2, 12, 1077, NULL, 2406, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2420, 871, 3, 12, 1077, NULL, 2407, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2421, 871, 4, 12, 1077, NULL, 2408, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2422, 871, 5, 12, 1077, NULL, 2432, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2423, 871, 6, 12, 1077, NULL, 2615, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2424, 871, 7, 12, 1077, NULL, 2421, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2425, 871, 8, 12, 1077, NULL, 2339, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2426, 871, 9, 12, 1077, NULL, 2299, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2427, 871, 10, 12, 1077, NULL, 2385, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2428, 871, 11, 12, 1077, NULL, 2319, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2429, 871, 12, 12, 1077, NULL, 2439, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2430, 871, 13, 12, 1077, NULL, 2350, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2431, 871, 14, 12, 1077, NULL, 2285, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2432, 871, 15, 12, 1077, NULL, 2465, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2433, 871, 16, 12, 1077, NULL, 2415, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2434, 871, 17, 12, 1077, NULL, 2557, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2435, 871, 18, 12, 1077, NULL, 2558, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2436, 871, 19, 12, 1077, NULL, 2559, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (872, 439, 25, 'L''éternelle moisson.', 2800000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (872, 0, 9687, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2437, 872, 0, 12, 1077, NULL, 2560, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2438, 872, 1, 12, 1077, NULL, 2328, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2439, 872, 2, 12, 1077, NULL, 2392, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2440, 872, 3, 12, 1077, NULL, 2311, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2441, 872, 4, 12, 1077, NULL, 2498, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2442, 872, 5, 12, 1077, NULL, 2308, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2443, 872, 6, 12, 1077, NULL, 2420, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2444, 872, 7, 12, 1077, NULL, 2384, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2445, 872, 8, 12, 1077, NULL, 2391, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2446, 872, 9, 12, 1077, NULL, 2433, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2447, 872, 10, 12, 1077, NULL, 2493, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2448, 872, 11, 12, 1077, NULL, 2508, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2449, 872, 12, 12, 1077, NULL, 2525, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2450, 872, 13, 12, 1077, NULL, 2539, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2451, 872, 14, 12, 1077, NULL, 2540, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2452, 872, 15, 12, 1077, NULL, 2585, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2453, 872, 16, 12, 1077, NULL, 2289, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2454, 872, 17, 12, 1077, NULL, 2573, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2455, 872, 18, 12, 1077, NULL, 2320, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2456, 872, 19, 12, 1077, NULL, 2322, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (873, 439, 26, 'L''éternelle moisson.', 3656000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (873, 0, 9687, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2457, 873, 0, 12, 1077, NULL, 2423, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2458, 873, 1, 12, 1077, NULL, 2442, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2459, 873, 2, 12, 1077, NULL, 2568, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2460, 873, 3, 12, 1077, NULL, 2517, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2461, 873, 4, 12, 1077, NULL, 2616, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2462, 873, 5, 12, 1077, NULL, 2524, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2463, 873, 6, 12, 1077, NULL, 2575, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2464, 873, 7, 12, 1077, NULL, 2582, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2465, 873, 8, 12, 1077, NULL, 2583, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2466, 873, 9, 12, 1077, NULL, 2584, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2467, 873, 10, 12, 1077, NULL, 2279, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2468, 873, 11, 12, 1077, NULL, 2389, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2469, 873, 12, 12, 1077, NULL, 2438, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2470, 873, 13, 12, 1077, NULL, 2592, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2471, 873, 14, 12, 1077, NULL, 2422, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2472, 873, 15, 12, 1077, NULL, 2556, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2473, 873, 16, 12, 1077, NULL, 2359, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2474, 873, 17, 12, 1077, NULL, 2593, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2475, 873, 18, 12, 1077, NULL, 2502, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2476, 873, 19, 12, 1077, NULL, 2507, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (874, 439, 27, 'L''éternelle moisson.', 4706000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (874, 0, 9687, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2477, 874, 0, 12, 1077, NULL, 2505, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2478, 874, 1, 12, 1077, NULL, 2506, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2479, 874, 2, 12, 1077, NULL, 2590, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2480, 874, 3, 12, 1077, NULL, 2581, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2481, 874, 4, 12, 1077, NULL, 2273, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2482, 874, 5, 12, 1077, NULL, 2589, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2483, 874, 6, 12, 1077, NULL, 2555, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2484, 874, 7, 12, 1077, NULL, 2369, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2485, 874, 8, 12, 1077, NULL, 2368, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2486, 874, 9, 12, 1077, NULL, 2367, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2487, 874, 10, 12, 1077, NULL, 2451, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2488, 874, 11, 12, 1077, NULL, 2453, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2489, 874, 12, 12, 1077, NULL, 2459, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2490, 874, 13, 12, 1077, NULL, 2455, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2491, 874, 14, 12, 1077, NULL, 2457, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2492, 874, 15, 12, 1077, NULL, 2527, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2493, 874, 16, 12, 1077, NULL, 2287, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2494, 874, 17, 12, 1077, NULL, 2510, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2495, 874, 18, 12, 1077, NULL, 2591, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2496, 874, 19, 12, 1077, NULL, 2351, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (875, 439, 28, 'L''éternelle moisson.', 6523500, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (875, 0, 9687, 14);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (875, 1, 9689, 6);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2497, 875, 0, 12, 1077, NULL, 2419, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2498, 875, 1, 12, 1077, NULL, 2434, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2499, 875, 2, 12, 1077, NULL, 2538, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2500, 875, 3, 12, 1077, NULL, 2554, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2501, 875, 4, 12, 1077, NULL, 2377, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2502, 875, 5, 12, 1077, NULL, 2372, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2503, 875, 6, 12, 1077, NULL, 2450, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2504, 875, 7, 12, 1077, NULL, 2449, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2505, 875, 8, 12, 1077, NULL, 2513, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2506, 875, 9, 12, 1077, NULL, 2516, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2507, 875, 10, 12, 1077, NULL, 2509, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2508, 875, 11, 12, 1077, NULL, 2518, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2509, 875, 12, 12, 1077, NULL, 2275, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2510, 875, 13, 12, 1077, NULL, 2588, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2511, 875, 14, 12, 1077, NULL, 2466, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2512, 875, 15, 12, 1077, NULL, 2467, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2513, 875, 16, 12, 1077, NULL, 2563, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2514, 875, 17, 12, 1077, NULL, 2468, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2515, 875, 18, 12, 1077, NULL, 2545, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2516, 875, 19, 12, 1077, NULL, 2579, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (876, 439, 29, 'L''éternelle moisson.', 7085000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (876, 0, 9687, 17);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (876, 1, 9688, 3);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2517, 876, 0, 12, 1077, NULL, 2428, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2518, 876, 1, 12, 1077, NULL, 2547, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2519, 876, 2, 12, 1077, NULL, 2561, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2520, 876, 3, 12, 1077, NULL, 2472, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2521, 876, 4, 12, 1077, NULL, 2474, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2522, 876, 5, 12, 1077, NULL, 2476, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2523, 876, 6, 12, 1077, NULL, 2473, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2524, 876, 7, 12, 1077, NULL, 2475, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2525, 876, 8, 12, 1077, NULL, 2503, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2526, 876, 9, 12, 1077, NULL, 2580, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2527, 876, 10, 12, 1077, NULL, 2337, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2528, 876, 11, 12, 1077, NULL, 2598, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2529, 876, 12, 12, 1077, NULL, 2571, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2530, 876, 13, 12, 1077, NULL, 2572, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2531, 876, 14, 12, 1077, NULL, 2448, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2532, 876, 15, 12, 1077, NULL, 2447, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2533, 876, 16, 12, 1077, NULL, 2446, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2534, 876, 17, 12, 1077, NULL, 2445, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2535, 876, 18, 12, 1077, NULL, 2461, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2536, 876, 19, 12, 1077, NULL, 2497, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (877, 439, 30, 'L''éternelle moisson.', 10783000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (877, 0, 9688, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2537, 877, 0, 12, 1077, NULL, 2412, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2538, 877, 1, 12, 1077, NULL, 2543, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2539, 877, 2, 12, 1077, NULL, 2306, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2540, 877, 3, 12, 1077, NULL, 2511, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2541, 877, 4, 12, 1077, NULL, 2388, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2542, 877, 5, 12, 1077, NULL, 2414, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2543, 877, 6, 12, 1077, NULL, 2482, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2544, 877, 7, 12, 1077, NULL, 2495, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2545, 877, 8, 12, 1077, NULL, 2515, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2546, 877, 9, 12, 1077, NULL, 2271, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2547, 877, 10, 12, 1077, NULL, 2270, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2548, 877, 11, 12, 1077, NULL, 2386, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2549, 877, 12, 12, 1077, NULL, 2429, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2550, 877, 13, 12, 1077, NULL, 2577, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2551, 877, 14, 12, 1077, NULL, 2398, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2552, 877, 15, 12, 1077, NULL, 2464, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2553, 877, 16, 12, 1077, NULL, 2452, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2554, 877, 17, 12, 1077, NULL, 2562, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2555, 877, 18, 12, 1077, NULL, 2550, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2556, 877, 19, 12, 1077, NULL, 2546, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (878, 439, 31, 'L''éternelle moisson.', 17825000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (878, 0, 9689, 20);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2557, 878, 0, 12, 1077, NULL, 2360, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2558, 878, 1, 12, 1077, NULL, 2565, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2559, 878, 2, 12, 1077, NULL, 2519, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2560, 878, 3, 12, 1077, NULL, 2514, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2561, 878, 4, 12, 1077, NULL, 2528, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2562, 878, 5, 12, 1077, NULL, 2534, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2563, 878, 6, 12, 1077, NULL, 2363, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2564, 878, 7, 12, 1077, NULL, 2307, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2565, 878, 8, 12, 1077, NULL, 2566, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2566, 878, 9, 12, 1077, NULL, 2569, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2567, 878, 10, 12, 1077, NULL, 2361, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2568, 878, 11, 12, 1077, NULL, 2544, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2569, 878, 12, 12, 1077, NULL, 2454, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2570, 878, 13, 12, 1077, NULL, 2460, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2571, 878, 14, 12, 1077, NULL, 2456, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2572, 878, 15, 12, 1077, NULL, 2458, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2573, 878, 16, 12, 1077, NULL, 2512, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2574, 878, 17, 12, 1077, NULL, 2278, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2575, 878, 18, 12, 1077, NULL, 2462, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2576, 878, 19, 12, 1077, NULL, 2567, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (879, 439, 32, 'L''éternelle moisson.', 39370000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES (879, 0, 9690, 6);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2577, 879, 0, 12, 1077, NULL, 2526, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2578, 879, 1, 12, 1077, NULL, 2531, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2579, 879, 2, 12, 1077, NULL, 2383, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2580, 879, 3, 12, 1077, NULL, 2300, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2581, 879, 4, 12, 1077, NULL, 2587, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2582, 879, 5, 12, 1077, NULL, 2570, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2583, 879, 6, 12, 1077, NULL, 2382, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2584, 879, 7, 12, 1077, NULL, 2381, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2585, 879, 8, 12, 1077, NULL, 2578, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2586, 879, 9, 12, 1077, NULL, 2553, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2587, 879, 10, 12, 1077, NULL, 2303, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2588, 879, 11, 12, 1077, NULL, 2601, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2589, 879, 12, 12, 1077, NULL, 2552, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2590, 879, 13, 12, 1077, NULL, 2370, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2591, 879, 14, 12, 1077, NULL, 2469, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2592, 879, 15, 12, 1077, NULL, 2373, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2593, 879, 16, 12, 1077, NULL, 2551, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2594, 879, 17, 12, 1077, NULL, 2600, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2595, 879, 18, 12, 1077, NULL, 2471, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2596, 879, 19, 12, 1077, NULL, 2374, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (880, 439, 33, 'L''éternelle moisson.', 53100000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2597, 880, 0, 12, 1077, NULL, 2597, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2598, 880, 1, 12, 1077, NULL, 2614, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2599, 880, 2, 12, 1077, NULL, 2564, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2600, 880, 3, 12, 1077, NULL, 2483, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2601, 880, 4, 12, 1077, NULL, 2470, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2602, 880, 5, 12, 1077, NULL, 2477, 1);
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (881, 439, 34, 'L''ultime Epreuve.', 2500000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2603, 881, 0, 3, 914, 9720, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2608, 881, 1, 1, 914, NULL, NULL, 1);

-- 440 Une collecte discutable.
INSERT INTO quests (id, name) VALUES (440, 'Une collecte discutable.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (882, 440, 0, 'Le savoir basique.', 35000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2607, 882, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2609, 882, 1, 4, NULL, NULL, NULL, 1);

-- 442 Bonta a vraiment besoin de vous !
INSERT INTO quests (id, name) VALUES (442, 'Bonta a vraiment besoin de vous !');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (884, 442, 0, 'Réengagez-vous, qu''il disait.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2614, 884, 0, 1, 180, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2615, 884, 1, 1, 1041, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2616, 884, 2, 1, 1088, NULL, NULL, 1);

-- 448 Bonta a besoin de vous.
INSERT INTO quests (id, name) VALUES (448, 'Bonta a besoin de vous.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (946, 448, 0, 'Engagez-vous, qu''il disait.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2927, 946, 0, 1, 180, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2928, 946, 1, 1, 1088, NULL, NULL, 1);

-- 449 Chasseur de têtes.
INSERT INTO quests (id, name) VALUES (449, 'Chasseur de têtes.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (951, 449, 0, 'Ennemi intime.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (2971, 951, 0, 0, NULL, NULL, NULL, 1);

-- 458 Chasse au dopeul Crâ.
INSERT INTO quests (id, name) VALUES (458, 'Chasse au dopeul Crâ.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (979, 458, 0, 'Vaincre le dopeul.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3147, 979, 0, 6, NULL, NULL, 168, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3148, 979, 1, 1, 439, NULL, NULL, 1);

-- 459 Chasse au dopeul Ecaflip.
INSERT INTO quests (id, name) VALUES (459, 'Chasse au dopeul Ecaflip.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (982, 459, 0, 'Vaincre le dopeul.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3160, 982, 0, 6, NULL, NULL, 165, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3161, 982, 1, 1, 438, NULL, NULL, 1);

-- 460 Chasse au dopeul Iop.
INSERT INTO quests (id, name) VALUES (460, 'Chasse au dopeul Iop.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (983, 460, 0, 'Vaincre le dopeul.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3162, 983, 0, 6, NULL, NULL, 167, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3163, 983, 1, 1, 434, NULL, NULL, 1);

-- 461 Chasse au dopeul Osamodas.
INSERT INTO quests (id, name) VALUES (461, 'Chasse au dopeul Osamodas.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (984, 461, 0, 'Vaincre le dopeul.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3164, 984, 0, 6, NULL, NULL, 161, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3165, 984, 1, 1, 436, NULL, NULL, 1);

-- 462 Chasse au dopeul Eniripsa.
INSERT INTO quests (id, name) VALUES (462, 'Chasse au dopeul Eniripsa.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (985, 462, 0, 'Vaincre le dopeul.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3166, 985, 0, 6, NULL, NULL, 166, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3167, 985, 1, 1, 435, NULL, NULL, 1);

-- 463 Chasse au dopeul Sacrieur.
INSERT INTO quests (id, name) VALUES (463, 'Chasse au dopeul Sacrieur.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (986, 463, 0, 'Vaincre le dopeul.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3168, 986, 0, 6, NULL, NULL, 455, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3169, 986, 1, 1, 443, NULL, NULL, 1);

-- 464 Chasse au dopeul Enutrof.
INSERT INTO quests (id, name) VALUES (464, 'Chasse au dopeul Enutrof.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (987, 464, 0, 'Vaincre le dopeul.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3170, 987, 0, 6, NULL, NULL, 162, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3171, 987, 1, 1, 440, NULL, NULL, 1);

-- 465 Chasse au dopeul Sadida.
INSERT INTO quests (id, name) VALUES (465, 'Chasse au dopeul Sadida.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (988, 465, 0, 'Vaincre le dopeul.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3172, 988, 0, 6, NULL, NULL, 169, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3173, 988, 1, 1, 442, NULL, NULL, 1);

-- 466 Chasse au dopeul Pandawa.
INSERT INTO quests (id, name) VALUES (466, 'Chasse au dopeul Pandawa.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (989, 466, 0, 'Vaincre le dopeul.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3174, 989, 0, 6, NULL, NULL, 2691, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3175, 989, 1, 1, 672, NULL, NULL, 1);

-- 467 Chasse au dopeul Sram.
INSERT INTO quests (id, name) VALUES (467, 'Chasse au dopeul Sram.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (990, 467, 0, 'Vaincre le dopeul.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3176, 990, 0, 6, NULL, NULL, 163, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3177, 990, 1, 1, 441, NULL, NULL, 1);

-- 468 Chasse au dopeul Xélor.
INSERT INTO quests (id, name) VALUES (468, 'Chasse au dopeul Xélor.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (991, 468, 0, 'Vaincre le dopeul.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3178, 991, 0, 6, NULL, NULL, 164, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3179, 991, 1, 1, 437, NULL, NULL, 1);

-- 469 Chasse au dopeul Féca.
INSERT INTO quests (id, name) VALUES (469, 'Chasse au dopeul Féca.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (992, 469, 0, 'Vaincre le dopeul.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3180, 992, 0, 6, NULL, NULL, 160, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3181, 992, 1, 1, 433, NULL, NULL, 1);

-- 470 Un bon gros par Douze.
INSERT INTO quests (id, name) VALUES (470, 'Un bon gros par Douze.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (995, 470, 0, 'Pélerinage sanglant.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3191, 995, 0, 6, NULL, NULL, 167, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3190, 995, 1, 6, NULL, NULL, 165, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3199, 995, 2, 6, NULL, NULL, 163, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3188, 995, 3, 6, NULL, NULL, 2691, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3194, 995, 4, 6, NULL, NULL, 455, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3196, 995, 5, 6, NULL, NULL, 160, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3192, 995, 6, 6, NULL, NULL, 161, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3193, 995, 7, 6, NULL, NULL, 166, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3198, 995, 8, 6, NULL, NULL, 164, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3189, 995, 9, 6, NULL, NULL, 162, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3197, 995, 10, 6, NULL, NULL, 168, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3195, 995, 11, 6, NULL, NULL, 169, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3200, 995, 12, 0, NULL, NULL, NULL, 1);

-- 471 Dévotion.
INSERT INTO quests (id, name) VALUES (471, 'Dévotion.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (996, 471, 0, 'Se rendre au temple.', 5000, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3202, 996, 0, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3203, 996, 1, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3204, 996, 2, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3205, 996, 3, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3206, 996, 4, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3207, 996, 5, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3208, 996, 6, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3209, 996, 7, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3210, 996, 8, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3211, 996, 9, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3212, 996, 10, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3213, 996, 11, 4, NULL, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3214, 996, 12, 9, 471, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3215, 996, 13, 9, 497, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3216, 996, 14, 9, 481, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3217, 996, 15, 9, 476, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3218, 996, 16, 9, 473, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3219, 996, 17, 9, 495, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3220, 996, 18, 9, 479, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3221, 996, 19, 9, 494, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3222, 996, 20, 9, 483, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3223, 996, 21, 9, 496, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3224, 996, 22, 9, 609, NULL, NULL, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3225, 996, 23, 9, 630, NULL, NULL, 1);

-- 486 Le secret de Persimol
INSERT INTO quests (id, name) VALUES (486, 'Le secret de Persimol');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (1035, 486, 0, 'Percer le secret de la statue.', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3467, 1035, 0, 4, NULL, NULL, NULL, 1);

-- 492 Vaincre le monstre.
INSERT INTO quests (id, name) VALUES (492, 'Vaincre le monstre.');
INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES (1054, 492, 0, 'Ne pas traduire', 0, 0);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, item_template_id, monster_id, quantity) VALUES (3499, 1054, 0, 0, NULL, NULL, NULL, 1);

-- 495 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (495, 'Joyeux Nowel.');

-- 496 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (496, 'Joyeux Nowel.');

-- 497 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (497, 'Joyeux Nowel.');

-- 498 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (498, 'Joyeux Nowel.');

-- 499 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (499, 'Joyeux Nowel.');

-- 500 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (500, 'Joyeux Nowel.');

-- 501 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (501, 'Joyeux Nowel.');

-- 502 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (502, 'Joyeux Nowel.');

-- 503 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (503, 'Joyeux Nowel.');

-- 504 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (504, 'Joyeux Nowel.');

-- 505 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (505, 'Joyeux Nowel.');

-- 506 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (506, 'Joyeux Nowel.');

-- 507 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (507, 'Joyeux Nowel.');

-- 508 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (508, 'Joyeux Nowel.');

-- 509 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (509, 'Joyeux Nowel.');

-- 510 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (510, 'Joyeux Nowel.');

-- 511 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (511, 'Joyeux Nowel.');

-- 512 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (512, 'Joyeux Nowel.');

-- 513 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (513, 'Joyeux Nowel.');

-- 514 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (514, 'Joyeux Nowel.');

-- 515 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (515, 'Joyeux Nowel.');

-- 516 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (516, 'Joyeux Nowel.');

-- 517 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (517, 'Joyeux Nowel.');

-- 518 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (518, 'Joyeux Nowel.');

-- 519 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (519, 'Joyeux Nowel.');

-- 520 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (520, 'Joyeux Nowel.');

-- 521 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (521, 'Joyeux Nowel.');

-- 522 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (522, 'Joyeux Nowel.');

-- 523 Joyeux Nowel.
INSERT INTO quests (id, name) VALUES (523, 'Joyeux Nowel.');

-- Réponses de dialogue qui donnent une quête (StarLoco : npc_reponses_actions de type 40).
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (1559, 0, 'START_QUEST', 460, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (1600, 0, 'START_QUEST', 26, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (1610, 0, 'START_QUEST', 53, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (1637, 0, 'START_QUEST', 3, NULL);
INSERT INTO dialog_answers (id, text) VALUES (1639, 'Accepter');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (1639, 0, 'ASK_QUESTION', 1887, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (1886, 0, 1639);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (1639, 0, 'START_QUEST', 24, NULL);
INSERT INTO dialog_answers (id, text) VALUES (1641, 'Accepter');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (1641, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (1905, 1, 1641);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (1641, 0, 'START_QUEST', 10, NULL);
INSERT INTO dialog_answers (id, text) VALUES (1642, 'Proposer son aide');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (1642, 0, 'ASK_QUESTION', 2289, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (1895, 1, 1642);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (1642, 0, 'START_QUEST', 13, NULL);
INSERT INTO dialog_answers (id, text) VALUES (1649, 'Accepter');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (1649, 0, 'ASK_QUESTION', 2133, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (1858, 0, 1649);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (1649, 0, 'START_QUEST', 14, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (1658, 0, 'START_QUEST', 5, NULL);
INSERT INTO dialog_answers (id, text) VALUES (1724, 'Aller lui chercher du lailait');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (1724, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (1843, 1, 1724);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (1724, 0, 'START_QUEST', 4, NULL);
INSERT INTO dialog_answers (id, text) VALUES (1746, 'Accepter de l''aider');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (1746, 0, 'ASK_QUESTION', 2069, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (1840, 0, 1746);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (1746, 0, 'START_QUEST', 9, NULL);
INSERT INTO dialog_answers (id, text) VALUES (1856, 'Se proposer pour la récuperer');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (1856, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (1910, 0, 1856);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (1856, 0, 'START_QUEST', 11, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (1898, 0, 'START_QUEST', 44, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (2143, 0, 'START_QUEST', 95, NULL);
INSERT INTO dialog_answers (id, text) VALUES (2145, 'Dans ce cas, j''accepte ! ');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (2145, 0, 'ASK_QUESTION', 2496, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (2497, 0, 2145);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (2145, 0, 'START_QUEST', 95, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (2663, 0, 'START_QUEST', 128, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (2688, 0, 'START_QUEST', 131, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (2723, 0, 'START_QUEST', 132, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (2729, 0, 'START_QUEST', 134, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (2735, 0, 'START_QUEST', 136, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (3063, 0, 'START_QUEST', 161, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (3116, 0, 'START_QUEST', 168, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (3145, 0, 'START_QUEST', 169, NULL);
INSERT INTO dialog_answers (id, text) VALUES (3222, 'J''y vais.');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (3222, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (3652, 1, 3222);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (3222, 0, 'START_QUEST', 181, NULL);
INSERT INTO dialog_answers (id, text) VALUES (3231, 'Oui, ça m''intéresse !');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (3231, 0, 'ASK_QUESTION', 3664, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (3663, 1, 3231);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (3231, 0, 'START_QUEST', 182, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (3258, 0, 'START_QUEST', 185, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (3325, 0, 'START_QUEST', 190, NULL);
INSERT INTO dialog_answers (id, text) VALUES (3347, 'J''y vais de ce pas.');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (3347, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (3788, 1, 3347);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (3347, 0, 'START_QUEST', 194, NULL);
INSERT INTO dialog_answers (id, text) VALUES (3356, 'Bien l''aventure m''attend !');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (3356, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (3826, 0, 3356);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (3356, 0, 'START_QUEST', 198, NULL);
INSERT INTO dialog_answers (id, text) VALUES (3400, 'Je vais lui voler dans les plumes.');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (3400, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (3772, 1, 3400);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (3400, 0, 'START_QUEST', 188, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (3531, 0, 'START_QUEST', 439, NULL);
INSERT INTO dialog_answers (id, text) VALUES (3620, 'Accepter de rapporter les fournitures');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (3620, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (4125, 1, 3620);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (3620, 0, 'START_QUEST', 231, NULL);
INSERT INTO dialog_answers (id, text) VALUES (3626, 'Accepter la quête');
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES (3626, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES (4132, 0, 3626);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (3626, 0, 'START_QUEST', 232, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES (6770, 0, 'START_QUEST', 470, NULL);

-- Accueils selon la quête (StarLoco : npc_questions.cond QE!quête / QT!quête et ifFalse).
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (448, 0, 9, 'AVAILABLE', 1840), (448, 1, 9, 'ONGOING', 2069), (448, 2, 9, 'FINISHED', 2069);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (467, 0, 14, 'AVAILABLE', 1856), (467, 1, 14, 'ONGOING', 2133), (467, 2, 14, 'FINISHED', 2133);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (454, 0, 24, 'AVAILABLE', 1885), (454, 1, 24, 'ONGOING', 1887), (454, 2, 24, 'FINISHED', 1887);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (468, 0, 13, 'AVAILABLE', 1895), (468, 1, 13, 'ONGOING', 2289), (468, 2, 13, 'FINISHED', 2289);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (878, 0, 190, 'AVAILABLE', 3786), (878, 1, 190, 'ONGOING', 3788), (878, 2, 190, 'FINISHED', 3788);

-- Accueils déduits (question de départ voisine de l'accueil du PNJ du premier objectif).
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (457, 10, 4, 'AVAILABLE', 1843);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (467, 10, 14, 'AVAILABLE', 1858);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (455, 10, 24, 'AVAILABLE', 1886);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (622, 10, 95, 'AVAILABLE', 2495);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (747, 10, 131, 'AVAILABLE', 3044);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (743, 10, 134, 'AVAILABLE', 3074);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (842, 10, 168, 'AVAILABLE', 3551);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (857, 10, 181, 'AVAILABLE', 3652);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (859, 10, 182, 'AVAILABLE', 3663);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (870, 10, 185, 'AVAILABLE', 3718);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (886, 10, 198, 'AVAILABLE', 3826);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (925, 10, 231, 'AVAILABLE', 4125);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id) VALUES (925, 11, 232, 'AVAILABLE', 4132);
