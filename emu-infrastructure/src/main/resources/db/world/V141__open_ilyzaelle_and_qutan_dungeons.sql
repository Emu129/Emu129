-- Belvédère d'Ilyzaelle (EMU129-283) et Sanctuaire de Qu'Tan (EMU129-284) : gardiens, salles, groupes et potions.
-- Salles et groupes d'après xixou.io ; cartes, gardiens et cases des gardiens d'après la base publique de StarLoco.
-- Estimé, faute de source : la case où l'on arrive dans chaque salle et celle où se tient le groupe.

INSERT INTO dungeons (id, name, key_item_id, entrance_map_id, first_room_map_id, first_room_cell_id) VALUES
    (38, 'Belvédère d''Ilyzaelle', 11474, 4383, 11971, 32),
    (39, 'Sanctuaire de Qu''Tan', 11475, 4919, 11965, 426);

-- Une victoire mène à la salle suivante, puis dehors après le boss. La cinquième salle n'a pas de combat.
DELETE FROM dungeon_rooms WHERE map_id BETWEEN 11965 AND 11976;
INSERT INTO dungeon_rooms (map_id, position, target_map_id, target_cell_id) VALUES
    (11971, 0, 11973, 432),
    (11973, 0, 11972, 413),
    (11972, 0, 11974, 160),
    (11974, 0, 11970, 383),
    (11976, 0, 4383, 69),
    (11965, 0, 11966, 412),
    (11966, 0, 11967, 307),
    (11967, 0, 11968, 453),
    (11968, 0, 11969, 426),
    (11975, 0, 4919, 164);

-- Le soleil de la première salle ramène dehors.
INSERT INTO map_exits (map_id, cell_id, target_map_id, target_cell_id) VALUES
    (11971, 46, 4383, 69);

INSERT INTO fixed_monster_groups (id, map_id, cell_id, motionless) VALUES
    (10340, 11971, 140, FALSE),
    (10341, 11973, 138, FALSE),
    (10342, 11972, 196, FALSE),
    (10343, 11974, 109, FALSE),
    (10344, 11976, 141, FALSE),
    (10345, 11965, 183, FALSE),
    (10346, 11966, 182, FALSE),
    (10347, 11967, 269, FALSE),
    (10348, 11968, 268, FALSE),
    (10349, 11975, 212, FALSE);
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    (10340, 0, 1211, 1, 5), (10340, 1, 1211, 1, 5), (10340, 2, 1211, 1, 5), (10340, 3, 1211, 1, 5),
    (10340, 4, 1212, 1, 5), (10340, 5, 1212, 1, 5), (10340, 6, 1212, 1, 5), (10341, 0, 1214, 1, 5),
    (10341, 1, 1212, 1, 5), (10341, 2, 1212, 1, 5), (10341, 3, 1212, 1, 5), (10341, 4, 1212, 1, 5),
    (10342, 0, 1215, 1, 5), (10342, 1, 1215, 1, 5), (10342, 2, 1216, 1, 5), (10342, 3, 1216, 1, 5),
    (10342, 4, 1216, 1, 5), (10342, 5, 1216, 1, 5), (10343, 0, 1216, 1, 5), (10343, 1, 1216, 1, 5),
    (10343, 2, 1216, 1, 5), (10343, 3, 1216, 1, 5), (10343, 4, 1216, 1, 5), (10343, 5, 1213, 1, 5),
    (10343, 6, 1213, 1, 5), (10343, 7, 1213, 1, 5), (10344, 0, 1170, 1, 5), (10344, 1, 1204, 1, 5),
    (10344, 2, 1205, 1, 5), (10344, 3, 1206, 1, 5), (10344, 4, 1207, 1, 5), (10345, 0, 1210, 1, 5),
    (10345, 1, 1210, 1, 5), (10345, 2, 1210, 1, 5), (10345, 3, 1209, 1, 5), (10345, 4, 1209, 1, 5),
    (10345, 5, 1209, 1, 5), (10345, 6, 1209, 1, 5), (10346, 0, 1217, 1, 5), (10346, 1, 1210, 1, 5),
    (10346, 2, 1210, 1, 5), (10346, 3, 1210, 1, 5), (10346, 4, 1210, 1, 5), (10347, 0, 1219, 1, 5),
    (10347, 1, 1219, 1, 5), (10347, 2, 1218, 1, 5), (10347, 3, 1218, 1, 5), (10347, 4, 1218, 1, 5),
    (10347, 5, 1218, 1, 5), (10348, 0, 1220, 1, 5), (10348, 1, 1220, 1, 5), (10348, 2, 1220, 1, 5),
    (10348, 3, 1218, 1, 5), (10348, 4, 1218, 1, 5), (10348, 5, 1218, 1, 5), (10348, 6, 1218, 1, 5),
    (10348, 7, 1218, 1, 5), (10349, 0, 1195, 1, 5), (10349, 1, 1210, 1, 5), (10349, 2, 1210, 1, 5),
    (10349, 3, 1197, 1, 5), (10349, 4, 1197, 1, 5);

INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES
    (4383, 52, 1038, 1),
    (11970, 254, 1283, 1),
    (4919, 179, 1284, 3),
    (11969, 282, 1282, 1);

-- Devant le boss, la potion évite la fatigue (-200 dans chaque caractéristique pour le combat) ; on peut aussi forcer.
INSERT INTO dialog_passages (map_id, question_id, position, answer_id, toll, key_item_id, target_map_id,
                             target_cell_id) VALUES
    (4383, 5503, 0, 4621, 'KEY', 11474, 11971, 32),
    (4383, 5503, 1, 7707, 'KEYRING', 11474, 11971, 32),
    (11970, 7678, 0, 7703, 'FREE', NULL, 11976, 437),
    (11970, 7678, 1, 7705, 'FREE', NULL, 11976, 437),
    (11970, 7678, 2, 7706, 'FREE', NULL, 4383, 69),
    (4919, 7679, 0, 7708, 'KEY', 11475, 11965, 426),
    (4919, 7679, 1, 7709, 'KEYRING', 11475, 11965, 426),
    (11969, 7678, 0, 7704, 'FREE', NULL, 11975, 426),
    (11969, 7678, 1, 7705, 'FREE', NULL, 11975, 426),
    (11969, 7678, 2, 7706, 'FREE', NULL, 4919, 164);
INSERT INTO dialog_passage_items (map_id, question_id, answer_id, item_template_id, quantity, consumed) VALUES
    (11970, 7678, 7703, 11700, 1, 1),
    (11969, 7678, 7704, 11701, 1, 1);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity, kamas) VALUES
    (7705, 0, 11552, 1, NULL);

-- Le trousseau porte aussi ces deux clefs.
INSERT INTO item_template_effects (template_id, position, effect_id, min_value, max_value) VALUES
    (10207, 36, 814, 11474, 11474),
    (10207, 37, 814, 11475, 11475);

-- Avec emu.drops.all-items, les deux panoplies tombent sur les monstres de leur donjon, comme dans V68 : 10 % partagés
-- entre eux. Le butin permanent, lui, reste celui du Retro.
INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability)
SELECT m.id, i.item_template_id, 0.91, 0, 1, 'ALL_ITEMS'
FROM monsters m, item_set_items i
WHERE i.set_id = 163 AND m.id IN (1170, 1204, 1205, 1206, 1207, 1211, 1212, 1213, 1214, 1215, 1216);

INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability)
SELECT m.id, i.item_template_id, 1.25, 0, 1, 'ALL_ITEMS'
FROM monsters m, item_set_items i
WHERE i.set_id = 164 AND m.id IN (1195, 1197, 1209, 1210, 1217, 1218, 1219, 1220);
