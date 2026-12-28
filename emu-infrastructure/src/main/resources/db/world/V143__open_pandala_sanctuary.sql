-- Sanctuaire de Pandala (EMU129-285) : traversée, quatre branches élémentaires, bougies spectrales et quinze salles de boss.
-- Le parcours vient des dialogues, des cartes et des soleils du Dofus Retro 1.50. Estimé, faute de source : la composition
-- des groupes, le quai de la capitaine, les cases d'arrivée et celles des groupes.

-- Éteindre une bougie spectrale donne la relique de sa branche et ramène à l'entrée.
CREATE TABLE relic_candles (
    map_id           INTEGER NOT NULL REFERENCES maps (id),
    cell_id          INTEGER NOT NULL,
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id),
    target_map_id    INTEGER NOT NULL REFERENCES maps (id),
    target_cell_id   INTEGER NOT NULL,
    PRIMARY KEY (map_id, cell_id)
);
INSERT INTO relic_candles (map_id, cell_id, item_template_id, target_map_id, target_cell_id) VALUES
    (12283, 309, 13164, 12280, 279),
    (12286, 284, 13162, 12280, 302),
    (12289, 269, 13163, 12280, 135),
    (12292, 266, 13165, 12280, 413);

INSERT INTO dungeons (id, name, key_item_id, entrance_map_id, first_room_map_id, first_room_cell_id) VALUES
    (40, 'Sanctuaire de Pandala', 13171, 12279, 12280, 297);

-- Deux combats mènent à la bougie d'une branche ; vaincre le boss ramène dehors.
INSERT INTO dungeon_rooms (map_id, position, target_map_id, target_cell_id) VALUES
    (12281, 0, 12282, 440),
    (12282, 0, 12283, 138),
    (12284, 0, 12285, 433),
    (12285, 0, 12286, 434),
    (12287, 0, 12288, 206),
    (12288, 0, 12289, 384),
    (12290, 0, 12291, 35),
    (12291, 0, 12292, 427),
    (12293, 0, 12279, 142),
    (12294, 0, 12279, 142),
    (12295, 0, 12279, 142),
    (12296, 0, 12279, 142),
    (12297, 0, 12279, 142),
    (12298, 0, 12279, 142),
    (12299, 0, 12279, 142),
    (12300, 0, 12279, 142),
    (12301, 0, 12279, 142),
    (12302, 0, 12279, 142),
    (12303, 0, 12279, 142),
    (12304, 0, 12279, 142),
    (12305, 0, 12279, 142),
    (12306, 0, 12279, 142),
    (12307, 0, 12279, 142);

-- Le portique mène à la Terre, la passerelle à l'Eau, l'échelle à l'Air et le défilé au Feu.
INSERT INTO map_exits (map_id, cell_id, target_map_id, target_cell_id) VALUES
    (12280, 120, 12287, 388),
    (12280, 264, 12281, 419),
    (12280, 288, 12284, 433),
    (12280, 442, 12290, 51),
    (12281, 434, 12280, 279),
    (12284, 448, 12280, 302),
    (12287, 403, 12280, 135),
    (12290, 22, 12280, 413);

-- Chez le boss, chaque maître élémentaire dont on n'a pas donné la relique se bat à ses côtés.
INSERT INTO fixed_monster_groups (id, map_id, cell_id, motionless) VALUES
    (10350, 12281, 252, FALSE),
    (10351, 12282, 108, FALSE),
    (10352, 12284, 195, FALSE),
    (10353, 12285, 135, FALSE),
    (10354, 12287, 180, FALSE),
    (10355, 12288, 283, FALSE),
    (10356, 12290, 298, FALSE),
    (10357, 12291, 396, FALSE),
    (10358, 12293, 226, FALSE),
    (10359, 12294, 226, FALSE),
    (10360, 12295, 226, FALSE),
    (10361, 12296, 226, FALSE),
    (10362, 12297, 226, FALSE),
    (10363, 12298, 226, FALSE),
    (10364, 12299, 226, FALSE),
    (10365, 12300, 226, FALSE),
    (10366, 12301, 226, FALSE),
    (10367, 12302, 226, FALSE),
    (10368, 12303, 226, FALSE),
    (10369, 12304, 226, FALSE),
    (10370, 12305, 226, FALSE),
    (10371, 12306, 226, FALSE),
    (10372, 12307, 226, FALSE);
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    (10350, 0, 2990, 1, 5), (10350, 1, 2990, 1, 5), (10350, 2, 2991, 1, 5), (10350, 3, 2991, 1, 5),
    (10350, 4, 2992, 1, 5), (10350, 5, 2994, 1, 5), (10351, 0, 2996, 1, 5), (10351, 1, 2995, 1, 5),
    (10351, 2, 2990, 1, 5), (10351, 3, 2992, 1, 5), (10351, 4, 2994, 1, 5), (10352, 0, 3001, 1, 5),
    (10352, 1, 3001, 1, 5), (10352, 2, 2975, 1, 5), (10352, 3, 2975, 1, 5), (10352, 4, 2979, 1, 5),
    (10352, 5, 3000, 1, 5), (10353, 0, 2976, 1, 5), (10353, 1, 2974, 1, 5), (10353, 2, 2978, 1, 5),
    (10353, 3, 2975, 1, 5), (10353, 4, 2979, 1, 5), (10354, 0, 2980, 1, 5), (10354, 1, 2981, 1, 5),
    (10354, 2, 2982, 1, 5), (10354, 3, 2982, 1, 5), (10354, 4, 2983, 1, 5), (10354, 5, 2983, 1, 5),
    (10355, 0, 2984, 1, 5), (10355, 1, 2980, 1, 5), (10355, 2, 2981, 1, 5), (10355, 3, 2982, 1, 5),
    (10355, 4, 2983, 1, 5), (10356, 0, 3004, 1, 5), (10356, 1, 3004, 1, 5), (10356, 2, 3003, 1, 5),
    (10356, 3, 3003, 1, 5), (10356, 4, 3005, 1, 5), (10356, 5, 3002, 1, 5), (10357, 0, 2973, 1, 5),
    (10357, 1, 3004, 1, 5), (10357, 2, 3003, 1, 5), (10357, 3, 3005, 1, 5), (10357, 4, 3002, 1, 5),
    (10358, 0, 2997, 1, 5), (10358, 1, 2996, 1, 5), (10358, 2, 2976, 1, 5), (10358, 3, 2984, 1, 5),
    (10359, 0, 2997, 1, 5), (10359, 1, 2976, 1, 5), (10359, 2, 2984, 1, 5), (10359, 3, 2973, 1, 5),
    (10360, 0, 2997, 1, 5), (10360, 1, 2996, 1, 5), (10360, 2, 2976, 1, 5), (10360, 3, 2973, 1, 5),
    (10361, 0, 2997, 1, 5), (10361, 1, 2996, 1, 5), (10361, 2, 2984, 1, 5), (10361, 3, 2973, 1, 5),
    (10362, 0, 2997, 1, 5), (10362, 1, 2984, 1, 5), (10362, 2, 2973, 1, 5), (10363, 0, 2997, 1, 5),
    (10363, 1, 2996, 1, 5), (10363, 2, 2973, 1, 5), (10364, 0, 2997, 1, 5), (10364, 1, 2976, 1, 5),
    (10364, 2, 2973, 1, 5), (10365, 0, 2997, 1, 5), (10365, 1, 2976, 1, 5), (10365, 2, 2984, 1, 5),
    (10366, 0, 2997, 1, 5), (10366, 1, 2996, 1, 5), (10366, 2, 2984, 1, 5), (10367, 0, 2997, 1, 5),
    (10367, 1, 2996, 1, 5), (10367, 2, 2976, 1, 5), (10368, 0, 2997, 1, 5), (10368, 1, 2973, 1, 5),
    (10369, 0, 2997, 1, 5), (10369, 1, 2984, 1, 5), (10370, 0, 2997, 1, 5), (10370, 1, 2976, 1, 5),
    (10371, 0, 2997, 1, 5), (10371, 1, 2996, 1, 5), (10372, 0, 2997, 1, 5);

-- La capitaine sur la rive du pont de Grobe et sur l'île, Vasco de Kama devant la grotte, Quaï Gone Gin devant la crypte.
INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES
    (8375, 414, 1287, 3),
    (12279, 266, 1287, 1),
    (12279, 128, 1288, 3),
    (12280, 227, 1289, 3);
INSERT INTO npc_map_greetings (map_id, npc_template_id, question_id) VALUES
    (12279, 1287, 9939);

-- Vasco de Kama garde le Grobouclier en guise de clef.
INSERT INTO dialog_passages (map_id, question_id, position, answer_id, toll, key_item_id, target_map_id,
                             target_cell_id) VALUES
    (12279, 9940, 0, 10124, 'KEY', 13171, 12280, 297);

INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (9938, 0, 10120),
    (9938, 1, 10121),
    (9939, 0, 10122),
    (9939, 1, 10123),
    (9940, 1, 10125),
    (9941, 0, 10126),
    (9941, 1, 10266),
    (9942, 0, 10127),
    (9942, 1, 10128),
    (9942, 2, 10129),
    (9942, 3, 10130),
    (9942, 4, 10131),
    (9942, 5, 10132),
    (9942, 6, 10133),
    (9942, 7, 10134),
    (9942, 8, 10135),
    (9942, 9, 10136),
    (9942, 10, 10137),
    (9942, 11, 10138),
    (9942, 12, 10139),
    (9942, 13, 10140),
    (9942, 14, 10141),
    (9942, 15, 10126),
    (9942, 16, 10266);

INSERT INTO dialog_question_redirects (question_id, position, expression, target_question_id) VALUES
    (9941, 0, 'PO=13162', 9942),
    (9941, 1, 'PO=13163', 9942),
    (9941, 2, 'PO=13164', 9942),
    (9941, 3, 'PO=13165', 9942);

-- Le gardien de la crypte propose de donner exactement les reliques qu'on porte.
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES
    (10127, 'PO!13162&PO!13163&PO!13164&PO=13165'),
    (10128, 'PO!13162&PO!13163&PO=13164&PO!13165'),
    (10129, 'PO!13162&PO=13163&PO!13164&PO!13165'),
    (10130, 'PO=13162&PO!13163&PO!13164&PO!13165'),
    (10131, 'PO=13162&PO!13163&PO=13164&PO!13165'),
    (10132, 'PO=13162&PO=13163&PO!13164&PO!13165'),
    (10133, 'PO!13162&PO=13163&PO=13164&PO!13165'),
    (10134, 'PO!13162&PO!13163&PO=13164&PO=13165'),
    (10135, 'PO=13162&PO!13163&PO!13164&PO=13165'),
    (10136, 'PO!13162&PO=13163&PO!13164&PO=13165'),
    (10137, 'PO=13162&PO=13163&PO=13164&PO!13165'),
    (10138, 'PO=13162&PO!13163&PO=13164&PO=13165'),
    (10139, 'PO!13162&PO=13163&PO=13164&PO=13165'),
    (10140, 'PO=13162&PO=13163&PO!13164&PO=13165'),
    (10141, 'PO=13162&PO=13163&PO=13164&PO=13165');

INSERT INTO dialog_answer_costs (answer_id, kamas) VALUES
    (10120, 500),
    (10127, 0), (10128, 0), (10129, 0), (10130, 0), (10131, 0),
    (10132, 0), (10133, 0), (10134, 0), (10135, 0), (10136, 0),
    (10137, 0), (10138, 0), (10139, 0), (10140, 0), (10141, 0);

INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (10127, 13165, 1, 1), (10128, 13164, 1, 1), (10129, 13163, 1, 1),
    (10130, 13162, 1, 1), (10131, 13162, 1, 1), (10131, 13164, 1, 1), (10132, 13162, 1, 1),
    (10132, 13163, 1, 1), (10133, 13163, 1, 1), (10133, 13164, 1, 1), (10134, 13164, 1, 1),
    (10134, 13165, 1, 1), (10135, 13162, 1, 1), (10135, 13165, 1, 1), (10136, 13163, 1, 1),
    (10136, 13165, 1, 1), (10137, 13162, 1, 1), (10137, 13163, 1, 1), (10137, 13164, 1, 1),
    (10138, 13162, 1, 1), (10138, 13164, 1, 1), (10138, 13165, 1, 1), (10139, 13163, 1, 1),
    (10139, 13164, 1, 1), (10139, 13165, 1, 1), (10140, 13162, 1, 1), (10140, 13163, 1, 1),
    (10140, 13165, 1, 1), (10141, 13162, 1, 1), (10141, 13163, 1, 1), (10141, 13164, 1, 1),
    (10141, 13165, 1, 1);

INSERT INTO dialog_answer_effects (answer_id, position, effect, map_id, cell_id) VALUES
    (10120, 0, 'TELEPORT', 12279, 281),
    (10122, 0, 'TELEPORT', 8375, 384),
    (10266, 0, 'TELEPORT', 12279, 142),
    (10127, 0, 'TELEPORT', 12293, 234),
    (10128, 0, 'TELEPORT', 12294, 234),
    (10129, 0, 'TELEPORT', 12295, 234),
    (10130, 0, 'TELEPORT', 12296, 234),
    (10131, 0, 'TELEPORT', 12297, 234),
    (10132, 0, 'TELEPORT', 12298, 234),
    (10133, 0, 'TELEPORT', 12299, 234),
    (10134, 0, 'TELEPORT', 12300, 234),
    (10135, 0, 'TELEPORT', 12301, 234),
    (10136, 0, 'TELEPORT', 12302, 234),
    (10137, 0, 'TELEPORT', 12303, 234),
    (10138, 0, 'TELEPORT', 12304, 234),
    (10139, 0, 'TELEPORT', 12305, 234),
    (10140, 0, 'TELEPORT', 12306, 234),
    (10141, 0, 'TELEPORT', 12307, 234);
INSERT INTO dialog_answer_effects (answer_id, position, effect) VALUES
    (10121, 0, 'CLOSE'), (10123, 0, 'CLOSE'), (10125, 0, 'CLOSE'), (10126, 0, 'CLOSE');

-- La potion mène sur l'île, devant la grotte.
INSERT INTO item_use_actions VALUES
    (13395, 1, 'TELEPORT', 12279, 142);

-- Le riz de l'amulette, que laisse l'Épouvantail du Riz.
INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight) VALUES
    (690, 13177, 0.5, 100, 1);

-- Avec emu.drops.all-items, la panoplie Grobe, le Kumokan et le Grobouclier tombent sur les fantômes du sanctuaire, comme dans V68.
INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability)
SELECT m.id, i.id, 0.4, 0, 1, 'ALL_ITEMS'
FROM monsters m, item_templates i
WHERE i.id BETWEEN 13166 AND 13171 AND m.id IN (SELECT monster_id FROM fixed_monster_group_members WHERE group_id BETWEEN 10350 AND 10372);
