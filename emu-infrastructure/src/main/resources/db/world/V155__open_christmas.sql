-- Nowel (EMU129-316). Les quêtes de Félix, leurs voleurs et leurs dialogues viennent du Retro 1.50, la traversée d'Hector de la
-- base publique de StarLoco. Choisi, faute de source : le niveau de chaque mission, les cases des personnages, le contenu des
-- trois cadeaux, et la sous-zone où se promène le Minotoboule.

-- Un personnage qui n'est là que pendant l'événement.
CREATE TABLE event_npcs (
    event       VARCHAR(20) NOT NULL,
    map_id      INTEGER     NOT NULL REFERENCES maps (id),
    cell_id     INTEGER     NOT NULL,
    template_id INTEGER     NOT NULL REFERENCES npc_templates (id),
    orientation INTEGER     NOT NULL CHECK (orientation BETWEEN 0 AND 7),
    PRIMARY KEY (event, map_id, cell_id)
);
-- Les quêtes parmi lesquelles Félix Nowel tire au hasard, pour un joueur de ce niveau.
CREATE TABLE gift_missions (
    quest_id  INTEGER NOT NULL PRIMARY KEY REFERENCES quests (id),
    min_level INTEGER NOT NULL CHECK (min_level > 0),
    max_level INTEGER NOT NULL,
    CHECK (max_level >= min_level)
);

-- Hector ne traverse que pendant la saison ; sur l'île, il ramène toujours au port.
DELETE FROM npc_placements WHERE map_id = 9468 AND template_id = 795;
INSERT INTO event_npcs (event, map_id, cell_id, template_id, orientation) VALUES
    ('CHRISTMAS', 9468, 367, 795, 3),
    ('CHRISTMAS', 6, 180, 1232, 1),
    ('CHRISTMAS', 6, 182, 1233, 3);

INSERT INTO event_wanderers (event, monster_id, sub_area_id) VALUES
    ('CHRISTMAS', 2819, 10);

-- Il n'offre son bouclier qu'une fois.
UPDATE monster_drops SET drop_condition = 'FIRST_COPY' WHERE monster_id = 2819 AND item_template_id = 11732;

INSERT INTO dialog_questions (id, text) VALUES
    (3254, 'Pfiouuuuuuu... Fait vraiment trop chaud ici... 
T''en as jamais marre d''tout ce soleil, c''te chaleur ? 
 
*transpire à grosses gouttes* 
 
Hum j''ai bien envie de r''tourner sur mon île moi...'),
    (3255, 'Tiens, tu veux d''jà r''partir ?'),
    (3257, 'Bah en fait c''est pas vraiment une île... Enfin si mais non... On dirait plutôt une espèce d''glaçon géant qui flotte sur l''eau. 
D''ailleurs il bouge le glaçon, l''capitaine dit qu''on n''pourra bientôt plus l''atteindre... 
 
*soupire* 
 
Quel gâchis... C''t''un endroit magique... Y a des trésors par terre, aux pieds d''Abraknydes bizarres... L''paradis des Enutrofs...'),
    (3259, 'Bien, j''espère que tu as un bon cache-oreilles !
Euh au fait...
Je pose la question juste pour la forme, mais tu n''es pas un mioche déguisé en adulte n''est-ce pas ?
Tes parents veulent bien que tu viennes ?
Parce que le dernier moutard que j''ai emmené, il est pas r''venu...
A tous les coups il a pas voulu quitter mon île, mais sa mère elle me poursuit partout depuis...

*regarde par dessus son épaule*

Bon, hum... Dépêches-toi, moi j'' me sauve !'),
    (3260, 'Bah c''est pas l''appel de l''aventure qui t''étouffe toi. 
Allez file, tu m''donnes chaud.'),
    (3261, 'Hum... Tu m''as l''air d''une belle chochotte toi... 
Bon t''as de la chance, je dois retourner à Madrestam. 
Allez monte.'),
    (3262, 'Ouf tu m''as fait peur. 
Je n''sais pas ce qu''ils ont tous, mais j''ai d''jà fait r''partir une vingtaine de Iops pleurnichards qui promettaient de n''plus jamais être méchants d''toute leur vie. 
Toi au moins t''as des... tripes ! 
Allez on s''revoit plus tard !'),
    (7603, 'C''est terrible, vraiment terrible...'),
    (7604, 'Figure-toi que d''ignobles êtres, que dis-je, d''infâmes créatures ont commis un crime abominable. 
Ces ordures ont cambriolé l''entrepôt du Père Nowel et dérobé toutes les caisses avant de retourner au fond de leur donjon. 
Si personne ne fait rien pour les récupérer, les enfants du Monde des Douze ne pourront pas fêter Nowel cette année. Te rends-tu comptes de ce que cela signifie ?'),
    (7605, 'Ah, je suis heureux que tu le prennes ainsi. 
Tu peux m''aider en allant chercher toi-même la caisse volée par une de ces créatures. J''ai entendu dire que malgré leur acte d''une incroyable bassesse, les voleurs pourraient être pris de remords si le Père Nowel se présentait à eux pour réclamer les objets volés. Tu devrais peut-être essayer de te faire passer pour lui, et si malgré ça les voleurs restent réticents, un bon coup sur la tête devrait finir de les convaincre.'),
    (7610, 'Mille mercis. Grâce à toi, de nombreux enfants méritants recevront leurs jouets pour Nowel. 
Pour te remercier de ta générosité, je t''ai préparé quelques cadeaux. J''espère qu''ils te plairont. 
Si tu trouves les cadeaux trop petits, ma femme te les échangera volontiers contre un cadeau plus gros. Et JOYEUX NOWEL !'),
    (7611, 'Bonzour, ze suis la femme de Félix. Ze peux éçanzer 3 cadeaux de Nowel Ridicule contre un satisfaisant, ou bien 3 cadeaux de Nowel satisfaisant contre un cadeau de Nowel potentiellement surpuissant !'),
    (7612, 'J''attends des nouvelles des autres aventuriers pour savoir si toutes les caisses ont été récupérées. Repasse me voir plus tard, au cas où il en manquerait encore quelques-unes.');

-- La traversée.
INSERT INTO npc_map_greetings (map_id, npc_template_id, question_id) VALUES
    (9468, 795, 3254),
    (9979, 795, 3255),
    (9946, 795, 5494);
DELETE FROM dialog_answer_effects WHERE answer_id IN (2896, 2897, 2898, 2900, 2901, 2902, 2903, 2904);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (3254, 0, 2896),
    (3257, 0, 2897),
    (3259, 0, 2900),
    (3255, 0, 2902),
    (3255, 1, 2904),
    (3261, 0, 2903);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (2896, 0, 'ASK_QUESTION', 3257, NULL, NULL),
    (2897, 0, 'ASK_QUESTION', 3258, NULL, NULL),
    (2898, 0, 'ASK_QUESTION', 3259, NULL, NULL),
    (2900, 0, 'TELEPORT', NULL, 9979, 213),
    (2901, 0, 'ASK_QUESTION', 3260, NULL, NULL),
    (2902, 0, 'ASK_QUESTION', 3261, NULL, NULL),
    (2903, 0, 'TELEPORT', NULL, 9468, 185),
    (2904, 0, 'ASK_QUESTION', 3262, NULL, NULL);

-- Félix : la caisse volée, l'ordre de mission, le cadeau.
DELETE FROM dialog_question_answers WHERE question_id BETWEEN 7603 AND 7612;
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (7603, 0, 7604),
    (7604, 0, 7605),
    (7604, 1, 7603),
    (7605, 0, 7606),
    (7607, 0, 7610),
    (7607, 1, 7607),
    (7607, 2, 7611),
    (7608, 0, 7608);
DELETE FROM dialog_answer_effects WHERE answer_id IN (7604, 7605, 7606, 7607, 7608, 7610);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id) VALUES
    (7604, 0, 'ASK_QUESTION', 7604),
    (7605, 0, 'ASK_QUESTION', 7605),
    (7606, 0, 'ASK_QUESTION', 7606),
    (7607, 0, 'ASK_QUESTION', 7608),
    (7608, 0, 'ASK_QUESTION', 7606),
    (7610, 0, 'ASK_QUESTION', 7610);
INSERT INTO dialog_answer_services (answer_id, service) VALUES
    (7606, 'ASSIGN_GIFT_MISSION'),
    (7607, 'ASSIGN_GIFT_MISSION'),
    (7610, 'RETURN_CRATE');

INSERT INTO quest_steps (id, quest_id, position, name, experience, kamas) VALUES
    (1063, 495, 0, 'Usine à jouets.', 0, 1000),
    (1064, 496, 0, 'Usine à jouets.', 0, 1000),
    (1065, 497, 0, 'Usine à jouets.', 0, 1000),
    (1066, 498, 0, 'Usine à jouets.', 0, 1000),
    (1067, 499, 0, 'Usine à jouets.', 0, 1000),
    (1068, 500, 0, 'Usine à jouets.', 0, 1000),
    (1069, 501, 0, 'Usine à jouets.', 0, 1000),
    (1070, 502, 0, 'Usine à jouets.', 0, 1000),
    (1071, 503, 0, 'Usine à jouets.', 0, 1000),
    (1072, 504, 0, 'Usine à jouets.', 0, 1000),
    (1073, 505, 0, 'Usine à jouets.', 0, 1000),
    (1074, 506, 0, 'Usine à jouets.', 0, 1000),
    (1075, 507, 0, 'Usine à jouets.', 0, 1000),
    (1076, 508, 0, 'Usine à jouets.', 0, 1000),
    (1077, 509, 0, 'Usine à jouets.', 0, 1000),
    (1078, 510, 0, 'Usine à jouets.', 0, 1000),
    (1079, 511, 0, 'Usine à jouets.', 0, 1000),
    (1080, 512, 0, 'Usine à jouets.', 0, 1000),
    (1081, 513, 0, 'Usine à jouets.', 0, 1000),
    (1082, 514, 0, 'Usine à jouets.', 0, 1000),
    (1083, 515, 0, 'Usine à jouets.', 0, 1000),
    (1084, 516, 0, 'Usine à jouets.', 0, 1000),
    (1085, 517, 0, 'Usine à jouets.', 0, 1000),
    (1086, 518, 0, 'Usine à jouets.', 0, 1000),
    (1087, 519, 0, 'Usine à jouets.', 0, 1000),
    (1088, 520, 0, 'Usine à jouets.', 0, 1000),
    (1089, 521, 0, 'Usine à jouets.', 0, 1000),
    (1090, 522, 0, 'Usine à jouets.', 0, 1000),
    (1091, 523, 0, 'Usine à jouets.', 0, 1000);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES
    (1063, 0, 10920, 1),
    (1064, 0, 10920, 1),
    (1065, 0, 10920, 1),
    (1066, 0, 10920, 1),
    (1067, 0, 10920, 1),
    (1068, 0, 10920, 1),
    (1069, 0, 10920, 1),
    (1070, 0, 10920, 1),
    (1071, 0, 10920, 1),
    (1072, 0, 10920, 1),
    (1073, 0, 10920, 1),
    (1074, 0, 10920, 1),
    (1075, 0, 10920, 1),
    (1076, 0, 10920, 1),
    (1077, 0, 10920, 1),
    (1078, 0, 10920, 1),
    (1079, 0, 10920, 1),
    (1080, 0, 10920, 1),
    (1081, 0, 10920, 1),
    (1082, 0, 10920, 1),
    (1083, 0, 10920, 1),
    (1084, 0, 10920, 1),
    (1085, 0, 10920, 1),
    (1086, 0, 10920, 1),
    (1087, 0, 10920, 1),
    (1088, 0, 10920, 1),
    (1089, 0, 10920, 1),
    (1090, 0, 10920, 1),
    (1091, 0, 10920, 1);
INSERT INTO quest_objectives (id, step_id, position, type, npc_template_id, monster_id, quantity) VALUES
    (3533, 1063, 0, 6, NULL, 147, 1),
    (3534, 1063, 1, 1, 1232, NULL, 1),
    (3535, 1064, 0, 6, NULL, 799, 1),
    (3536, 1064, 1, 1, 1232, NULL, 1),
    (3537, 1065, 0, 6, NULL, 928, 1),
    (3538, 1065, 1, 1, 1232, NULL, 1),
    (3539, 1066, 0, 6, NULL, 800, 1),
    (3540, 1066, 1, 1, 1232, NULL, 1),
    (3541, 1067, 0, 6, NULL, 457, 1),
    (3542, 1067, 1, 1, 1232, NULL, 1),
    (3543, 1068, 0, 6, NULL, 797, 1),
    (3544, 1068, 1, 1, 1232, NULL, 1),
    (3545, 1069, 0, 6, NULL, 792, 1),
    (3546, 1069, 1, 1, 1232, NULL, 1),
    (3547, 1070, 0, 6, NULL, 1027, 1),
    (3548, 1070, 1, 1, 1232, NULL, 1),
    (3549, 1071, 0, 6, NULL, 669, 1),
    (3550, 1071, 1, 1, 1232, NULL, 1),
    (3551, 1072, 0, 6, NULL, 232, 1),
    (3552, 1072, 1, 1, 1232, NULL, 1),
    (3553, 1073, 0, 6, NULL, 173, 1),
    (3554, 1073, 1, 1, 1232, NULL, 1),
    (3555, 1074, 0, 6, NULL, 113, 1),
    (3556, 1074, 1, 1, 1232, NULL, 1),
    (3557, 1075, 0, 6, NULL, 670, 1),
    (3558, 1075, 1, 1, 1232, NULL, 1),
    (3559, 1076, 0, 6, NULL, 1051, 1),
    (3560, 1076, 1, 1, 1232, NULL, 1),
    (3561, 1077, 0, 6, NULL, 1188, 1),
    (3562, 1077, 1, 1, 1232, NULL, 1),
    (3563, 1078, 0, 6, NULL, 854, 1),
    (3564, 1078, 1, 1, 1232, NULL, 1),
    (3565, 1079, 0, 6, NULL, 568, 1),
    (3566, 1079, 1, 1, 1232, NULL, 1),
    (3567, 1080, 0, 6, NULL, 289, 1),
    (3568, 1080, 1, 1, 1232, NULL, 1),
    (3569, 1081, 0, 6, NULL, 121, 1),
    (3570, 1081, 1, 1, 1232, NULL, 1),
    (3571, 1082, 0, 6, NULL, 612, 1),
    (3572, 1082, 1, 1, 1232, NULL, 1),
    (3573, 1083, 0, 6, NULL, 780, 1),
    (3574, 1083, 1, 1, 1232, NULL, 1),
    (3575, 1084, 0, 6, NULL, 1071, 1),
    (3576, 1084, 1, 1, 1232, NULL, 1),
    (3577, 1085, 0, 6, NULL, 1086, 1),
    (3578, 1085, 1, 1, 1232, NULL, 1),
    (3579, 1086, 0, 6, NULL, 382, 1),
    (3580, 1086, 1, 1, 1232, NULL, 1),
    (3581, 1087, 0, 6, NULL, 1159, 1),
    (3582, 1087, 1, 1, 1232, NULL, 1),
    (3583, 1088, 0, 6, NULL, 478, 1),
    (3584, 1088, 1, 1, 1232, NULL, 1),
    (3585, 1089, 0, 6, NULL, 257, 1),
    (3586, 1089, 1, 1, 1232, NULL, 1),
    (3587, 1090, 0, 6, NULL, 827, 1),
    (3588, 1090, 1, 1, 1232, NULL, 1),
    (3589, 1091, 0, 6, NULL, 1045, 1),
    (3590, 1091, 1, 1, 1232, NULL, 1);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES
    (7610, 0, 'COMPLETE_OBJECTIVE', NULL, 3534),
    (7610, 1, 'COMPLETE_OBJECTIVE', NULL, 3536),
    (7610, 2, 'COMPLETE_OBJECTIVE', NULL, 3538),
    (7610, 3, 'COMPLETE_OBJECTIVE', NULL, 3540),
    (7610, 4, 'COMPLETE_OBJECTIVE', NULL, 3542),
    (7610, 5, 'COMPLETE_OBJECTIVE', NULL, 3544),
    (7610, 6, 'COMPLETE_OBJECTIVE', NULL, 3546),
    (7610, 7, 'COMPLETE_OBJECTIVE', NULL, 3548),
    (7610, 8, 'COMPLETE_OBJECTIVE', NULL, 3550),
    (7610, 9, 'COMPLETE_OBJECTIVE', NULL, 3552),
    (7610, 10, 'COMPLETE_OBJECTIVE', NULL, 3554),
    (7610, 11, 'COMPLETE_OBJECTIVE', NULL, 3556),
    (7610, 12, 'COMPLETE_OBJECTIVE', NULL, 3558),
    (7610, 13, 'COMPLETE_OBJECTIVE', NULL, 3560),
    (7610, 14, 'COMPLETE_OBJECTIVE', NULL, 3562),
    (7610, 15, 'COMPLETE_OBJECTIVE', NULL, 3564),
    (7610, 16, 'COMPLETE_OBJECTIVE', NULL, 3566),
    (7610, 17, 'COMPLETE_OBJECTIVE', NULL, 3568),
    (7610, 18, 'COMPLETE_OBJECTIVE', NULL, 3570),
    (7610, 19, 'COMPLETE_OBJECTIVE', NULL, 3572),
    (7610, 20, 'COMPLETE_OBJECTIVE', NULL, 3574),
    (7610, 21, 'COMPLETE_OBJECTIVE', NULL, 3576),
    (7610, 22, 'COMPLETE_OBJECTIVE', NULL, 3578),
    (7610, 23, 'COMPLETE_OBJECTIVE', NULL, 3580),
    (7610, 24, 'COMPLETE_OBJECTIVE', NULL, 3582),
    (7610, 25, 'COMPLETE_OBJECTIVE', NULL, 3584),
    (7610, 26, 'COMPLETE_OBJECTIVE', NULL, 3586),
    (7610, 27, 'COMPLETE_OBJECTIVE', NULL, 3588),
    (7610, 28, 'COMPLETE_OBJECTIVE', NULL, 3590);
INSERT INTO gift_missions (quest_id, min_level, max_level) VALUES
    (495, 20, 50),
    (496, 20, 50),
    (497, 20, 50),
    (498, 20, 50),
    (499, 20, 50),
    (500, 20, 50),
    (501, 51, 80),
    (502, 51, 80),
    (503, 51, 80),
    (504, 51, 80),
    (505, 51, 80),
    (506, 81, 110),
    (507, 81, 110),
    (508, 81, 110),
    (509, 81, 110),
    (510, 81, 110),
    (511, 111, 140),
    (512, 111, 140),
    (513, 111, 140),
    (514, 111, 140),
    (515, 111, 140),
    (516, 141, 170),
    (517, 141, 170),
    (518, 141, 170),
    (519, 171, 1000),
    (520, 171, 1000),
    (521, 171, 1000),
    (522, 171, 1000),
    (523, 171, 1000);

-- Zezette échange trois cadeaux contre un plus gros.
UPDATE npc_templates SET greeting_question_id = 7611 WHERE id = 1233;
INSERT INTO npc_barters (npc_template_id, position, item_template_id, quantity) VALUES
    (1233, 0, 10913, 1),
    (1233, 1, 10914, 1);
INSERT INTO npc_barter_costs (npc_template_id, position, item_template_id, quantity) VALUES
    (1233, 0, 10912, 3),
    (1233, 1, 10913, 3);

-- Les cadeaux de Félix contiennent ce que contiennent ceux de l'île, du petit à l'incroyable ; le plus beau cache aussi,
-- une fois sur dix-huit, un objet d'apparence de Nowel.
INSERT INTO item_surprises (template_id, gift_template_id, weight)
SELECT CASE template_id WHEN 8336 THEN 10912 WHEN 8337 THEN 10913 ELSE 10914 END, gift_template_id, weight
FROM item_surprises WHERE template_id IN (8336, 8337, 8340);
INSERT INTO item_surprises (template_id, gift_template_id, weight) VALUES
    (10914, 11717, 66),
    (10914, 11724, 66),
    (10914, 11725, 66),
    (10914, 11726, 66),
    (10914, 12847, 66),
    (10914, 12848, 66),
    (10914, 12849, 66),
    (10914, 13346, 66),
    (10914, 13362, 66),
    (10914, 13363, 66),
    (10914, 13364, 66),
    (10914, 13365, 66),
    (10914, 20368, 66),
    (10914, 20369, 66),
    (10914, 20370, 66),
    (10914, 20371, 66),
    (10914, 20372, 66),
    (10914, 20373, 66),
    (10914, 20374, 66);
