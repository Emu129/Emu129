-- Monstres agressifs (EMU129-182), d'après la base publique StarLoco.
-- Généré par tools/generate_monster_aggressions_migration.py.

-- Distance en cases (somme des écarts, comme la portée des sorts) à laquelle un monstre attaque un joueur. Sans
-- sous-zone, il est agressif partout.
CREATE TABLE monster_aggressions (
    monster_id  INTEGER NOT NULL REFERENCES monsters (id),
    sub_area_id INTEGER REFERENCES sub_areas (id),
    distance    INTEGER NOT NULL CHECK (distance > 0),
    UNIQUE (monster_id, sub_area_id)
);

INSERT INTO monster_aggressions (monster_id, sub_area_id, distance) VALUES
    (53, NULL, 1), -- Bwork Mage
    (54, NULL, 1), -- Chafer
    (64, NULL, 3), -- Wabbit
    (65, NULL, 2), -- Black Wabbit
    (68, NULL, 1), -- Black Tiwabbit
    (72, NULL, 2), -- Tiwabbit Kiafin
    (74, NULL, 1), -- Bwork Archer
    (75, NULL, 2), -- DragOeuf Doré immature
    (76, NULL, 2), -- DragOeuf Blanc
    (82, NULL, 2), -- DragOeuf Noir immature
    (87, NULL, 2), -- DragOeuf Doré
    (88, NULL, 2), -- DragOeuf de Saphir
    (89, NULL, 2), -- DragOeuf Noir
    (90, NULL, 2), -- DragOeuf Blanc immature
    (91, NULL, 2), -- DragOeuf Noir Eveillé
    (93, NULL, 2), -- DragOeuf Blanc éveillé
    (94, NULL, 2), -- DragOeuf Doré éveillé
    (95, NULL, 2), -- DragOeuf de Saphir éveillé
    (96, NULL, 2), -- Tiwabbit
    (97, NULL, 3), -- Wo Wabbit
    (99, NULL, 3), -- Grand Pa Wabbit
    (108, NULL, 1), -- Rib
    (110, NULL, 1), -- Chafer Invisible
    (112, NULL, 2), -- Boo
    (118, 29, 1), -- Mineur Sombre
    (118, 31, 1), -- Mineur Sombre
    (118, 96, 1), -- Mineur Sombre
    (155, NULL, 1), -- Bandit du clan des Roublards
    (179, NULL, 2), -- Wabbit Squelette
    (211, NULL, 1), -- Kanniboul Archer
    (212, NULL, 1), -- Kanniboul Thierry
    (213, NULL, 1), -- Kanniboul Jav
    (214, NULL, 1), -- Kanniboul Sarbak
    (216, NULL, 2), -- Gloutovore
    (233, NULL, 1), -- Trooll
    (253, NULL, 2), -- Abraknyde Sombre
    (261, NULL, 2), -- Crocodaille
    (263, NULL, 3), -- Chef Crocodaille
    (290, NULL, 1), -- Chafer Lancier
    (291, NULL, 1), -- Chafer Archer
    (292, NULL, 1), -- Chafer d'élite
    (296, NULL, 10), -- Milicien
    (396, NULL, 1), -- Chafer Fantassin
    (415, NULL, 1), -- Chafer Archer de Brâkmar
    (423, NULL, 5), -- Kralamoure Géant
    (442, NULL, 2), -- Rat d'Egoutant
    (447, NULL, 2), -- Chaman d'Egoutant
    (449, NULL, 2), -- Rat d'Hyoactif
    (450, NULL, 3), -- Gardienne des Egouts
    (465, NULL, 1), -- Rat d'Egoutant malade
    (466, NULL, 2), -- Bandit Manchot
    (583, NULL, 3), -- Fantôme Pandikaze
    (584, NULL, 3), -- Fantôme Maho Firefoux
    (585, NULL, 3), -- Fantôme Soryo Firefoux
    (586, NULL, 3), -- Fantôme Léopardo
    (587, NULL, 3), -- Fantôme Yokai Firefoux
    (588, NULL, 3), -- Fantôme Tanukouï San
    (589, NULL, 3), -- Fantôme Pandule
    (590, NULL, 3), -- Fantôme Tanuki Chan
    (594, NULL, 3), -- Fantôme Tanuki Chan
    (595, NULL, 3), -- Fantôme Tanuki Chan
    (596, NULL, 3), -- Fantôme Tanuki Chan
    (597, NULL, 3), -- Fantôme Pandore
    (598, NULL, 3), -- Fantôme Tanuki Chan
    (671, NULL, 4), -- Bouftou des Cavernes
    (672, NULL, 4), -- Boufcoul
    (744, NULL, 2), -- Koalak Sanguin
    (745, NULL, 2), -- Warko Violet
    (746, NULL, 2), -- Warko Marron
    (747, NULL, 2), -- DoK Alako
    (748, NULL, 2), -- Koalak Immature
    (749, NULL, 2), -- Guerrier Koalak
    (751, NULL, 2), -- Koalak Indigo
    (752, NULL, 2), -- Koalak Coco
    (753, NULL, 2), -- Koalak Griotte
    (754, NULL, 2), -- Koalak Reinette
    (755, NULL, 2), -- Mama Koalak
    (756, NULL, 2), -- Koalak Farouche
    (758, NULL, 2), -- Maître Koalak
    (759, NULL, 2), -- Chevaucheur Koalak
    (760, NULL, 2), -- Momie Koalak
    (761, NULL, 2), -- Fossoyeur Koalak
    (762, NULL, 2), -- Workette
    (763, NULL, 2), -- Drakoalak
    (783, NULL, 2), -- Fauchalak
    (784, NULL, 2), -- Piralak
    (785, NULL, 2), -- Koalak Forestier
    (786, NULL, 2), -- Pékeualak
    (791, NULL, 10), -- Trooll Apprivoisé
    (795, NULL, 1), -- Scarafeuille Noir
    (798, NULL, 1), -- Scarafeuille Immature
    (853, NULL, 2), -- Dragoeuf Guerrier
    (854, NULL, 2), -- Crocabulia
    (855, NULL, 2), -- Dragueuse
    (858, NULL, 2), -- Dragoss Noir Eveillé
    (862, NULL, 2), -- Dragoeuf Volant
    (876, NULL, 1), -- Bwork
    (878, NULL, 2), -- Dragoss Blanc Eveillé
    (879, NULL, 2), -- Dragoss Doré Eveillé
    (884, NULL, 2), -- Dragoss de Saphir
    (885, NULL, 2), -- Dragoss Blanc
    (886, NULL, 2), -- Dragoss Doré
    (899, NULL, 2), -- Black Tiwabbitus
    (905, NULL, 2), -- Dragoss de Saphir Eveillé
    (929, NULL, 5), -- Péki Garou
    (935, NULL, 2), -- Rat de Marais
    (936, NULL, 2), -- Rat Batteur
    (937, NULL, 2), -- Rat Klure
    (938, NULL, 2), -- Rat Basher
    (939, NULL, 2), -- Rat Noir
    (940, NULL, 2), -- Rat Blanc
    (941, NULL, 2), -- Rat Bajoie
    (942, NULL, 2), -- Rat Croc
    (996, NULL, 1), -- Chafer Prépubère
    (1029, NULL, 2), -- Floribonde
    (1041, NULL, 2), -- Bitouf Sombre
    (1052, NULL, 2), -- Maître Zoth
    (1053, NULL, 2), -- Gamine Zoth
    (1054, NULL, 2), -- Guerrier Zoth
    (1055, NULL, 2), -- Disciple Zoth
    (1056, NULL, 2), -- Sergent Zoth
    (1057, NULL, 2), -- Roissingue
    (1058, NULL, 2), -- Tourbassingue
    (1059, NULL, 2), -- Bourbassingue
    (1073, NULL, 2), -- Brouture
    (1074, NULL, 2), -- Nerbe
    (1075, NULL, 2), -- Fécorce
    (1076, NULL, 2), -- Chiendent
    (1077, NULL, 2), -- Abrakleur Sombre
    (1098, NULL, 2), -- Disciple Zoth
    (1099, NULL, 2), -- Disciple Zoth
    (1100, NULL, 2), -- Gamine Zoth
    (1101, NULL, 2), -- Gamine Zoth
    (1102, NULL, 2), -- Guerrier Zoth
    (1103, NULL, 2), -- Guerrier Zoth
    (1104, NULL, 2), -- Maître Zoth
    (1105, NULL, 2), -- Maître Zoth
    (1106, NULL, 2), -- Sergent Zoth
    (1107, NULL, 2), -- Sergent Zoth
    (1153, NULL, 1), -- Tromperelle
    (1154, NULL, 1), -- Champaknyde
    (1155, NULL, 1), -- Champodonte
    (1156, NULL, 1), -- Champmane
    (1157, NULL, 1), -- Champbis
    (1158, NULL, 1), -- Champ à Gnons
    (1159, NULL, 1), -- Ougah
    (2273, NULL, 2), -- Ratlbol l'Aigri
    (2275, NULL, 2), -- Ratéhaifaim le Professeur
    (2428, NULL, 3), -- Crok le Beau
    (2470, NULL, 3), -- Fansiss la Brêle
    (2477, NULL, 3); -- Fanburn le Viril
