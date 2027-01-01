-- Salles de donjon incomplètes (EMU129-463), relevées comme celles d'Incarnam (EMU129-462) : il y manquait des monstres
-- par rapport aux guides de xixou.io (Dofus Retro), souvent chez le boss. Chaque salle reçoit la composition du guide. Les
-- grades déjà réglés sont gardés ; ceux des espèces ajoutées suivent leurs voisines de donjon.
DELETE FROM fixed_monster_group_members WHERE group_id IN (
    36, 119, 123, 179, 188, 189, 193, 211, 215, 229, 238, 240, 241, 242, 244,
    258, 259, 264, 311, 326, 350, 358, 359, 361, 362, 363, 1027, 1054, 1063, 1065,
    1066, 1067, 1072, 1073, 5001);

-- Abraknydes.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 8716 : 1 Abraknyde, 1 Tronknyde, 1 Araknotron, 1 Champa Rouge.
    (241, 0, 47, 1, 5), (241, 1, 256, 1, 5), (241, 2, 917, 1, 5), (241, 3, 653, 1, 5),
    -- 8718 : 1 Abraknyde Vénérable, 1 Champa Vert, 1 Champa Rouge, 1 Abrakne.
    (242, 0, 254, 1, 5), (242, 1, 652, 1, 5), (242, 2, 653, 1, 5), (242, 3, 650, 1, 1),
    -- 8721 : 3 Araknotron, 2 Abraknyde Vénérable.
    (1027, 0, 917, 1, 5), (1027, 1, 917, 1, 5), (1027, 2, 917, 1, 5), (1027, 3, 254, 1, 5),
    (1027, 4, 254, 1, 5),
    -- 8723 : 2 Abrakne, 4 Champa Vert, 2 Abraknyde Vénérable.
    (244, 0, 650, 1, 1), (244, 1, 650, 1, 1), (244, 2, 652, 1, 5), (244, 3, 652, 1, 5),
    (244, 4, 652, 1, 5), (244, 5, 652, 1, 5), (244, 6, 254, 1, 5), (244, 7, 254, 1, 5),
    -- 8711 : 2 Araknotron, 2 Abrakne, 1 Abraknyde Sombre, 3 Abraknyde Vénérable.
    (238, 0, 917, 1, 5), (238, 1, 917, 1, 5), (238, 2, 650, 1, 1), (238, 3, 650, 1, 1),
    (238, 4, 253, 1, 5), (238, 5, 254, 1, 5), (238, 6, 254, 1, 5), (238, 7, 254, 1, 5);

-- Blops : le blop ordinaire de chaque couleur.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 11879 : 1 Tronkoblop, 1 Blopignon, 1 Blop Reinette, 1 Blop Griotte, 1 Blop Indigo.
    (1072, 0, 1183, 1, 2), (1072, 1, 1182, 1, 2), (1072, 2, 276, 1, 5), (1072, 3, 275, 1, 5),
    (1072, 4, 274, 1, 5),
    -- 11887 : 1 Blop Coco Royal, 1 Blop Coco, 3 Blopignon, 3 Tronkoblop.
    (1073, 0, 1184, 1, 5), (1073, 1, 273, 1, 5), (1073, 2, 1182, 1, 1), (1073, 3, 1182, 1, 1),
    (1073, 4, 1182, 1, 1), (1073, 5, 1183, 2, 2), (1073, 6, 1183, 2, 2), (1073, 7, 1183, 2, 2),
    -- 11888 : 1 Blop Griotte Royal, 1 Blop Griotte, 3 Blopignon, 3 Tronkoblop.
    (361, 0, 1185, 1, 5), (361, 1, 275, 1, 5), (361, 2, 1182, 1, 5), (361, 3, 1182, 1, 5),
    (361, 4, 1182, 1, 5), (361, 5, 1183, 1, 5), (361, 6, 1183, 1, 5), (361, 7, 1183, 1, 5),
    -- 11889 : 1 Blop Indigo Royal, 1 Blop Indigo, 3 Blopignon, 3 Tronkoblop.
    (362, 0, 1186, 1, 5), (362, 1, 274, 1, 5), (362, 2, 1182, 1, 5), (362, 3, 1182, 1, 5),
    (362, 4, 1182, 1, 5), (362, 5, 1183, 1, 5), (362, 6, 1183, 1, 5), (362, 7, 1183, 1, 5),
    -- 11890 : 1 Blop Reinette Royal, 1 Blop Reinette, 3 Blopignon, 3 Tronkoblop.
    (363, 0, 1187, 1, 5), (363, 1, 276, 1, 5), (363, 2, 1182, 1, 5), (363, 3, 1182, 1, 5),
    (363, 4, 1182, 1, 5), (363, 5, 1183, 1, 5), (363, 6, 1183, 1, 5), (363, 7, 1183, 1, 5);

-- Bouftous, chez le boss.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 2083 : 1 Bouftou Royal, 3 Chef de Guerre Bouftou, 4 Bouftou.
    (36, 0, 147, 1, 5), (36, 1, 148, 1, 5), (36, 2, 148, 1, 5), (36, 3, 148, 1, 5),
    (36, 4, 101, 1, 5), (36, 5, 101, 1, 5), (36, 6, 101, 1, 5), (36, 7, 101, 1, 5);

-- Bworker.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 7522 : 2 Mama Bwork, 1 Bwork Elémental de Feu, 1 Bwork Elémental de Terre, 2 Bwork Archer, 1 Bwork Mage, 1
    -- Bwork.
    (211, 0, 479, 1, 5), (211, 1, 479, 1, 5), (211, 2, 484, 1, 5), (211, 3, 487, 1, 5),
    (211, 4, 74, 1, 5), (211, 5, 74, 1, 5), (211, 6, 53, 1, 5), (211, 7, 876, 1, 5);

-- Champs, chez le boss.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 9774 : 1 Tournesol Affamé, 1 Larve Bleue, 1 Larve Orange, 1 Larve Verte, 1 Rose Démoniaque, 1 Champ Champ, 1
    -- Pissenlit Diabolique.
    (1054, 0, 799, 1, 5), (1054, 1, 31, 1, 2), (1054, 2, 46, 1, 2), (1054, 3, 34, 1, 1),
    (1054, 4, 78, 2, 5), (1054, 5, 59, 4, 5), (1054, 6, 79, 2, 4);

-- Ensablé : la salle 5 répétait la 4, et le boss y était deux fois.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 10156 : 8 Crabe.
    (1063, 0, 63, 2, 4), (1063, 1, 63, 2, 4), (1063, 2, 63, 2, 4), (1063, 3, 63, 2, 4),
    (1063, 4, 63, 2, 4), (1063, 5, 63, 2, 4), (1063, 6, 63, 2, 4), (1063, 7, 63, 2, 4),
    -- 10160 : 2 Crabe, 2 Pichon Orange, 2 Pichon Vert.
    (1065, 0, 63, 2, 4), (1065, 1, 63, 2, 4), (1065, 2, 920, 1, 1), (1065, 3, 920, 1, 1),
    (1065, 4, 923, 1, 1), (1065, 5, 923, 1, 1),
    -- 10161 : 1 Pichon Orange, 1 Pichon Bleu, 1 Pichon Blanc, 1 Pichon Vert, 4 Etoile de la Mer d'Asse.
    (326, 0, 920, 1, 1), (326, 1, 921, 1, 1), (326, 2, 922, 1, 1), (326, 3, 923, 1, 1),
    (326, 4, 927, 1, 5), (326, 5, 927, 1, 5), (326, 6, 927, 1, 5), (326, 7, 927, 1, 5),
    -- 10163 : 3 Crabe, 1 Pichon Orange, 1 Pichon Bleu, 1 Pichon Blanc, 1 Pichon Vert, 1 Pichon Kloune.
    (1066, 0, 63, 2, 4), (1066, 1, 63, 2, 4), (1066, 2, 63, 2, 4), (1066, 3, 920, 1, 1),
    (1066, 4, 921, 1, 1), (1066, 5, 922, 1, 1), (1066, 6, 923, 1, 1), (1066, 7, 924, 1, 1),
    -- 10164 : 1 Mob l'Eponge, 1 Pichon Kloune, 1 Pichon Vert, 1 Pichon Blanc, 1 Pichon Bleu, 1 Pichon Orange, 1
    -- Etoile de la Mer d'Asse, 1 Raul Mops.
    (1067, 0, 928, 1, 5), (1067, 1, 924, 1, 1), (1067, 2, 923, 1, 1), (1067, 3, 922, 1, 1),
    (1067, 4, 921, 1, 1), (1067, 5, 920, 1, 1), (1067, 6, 927, 2, 2), (1067, 7, 926, 1, 1);

-- Forgerons.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 2096 : 4 Bandit du clan des Roublards, 3 Boulanger Sombre, 1 Mineur Sombre.
    (179, 0, 155, 4, 4), (179, 1, 155, 4, 4), (179, 2, 155, 4, 4), (179, 3, 155, 5, 5),
    (179, 4, 153, 4, 4), (179, 5, 153, 4, 4), (179, 6, 153, 4, 4), (179, 7, 118, 4, 4);

-- Fungus, chez le boss.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 11941 : 1 Ougah, 2 Tromperelle, 1 Champaknyde, 1 Champodonte, 1 Champmane, 1 Champbis, 1 Champ à Gnons.
    (5001, 0, 1159, 1, 5), (5001, 1, 1153, 1, 5), (5001, 2, 1153, 1, 5), (5001, 3, 1154, 1, 5),
    (5001, 4, 1155, 1, 5), (5001, 5, 1156, 1, 5), (5001, 6, 1157, 1, 5), (5001, 7, 1158, 1, 5);

-- Larves, chez le boss.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 8203 : 1 Shin Larve, 2 Larve Saphir, 2 Larve Rubis, 2 Larve Emeraude, 1 Larve Dorée.
    (215, 0, 457, 1, 5), (215, 1, 412, 1, 5), (215, 2, 412, 1, 5), (215, 3, 413, 1, 5),
    (215, 4, 413, 1, 5), (215, 5, 414, 1, 5), (215, 6, 414, 1, 5), (215, 7, 411, 1, 5);

-- Pandikazes.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 8326 : 5 Pandikaze aérien, 2 Pandikaze vertige.
    (229, 0, 578, 1, 4), (229, 1, 578, 1, 4), (229, 2, 578, 1, 4), (229, 3, 578, 1, 4),
    (229, 4, 578, 1, 4), (229, 5, 579, 1, 5), (229, 6, 579, 1, 5);

-- Rats de Brâkmar : neuf monstres dans la salle 5.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 10176 : 2 Rat d'Egoutant, 2 Chaman d'Egoutant, 1 Rat Klure.
    (119, 0, 442, 1, 5), (119, 1, 442, 1, 5), (119, 2, 447, 1, 5), (119, 3, 447, 1, 5),
    (119, 4, 937, 1, 5),
    -- 10194 : 5 Rat de Marais, 2 Rat d'Egoutant, 1 Chaman d'Egoutant.
    (123, 0, 935, 1, 5), (123, 1, 935, 1, 5), (123, 2, 935, 1, 5), (123, 3, 935, 1, 5),
    (123, 4, 935, 1, 5), (123, 5, 442, 1, 5), (123, 6, 442, 1, 5), (123, 7, 447, 1, 5);

-- Scarafeuilles, chez le boss.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 9784 : 1 Scarabosse Doré, 3 Scarafeuille Noir, 1 Scarafeuille Rouge, 1 Scarafeuille Bleu, 1 Scarafeuille Vert,
    -- 1 Scarafeuille Blanc.
    (311, 0, 797, 1, 5), (311, 1, 795, 1, 1), (311, 2, 795, 1, 1), (311, 3, 795, 1, 1),
    (311, 4, 194, 1, 3), (311, 5, 198, 1, 3), (311, 6, 240, 1, 2), (311, 7, 241, 1, 3);

-- Tofu Royal.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 9528 : 1 Tofoune, 1 Tofukaz, 1 Tofu.
    (264, 0, 804, 1, 5), (264, 1, 806, 1, 1), (264, 2, 98, 1, 5);

-- Chêne Mou.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 8714 : 1 Branche Soignante, 4 Abraknyde Sombre Irascible, 3 Abrakne Sombre Irascible.
    (240, 0, 260, 2, 2), (240, 1, 991, 1, 5), (240, 2, 991, 1, 5), (240, 3, 991, 1, 5),
    (240, 4, 991, 1, 5), (240, 5, 992, 1, 5), (240, 6, 992, 1, 5), (240, 7, 992, 1, 5),
    -- 9121 : 2 Abraknyde Sombre Irascible, 6 Abrakne Sombre Irascible.
    (258, 0, 991, 1, 5), (258, 1, 991, 1, 5), (258, 2, 992, 1, 5), (258, 3, 992, 1, 5),
    (258, 4, 992, 1, 5), (258, 5, 992, 1, 5), (258, 6, 992, 1, 5), (258, 7, 992, 1, 5),
    -- 9122 : 1 Branche Invocatrice, 4 Abraknyde Sombre Irascible, 3 Abrakne Sombre Irascible.
    (259, 0, 258, 4, 4), (259, 1, 991, 1, 5), (259, 2, 991, 1, 5), (259, 3, 991, 1, 5),
    (259, 4, 991, 1, 5), (259, 5, 992, 1, 5), (259, 6, 992, 1, 5), (259, 7, 992, 1, 5);

-- Grotte Hesque, chez le boss.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 11079 : 1 Corailleur Magistral, 1 Corailleur, 1 Palmifleur Kouraçao, 1 Palmifleur Malibout, 1 Palmifleur
    -- Passaoh, 1 Palmifleur Morito, 1 Crustorail Kouraçao, 1 Crustorail Malibout.
    (350, 0, 1027, 1, 1), (350, 1, 1022, 1, 1), (350, 2, 1064, 1, 1), (350, 3, 1065, 1, 1),
    (350, 4, 1066, 1, 1), (350, 5, 1067, 1, 1), (350, 6, 1060, 1, 1), (350, 7, 1061, 1, 1);

-- Kimbo.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 11128 : 1 Bitouf Aérien, 1 Poolay, 2 Meupette, 1 Kaskargo, 2 Abrakleur Clair.
    (358, 0, 1020, 1, 5), (358, 1, 1043, 1, 5), (358, 2, 1046, 1, 5), (358, 3, 1046, 1, 5),
    (358, 4, 1044, 1, 5), (358, 5, 1047, 1, 5), (358, 6, 1047, 1, 5),
    -- 11133 : 1 Kimbo, 2 Bitouf Aérien, 2 Kaskargo, 1 Abrakleur Clair, 1 Poolay, 1 Meupette.
    (359, 0, 1045, 1, 5), (359, 1, 1020, 1, 5), (359, 2, 1020, 1, 5), (359, 3, 1044, 1, 5),
    (359, 4, 1044, 1, 5), (359, 5, 1047, 1, 5), (359, 6, 1043, 1, 5), (359, 7, 1046, 1, 5);

-- Squelettes.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    -- 2113 : 2 Chafer, 1 Chafer Invisible, 5 Tofu Maléfique.
    (188, 0, 54, 1, 5), (188, 1, 54, 1, 5), (188, 2, 110, 1, 5), (188, 3, 111, 1, 5),
    (188, 4, 111, 1, 5), (188, 5, 111, 1, 5), (188, 6, 111, 1, 5), (188, 7, 111, 1, 5),
    -- 2114 : 2 Chafer, 2 Chafer Invisible, 4 Tofu Maléfique.
    (189, 0, 54, 1, 5), (189, 1, 54, 1, 5), (189, 2, 110, 1, 5), (189, 3, 110, 1, 5),
    (189, 4, 111, 1, 5), (189, 5, 111, 1, 5), (189, 6, 111, 1, 5), (189, 7, 111, 1, 5),
    -- 2118 : 4 Rib, 2 Chafer Fantassin.
    (193, 0, 108, 1, 5), (193, 1, 108, 1, 5), (193, 2, 108, 1, 5), (193, 3, 108, 1, 5),
    (193, 4, 396, 1, 5), (193, 5, 396, 1, 5);

-- Tynril : trois groupes au hasard s'ajoutaient au groupe de la salle 6.
UPDATE map_monster_spawns SET group_count = 0 WHERE map_id = 11084;
