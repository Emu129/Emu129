-- Prismes et conquête de territoire (EMU129-23).

-- Zones à conquérir : 119, soit dix-sept par village comme sur les serveurs officiels. Le client n'en a pas la liste ;
-- ce sont ici les zones d'extérieur qui ont une voisine, sans les cités, les temples ni les donjons.
CREATE TABLE conquest_territories (
    sub_area_id INTEGER NOT NULL PRIMARY KEY REFERENCES sub_areas (id)
);
INSERT INTO conquest_territories (sub_area_id) VALUES
    (1), (2), (3), (4), (5), (6), (7), (8),
    (9), (10), (11), (12), (22), (23), (25), (27),
    (28), (29), (30), (31), (32), (33), (38), (42),
    (54), (55), (56), (57), (59), (61), (62), (68),
    (69), (70), (71), (72), (76), (77), (87), (92),
    (93), (95), (96), (97), (98), (99), (100), (101),
    (102), (103), (105), (106), (107), (108), (109), (115),
    (116), (117), (118), (119), (152), (161), (162), (163),
    (164), (165), (166), (167), (168), (169), (170), (171),
    (173), (174), (177), (178), (179), (180), (181), (209),
    (230), (231), (232), (233), (234), (235), (253), (275),
    (276), (277), (278), (315), (316), (334), (335), (451),
    (452), (453), (454), (455), (457), (461), (464), (468),
    (469), (471), (472), (479), (480), (481), (482), (483),
    (484), (485), (486), (488), (490), (492), (495);

-- Zones mitoyennes de chacune, celles de la carte du client, dans les deux sens. L'île de Grobe touche en plus les deux
-- zones de Pandala que relie son pont, qui n'est pas une zone à conquérir.
CREATE TABLE conquest_neighbours (
    sub_area_id  INTEGER NOT NULL REFERENCES conquest_territories (sub_area_id),
    neighbour_id INTEGER NOT NULL REFERENCES sub_areas (id),
    PRIMARY KEY (sub_area_id, neighbour_id)
);
INSERT INTO conquest_neighbours (sub_area_id, neighbour_id) VALUES
    (1, 34), (1, 161), (1, 173), (1, 180), (1, 479), (1, 488), (2, 10), (2, 15),
    (2, 28), (2, 29), (2, 33), (2, 41), (2, 91), (2, 101), (2, 102), (2, 252),
    (2, 480), (2, 491), (3, 13), (3, 14), (3, 27), (3, 179), (3, 313), (3, 479),
    (3, 481), (3, 482), (3, 485), (4, 5), (4, 6), (4, 21), (4, 22), (4, 29),
    (4, 31), (4, 35), (4, 103), (4, 170), (4, 480), (4, 481), (4, 490), (4, 492),
    (5, 4), (5, 21), (5, 481), (5, 482), (5, 483), (6, 4), (6, 7), (6, 39),
    (6, 103), (7, 6), (8, 91), (8, 233), (8, 276), (8, 277), (8, 483), (9, 22),
    (10, 2), (10, 15), (10, 16), (10, 17), (10, 20), (10, 29), (10, 91), (10, 315),
    (10, 318), (10, 479), (10, 480), (10, 484), (10, 485), (10, 488), (11, 29), (11, 87),
    (11, 170), (12, 32), (12, 77), (12, 170), (22, 4), (22, 9), (22, 170), (23, 29),
    (23, 61), (23, 87), (23, 91), (23, 170), (23, 315), (25, 161), (25, 162), (25, 163),
    (25, 164), (27, 3), (27, 13), (27, 179), (27, 479), (27, 481), (28, 2), (28, 101),
    (28, 180), (28, 278), (28, 488), (29, 2), (29, 4), (29, 10), (29, 11), (29, 23),
    (29, 87), (29, 103), (29, 170), (29, 200), (29, 480), (29, 481), (30, 97), (30, 98),
    (31, 4), (31, 233), (32, 12), (32, 181), (32, 451), (32, 452), (32, 466), (32, 490),
    (33, 2), (33, 168), (33, 169), (38, 43), (38, 54), (38, 55), (38, 56), (38, 57),
    (38, 59), (38, 62), (38, 68), (38, 69), (38, 70), (38, 84), (38, 95), (38, 169),
    (38, 178), (38, 231), (38, 235), (38, 279), (38, 334), (42, 54), (54, 38), (54, 42),
    (54, 68), (54, 76), (54, 84), (54, 169), (54, 177), (54, 178), (54, 493), (54, 498),
    (55, 38), (56, 38), (57, 38), (57, 61), (57, 71), (57, 72), (57, 94), (57, 212),
    (57, 492), (57, 495), (59, 38), (61, 23), (61, 53), (61, 57), (61, 502), (61, 503),
    (61, 504), (61, 505), (61, 506), (61, 507), (61, 508), (61, 509), (61, 510), (61, 511),
    (61, 515), (62, 38), (62, 64), (62, 74), (68, 38), (68, 43), (68, 54), (68, 69),
    (69, 38), (69, 43), (69, 68), (69, 209), (70, 38), (71, 57), (71, 496), (72, 53),
    (72, 57), (72, 280), (72, 502), (72, 503), (72, 504), (72, 505), (72, 506), (72, 507),
    (72, 508), (72, 509), (72, 510), (72, 511), (72, 515), (76, 54), (76, 79), (76, 80),
    (76, 81), (77, 12), (77, 78), (87, 11), (87, 23), (87, 29), (87, 170), (92, 95),
    (92, 97), (92, 98), (92, 101), (92, 102), (92, 169), (92, 173), (92, 177), (93, 165),
    (93, 167), (93, 481), (95, 38), (95, 92), (95, 99), (96, 91), (96, 98), (96, 173),
    (97, 30), (97, 92), (97, 98), (97, 174), (97, 177), (97, 178), (98, 30), (98, 92),
    (98, 96), (98, 97), (98, 312), (98, 335), (99, 95), (99, 100), (99, 181), (100, 99),
    (101, 2), (101, 28), (101, 41), (101, 92), (101, 102), (101, 173), (101, 278), (101, 488),
    (102, 2), (102, 41), (102, 92), (102, 101), (102, 169), (103, 4), (103, 6), (103, 29),
    (103, 481), (103, 490), (105, 106), (105, 107), (105, 108), (105, 109), (105, 119), (105, 143),
    (105, 152), (105, 171), (105, 476), (106, 105), (106, 113), (106, 117), (106, 124), (106, 171),
    (107, 105), (107, 112), (107, 116), (107, 152), (107, 171), (107, 476), (108, 105), (108, 111),
    (108, 115), (108, 119), (108, 171), (108, 487), (109, 105), (109, 114), (109, 118), (109, 119),
    (109, 133), (109, 171), (115, 108), (115, 111), (115, 120), (116, 107), (116, 112), (116, 121),
    (116, 144), (117, 106), (117, 113), (117, 122), (118, 109), (118, 114), (118, 123), (119, 105),
    (119, 108), (119, 109), (119, 171), (152, 105), (152, 107), (152, 476), (161, 1), (161, 25),
    (162, 25), (163, 25), (164, 25), (165, 93), (165, 166), (165, 167), (165, 481), (166, 165),
    (167, 93), (167, 165), (168, 33), (168, 169), (168, 231), (168, 451), (169, 33), (169, 38),
    (169, 54), (169, 92), (169, 102), (169, 168), (169, 177), (170, 4), (170, 11), (170, 12),
    (170, 22), (170, 23), (170, 29), (170, 87), (170, 304), (170, 490), (171, 105), (171, 106),
    (171, 107), (171, 108), (171, 109), (171, 119), (173, 1), (173, 92), (173, 96), (173, 101),
    (173, 143), (173, 335), (174, 97), (177, 54), (177, 92), (177, 97), (177, 169), (177, 178),
    (178, 38), (178, 54), (178, 97), (178, 177), (179, 3), (179, 13), (179, 27), (180, 1),
    (180, 28), (180, 181), (180, 278), (180, 479), (181, 32), (181, 99), (181, 180), (181, 339),
    (181, 488), (209, 69), (230, 234), (231, 38), (231, 168), (231, 232), (231, 235), (232, 231),
    (232, 233), (232, 235), (233, 8), (233, 31), (233, 232), (233, 234), (233, 235), (234, 230),
    (234, 233), (234, 235), (235, 38), (235, 182), (235, 231), (235, 232), (235, 233), (235, 234),
    (235, 253), (253, 235), (253, 275), (275, 253), (276, 8), (277, 8), (278, 28), (278, 101),
    (278, 180), (315, 10), (315, 23), (315, 314), (315, 316), (316, 315), (334, 38), (335, 98),
    (335, 173), (335, 336), (451, 32), (451, 168), (451, 466), (452, 32), (453, 454), (453, 457),
    (453, 465), (453, 466), (453, 467), (453, 500), (454, 453), (454, 455), (454, 465), (454, 466),
    (454, 470), (455, 454), (455, 472), (457, 453), (457, 461), (457, 471), (461, 457), (464, 469),
    (464, 472), (464, 478), (468, 469), (468, 477), (468, 478), (469, 464), (469, 468), (469, 472),
    (471, 457), (472, 455), (472, 464), (472, 469), (479, 1), (479, 3), (479, 10), (479, 14),
    (479, 18), (479, 26), (479, 27), (479, 180), (479, 485), (479, 486), (480, 2), (480, 4),
    (480, 10), (480, 16), (480, 21), (480, 29), (480, 91), (480, 482), (480, 484), (481, 3),
    (481, 4), (481, 5), (481, 27), (481, 29), (481, 93), (481, 103), (481, 165), (482, 3),
    (482, 5), (482, 480), (482, 483), (482, 484), (483, 5), (483, 8), (483, 482), (484, 10),
    (484, 19), (484, 20), (484, 480), (484, 482), (484, 485), (485, 3), (485, 10), (485, 14),
    (485, 26), (485, 479), (485, 484), (485, 486), (486, 26), (486, 479), (486, 485), (488, 1),
    (488, 10), (488, 28), (488, 101), (488, 181), (490, 4), (490, 32), (490, 35), (490, 103),
    (490, 170), (492, 4), (492, 57), (495, 57);

-- Les sept villages de conquête : la salle de leur prisme, la carte que gardent leurs gardiens, et où mènent les potions
-- de village.
CREATE TABLE conquest_villages (
    sub_area_id     INTEGER NOT NULL PRIMARY KEY REFERENCES conquest_territories (sub_area_id),
    prism_map_id    INTEGER NOT NULL UNIQUE REFERENCES maps (id),
    prism_cell_id   INTEGER NOT NULL,
    door_map_id     INTEGER NOT NULL UNIQUE REFERENCES maps (id),
    arrival_map_id  INTEGER NOT NULL REFERENCES maps (id),
    arrival_cell_id INTEGER NOT NULL
);
INSERT INTO conquest_villages (sub_area_id, prism_map_id, prism_cell_id, door_map_id, arrival_map_id, arrival_cell_id) VALUES
    (62, 5383, 239, 5349, 5287, 262),
    (76, 6848, 240, 6846, 6845, 303),
    (115, 8325, 239, 7951, 8171, 187),
    (116, 8369, 239, 7896, 7895, 442),
    (117, 8368, 239, 8214, 8213, 276),
    (118, 8367, 239, 8268, 8211, 442),
    (468, 11197, 254, 11157, 11202, 146);

-- Passages que ferme la porte de chaque village.
CREATE TABLE conquest_village_doors (
    sub_area_id INTEGER NOT NULL REFERENCES conquest_villages (sub_area_id),
    map_id      INTEGER NOT NULL,
    cell_id     INTEGER NOT NULL,
    PRIMARY KEY (map_id, cell_id),
    FOREIGN KEY (map_id, cell_id) REFERENCES map_exits (map_id, cell_id)
);
INSERT INTO conquest_village_doors (sub_area_id, map_id, cell_id) VALUES
    (62, 5349, 110),
    (76, 6845, 243),
    (115, 7951, 263),
    (117, 8214, 347),
    (118, 8268, 307),
    (468, 11157, 272);

-- Le même gardien au service de l'une ou de l'autre cité.
CREATE TABLE conquest_village_guards (
    bonta_monster_id   INTEGER NOT NULL PRIMARY KEY REFERENCES monsters (id),
    brakmar_monster_id INTEGER NOT NULL UNIQUE REFERENCES monsters (id)
);
INSERT INTO conquest_village_guards (bonta_monster_id, brakmar_monster_id) VALUES
    (304, 303), (305, 306), (310, 308), (337, 351), (345, 346), (347, 348),
    (349, 350), (353, 355), (357, 356), (359, 360), (576, 575), (439, 444),
    (440, 445), (441, 443), (504, 507), (508, 509), (511, 510), (513, 512),
    (1099, 1098), (1101, 1100), (1103, 1102), (1105, 1104), (1107, 1106);

-- Cinq de ces doubles n'avaient pas de caractéristiques : ce sont celles du gardien de l'autre camp.
DELETE FROM monster_grades WHERE monster_id = 444;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals)
    SELECT 444, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals
    FROM monster_grades WHERE monster_id = 439;
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
    SELECT 444, grade, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 439;
DELETE FROM monster_grades WHERE monster_id = 445;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals)
    SELECT 445, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals
    FROM monster_grades WHERE monster_id = 440;
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
    SELECT 445, grade, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 440;
DELETE FROM monster_grades WHERE monster_id = 443;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals)
    SELECT 443, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals
    FROM monster_grades WHERE monster_id = 441;
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
    SELECT 443, grade, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 441;
DELETE FROM monster_grades WHERE monster_id = 1098;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals)
    SELECT 1098, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals
    FROM monster_grades WHERE monster_id = 1099;
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
    SELECT 1098, grade, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 1099;
INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability, drop_condition, condition_value)
    SELECT 1098, item_template_id, percent, threshold, max_per_fight, availability, drop_condition, condition_value
    FROM monster_drops WHERE monster_id = 1099;
DELETE FROM monster_grades WHERE monster_id = 1105;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals)
    SELECT 1105, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals
    FROM monster_grades WHERE monster_id = 1104;
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
    SELECT 1105, grade, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 1104;
INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability, drop_condition, condition_value)
    SELECT 1105, item_template_id, percent, threshold, max_per_fight, availability, drop_condition, condition_value
    FROM monster_drops WHERE monster_id = 1104;

-- Le prisme d'un village prend la place du cœur qui y apparaissait comme un monstre ordinaire.
DELETE FROM map_monster_candidates WHERE map_id IN (5383, 6848, 11197);
DELETE FROM map_monster_spawns WHERE map_id IN (5383, 6848, 11197);

-- De nouvelles actions pour les objets : la liste n'est plus figée dans la table, le serveur ignore celles qu'il ne
-- connaît pas.
CREATE TABLE open_item_use_actions (
    template_id  INTEGER     NOT NULL REFERENCES item_templates (id),
    position     INTEGER     NOT NULL,
    action       VARCHAR(20) NOT NULL,
    first_value  INTEGER     NOT NULL,
    second_value INTEGER     NOT NULL,
    PRIMARY KEY (template_id, position)
);
INSERT INTO open_item_use_actions SELECT template_id, position, action, first_value, second_value FROM item_use_actions;
DROP TABLE item_use_actions;
ALTER TABLE open_item_use_actions RENAME TO item_use_actions;

-- Prisme de conquête, Potion de rappel prismatique et potions des villages de conquête.
INSERT INTO item_use_actions (template_id, position, action, first_value, second_value) VALUES
    (8990, 1, 'PLACE_PRISM', 0, 0),
    (9039, 1, 'RETURN_TO_PRISM', 0, 0),
    (7426, 1, 'GO_TO_VILLAGE', 116, 0),
    (7427, 1, 'GO_TO_VILLAGE', 115, 0),
    (7428, 1, 'GO_TO_VILLAGE', 118, 0),
    (7429, 1, 'GO_TO_VILLAGE', 117, 0),
    (7430, 1, 'GO_TO_VILLAGE', 76, 0),
    (7431, 1, 'GO_TO_VILLAGE', 62, 0),
    (9036, 1, 'GO_TO_VILLAGE', 468, 0);
