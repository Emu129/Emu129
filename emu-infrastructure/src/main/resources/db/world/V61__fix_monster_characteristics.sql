-- Force des monstres (EMU129-125) : 512 des 587 monstres placés en jeu partageaient la même valeur passe-partout. Les
-- valeurs viennent de StarLoco, non officielles : personne d'autre ne les publie. StarLoco compte aussi des dommages
-- fixes, un pourcentage de dommages et des soins par monstre : trois colonnes les portent.
-- Écarts assumés avec StarLoco : un 9999 (valeur bouche-trou) devient la plus forte autre caractéristique du monstre ;
-- un archimonstre sans valeur propre prend celles de son monstre de base ; un monstre de niveau 20 ou plus où StarLoco
-- n'a rien rempli garde les nôtres.
-- Points de vie : StarLoco, sauf quand le bestiaire Retro (xixou.io) confirme les nôtres.
ALTER TABLE monster_grades ADD COLUMN damage INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN damage_percent INTEGER NOT NULL DEFAULT 0;
ALTER TABLE monster_grades ADD COLUMN heals INTEGER NOT NULL DEFAULT 0;

-- Caractéristiques, initiative et bonus fixes
-- Larve Bleue
UPDATE monster_grades SET strength = 10, wisdom = 0, intelligence = 0, chance = 0, agility = 0, initiative = 10 WHERE monster_id = 31 AND grade IN (1, 2, 3, 4, 5);
-- Larve Verte
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 30, initiative = 50 WHERE monster_id = 34 AND grade = 1;
UPDATE monster_grades SET strength = 30, intelligence = 0, chance = 30, initiative = 60 WHERE monster_id = 34 AND grade = 2;
UPDATE monster_grades SET strength = 40, intelligence = 0, chance = 30, initiative = 70 WHERE monster_id = 34 AND grade = 3;
UPDATE monster_grades SET strength = 50, intelligence = 0, chance = 30, initiative = 80 WHERE monster_id = 34 AND grade = 4;
UPDATE monster_grades SET strength = 60, intelligence = 0, chance = 30, initiative = 90 WHERE monster_id = 34 AND grade = 5;
-- Larve Orange
UPDATE monster_grades SET strength = 60, intelligence = 0, chance = 30, initiative = 90 WHERE monster_id = 46 AND grade = 1;
UPDATE monster_grades SET strength = 70, intelligence = 0, chance = 30, initiative = 100 WHERE monster_id = 46 AND grade = 2;
UPDATE monster_grades SET strength = 80, intelligence = 0, chance = 30, initiative = 110 WHERE monster_id = 46 AND grade = 3;
UPDATE monster_grades SET strength = 90, intelligence = 0, chance = 30, initiative = 120 WHERE monster_id = 46 AND grade = 4;
UPDATE monster_grades SET intelligence = 0, chance = 50, initiative = 150 WHERE monster_id = 46 AND grade = 5;
-- Abraknyde
UPDATE monster_grades SET strength = 50, intelligence = 0, chance = 0, agility = 10, initiative = 60, damage = 30, damage_percent = 30 WHERE monster_id = 47 AND grade = 1;
UPDATE monster_grades SET strength = 55, intelligence = 0, chance = 0, agility = 15, initiative = 70, damage = 30, damage_percent = 30 WHERE monster_id = 47 AND grade = 2;
UPDATE monster_grades SET strength = 60, intelligence = 0, chance = 0, agility = 20, initiative = 80, damage = 30, damage_percent = 30 WHERE monster_id = 47 AND grade = 3;
UPDATE monster_grades SET strength = 65, intelligence = 0, chance = 0, agility = 25, initiative = 90, damage = 30, damage_percent = 30 WHERE monster_id = 47 AND grade = 4;
UPDATE monster_grades SET strength = 70, intelligence = 0, chance = 0, agility = 30, initiative = 100, damage = 30, damage_percent = 30 WHERE monster_id = 47 AND grade = 5;
-- Tournesol Sauvage
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 0, agility = 5, initiative = 25, damage = 1 WHERE monster_id = 48 AND grade = 1;
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 0, agility = 6, initiative = 26, damage = 1 WHERE monster_id = 48 AND grade = 2;
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 0, agility = 7, initiative = 27, damage = 1 WHERE monster_id = 48 AND grade = 3;
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 0, agility = 8, initiative = 28, damage = 1 WHERE monster_id = 48 AND grade = 4;
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 0, agility = 10, initiative = 30, damage = 1 WHERE monster_id = 48 AND grade = 5;
-- Arakne
UPDATE monster_grades SET strength = 0, wisdom = 0, intelligence = 0, chance = 0, agility = 0, initiative = 0 WHERE monster_id = 52 AND grade IN (1, 2, 3, 4, 5);
-- Bwork Mage
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 150, chance = 0, agility = 100, initiative = 250 WHERE monster_id = 53 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 60, intelligence = 160, chance = 0, agility = 120, initiative = 280 WHERE monster_id = 53 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 70, intelligence = 170, chance = 0, agility = 140, initiative = 310 WHERE monster_id = 53 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 80, intelligence = 180, chance = 0, agility = 160, initiative = 340 WHERE monster_id = 53 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 90, intelligence = 190, chance = 0, agility = 180, initiative = 370 WHERE monster_id = 53 AND grade = 5;
-- Chafer
UPDATE monster_grades SET strength = 50, intelligence = 0, chance = 0, agility = 60, initiative = 110, damage = 30, damage_percent = 30 WHERE monster_id = 54 AND grade = 1;
UPDATE monster_grades SET strength = 55, intelligence = 0, chance = 0, agility = 65, initiative = 120, damage = 30, damage_percent = 30 WHERE monster_id = 54 AND grade = 2;
UPDATE monster_grades SET strength = 60, intelligence = 0, chance = 0, agility = 70, initiative = 130, damage = 30, damage_percent = 30 WHERE monster_id = 54 AND grade = 3;
UPDATE monster_grades SET strength = 65, intelligence = 0, chance = 0, agility = 75, initiative = 140, damage = 30, damage_percent = 30 WHERE monster_id = 54 AND grade = 4;
UPDATE monster_grades SET strength = 70, intelligence = 0, chance = 0, agility = 80, initiative = 150, damage = 30, damage_percent = 30 WHERE monster_id = 54 AND grade = 5;
-- Gelée Bleue
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 10, damage_percent = 10 WHERE monster_id = 55 AND grade = 1;
UPDATE monster_grades SET strength = 5, wisdom = 5, intelligence = 0, chance = 5, agility = 10, initiative = 20, damage = 10, damage_percent = 10 WHERE monster_id = 55 AND grade = 2;
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 0, chance = 10, agility = 20, initiative = 40, damage = 10, damage_percent = 10 WHERE monster_id = 55 AND grade = 3;
UPDATE monster_grades SET strength = 15, wisdom = 15, intelligence = 0, chance = 15, agility = 30, initiative = 60, damage = 10, damage_percent = 10 WHERE monster_id = 55 AND grade = 4;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 0, chance = 20, agility = 40, initiative = 80, damage = 10, damage_percent = 10 WHERE monster_id = 55 AND grade = 5;
-- Gelée Menthe
UPDATE monster_grades SET strength = 0, wisdom = 10, intelligence = 15, chance = 0, agility = 10, initiative = 25, damage = 15, damage_percent = 15 WHERE monster_id = 56 AND grade IN (1, 2, 3, 4, 5);
-- Gelée Fraise
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 10, chance = 30, agility = 5, initiative = 55, damage = 15, damage_percent = 15 WHERE monster_id = 57 AND grade = 1;
UPDATE monster_grades SET strength = 15, wisdom = 15, intelligence = 15, chance = 40, agility = 5, initiative = 75, damage = 15, damage_percent = 15 WHERE monster_id = 57 AND grade = 2;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 50, agility = 5, initiative = 95, damage = 15, damage_percent = 15 WHERE monster_id = 57 AND grade = 3;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 25, chance = 60, agility = 5, initiative = 115, damage = 15, damage_percent = 15 WHERE monster_id = 57 AND grade = 4;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 70, agility = 5, initiative = 130, damage = 15, damage_percent = 15 WHERE monster_id = 57 AND grade = 5;
-- Gelée Royale Bleue
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 200, agility = 120, initiative = 520 WHERE monster_id = 58 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 220, agility = 130, initiative = 590 WHERE monster_id = 58 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 240, agility = 140, initiative = 660 WHERE monster_id = 58 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 260, agility = 150, initiative = 730 WHERE monster_id = 58 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 280, agility = 160, initiative = 800 WHERE monster_id = 58 AND grade = 5;
-- Champ Champ
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 10, initiative = 10 WHERE monster_id = 59 AND grade IN (1, 2, 3, 4, 5);
-- Chevaucheur de Karne
UPDATE monster_grades SET strength = 100, wisdom = 30, intelligence = 0, chance = 0, initiative = 100, damage = 30, damage_percent = 30 WHERE monster_id = 62 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 40, intelligence = 0, chance = 10, agility = 10, initiative = 140, damage = 30, damage_percent = 30 WHERE monster_id = 62 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 50, intelligence = 0, chance = 20, agility = 20, initiative = 180, damage = 30, damage_percent = 30 WHERE monster_id = 62 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 60, intelligence = 0, chance = 30, agility = 30, initiative = 220, damage = 30, damage_percent = 30 WHERE monster_id = 62 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 70, intelligence = 0, chance = 40, agility = 40, initiative = 260, damage = 30, damage_percent = 30 WHERE monster_id = 62 AND grade = 5;
-- Crabe
UPDATE monster_grades SET strength = 20, wisdom = 10, intelligence = 20, chance = 20, agility = 2, initiative = 62, damage = 10, damage_percent = 30 WHERE monster_id = 63 AND grade = 1;
UPDATE monster_grades SET strength = 30, wisdom = 15, intelligence = 30, chance = 30, agility = 4, initiative = 94, damage = 10, damage_percent = 30 WHERE monster_id = 63 AND grade = 2;
UPDATE monster_grades SET strength = 40, wisdom = 20, intelligence = 40, chance = 40, agility = 6, initiative = 126, damage = 10, damage_percent = 30 WHERE monster_id = 63 AND grade = 3;
UPDATE monster_grades SET strength = 50, wisdom = 25, intelligence = 50, chance = 50, agility = 8, initiative = 158, damage = 10, damage_percent = 30 WHERE monster_id = 63 AND grade = 4;
UPDATE monster_grades SET strength = 60, wisdom = 30, intelligence = 60, chance = 60, agility = 10, initiative = 190, damage = 10, damage_percent = 30 WHERE monster_id = 63 AND grade = 5;
-- Wabbit
UPDATE monster_grades SET strength = 190, wisdom = 20, intelligence = 0, chance = 0, agility = 50, initiative = 240 WHERE monster_id = 64 AND grade = 1;
UPDATE monster_grades SET strength = 200, wisdom = 30, intelligence = 0, chance = 0, agility = 50, initiative = 250 WHERE monster_id = 64 AND grade = 2;
UPDATE monster_grades SET strength = 210, wisdom = 40, intelligence = 0, chance = 0, agility = 50, initiative = 260 WHERE monster_id = 64 AND grade = 3;
UPDATE monster_grades SET strength = 220, wisdom = 50, intelligence = 0, chance = 0, agility = 50, initiative = 270 WHERE monster_id = 64 AND grade = 4;
UPDATE monster_grades SET strength = 230, wisdom = 60, intelligence = 0, chance = 0, agility = 50, initiative = 280 WHERE monster_id = 64 AND grade = 5;
-- Black Wabbit
UPDATE monster_grades SET strength = 150, wisdom = 10, intelligence = 10, chance = 0, initiative = 160, damage = 10, damage_percent = 10 WHERE monster_id = 65 AND grade = 1;
UPDATE monster_grades SET strength = 160, wisdom = 15, intelligence = 15, chance = 0, initiative = 175, damage = 10, damage_percent = 10 WHERE monster_id = 65 AND grade = 2;
UPDATE monster_grades SET strength = 170, wisdom = 20, intelligence = 20, chance = 0, initiative = 190, damage = 10, damage_percent = 10 WHERE monster_id = 65 AND grade = 3;
UPDATE monster_grades SET strength = 180, wisdom = 25, intelligence = 25, chance = 0, initiative = 205, damage = 10, damage_percent = 10 WHERE monster_id = 65 AND grade = 4;
UPDATE monster_grades SET strength = 190, wisdom = 30, intelligence = 30, chance = 0, initiative = 220, damage = 10, damage_percent = 10 WHERE monster_id = 65 AND grade = 5;
-- Black Tiwabbit
UPDATE monster_grades SET intelligence = 20, chance = 0, agility = 20, initiative = 120 WHERE monster_id = 68 AND grade = 1;
UPDATE monster_grades SET strength = 90, intelligence = 20, chance = 0, agility = 22, initiative = 132 WHERE monster_id = 68 AND grade = 2;
UPDATE monster_grades SET strength = 100, intelligence = 20, chance = 0, agility = 24, initiative = 144 WHERE monster_id = 68 AND grade = 3;
UPDATE monster_grades SET strength = 110, intelligence = 20, chance = 0, agility = 26, initiative = 156 WHERE monster_id = 68 AND grade = 4;
UPDATE monster_grades SET strength = 120, intelligence = 20, chance = 0, agility = 28, initiative = 168 WHERE monster_id = 68 AND grade = 5;
-- Tiwabbit Kiafin
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100 WHERE monster_id = 72 AND grade IN (1, 2, 3, 4, 5);
-- Bwork Archer
UPDATE monster_grades SET strength = 10, intelligence = 0, chance = 20, initiative = 30, damage = 20, damage_percent = 20 WHERE monster_id = 74 AND grade = 1;
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 30, initiative = 50, damage = 20, damage_percent = 20 WHERE monster_id = 74 AND grade = 2;
UPDATE monster_grades SET strength = 30, intelligence = 0, chance = 40, initiative = 70, damage = 20, damage_percent = 20 WHERE monster_id = 74 AND grade = 3;
UPDATE monster_grades SET strength = 40, intelligence = 0, chance = 50, initiative = 90, damage = 20, damage_percent = 20 WHERE monster_id = 74 AND grade = 4;
UPDATE monster_grades SET strength = 50, intelligence = 0, chance = 60, initiative = 110, damage = 20, damage_percent = 20 WHERE monster_id = 74 AND grade = 5;
-- DragOeuf Doré immature
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100, damage = 50 WHERE monster_id = 75 AND grade IN (1, 2, 3, 4, 5);
-- DragOeuf Blanc
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 30, damage_percent = 30 WHERE monster_id = 76 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 30, damage_percent = 30 WHERE monster_id = 76 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 30, damage_percent = 30 WHERE monster_id = 76 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640, damage = 30, damage_percent = 30 WHERE monster_id = 76 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720, damage = 30, damage_percent = 30 WHERE monster_id = 76 AND grade = 5;
-- Rose Démoniaque
UPDATE monster_grades SET strength = 0, intelligence = 10, chance = 0, initiative = 10, damage = 1 WHERE monster_id = 78 AND grade IN (1, 2, 3, 4, 5);
-- Pissenlit Diabolique
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 0, initiative = 20, damage = 1 WHERE monster_id = 79 AND grade = 1;
UPDATE monster_grades SET strength = 50, intelligence = 0, chance = 0, initiative = 50, damage = 1 WHERE monster_id = 79 AND grade = 2;
UPDATE monster_grades SET strength = 80, intelligence = 0, chance = 0, initiative = 80, damage = 1 WHERE monster_id = 79 AND grade = 3;
UPDATE monster_grades SET strength = 110, intelligence = 0, chance = 0, initiative = 110, damage = 1 WHERE monster_id = 79 AND grade = 4;
UPDATE monster_grades SET strength = 140, intelligence = 0, chance = 0, initiative = 140, damage = 1 WHERE monster_id = 79 AND grade = 5;
-- Kwak du Vent
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 0, chance = 0, agility = 100, initiative = 100, damage = 20, damage_percent = 20 WHERE monster_id = 81 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 70, intelligence = 0, chance = 0, agility = 120, initiative = 120, damage = 20, damage_percent = 20 WHERE monster_id = 81 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 90, intelligence = 0, chance = 0, agility = 140, initiative = 140, damage = 20, damage_percent = 20 WHERE monster_id = 81 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 110, intelligence = 0, chance = 0, agility = 160, initiative = 160, damage = 20, damage_percent = 20 WHERE monster_id = 81 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 130, intelligence = 0, chance = 0, agility = 180, initiative = 180, damage = 20, damage_percent = 20 WHERE monster_id = 81 AND grade = 5;
-- DragOeuf Noir immature
UPDATE monster_grades SET agility = 80, damage = 50 WHERE monster_id = 82 AND grade = 1;
UPDATE monster_grades SET agility = 85, damage = 50 WHERE monster_id = 82 AND grade = 2;
UPDATE monster_grades SET agility = 90, damage = 50 WHERE monster_id = 82 AND grade = 3;
UPDATE monster_grades SET agility = 95, damage = 50 WHERE monster_id = 82 AND grade = 4;
UPDATE monster_grades SET agility = 100, damage = 50 WHERE monster_id = 82 AND grade = 5;
-- Kwak de Flamme
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 100, chance = 0, initiative = 100, damage = 20, damage_percent = 20 WHERE monster_id = 83 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 70, intelligence = 120, chance = 0, initiative = 120, damage = 20, damage_percent = 20 WHERE monster_id = 83 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 90, intelligence = 140, chance = 0, initiative = 140, damage = 20, damage_percent = 20 WHERE monster_id = 83 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 110, intelligence = 160, chance = 0, initiative = 160, damage = 20, damage_percent = 20 WHERE monster_id = 83 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 130, intelligence = 180, chance = 0, initiative = 180, damage = 20, damage_percent = 20 WHERE monster_id = 83 AND grade = 5;
-- Kwak de Glace
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 0, chance = 100, initiative = 120, damage = 20, damage_percent = 20 WHERE monster_id = 84 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 70, intelligence = 0, chance = 120, initiative = 120, damage = 20, damage_percent = 20 WHERE monster_id = 84 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 90, intelligence = 0, chance = 140, initiative = 140, damage = 20, damage_percent = 20 WHERE monster_id = 84 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 110, intelligence = 0, chance = 160, initiative = 160, damage = 20, damage_percent = 20 WHERE monster_id = 84 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 130, intelligence = 0, chance = 180, initiative = 180, damage = 20, damage_percent = 20 WHERE monster_id = 84 AND grade = 5;
-- Gelée Royale Menthe
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 0, agility = 120, initiative = 320 WHERE monster_id = 85 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 0, agility = 140, initiative = 380 WHERE monster_id = 85 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 0, agility = 160, initiative = 440 WHERE monster_id = 85 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 0, agility = 180, initiative = 500 WHERE monster_id = 85 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 0, agility = 200, initiative = 560 WHERE monster_id = 85 AND grade = 5;
-- Gelée Royale Fraise
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 0, agility = 120, initiative = 320 WHERE monster_id = 86 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 0, agility = 140, initiative = 380 WHERE monster_id = 86 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 0, agility = 160, initiative = 440 WHERE monster_id = 86 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 0, agility = 180, initiative = 500 WHERE monster_id = 86 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 0, agility = 200, initiative = 560 WHERE monster_id = 86 AND grade = 5;
-- DragOeuf Doré
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 15, damage_percent = 15 WHERE monster_id = 87 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 15, damage_percent = 15 WHERE monster_id = 87 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 15, damage_percent = 15 WHERE monster_id = 87 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640, damage = 15, damage_percent = 15 WHERE monster_id = 87 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720, damage = 15, damage_percent = 15 WHERE monster_id = 87 AND grade = 5;
-- DragOeuf de Saphir
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 15, damage_percent = 15 WHERE monster_id = 88 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 15, damage_percent = 15 WHERE monster_id = 88 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 15, damage_percent = 15 WHERE monster_id = 88 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640, damage = 15, damage_percent = 15 WHERE monster_id = 88 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720, damage = 15, damage_percent = 15 WHERE monster_id = 88 AND grade = 5;
-- DragOeuf Noir
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 15, damage_percent = 15 WHERE monster_id = 89 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 15, damage_percent = 15 WHERE monster_id = 89 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 15, damage_percent = 15 WHERE monster_id = 89 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640, damage = 15, damage_percent = 15 WHERE monster_id = 89 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720, damage = 15, damage_percent = 15 WHERE monster_id = 89 AND grade = 5;
-- DragOeuf Blanc immature
UPDATE monster_grades SET strength = 100, intelligence = 0, chance = 0, initiative = 100, damage = 50 WHERE monster_id = 90 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET intelligence = 0, chance = 0, initiative = 100, damage = 50 WHERE monster_id = 90 AND grade = 5;
-- DragOeuf Noir Eveillé
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 80, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 91 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 160, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 91 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 240, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 91 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 320, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 91 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, agility = 100, initiative = 400, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 91 AND grade = 5;
-- DragOeuf Blanc éveillé
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 80, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 93 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 160, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 93 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 240, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 93 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 320, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 93 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, agility = 100, initiative = 400, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 93 AND grade = 5;
-- DragOeuf Doré éveillé
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 80, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 94 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 160, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 94 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 240, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 94 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 320, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 94 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, agility = 100, initiative = 400, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 94 AND grade = 5;
-- DragOeuf de Saphir éveillé
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 80, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 95 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 160, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 95 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 240, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 95 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 320, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 95 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, agility = 100, initiative = 400, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 95 AND grade = 5;
-- Tiwabbit
UPDATE monster_grades SET strength = 100, intelligence = 0, chance = 0, initiative = 100 WHERE monster_id = 96 AND grade = 1;
UPDATE monster_grades SET strength = 120, intelligence = 0, chance = 0, initiative = 120 WHERE monster_id = 96 AND grade = 2;
UPDATE monster_grades SET strength = 140, intelligence = 0, chance = 0, initiative = 140 WHERE monster_id = 96 AND grade = 3;
UPDATE monster_grades SET strength = 160, intelligence = 0, chance = 0, initiative = 160 WHERE monster_id = 96 AND grade = 4;
UPDATE monster_grades SET strength = 180, intelligence = 0, chance = 0, initiative = 180 WHERE monster_id = 96 AND grade = 5;
-- Wo Wabbit
UPDATE monster_grades SET strength = 0, wisdom = 5, intelligence = 0, chance = 0, agility = 25, initiative = 25, damage = 30, damage_percent = 30 WHERE monster_id = 97 AND grade IN (1, 2, 3, 4, 5);
-- Tofu
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100 WHERE monster_id = 98 AND grade IN (1, 2, 3, 4, 5);
-- Grand Pa Wabbit
UPDATE monster_grades SET strength = 100, wisdom = 50, intelligence = 100, chance = 0, agility = 40, initiative = 240, damage = 40, damage_percent = 40 WHERE monster_id = 99 AND grade = 1;
UPDATE monster_grades SET strength = 100, wisdom = 50, intelligence = 100, chance = 0, agility = 45, initiative = 245, damage = 40, damage_percent = 40 WHERE monster_id = 99 AND grade = 2;
UPDATE monster_grades SET strength = 100, wisdom = 50, intelligence = 100, chance = 0, agility = 50, initiative = 250, damage = 40, damage_percent = 40 WHERE monster_id = 99 AND grade = 3;
UPDATE monster_grades SET strength = 100, wisdom = 50, intelligence = 100, chance = 0, agility = 55, initiative = 255, damage = 40, damage_percent = 40 WHERE monster_id = 99 AND grade = 4;
UPDATE monster_grades SET wisdom = 50, chance = 0, agility = 60, initiative = 260, damage = 40, damage_percent = 40 WHERE monster_id = 99 AND grade = 5;
-- Bouftou
UPDATE monster_grades SET strength = 20, wisdom = 5, intelligence = 0, chance = 0, agility = 15, initiative = 35, damage = 5 WHERE monster_id = 101 AND grade = 1;
UPDATE monster_grades SET strength = 50, wisdom = 10, intelligence = 0, chance = 0, agility = 20, initiative = 70, damage = 5 WHERE monster_id = 101 AND grade = 2;
UPDATE monster_grades SET strength = 80, wisdom = 15, intelligence = 0, chance = 0, agility = 25, initiative = 105, damage = 5 WHERE monster_id = 101 AND grade = 3;
UPDATE monster_grades SET strength = 110, wisdom = 20, intelligence = 0, chance = 0, agility = 30, initiative = 140, damage = 5 WHERE monster_id = 101 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 30, intelligence = 0, chance = 0, agility = 35, initiative = 175, damage = 5 WHERE monster_id = 101 AND grade = 5;
-- Mulou
UPDATE monster_grades SET strength = 50, wisdom = 10, intelligence = 50, chance = 10, agility = 90, initiative = 200, damage = 30, damage_percent = 30 WHERE monster_id = 102 AND grade = 1;
UPDATE monster_grades SET strength = 60, wisdom = 20, intelligence = 60, chance = 20, agility = 90, initiative = 230, damage = 30, damage_percent = 30 WHERE monster_id = 102 AND grade = 2;
UPDATE monster_grades SET strength = 70, wisdom = 30, intelligence = 70, chance = 30, agility = 90, initiative = 260, damage = 30, damage_percent = 30 WHERE monster_id = 102 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 40, intelligence = 80, chance = 40, agility = 90, initiative = 290, damage = 30, damage_percent = 30 WHERE monster_id = 102 AND grade = 4;
UPDATE monster_grades SET strength = 90, wisdom = 50, intelligence = 90, chance = 50, agility = 90, initiative = 320, damage = 30, damage_percent = 30 WHERE monster_id = 102 AND grade = 5;
-- Prespic
UPDATE monster_grades SET strength = 0, wisdom = 5, intelligence = 5, chance = 0, initiative = 5, damage = 3 WHERE monster_id = 103 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 10, intelligence = 10, chance = 0, initiative = 10, damage = 3 WHERE monster_id = 103 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 15, intelligence = 15, chance = 0, initiative = 15, damage = 3 WHERE monster_id = 103 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 20, intelligence = 20, chance = 0, initiative = 20, damage = 3 WHERE monster_id = 103 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 25, intelligence = 25, chance = 0, initiative = 25, damage = 3 WHERE monster_id = 103 AND grade = 5;
-- Sanglier
UPDATE monster_grades SET strength = 150, wisdom = 20, intelligence = 0, chance = 0, agility = 40, initiative = 190, damage = 4 WHERE monster_id = 104 AND grade = 1;
UPDATE monster_grades SET strength = 200, wisdom = 30, intelligence = 0, chance = 0, agility = 45, initiative = 245, damage = 4 WHERE monster_id = 104 AND grade = 2;
UPDATE monster_grades SET strength = 250, wisdom = 40, intelligence = 0, chance = 0, agility = 50, initiative = 300, damage = 4 WHERE monster_id = 104 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 50, intelligence = 0, chance = 0, agility = 55, initiative = 305, damage = 4 WHERE monster_id = 104 AND grade = 4;
UPDATE monster_grades SET strength = 250, wisdom = 60, intelligence = 0, chance = 0, agility = 60, initiative = 310, damage = 4 WHERE monster_id = 104 AND grade = 5;
-- Craqueleur
UPDATE monster_grades SET strength = 62, wisdom = 12, intelligence = 10, chance = 0, agility = 100, initiative = 172, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 106 AND grade = 1;
UPDATE monster_grades SET strength = 67, wisdom = 15, intelligence = 12, chance = 0, agility = 120, initiative = 199, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 106 AND grade = 2;
UPDATE monster_grades SET strength = 70, wisdom = 18, intelligence = 14, chance = 0, agility = 140, initiative = 224, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 106 AND grade = 3;
UPDATE monster_grades SET strength = 75, wisdom = 21, intelligence = 16, chance = 0, agility = 160, initiative = 251, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 106 AND grade = 4;
UPDATE monster_grades SET strength = 80, wisdom = 24, intelligence = 18, chance = 0, agility = 180, initiative = 278, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 106 AND grade = 5;
-- Dark Vlad
UPDATE monster_grades SET strength = 700, wisdom = 700, intelligence = 700, chance = 0, agility = 700, initiative = 2100 WHERE monster_id = 107 AND grade = 1;
UPDATE monster_grades SET strength = 750, wisdom = 750, intelligence = 750, chance = 0, agility = 750, initiative = 2250 WHERE monster_id = 107 AND grade = 2;
UPDATE monster_grades SET strength = 800, wisdom = 800, intelligence = 800, chance = 0, agility = 800, initiative = 2400 WHERE monster_id = 107 AND grade = 3;
UPDATE monster_grades SET strength = 850, wisdom = 850, intelligence = 850, chance = 0, agility = 850, initiative = 2550 WHERE monster_id = 107 AND grade = 4;
UPDATE monster_grades SET strength = 900, wisdom = 900, intelligence = 900, chance = 0, agility = 900, initiative = 2700 WHERE monster_id = 107 AND grade = 5;
-- Rib
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 0, chance = 0, agility = 50, initiative = 100, damage = 40, damage_percent = 40 WHERE monster_id = 108 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 50, intelligence = 0, chance = 0, agility = 50, initiative = 175, damage = 40, damage_percent = 40 WHERE monster_id = 108 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 50, intelligence = 0, chance = 0, agility = 50, initiative = 250, damage = 40, damage_percent = 40 WHERE monster_id = 108 AND grade = 3;
UPDATE monster_grades SET strength = 275, wisdom = 50, intelligence = 0, chance = 0, agility = 50, initiative = 325, damage = 40, damage_percent = 40 WHERE monster_id = 108 AND grade = 4;
UPDATE monster_grades SET strength = 350, wisdom = 50, intelligence = 0, chance = 0, agility = 50, initiative = 400, damage = 40, damage_percent = 40 WHERE monster_id = 108 AND grade = 5;
-- Chafer Invisible
UPDATE monster_grades SET strength = 30, wisdom = 10, intelligence = 25, chance = 0, initiative = 55, damage = 20, damage_percent = 20 WHERE monster_id = 110 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 15, intelligence = 30, chance = 0, initiative = 70, damage = 20, damage_percent = 20 WHERE monster_id = 110 AND grade = 2;
UPDATE monster_grades SET strength = 50, wisdom = 20, intelligence = 35, chance = 0, initiative = 85, damage = 20, damage_percent = 20 WHERE monster_id = 110 AND grade = 3;
UPDATE monster_grades SET strength = 60, wisdom = 25, intelligence = 40, chance = 0, initiative = 100, damage = 20, damage_percent = 20 WHERE monster_id = 110 AND grade = 4;
UPDATE monster_grades SET strength = 70, wisdom = 30, intelligence = 45, chance = 0, initiative = 115, damage = 20, damage_percent = 20 WHERE monster_id = 110 AND grade = 5;
-- Tofu Maléfique
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100, damage = 10 WHERE monster_id = 111 AND grade IN (1, 2, 3, 4, 5);
-- Boo
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, agility = 10, initiative = 160, damage = 20, damage_percent = 20 WHERE monster_id = 112 AND grade = 1;
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, agility = 12, initiative = 162, damage = 20, damage_percent = 20 WHERE monster_id = 112 AND grade = 2;
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, agility = 14, initiative = 164, damage = 20, damage_percent = 20 WHERE monster_id = 112 AND grade = 3;
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, agility = 16, initiative = 166, damage = 20, damage_percent = 20 WHERE monster_id = 112 AND grade = 4;
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, agility = 16, initiative = 168, damage = 20, damage_percent = 20 WHERE monster_id = 112 AND grade = 5;
-- Dragon Cochon
UPDATE monster_grades SET strength = 900, wisdom = 900, intelligence = 900, chance = 0, agility = 900, initiative = 2700 WHERE monster_id = 113 AND grade = 1;
UPDATE monster_grades SET strength = 950, wisdom = 950, intelligence = 950, chance = 0, agility = 950, initiative = 2850 WHERE monster_id = 113 AND grade = 2;
UPDATE monster_grades SET strength = 1000, wisdom = 1000, intelligence = 1000, chance = 0, agility = 1000, initiative = 3000 WHERE monster_id = 113 AND grade = 3;
UPDATE monster_grades SET strength = 1050, wisdom = 1050, intelligence = 1050, chance = 0, agility = 1050, initiative = 3150 WHERE monster_id = 113 AND grade = 4;
UPDATE monster_grades SET strength = 1100, wisdom = 1100, intelligence = 1100, chance = 0, agility = 1100, initiative = 3300 WHERE monster_id = 113 AND grade = 5;
-- Mineur Sombre
UPDATE monster_grades SET strength = 250, wisdom = 20, intelligence = 20, chance = 0, agility = 20, initiative = 290, damage = 40, damage_percent = 40 WHERE monster_id = 118 AND grade = 1;
UPDATE monster_grades SET strength = 255, wisdom = 25, intelligence = 30, chance = 0, agility = 25, initiative = 310, damage = 40, damage_percent = 40 WHERE monster_id = 118 AND grade = 2;
UPDATE monster_grades SET strength = 260, wisdom = 30, intelligence = 40, chance = 0, agility = 30, initiative = 330, damage = 40, damage_percent = 40 WHERE monster_id = 118 AND grade = 3;
UPDATE monster_grades SET strength = 265, wisdom = 35, intelligence = 50, chance = 0, agility = 35, initiative = 350, damage = 40, damage_percent = 40 WHERE monster_id = 118 AND grade = 4;
UPDATE monster_grades SET strength = 270, wisdom = 40, intelligence = 60, chance = 0, agility = 40, initiative = 370, damage = 40, damage_percent = 40 WHERE monster_id = 118 AND grade = 5;
-- Forgeron Sombre
UPDATE monster_grades SET strength = 150, wisdom = 10, intelligence = 20, chance = 40, agility = 30, initiative = 240, damage = 60, damage_percent = 60 WHERE monster_id = 119 AND grade = 1;
UPDATE monster_grades SET strength = 180, wisdom = 15, intelligence = 30, chance = 60, agility = 50, initiative = 320, damage = 60, damage_percent = 60 WHERE monster_id = 119 AND grade = 2;
UPDATE monster_grades SET strength = 210, wisdom = 20, intelligence = 40, chance = 80, agility = 70, initiative = 400, damage = 60, damage_percent = 60 WHERE monster_id = 119 AND grade = 3;
UPDATE monster_grades SET strength = 240, wisdom = 25, intelligence = 50, chance = 100, agility = 90, initiative = 480, damage = 60, damage_percent = 60 WHERE monster_id = 119 AND grade = 4;
UPDATE monster_grades SET strength = 270, wisdom = 30, intelligence = 60, chance = 120, agility = 110, initiative = 560, damage = 60, damage_percent = 60 WHERE monster_id = 119 AND grade = 5;
-- Minotoror
UPDATE monster_grades SET strength = 400, wisdom = 300, intelligence = 300, chance = 0, agility = 300, initiative = 1000, damage = 1, damage_percent = 1, heals = 1 WHERE monster_id = 121 AND grade = 1;
UPDATE monster_grades SET strength = 420, wisdom = 320, intelligence = 320, chance = 0, agility = 320, initiative = 1060, damage = 1, damage_percent = 1, heals = 1 WHERE monster_id = 121 AND grade = 2;
UPDATE monster_grades SET strength = 440, wisdom = 340, intelligence = 340, chance = 0, agility = 340, initiative = 1120, damage = 1, damage_percent = 1, heals = 1 WHERE monster_id = 121 AND grade = 3;
UPDATE monster_grades SET strength = 460, wisdom = 360, intelligence = 360, chance = 0, agility = 360, initiative = 1180, damage = 1, damage_percent = 1, heals = 1 WHERE monster_id = 121 AND grade = 4;
UPDATE monster_grades SET strength = 480, wisdom = 380, intelligence = 380, chance = 0, agility = 380, initiative = 1240, damage = 1, damage_percent = 1, heals = 1 WHERE monster_id = 121 AND grade = 5;
-- Cochon de Lait
UPDATE monster_grades SET strength = 120, wisdom = 10, intelligence = 0, chance = 0, agility = 10, initiative = 130, damage = 10, damage_percent = 10 WHERE monster_id = 123 AND grade = 1;
UPDATE monster_grades SET strength = 140, wisdom = 10, intelligence = 0, chance = 0, agility = 20, initiative = 160, damage = 10, damage_percent = 10 WHERE monster_id = 123 AND grade = 2;
UPDATE monster_grades SET strength = 150, wisdom = 10, intelligence = 0, chance = 0, agility = 30, initiative = 190, damage = 10, damage_percent = 10 WHERE monster_id = 123 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 10, intelligence = 0, chance = 0, agility = 40, initiative = 220, damage = 10, damage_percent = 10 WHERE monster_id = 123 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 10, intelligence = 0, chance = 0, agility = 50, initiative = 250, damage = 10, damage_percent = 10 WHERE monster_id = 123 AND grade = 5;
-- Maître Vampire
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 0, agility = 100, initiative = 200, damage = 30, damage_percent = 30 WHERE monster_id = 124 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 105, chance = 0, agility = 100, initiative = 205, damage = 30, damage_percent = 30 WHERE monster_id = 124 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 110, chance = 0, agility = 100, initiative = 210, damage = 30, damage_percent = 30 WHERE monster_id = 124 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 115, chance = 0, agility = 100, initiative = 215, damage = 30, damage_percent = 30 WHERE monster_id = 124 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 120, chance = 0, agility = 100, initiative = 220, damage = 30, damage_percent = 30 WHERE monster_id = 124 AND grade = 5;
-- Souris Grise
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 5, damage = 5, damage_percent = 5 WHERE monster_id = 126 AND grade IN (1, 2, 3, 4, 5);
-- Vampire
UPDATE monster_grades SET strength = 0, wisdom = 80, chance = 0, initiative = 45, damage = 10, damage_percent = 10 WHERE monster_id = 127 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 80, chance = 0, initiative = 60, damage = 10, damage_percent = 10 WHERE monster_id = 127 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 80, chance = 0, initiative = 75, damage = 10, damage_percent = 10 WHERE monster_id = 127 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 80, chance = 0, initiative = 90, damage = 10, damage_percent = 10 WHERE monster_id = 127 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 80, chance = 0, initiative = 105, damage = 10, damage_percent = 10 WHERE monster_id = 127 AND grade = 5;
-- Boufton Blanc
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 15, initiative = 5 WHERE monster_id = 134 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 20, initiative = 5 WHERE monster_id = 134 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 25, initiative = 10 WHERE monster_id = 134 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 30, initiative = 10 WHERE monster_id = 134 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 35, initiative = 15 WHERE monster_id = 134 AND grade = 5;
-- Bouftou Royal
UPDATE monster_grades SET wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 675, damage = 30 WHERE monster_id = 147 AND grade = 1;
UPDATE monster_grades SET strength = 230, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 685, damage = 30 WHERE monster_id = 147 AND grade = 2;
UPDATE monster_grades SET strength = 260, wisdom = 170, intelligence = 170, chance = 170, agility = 170, initiative = 695, damage = 30 WHERE monster_id = 147 AND grade = 3;
UPDATE monster_grades SET strength = 290, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 705, damage = 30 WHERE monster_id = 147 AND grade = 4;
UPDATE monster_grades SET strength = 320, wisdom = 190, intelligence = 190, chance = 190, agility = 190, initiative = 715, damage = 30 WHERE monster_id = 147 AND grade = 5;
-- Chef de Guerre Bouftou
UPDATE monster_grades SET strength = 100, wisdom = 25, intelligence = 0, chance = 0, agility = 25, initiative = 575, damage = 10 WHERE monster_id = 148 AND grade = 1;
UPDATE monster_grades SET strength = 125, wisdom = 25, intelligence = 0, chance = 0, agility = 25, initiative = 585, damage = 10 WHERE monster_id = 148 AND grade = 2;
UPDATE monster_grades SET strength = 150, wisdom = 25, intelligence = 0, chance = 0, agility = 25, initiative = 595, damage = 10 WHERE monster_id = 148 AND grade = 3;
UPDATE monster_grades SET strength = 175, wisdom = 25, intelligence = 0, chance = 0, agility = 25, initiative = 605, damage = 10 WHERE monster_id = 148 AND grade = 4;
UPDATE monster_grades SET strength = 200, wisdom = 25, intelligence = 0, chance = 0, agility = 25, initiative = 615, damage = 10 WHERE monster_id = 148 AND grade = 5;
-- Boufton Noir
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 15, initiative = 5 WHERE monster_id = 149 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 20, initiative = 5 WHERE monster_id = 149 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 25, initiative = 10 WHERE monster_id = 149 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 30, initiative = 10 WHERE monster_id = 149 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 35, initiative = 15 WHERE monster_id = 149 AND grade = 5;
-- Boulanger Sombre
UPDATE monster_grades SET strength = 20, wisdom = 10, intelligence = 50, chance = 0, initiative = 25, damage = 20, damage_percent = 20 WHERE monster_id = 153 AND grade = 1;
UPDATE monster_grades SET strength = 30, wisdom = 10, intelligence = 70, chance = 0, initiative = 40, damage = 20, damage_percent = 20 WHERE monster_id = 153 AND grade = 2;
UPDATE monster_grades SET strength = 40, wisdom = 10, chance = 0, initiative = 55, damage = 20, damage_percent = 20 WHERE monster_id = 153 AND grade = 3;
UPDATE monster_grades SET strength = 50, wisdom = 10, intelligence = 110, chance = 0, initiative = 70, damage = 20, damage_percent = 20 WHERE monster_id = 153 AND grade = 4;
UPDATE monster_grades SET strength = 60, wisdom = 10, intelligence = 130, chance = 0, initiative = 85, damage = 20, damage_percent = 20 WHERE monster_id = 153 AND grade = 5;
-- Kwoan
UPDATE monster_grades SET strength = 0, intelligence = 50, chance = 0, initiative = 25, damage = 15, damage_percent = 15 WHERE monster_id = 154 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 80, chance = 0, initiative = 30, damage = 15, damage_percent = 15 WHERE monster_id = 154 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 110, chance = 0, initiative = 35, damage = 15, damage_percent = 15 WHERE monster_id = 154 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 140, chance = 0, initiative = 40, damage = 15, damage_percent = 15 WHERE monster_id = 154 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 170, chance = 0, initiative = 60, damage = 15, damage_percent = 15 WHERE monster_id = 154 AND grade = 5;
-- Bandit du clan des Roublards
UPDATE monster_grades SET strength = 30, wisdom = 5, intelligence = 20, chance = 50, agility = 50, initiative = 40 WHERE monster_id = 155 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 10, intelligence = 30, chance = 60, agility = 60, initiative = 50 WHERE monster_id = 155 AND grade = 2;
UPDATE monster_grades SET strength = 50, wisdom = 15, intelligence = 40, chance = 70, agility = 70, initiative = 60 WHERE monster_id = 155 AND grade = 3;
UPDATE monster_grades SET strength = 60, wisdom = 20, intelligence = 50, chance = 80, agility = 80, initiative = 70 WHERE monster_id = 155 AND grade = 4;
UPDATE monster_grades SET strength = 70, wisdom = 25, intelligence = 60, chance = 90, agility = 90, initiative = 80 WHERE monster_id = 155 AND grade = 5;
-- Coquille Explosive
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 50, initiative = 5 WHERE monster_id = 158 AND grade IN (1, 2, 3, 4, 5);
-- Milimulou
UPDATE monster_grades SET strength = 20, wisdom = 10, intelligence = 10, chance = 12, agility = 50, initiative = 90, damage = 20, damage_percent = 20 WHERE monster_id = 159 AND grade = 1;
UPDATE monster_grades SET strength = 30, wisdom = 10, intelligence = 10, chance = 15, agility = 60, initiative = 100, damage = 20, damage_percent = 20 WHERE monster_id = 159 AND grade = 2;
UPDATE monster_grades SET strength = 40, wisdom = 10, intelligence = 10, chance = 18, agility = 70, initiative = 110, damage = 20, damage_percent = 20 WHERE monster_id = 159 AND grade = 3;
UPDATE monster_grades SET strength = 50, wisdom = 10, intelligence = 10, chance = 21, agility = 80, initiative = 120, damage = 20, damage_percent = 20 WHERE monster_id = 159 AND grade = 4;
UPDATE monster_grades SET strength = 60, wisdom = 10, intelligence = 10, chance = 24, agility = 90, initiative = 130, damage = 20, damage_percent = 20 WHERE monster_id = 159 AND grade = 5;
-- DragOeuf de Saphir immature
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 100, initiative = 250, damage = 50 WHERE monster_id = 170 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 100, initiative = 260, damage = 50 WHERE monster_id = 170 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 100, initiative = 270, damage = 50 WHERE monster_id = 170 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 100, initiative = 280, damage = 50 WHERE monster_id = 170 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, initiative = 290, damage = 50 WHERE monster_id = 170 AND grade = 5;
-- Dragodinde Amande Sauvage
UPDATE monster_grades SET strength = 10, intelligence = 0, chance = 0, agility = 150, initiative = 125, damage = 10, damage_percent = 10 WHERE monster_id = 171 AND grade = 1;
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 0, agility = 150, initiative = 130, damage = 10, damage_percent = 10 WHERE monster_id = 171 AND grade = 2;
UPDATE monster_grades SET strength = 30, intelligence = 0, chance = 0, agility = 150, initiative = 135, damage = 10, damage_percent = 10 WHERE monster_id = 171 AND grade = 3;
UPDATE monster_grades SET strength = 40, intelligence = 0, chance = 0, agility = 150, initiative = 140, damage = 10, damage_percent = 10 WHERE monster_id = 171 AND grade = 4;
UPDATE monster_grades SET strength = 50, intelligence = 0, chance = 0, agility = 150, initiative = 145, damage = 10, damage_percent = 10 WHERE monster_id = 171 AND grade = 5;
-- Abraknyde Ancestral
UPDATE monster_grades SET strength = 400, wisdom = 500, chance = 500, agility = 200, initiative = 1000, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 173 AND grade = 1;
UPDATE monster_grades SET strength = 450, wisdom = 550, intelligence = 650, chance = 550, agility = 230, initiative = 1050, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 173 AND grade = 2;
UPDATE monster_grades SET strength = 500, intelligence = 700, agility = 260, initiative = 1100, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 173 AND grade = 3;
UPDATE monster_grades SET strength = 550, wisdom = 650, intelligence = 750, chance = 650, agility = 290, initiative = 1150, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 173 AND grade = 4;
UPDATE monster_grades SET wisdom = 700, intelligence = 800, chance = 700, agility = 320, initiative = 1200, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 173 AND grade = 5;
-- Gobelin
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 20, initiative = 20, damage = 20, damage_percent = 20 WHERE monster_id = 178 AND grade IN (1, 2, 3, 4, 5);
-- Wabbit Squelette
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 30, chance = 20, agility = 20, initiative = 90 WHERE monster_id = 179 AND grade = 1;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 30, agility = 30, initiative = 120 WHERE monster_id = 179 AND grade = 2;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 30, chance = 40, agility = 40, initiative = 150 WHERE monster_id = 179 AND grade = 3;
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 30, chance = 50, agility = 50, initiative = 180 WHERE monster_id = 179 AND grade = 4;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 30, chance = 60, agility = 60, initiative = 210 WHERE monster_id = 179 AND grade = 5;
-- Wa Wabbit
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 200, chance = 0, agility = 50, initiative = 350, damage = 50, damage_percent = 50 WHERE monster_id = 180 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 210, chance = 0, agility = 70, initiative = 390, damage = 50, damage_percent = 50 WHERE monster_id = 180 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 220, chance = 0, agility = 90, initiative = 430, damage = 50, damage_percent = 50 WHERE monster_id = 180 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 230, chance = 0, agility = 110, initiative = 470, damage = 50, damage_percent = 50 WHERE monster_id = 180 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 240, chance = 0, agility = 130, initiative = 510, damage = 50, damage_percent = 50 WHERE monster_id = 180 AND grade = 5;
-- Wobot
UPDATE monster_grades SET strength = 150, wisdom = 100, intelligence = 100, chance = 0, agility = 125, initiative = 375, damage = 30, damage_percent = 30 WHERE monster_id = 181 AND grade = 1;
UPDATE monster_grades SET strength = 160, wisdom = 110, intelligence = 110, chance = 0, agility = 135, initiative = 405, damage = 30, damage_percent = 30 WHERE monster_id = 181 AND grade = 2;
UPDATE monster_grades SET strength = 170, wisdom = 120, intelligence = 120, chance = 0, agility = 145, initiative = 435, damage = 30, damage_percent = 30 WHERE monster_id = 181 AND grade = 3;
UPDATE monster_grades SET strength = 180, wisdom = 130, intelligence = 130, chance = 0, agility = 155, initiative = 465, damage = 30, damage_percent = 30 WHERE monster_id = 181 AND grade = 4;
UPDATE monster_grades SET strength = 190, wisdom = 140, intelligence = 140, chance = 0, agility = 165, initiative = 495, damage = 30, damage_percent = 30 WHERE monster_id = 181 AND grade = 5;
-- Scarafeuille Rouge
UPDATE monster_grades SET strength = 0, intelligence = 20, chance = 0, initiative = 20, damage = 30, damage_percent = 30 WHERE monster_id = 194 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 40, chance = 0, initiative = 40, damage = 30, damage_percent = 30 WHERE monster_id = 194 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 60, chance = 0, initiative = 60, damage = 30, damage_percent = 30 WHERE monster_id = 194 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 80, chance = 0, initiative = 80, damage = 30, damage_percent = 30 WHERE monster_id = 194 AND grade = 4;
UPDATE monster_grades SET strength = 0, chance = 0, initiative = 100, damage = 30, damage_percent = 30 WHERE monster_id = 194 AND grade = 5;
-- Scarafeuille Bleu
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 20, initiative = 20, damage = 30, damage_percent = 30 WHERE monster_id = 198 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 40, initiative = 40, damage = 30, damage_percent = 30 WHERE monster_id = 198 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 60, initiative = 60, damage = 30, damage_percent = 30 WHERE monster_id = 198 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 80, initiative = 80, damage = 30, damage_percent = 30 WHERE monster_id = 198 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, initiative = 100, damage = 30, damage_percent = 30 WHERE monster_id = 198 AND grade = 5;
-- Dragodinde Rousse Sauvage
UPDATE monster_grades SET strength = 10, wisdom = 10, chance = 0, agility = 150, initiative = 240, damage = 30, damage_percent = 30 WHERE monster_id = 200 AND grade = 1;
UPDATE monster_grades SET strength = 20, wisdom = 15, chance = 0, agility = 170, initiative = 275, damage = 30, damage_percent = 30 WHERE monster_id = 200 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 20, chance = 0, agility = 190, initiative = 310, damage = 30, damage_percent = 30 WHERE monster_id = 200 AND grade = 3;
UPDATE monster_grades SET strength = 40, wisdom = 25, chance = 0, agility = 210, initiative = 345, damage = 30, damage_percent = 30 WHERE monster_id = 200 AND grade = 4;
UPDATE monster_grades SET strength = 50, wisdom = 30, chance = 0, agility = 230, initiative = 380, damage = 30, damage_percent = 30 WHERE monster_id = 200 AND grade = 5;
-- Tikokoko
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 10, chance = 0, agility = 100, initiative = 120 WHERE monster_id = 208 AND grade = 1;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 0, agility = 110, initiative = 150 WHERE monster_id = 208 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 0, agility = 120, initiative = 180 WHERE monster_id = 208 AND grade = 3;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 0, agility = 130, initiative = 210 WHERE monster_id = 208 AND grade = 4;
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 0, agility = 140, initiative = 240 WHERE monster_id = 208 AND grade = 5;
-- Kokoko
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 0, agility = 150, initiative = 190, damage = 30, damage_percent = 30 WHERE monster_id = 209 AND grade = 1;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 0, agility = 160, initiative = 220, damage = 30, damage_percent = 30 WHERE monster_id = 209 AND grade = 2;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 0, agility = 170, initiative = 250, damage = 30, damage_percent = 30 WHERE monster_id = 209 AND grade = 3;
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 0, agility = 180, initiative = 280, damage = 30, damage_percent = 30 WHERE monster_id = 209 AND grade = 4;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 0, agility = 190, initiative = 310, damage = 30, damage_percent = 30 WHERE monster_id = 209 AND grade = 5;
-- Trukikol
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 10, chance = 0, agility = 90, initiative = 110, damage = 30, damage_percent = 30 WHERE monster_id = 215 AND grade = 1;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 0, agility = 100, initiative = 140, damage = 30, damage_percent = 30 WHERE monster_id = 215 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 0, agility = 110, initiative = 170, damage = 30, damage_percent = 30 WHERE monster_id = 215 AND grade = 3;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 0, agility = 120, initiative = 200, damage = 30, damage_percent = 30 WHERE monster_id = 215 AND grade = 4;
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 0, agility = 130, initiative = 230, damage = 30, damage_percent = 30 WHERE monster_id = 215 AND grade = 5;
-- Gloutovore
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 10, chance = 0, agility = 50, initiative = 70 WHERE monster_id = 216 AND grade = 1;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 0, agility = 50, initiative = 90 WHERE monster_id = 216 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 0, agility = 50, initiative = 110 WHERE monster_id = 216 AND grade = 3;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 0, agility = 50, initiative = 130 WHERE monster_id = 216 AND grade = 4;
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 0, agility = 50, initiative = 150 WHERE monster_id = 216 AND grade = 5;
-- Fourbasse
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 10, chance = 0, agility = 50, initiative = 70, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 217 AND grade = 1;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 0, agility = 60, initiative = 100, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 217 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 0, agility = 70, initiative = 130, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 217 AND grade = 3;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 0, agility = 80, initiative = 160, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 217 AND grade = 4;
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 0, agility = 90, initiative = 190, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 217 AND grade = 5;
-- NodKoko
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 10, chance = 0, agility = 300, initiative = 320, damage = 10, damage_percent = 10 WHERE monster_id = 218 AND grade = 1;
UPDATE monster_grades SET strength = 15, wisdom = 15, intelligence = 15, chance = 0, agility = 300, initiative = 330, damage = 10, damage_percent = 10 WHERE monster_id = 218 AND grade = 2;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 0, agility = 300, initiative = 340, damage = 10, damage_percent = 10 WHERE monster_id = 218 AND grade = 3;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 25, chance = 0, agility = 300, initiative = 350, damage = 10, damage_percent = 10 WHERE monster_id = 218 AND grade = 4;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 0, agility = 300, initiative = 360, damage = 10, damage_percent = 10 WHERE monster_id = 218 AND grade = 5;
-- Tortue Rouge
UPDATE monster_grades SET strength = 210, intelligence = 0, chance = 0, agility = 50, initiative = 260, damage = 20, damage_percent = 20 WHERE monster_id = 220 AND grade = 1;
UPDATE monster_grades SET strength = 220, intelligence = 0, chance = 0, agility = 50, initiative = 270, damage = 20, damage_percent = 20 WHERE monster_id = 220 AND grade = 2;
UPDATE monster_grades SET strength = 230, intelligence = 0, chance = 0, agility = 50, initiative = 280, damage = 20, damage_percent = 20 WHERE monster_id = 220 AND grade = 3;
UPDATE monster_grades SET strength = 240, intelligence = 0, chance = 0, agility = 50, initiative = 290, damage = 20, damage_percent = 20 WHERE monster_id = 220 AND grade = 4;
UPDATE monster_grades SET strength = 250, intelligence = 0, chance = 0, agility = 50, initiative = 300, damage = 20, damage_percent = 20 WHERE monster_id = 220 AND grade = 5;
-- Tortue Bleue
UPDATE monster_grades SET strength = 200, intelligence = 0, chance = 0, agility = 50, initiative = 250, damage = 20, damage_percent = 20 WHERE monster_id = 221 AND grade = 1;
UPDATE monster_grades SET strength = 210, intelligence = 0, chance = 0, agility = 50, initiative = 260, damage = 20, damage_percent = 20 WHERE monster_id = 221 AND grade = 2;
UPDATE monster_grades SET strength = 220, intelligence = 0, chance = 0, agility = 50, initiative = 270, damage = 20, damage_percent = 20 WHERE monster_id = 221 AND grade = 3;
UPDATE monster_grades SET strength = 230, intelligence = 0, chance = 0, agility = 50, initiative = 280, damage = 20, damage_percent = 20 WHERE monster_id = 221 AND grade = 4;
UPDATE monster_grades SET strength = 240, intelligence = 0, chance = 0, agility = 50, initiative = 290, damage = 20, damage_percent = 20 WHERE monster_id = 221 AND grade = 5;
-- Tortue Verte
UPDATE monster_grades SET strength = 230, intelligence = 230, chance = 0, agility = 50, initiative = 510, damage = 20, damage_percent = 20 WHERE monster_id = 222 AND grade = 1;
UPDATE monster_grades SET strength = 240, intelligence = 240, chance = 0, agility = 50, initiative = 530, damage = 20, damage_percent = 20 WHERE monster_id = 222 AND grade = 2;
UPDATE monster_grades SET strength = 250, intelligence = 250, chance = 0, agility = 50, initiative = 550, damage = 20, damage_percent = 20 WHERE monster_id = 222 AND grade = 3;
UPDATE monster_grades SET strength = 260, intelligence = 260, chance = 0, agility = 50, initiative = 570, damage = 20, damage_percent = 20 WHERE monster_id = 222 AND grade = 4;
UPDATE monster_grades SET strength = 270, intelligence = 270, chance = 0, agility = 50, initiative = 590, damage = 20, damage_percent = 20 WHERE monster_id = 222 AND grade = 5;
-- Tortue Jaune
UPDATE monster_grades SET strength = 190, intelligence = 0, chance = 0, agility = 50, initiative = 240, damage = 20, damage_percent = 20 WHERE monster_id = 223 AND grade = 1;
UPDATE monster_grades SET strength = 200, intelligence = 0, chance = 0, agility = 60, initiative = 260, damage = 20, damage_percent = 20 WHERE monster_id = 223 AND grade = 2;
UPDATE monster_grades SET strength = 210, intelligence = 0, chance = 0, agility = 70, initiative = 280, damage = 20, damage_percent = 20 WHERE monster_id = 223 AND grade = 3;
UPDATE monster_grades SET strength = 220, intelligence = 0, chance = 0, agility = 80, initiative = 300, damage = 20, damage_percent = 20 WHERE monster_id = 223 AND grade = 4;
UPDATE monster_grades SET strength = 230, intelligence = 0, chance = 0, agility = 90, initiative = 320, damage = 20, damage_percent = 20 WHERE monster_id = 223 AND grade = 5;
-- Moon
UPDATE monster_grades SET strength = 700, wisdom = 250, intelligence = 0, chance = 0, agility = 250, initiative = 950 WHERE monster_id = 226 AND grade IN (1, 2, 3, 4, 5);
-- Boomba
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 50, agility = 30, initiative = 180, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 228 AND grade IN (1, 2, 4, 5);
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 50, agility = 30, initiative = 80, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 228 AND grade = 3;
-- Nakunbra
UPDATE monster_grades SET strength = 300, wisdom = 20, intelligence = 0, chance = 0, agility = 60, initiative = 360, damage = 20, damage_percent = 20 WHERE monster_id = 229 AND grade = 1;
UPDATE monster_grades SET strength = 350, wisdom = 20, intelligence = 10, chance = 0, agility = 70, initiative = 430, damage = 20, damage_percent = 20 WHERE monster_id = 229 AND grade = 2;
UPDATE monster_grades SET strength = 400, wisdom = 30, intelligence = 20, chance = 0, agility = 80, initiative = 500, damage = 20, damage_percent = 20 WHERE monster_id = 229 AND grade = 3;
UPDATE monster_grades SET strength = 450, wisdom = 40, intelligence = 30, chance = 0, agility = 90, initiative = 570, damage = 20, damage_percent = 20 WHERE monster_id = 229 AND grade = 4;
UPDATE monster_grades SET strength = 500, wisdom = 50, intelligence = 40, chance = 0, agility = 100, initiative = 640, damage = 20, damage_percent = 20 WHERE monster_id = 229 AND grade = 5;
-- Canon Dorf
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 0, agility = 30, initiative = 70, damage = 20, damage_percent = 20 WHERE monster_id = 231 AND grade = 1;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 0, agility = 40, initiative = 100, damage = 20, damage_percent = 20 WHERE monster_id = 231 AND grade = 2;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 0, agility = 50, initiative = 130, damage = 20, damage_percent = 20 WHERE monster_id = 231 AND grade = 3;
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 0, agility = 60, initiative = 160, damage = 20, damage_percent = 20 WHERE monster_id = 231 AND grade = 4;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 0, agility = 70, initiative = 190, damage = 20, damage_percent = 20 WHERE monster_id = 231 AND grade = 5;
-- Meulou
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 200, agility = 400, initiative = 1200, damage = 200, damage_percent = 200, heals = 200 WHERE monster_id = 232 AND grade = 1;
UPDATE monster_grades SET strength = 330, wisdom = 330, intelligence = 330, chance = 230, agility = 430, initiative = 1320, damage = 200, damage_percent = 200, heals = 200 WHERE monster_id = 232 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 260, agility = 460, initiative = 1440, damage = 200, damage_percent = 200, heals = 200 WHERE monster_id = 232 AND grade = 3;
UPDATE monster_grades SET strength = 390, wisdom = 390, intelligence = 390, chance = 290, agility = 490, initiative = 1560, damage = 200, damage_percent = 200, heals = 200 WHERE monster_id = 232 AND grade = 4;
UPDATE monster_grades SET strength = 420, wisdom = 420, intelligence = 420, chance = 320, agility = 520, initiative = 1680, damage = 200, damage_percent = 200, heals = 200 WHERE monster_id = 232 AND grade = 5;
-- Trooll
UPDATE monster_grades SET wisdom = 100, intelligence = 0, chance = 0, agility = 200, initiative = 800, damage = 30, damage_percent = 30 WHERE monster_id = 233 AND grade = 1;
UPDATE monster_grades SET strength = 700, wisdom = 150, intelligence = 0, chance = 0, agility = 230, initiative = 930, damage = 30, damage_percent = 30 WHERE monster_id = 233 AND grade = 2;
UPDATE monster_grades SET strength = 800, wisdom = 200, intelligence = 0, chance = 0, agility = 260, initiative = 1060, damage = 30, damage_percent = 30 WHERE monster_id = 233 AND grade = 3;
UPDATE monster_grades SET strength = 900, wisdom = 250, intelligence = 0, chance = 0, agility = 290, initiative = 1190, damage = 30, damage_percent = 30 WHERE monster_id = 233 AND grade = 4;
UPDATE monster_grades SET strength = 1000, wisdom = 300, intelligence = 0, chance = 0, agility = 320, initiative = 1320, damage = 30, damage_percent = 30 WHERE monster_id = 233 AND grade = 5;
-- Kwak de Terre
UPDATE monster_grades SET strength = 100, wisdom = 50, intelligence = 0, chance = 0, initiative = 100, damage = 20, damage_percent = 20 WHERE monster_id = 235 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 70, intelligence = 0, chance = 0, initiative = 120, damage = 20, damage_percent = 20 WHERE monster_id = 235 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 90, intelligence = 0, chance = 0, initiative = 140, damage = 20, damage_percent = 20 WHERE monster_id = 235 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 110, intelligence = 0, chance = 0, initiative = 160, damage = 20, damage_percent = 20 WHERE monster_id = 235 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 130, intelligence = 0, chance = 0, initiative = 180, damage = 20, damage_percent = 20 WHERE monster_id = 235 AND grade = 5;
-- Piou Violet
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 236 AND grade IN (1, 2, 3, 4, 5);
-- Scarafeuille Vert
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 0, initiative = 20, damage = 30, damage_percent = 30 WHERE monster_id = 240 AND grade = 1;
UPDATE monster_grades SET strength = 40, intelligence = 0, chance = 0, initiative = 40, damage = 30, damage_percent = 30 WHERE monster_id = 240 AND grade = 2;
UPDATE monster_grades SET strength = 60, intelligence = 0, chance = 0, initiative = 60, damage = 30, damage_percent = 30 WHERE monster_id = 240 AND grade = 3;
UPDATE monster_grades SET strength = 80, intelligence = 0, chance = 0, initiative = 80, damage = 30, damage_percent = 30 WHERE monster_id = 240 AND grade = 4;
UPDATE monster_grades SET intelligence = 0, chance = 0, initiative = 100, damage = 30, damage_percent = 30 WHERE monster_id = 240 AND grade = 5;
-- Scarafeuille Blanc
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 20, initiative = 20, damage = 30, damage_percent = 30 WHERE monster_id = 241 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 40, initiative = 40, damage = 30, damage_percent = 30 WHERE monster_id = 241 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 60, initiative = 60, damage = 30, damage_percent = 30 WHERE monster_id = 241 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 80, initiative = 80, damage = 30, damage_percent = 30 WHERE monster_id = 241 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100, damage = 30, damage_percent = 30 WHERE monster_id = 241 AND grade = 5;
-- Flammèche Feu
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 242 AND grade IN (1, 2, 3, 4, 5, 6);
-- Flammèche Eau
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 243 AND grade IN (1, 2, 3, 4, 5, 6);
-- Flammèche Terre
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 244 AND grade IN (1, 2, 3, 4, 5, 6);
-- Flammèche Air
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 245 AND grade IN (1, 2, 3, 4, 5, 6);
-- Coffre au trésor
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 252 AND grade IN (1, 2, 3, 4, 5);
-- Abraknyde Sombre
UPDATE monster_grades SET strength = 0, wisdom = 20, intelligence = 0, chance = 0, agility = 70, initiative = 70, damage = 30, damage_percent = 30 WHERE monster_id = 253 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 25, intelligence = 0, chance = 0, agility = 75, initiative = 75, damage = 30, damage_percent = 30 WHERE monster_id = 253 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 30, intelligence = 0, chance = 0, agility = 80, initiative = 80, damage = 30, damage_percent = 30 WHERE monster_id = 253 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 35, intelligence = 0, chance = 0, agility = 85, initiative = 85, damage = 30, damage_percent = 30 WHERE monster_id = 253 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 40, intelligence = 0, chance = 0, agility = 90, initiative = 90, damage = 30, damage_percent = 30 WHERE monster_id = 253 AND grade = 5;
-- Abraknyde Vénérable
UPDATE monster_grades SET strength = 50, wisdom = 20, intelligence = 0, chance = 0, agility = 10, initiative = 60, damage = 30, damage_percent = 30 WHERE monster_id = 254 AND grade = 1;
UPDATE monster_grades SET strength = 55, wisdom = 25, intelligence = 0, chance = 0, agility = 15, initiative = 70, damage = 30, damage_percent = 30 WHERE monster_id = 254 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 30, intelligence = 0, chance = 0, agility = 20, initiative = 80, damage = 30, damage_percent = 30 WHERE monster_id = 254 AND grade = 3;
UPDATE monster_grades SET strength = 65, wisdom = 35, intelligence = 0, chance = 0, agility = 25, initiative = 90, damage = 30, damage_percent = 30 WHERE monster_id = 254 AND grade = 4;
UPDATE monster_grades SET strength = 70, wisdom = 40, intelligence = 0, chance = 0, agility = 30, initiative = 100, damage = 30, damage_percent = 30 WHERE monster_id = 254 AND grade = 5;
-- Arakne Agressive
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 0, initiative = 20, damage = 5, damage_percent = 5 WHERE monster_id = 255 AND grade = 1;
UPDATE monster_grades SET strength = 50, intelligence = 0, chance = 0, initiative = 50, damage = 5, damage_percent = 5 WHERE monster_id = 255 AND grade = 2;
UPDATE monster_grades SET strength = 80, intelligence = 0, chance = 0, initiative = 80, damage = 5, damage_percent = 5 WHERE monster_id = 255 AND grade = 3;
UPDATE monster_grades SET strength = 110, intelligence = 0, chance = 0, initiative = 110, damage = 5, damage_percent = 5 WHERE monster_id = 255 AND grade = 4;
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, initiative = 150, damage = 5, damage_percent = 5 WHERE monster_id = 255 AND grade = 5;
-- Tronknyde
UPDATE monster_grades SET strength = 0, wisdom = 10, intelligence = 0, chance = 0, agility = 120, initiative = 120 WHERE monster_id = 256 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 15, intelligence = 0, chance = 0, agility = 150, initiative = 150 WHERE monster_id = 256 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 20, intelligence = 0, chance = 0, agility = 180, initiative = 180 WHERE monster_id = 256 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 25, intelligence = 0, chance = 0, agility = 210, initiative = 210 WHERE monster_id = 256 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 30, intelligence = 0, chance = 0, agility = 240, initiative = 240 WHERE monster_id = 256 AND grade = 5;
-- Chêne Mou
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 500, chance = 400, agility = 800, initiative = 2100, damage = 50, damage_percent = 50 WHERE monster_id = 257 AND grade = 1;
UPDATE monster_grades SET strength = 450, wisdom = 450, intelligence = 550, chance = 450, agility = 850, initiative = 2300, damage = 50, damage_percent = 50 WHERE monster_id = 257 AND grade = 2;
UPDATE monster_grades SET strength = 500, wisdom = 500, intelligence = 600, chance = 500, agility = 900, initiative = 2500, damage = 50, damage_percent = 50 WHERE monster_id = 257 AND grade = 3;
UPDATE monster_grades SET strength = 550, wisdom = 550, intelligence = 650, chance = 550, agility = 950, initiative = 2700, damage = 50, damage_percent = 50 WHERE monster_id = 257 AND grade = 4;
UPDATE monster_grades SET strength = 600, wisdom = 600, intelligence = 700, chance = 600, agility = 1000, initiative = 2900, damage = 50, damage_percent = 50 WHERE monster_id = 257 AND grade = 5;
-- Branche Invocatrice
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 0, chance = 0, agility = 300, initiative = 300 WHERE monster_id = 258 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 55, intelligence = 0, chance = 0, agility = 350, initiative = 350 WHERE monster_id = 258 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 60, intelligence = 0, chance = 0, agility = 400, initiative = 400 WHERE monster_id = 258 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 65, intelligence = 0, chance = 0, agility = 450, initiative = 450 WHERE monster_id = 258 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 70, intelligence = 0, chance = 0, agility = 500, initiative = 500 WHERE monster_id = 258 AND grade = 5;
-- Arakne Majeure
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 259 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 100, chance = 110, agility = 110, initiative = 430 WHERE monster_id = 259 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 100, chance = 120, agility = 120, initiative = 460 WHERE monster_id = 259 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 100, chance = 130, agility = 130, initiative = 490 WHERE monster_id = 259 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 100, intelligence = 140, chance = 140, agility = 140, initiative = 520 WHERE monster_id = 259 AND grade = 5;
-- Branche Soignante
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 100, chance = 0, agility = 300, initiative = 400, heals = 100 WHERE monster_id = 260 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 60, intelligence = 110, chance = 0, agility = 300, initiative = 410, heals = 100 WHERE monster_id = 260 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 70, intelligence = 120, chance = 0, agility = 300, initiative = 420, heals = 100 WHERE monster_id = 260 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 80, intelligence = 130, chance = 0, agility = 300, initiative = 430, heals = 100 WHERE monster_id = 260 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 90, intelligence = 140, chance = 0, agility = 300, initiative = 440, heals = 100 WHERE monster_id = 260 AND grade = 5;
-- Crocodaille
UPDATE monster_grades SET strength = 50, wisdom = 20, intelligence = 0, chance = 0, initiative = 80, damage = 30, damage_percent = 30 WHERE monster_id = 261 AND grade = 1;
UPDATE monster_grades SET strength = 50, wisdom = 20, intelligence = 0, chance = 0, initiative = 120, damage = 30, damage_percent = 30 WHERE monster_id = 261 AND grade = 2;
UPDATE monster_grades SET strength = 50, wisdom = 20, intelligence = 0, chance = 0, initiative = 160, damage = 30, damage_percent = 30 WHERE monster_id = 261 AND grade = 3;
UPDATE monster_grades SET strength = 50, wisdom = 20, intelligence = 0, chance = 0, initiative = 200, damage = 30, damage_percent = 30 WHERE monster_id = 261 AND grade = 4;
UPDATE monster_grades SET strength = 50, wisdom = 20, intelligence = 0, chance = 0, initiative = 240, damage = 30, damage_percent = 30 WHERE monster_id = 261 AND grade = 5;
-- Chef Crocodaille
UPDATE monster_grades SET strength = 200, wisdom = 50, intelligence = 20, chance = 0, agility = 130, initiative = 350, damage = 40, damage_percent = 40 WHERE monster_id = 263 AND grade = 1;
UPDATE monster_grades SET strength = 250, wisdom = 70, intelligence = 40, chance = 0, agility = 150, initiative = 440, damage = 40, damage_percent = 40 WHERE monster_id = 263 AND grade = 2;
UPDATE monster_grades SET strength = 300, wisdom = 90, intelligence = 60, chance = 0, agility = 170, initiative = 530, damage = 40, damage_percent = 40 WHERE monster_id = 263 AND grade = 3;
UPDATE monster_grades SET strength = 350, wisdom = 110, intelligence = 80, chance = 0, agility = 190, initiative = 620, damage = 40, damage_percent = 40 WHERE monster_id = 263 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 130, chance = 0, agility = 210, initiative = 710, damage = 40, damage_percent = 40 WHERE monster_id = 263 AND grade = 5;
-- Blop Coco
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 50, agility = 50, initiative = 200, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 273 AND grade = 1;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 240, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 273 AND grade = 2;
UPDATE monster_grades SET strength = 70, wisdom = 70, intelligence = 70, chance = 70, agility = 70, initiative = 280, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 273 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 320, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 273 AND grade = 4;
UPDATE monster_grades SET strength = 90, wisdom = 90, intelligence = 90, chance = 90, agility = 90, initiative = 360, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 273 AND grade = 5;
-- Blop Indigo
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 50, agility = 50, initiative = 200, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 274 AND grade = 1;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 240, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 274 AND grade = 2;
UPDATE monster_grades SET strength = 70, wisdom = 70, intelligence = 70, chance = 70, agility = 70, initiative = 280, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 274 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 320, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 274 AND grade = 4;
UPDATE monster_grades SET strength = 90, wisdom = 90, intelligence = 90, chance = 90, agility = 90, initiative = 360, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 274 AND grade = 5;
-- Blop Griotte
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 50, agility = 50, initiative = 200, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 275 AND grade = 1;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 240, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 275 AND grade = 2;
UPDATE monster_grades SET strength = 70, wisdom = 70, intelligence = 70, chance = 70, agility = 70, initiative = 280, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 275 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 320, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 275 AND grade = 4;
UPDATE monster_grades SET strength = 90, wisdom = 90, intelligence = 90, chance = 90, agility = 90, initiative = 360, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 275 AND grade = 5;
-- Blop Reinette
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 200, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 276 AND grade = 1;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 25, chance = 25, agility = 25, initiative = 240, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 276 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 30, agility = 30, initiative = 280, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 276 AND grade = 3;
UPDATE monster_grades SET strength = 35, wisdom = 35, intelligence = 35, chance = 35, agility = 35, initiative = 320, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 276 AND grade = 4;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 360, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 276 AND grade = 5;
-- Biblop Indigo
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 80, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 277 AND grade = 1;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 25, chance = 25, agility = 25, initiative = 100, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 277 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 30, agility = 30, initiative = 120, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 277 AND grade = 3;
UPDATE monster_grades SET strength = 35, wisdom = 35, intelligence = 35, chance = 35, agility = 35, initiative = 140, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 277 AND grade = 4;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 160, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 277 AND grade = 5;
-- Biblop Coco
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 80, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 278 AND grade = 1;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 25, chance = 25, agility = 25, initiative = 100, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 278 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 30, agility = 30, initiative = 120, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 278 AND grade = 3;
UPDATE monster_grades SET strength = 35, wisdom = 35, intelligence = 35, chance = 35, agility = 35, initiative = 140, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 278 AND grade = 4;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 160, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 278 AND grade = 5;
-- Biblop Griotte
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 80, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 279 AND grade = 1;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 25, chance = 25, agility = 25, initiative = 100, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 279 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 30, agility = 30, initiative = 120, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 279 AND grade = 3;
UPDATE monster_grades SET strength = 35, wisdom = 35, intelligence = 35, chance = 35, agility = 35, initiative = 140, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 279 AND grade = 4;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 160, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 279 AND grade = 5;
-- Biblop Reinette
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 20, chance = 0, agility = 14, initiative = 80, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 280 AND grade = 1;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 40, chance = 0, agility = 20, initiative = 100, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 280 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 60, chance = 0, agility = 24, initiative = 120, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 280 AND grade = 3;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 80, chance = 0, agility = 30, initiative = 140, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 280 AND grade = 4;
UPDATE monster_grades SET strength = 50, wisdom = 50, chance = 0, agility = 34, initiative = 160, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 280 AND grade = 5;
-- Corbac
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 44, damage = 10, damage_percent = 10 WHERE monster_id = 281 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 80, damage = 10, damage_percent = 10 WHERE monster_id = 281 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 114, damage = 10, damage_percent = 10 WHERE monster_id = 281 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 150, damage = 10, damage_percent = 10 WHERE monster_id = 281 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 184, damage = 10, damage_percent = 10 WHERE monster_id = 281 AND grade = 5;
-- Coeur du village Brigandin
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 283 AND grade IN (1, 2, 3, 4, 5);
-- Kanigrou
UPDATE monster_grades SET strength = 100, wisdom = 50, intelligence = 100, chance = 50, agility = 30, initiative = 280, damage_percent = 10 WHERE monster_id = 287 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 70, intelligence = 120, chance = 60, agility = 40, initiative = 340, damage_percent = 10 WHERE monster_id = 287 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 90, intelligence = 140, chance = 70, agility = 50, initiative = 400, damage_percent = 10 WHERE monster_id = 287 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 110, intelligence = 160, chance = 80, agility = 60, initiative = 460, damage_percent = 10 WHERE monster_id = 287 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 130, intelligence = 180, chance = 90, agility = 70, initiative = 520, damage_percent = 10 WHERE monster_id = 287 AND grade = 5;
-- Serpentin
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100 WHERE monster_id = 288 AND grade = 1;
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 10, chance = 10, agility = 110, initiative = 130 WHERE monster_id = 288 AND grade = 2;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 120, initiative = 160 WHERE monster_id = 288 AND grade = 3;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 30, agility = 130, initiative = 190 WHERE monster_id = 288 AND grade = 4;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 140, initiative = 220 WHERE monster_id = 288 AND grade = 5;
-- Maître Corbac
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 10, damage_percent = 50, heals = 50 WHERE monster_id = 289 AND grade = 1;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960, damage = 10, damage_percent = 50, heals = 50 WHERE monster_id = 289 AND grade = 2;
UPDATE monster_grades SET strength = 280, wisdom = 280, intelligence = 280, chance = 280, agility = 280, initiative = 1120, damage = 10, damage_percent = 50, heals = 50 WHERE monster_id = 289 AND grade = 3;
UPDATE monster_grades SET strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, initiative = 1280, damage = 10, damage_percent = 50, heals = 50 WHERE monster_id = 289 AND grade = 4;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 1440, damage = 10, damage_percent = 50, heals = 50 WHERE monster_id = 289 AND grade = 5;
-- Chafer Lancier
UPDATE monster_grades SET strength = 20, wisdom = 10, intelligence = 0, chance = 0, agility = 0, initiative = 20 WHERE monster_id = 290 AND grade = 1;
UPDATE monster_grades SET strength = 35, wisdom = 10, intelligence = 0, chance = 0, agility = 0, initiative = 35 WHERE monster_id = 290 AND grade = 2;
UPDATE monster_grades SET strength = 50, wisdom = 10, intelligence = 0, chance = 0, agility = 0, initiative = 50 WHERE monster_id = 290 AND grade = 3;
UPDATE monster_grades SET strength = 65, wisdom = 10, intelligence = 0, chance = 0, agility = 0, initiative = 65 WHERE monster_id = 290 AND grade = 4;
UPDATE monster_grades SET strength = 80, wisdom = 10, intelligence = 0, chance = 0, agility = 0, initiative = 80 WHERE monster_id = 290 AND grade = 5;
-- Chafer Archer
UPDATE monster_grades SET strength = 20, wisdom = 10, intelligence = 0, chance = 0, agility = 20, initiative = 40, damage = 20, damage_percent = 20 WHERE monster_id = 291 AND grade = 1;
UPDATE monster_grades SET strength = 25, wisdom = 10, intelligence = 0, chance = 0, agility = 20, initiative = 45, damage = 20, damage_percent = 20 WHERE monster_id = 291 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 10, intelligence = 0, chance = 0, agility = 20, initiative = 50, damage = 20, damage_percent = 20 WHERE monster_id = 291 AND grade = 3;
UPDATE monster_grades SET strength = 35, wisdom = 10, intelligence = 0, chance = 0, agility = 20, initiative = 55, damage = 20, damage_percent = 20 WHERE monster_id = 291 AND grade = 4;
UPDATE monster_grades SET strength = 40, wisdom = 10, intelligence = 0, chance = 0, agility = 20, initiative = 60, damage = 20, damage_percent = 20 WHERE monster_id = 291 AND grade = 5;
-- Chafer d'élite
UPDATE monster_grades SET strength = 180, wisdom = 30, intelligence = 0, chance = 0, initiative = 180, damage = 60, damage_percent = 60 WHERE monster_id = 292 AND grade = 1;
UPDATE monster_grades SET strength = 210, wisdom = 50, intelligence = 0, chance = 0, initiative = 210, damage = 60, damage_percent = 60 WHERE monster_id = 292 AND grade = 2;
UPDATE monster_grades SET strength = 240, wisdom = 70, intelligence = 0, chance = 0, initiative = 240, damage = 60, damage_percent = 60 WHERE monster_id = 292 AND grade = 3;
UPDATE monster_grades SET strength = 270, wisdom = 90, intelligence = 0, chance = 0, initiative = 270, damage = 60, damage_percent = 60 WHERE monster_id = 292 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 110, intelligence = 0, chance = 0, initiative = 300, damage = 60, damage_percent = 60 WHERE monster_id = 292 AND grade = 5;
-- Craqueleur des plaines
UPDATE monster_grades SET strength = 150, wisdom = 100, intelligence = 150, chance = 0, agility = 150, initiative = 450, damage = 10, damage_percent = 10 WHERE monster_id = 293 AND grade = 1;
UPDATE monster_grades SET strength = 180, wisdom = 130, intelligence = 180, chance = 0, agility = 180, initiative = 540, damage = 10, damage_percent = 10 WHERE monster_id = 293 AND grade = 2;
UPDATE monster_grades SET strength = 210, wisdom = 160, intelligence = 210, chance = 0, agility = 210, initiative = 630, damage = 10, damage_percent = 10 WHERE monster_id = 293 AND grade = 3;
UPDATE monster_grades SET strength = 240, wisdom = 190, intelligence = 240, chance = 0, agility = 240, initiative = 720, damage = 10, damage_percent = 10 WHERE monster_id = 293 AND grade = 4;
UPDATE monster_grades SET strength = 270, wisdom = 210, intelligence = 270, chance = 0, agility = 270, initiative = 810, damage = 10, damage_percent = 10 WHERE monster_id = 293 AND grade = 5;
-- Souris verte
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, initiative = 150 WHERE monster_id = 294 AND grade IN (1, 2, 3, 4, 5);
-- Sanglier Des Plaines
UPDATE monster_grades SET strength = 300, wisdom = 20, intelligence = 0, chance = 0, initiative = 300, damage = 100, damage_percent = 100 WHERE monster_id = 297 AND grade = 1;
UPDATE monster_grades SET strength = 325, wisdom = 30, intelligence = 0, chance = 0, initiative = 325, damage = 100, damage_percent = 100 WHERE monster_id = 297 AND grade = 2;
UPDATE monster_grades SET strength = 350, wisdom = 40, intelligence = 0, chance = 0, initiative = 350, damage = 100, damage_percent = 100 WHERE monster_id = 297 AND grade = 3;
UPDATE monster_grades SET strength = 375, wisdom = 50, intelligence = 0, chance = 0, initiative = 375, damage = 100, damage_percent = 100 WHERE monster_id = 297 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 60, intelligence = 0, chance = 0, initiative = 400, damage = 100, damage_percent = 100 WHERE monster_id = 297 AND grade = 5;
-- Scorbute
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 50, agility = 50, initiative = 200 WHERE monster_id = 298 AND grade = 1;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 240 WHERE monster_id = 298 AND grade = 2;
UPDATE monster_grades SET strength = 70, wisdom = 70, intelligence = 70, chance = 70, agility = 70, initiative = 280 WHERE monster_id = 298 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 320 WHERE monster_id = 298 AND grade = 4;
UPDATE monster_grades SET strength = 90, wisdom = 90, intelligence = 90, chance = 90, agility = 90, initiative = 360 WHERE monster_id = 298 AND grade = 5;
-- Croc Gland
UPDATE monster_grades SET strength = 150, wisdom = 20, intelligence = 20, chance = 0, initiative = 170 WHERE monster_id = 299 AND grade = 1;
UPDATE monster_grades SET strength = 160, wisdom = 25, intelligence = 25, chance = 0, initiative = 185 WHERE monster_id = 299 AND grade = 2;
UPDATE monster_grades SET strength = 170, wisdom = 30, intelligence = 30, chance = 0, initiative = 200 WHERE monster_id = 299 AND grade = 3;
UPDATE monster_grades SET strength = 180, wisdom = 35, intelligence = 35, chance = 0, initiative = 215 WHERE monster_id = 299 AND grade = 4;
UPDATE monster_grades SET strength = 190, wisdom = 40, intelligence = 40, chance = 0, initiative = 230 WHERE monster_id = 299 AND grade = 5;
-- Kolérat
UPDATE monster_grades SET strength = 200, intelligence = 0, chance = 0, initiative = 200 WHERE monster_id = 300 AND grade IN (1, 2, 3, 4, 5);
-- Ouginak
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 301 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480 WHERE monster_id = 301 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560 WHERE monster_id = 301 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640 WHERE monster_id = 301 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720 WHERE monster_id = 301 AND grade = 5;
-- Let Emoliug Le Ténébreux
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 303 AND grade = 1;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 210, initiative = 960 WHERE monster_id = 303 AND grade = 2;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 220, initiative = 1120 WHERE monster_id = 303 AND grade = 3;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 230, initiative = 1280 WHERE monster_id = 303 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 240, initiative = 1440 WHERE monster_id = 303 AND grade = 5;
-- Susej L'Impur
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 306 AND grade = 1;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 306 AND grade = 2;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 306 AND grade = 3;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400 WHERE monster_id = 306 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600 WHERE monster_id = 306 AND grade = 5;
-- Osurc L'Infâme
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 308 AND grade = 1;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 308 AND grade = 2;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 308 AND grade = 3;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400 WHERE monster_id = 308 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600 WHERE monster_id = 308 AND grade = 5;
-- Cavalier Porkass
UPDATE monster_grades SET strength = 120, wisdom = 10, intelligence = 10, chance = 0, agility = 20, initiative = 150, damage = 30, damage_percent = 30 WHERE monster_id = 343 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 20, intelligence = 20, chance = 0, agility = 40, initiative = 210, damage = 30, damage_percent = 30 WHERE monster_id = 343 AND grade = 2;
UPDATE monster_grades SET strength = 180, wisdom = 30, intelligence = 30, chance = 0, agility = 60, initiative = 270, damage = 30, damage_percent = 30 WHERE monster_id = 343 AND grade = 3;
UPDATE monster_grades SET strength = 210, wisdom = 40, intelligence = 40, chance = 0, agility = 80, initiative = 330, damage = 30, damage_percent = 30 WHERE monster_id = 343 AND grade = 4;
UPDATE monster_grades SET strength = 240, wisdom = 50, intelligence = 50, chance = 0, agility = 100, initiative = 390, damage = 30, damage_percent = 30 WHERE monster_id = 343 AND grade = 5;
-- Berger Porkass
UPDATE monster_grades SET strength = 50, intelligence = 2, chance = 0, initiative = 52, damage = 15, damage_percent = 15 WHERE monster_id = 344 AND grade = 1;
UPDATE monster_grades SET strength = 70, intelligence = 6, chance = 0, initiative = 76, damage = 15, damage_percent = 15 WHERE monster_id = 344 AND grade = 2;
UPDATE monster_grades SET intelligence = 10, chance = 0, initiative = 100, damage = 15, damage_percent = 15 WHERE monster_id = 344 AND grade = 3;
UPDATE monster_grades SET strength = 110, intelligence = 14, chance = 0, initiative = 124, damage = 15, damage_percent = 15 WHERE monster_id = 344 AND grade = 4;
UPDATE monster_grades SET strength = 130, intelligence = 18, chance = 0, initiative = 148, damage = 15, damage_percent = 15 WHERE monster_id = 344 AND grade = 5;
-- Kirevam Le Terrifiant
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 346 AND grade = 1;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 346 AND grade = 2;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 346 AND grade = 3;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400 WHERE monster_id = 346 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600 WHERE monster_id = 346 AND grade = 5;
-- Amlub Le Fossoyeur
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600 WHERE monster_id = 348 AND grade = 1;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720 WHERE monster_id = 348 AND grade = 2;
UPDATE monster_grades SET strength = 210, wisdom = 210, intelligence = 210, chance = 210, agility = 210, initiative = 840 WHERE monster_id = 348 AND grade = 3;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960 WHERE monster_id = 348 AND grade = 4;
UPDATE monster_grades SET strength = 270, wisdom = 270, intelligence = 270, chance = 270, agility = 270, initiative = 1080 WHERE monster_id = 348 AND grade = 5;
-- Nebgib Le Tourmenteur
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 200, chance = 150, agility = 150, initiative = 650 WHERE monster_id = 350 AND grade = 1;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 250, chance = 200, agility = 200, initiative = 830 WHERE monster_id = 350 AND grade = 2;
UPDATE monster_grades SET strength = 210, wisdom = 210, intelligence = 300, chance = 250, agility = 250, initiative = 1010 WHERE monster_id = 350 AND grade = 3;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 350, chance = 300, agility = 300, initiative = 1190 WHERE monster_id = 350 AND grade = 4;
UPDATE monster_grades SET strength = 270, wisdom = 270, intelligence = 400, chance = 350, agility = 350, initiative = 1370 WHERE monster_id = 350 AND grade = 5;
-- Nipul Le Destructeur
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 351 AND grade = 1;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960 WHERE monster_id = 351 AND grade = 2;
UPDATE monster_grades SET strength = 280, wisdom = 280, intelligence = 280, chance = 280, agility = 280, initiative = 1120 WHERE monster_id = 351 AND grade = 3;
UPDATE monster_grades SET strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, initiative = 1280 WHERE monster_id = 351 AND grade = 4;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 1440 WHERE monster_id = 351 AND grade = 5;
-- Aboub L'Antisocial
UPDATE monster_grades SET strength = 170, wisdom = 170, intelligence = 170, chance = 170, agility = 170, initiative = 680 WHERE monster_id = 355 AND grade = 1;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 355 AND grade = 2;
UPDATE monster_grades SET strength = 230, wisdom = 230, intelligence = 230, chance = 230, agility = 230, initiative = 920 WHERE monster_id = 355 AND grade = 3;
UPDATE monster_grades SET strength = 270, wisdom = 270, intelligence = 270, chance = 270, agility = 270, initiative = 1080 WHERE monster_id = 355 AND grade = 4;
UPDATE monster_grades SET strength = 310, wisdom = 310, intelligence = 310, chance = 310, agility = 310, initiative = 1240 WHERE monster_id = 355 AND grade = 5;
-- Gink Le Fourbe
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 200, agility = 200, initiative = 700 WHERE monster_id = 356 AND grade = 1;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 250, agility = 250, initiative = 900 WHERE monster_id = 356 AND grade = 2;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 300, agility = 300, initiative = 1100 WHERE monster_id = 356 AND grade = 3;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 350, agility = 350, initiative = 1300 WHERE monster_id = 356 AND grade = 4;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 400, agility = 400, initiative = 1500 WHERE monster_id = 356 AND grade = 5;
-- Codem La Bannie
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 250, chance = 250, agility = 150, initiative = 650 WHERE monster_id = 360 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 300, intelligence = 300, chance = 280, agility = 170, initiative = 750 WHERE monster_id = 360 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 350, intelligence = 350, chance = 310, agility = 190, initiative = 850 WHERE monster_id = 360 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 400, intelligence = 400, chance = 340, agility = 210, initiative = 950 WHERE monster_id = 360 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 450, intelligence = 450, chance = 370, agility = 230, initiative = 1050 WHERE monster_id = 360 AND grade = 5;
-- Coeur Du Territoire Des Dopeuls
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 364 AND grade IN (1, 2, 3, 4, 5);
-- Corbac égaré
UPDATE monster_grades SET strength = 100, wisdom = 50, intelligence = 120, chance = 0, agility = 60, initiative = 280 WHERE monster_id = 365 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET wisdom = 50, intelligence = 120, chance = 0, agility = 60, initiative = 280 WHERE monster_id = 365 AND grade = 5;
-- Sanglier agressif
UPDATE monster_grades SET strength = 400, intelligence = 0, chance = 0, initiative = 400 WHERE monster_id = 366 AND grade IN (1, 2, 3, 4, 5);
-- Maître Bolet
UPDATE monster_grades SET strength = 78, wisdom = 50, intelligence = 50, chance = 0, agility = 200, initiative = 328, damage = 50, damage_percent = 50, heals = 20 WHERE monster_id = 371 AND grade = 1;
UPDATE monster_grades SET strength = 98, wisdom = 70, intelligence = 70, chance = 0, agility = 220, initiative = 388, damage = 50, damage_percent = 50, heals = 20 WHERE monster_id = 371 AND grade = 2;
UPDATE monster_grades SET strength = 118, wisdom = 90, chance = 0, agility = 240, initiative = 448, damage = 50, damage_percent = 50, heals = 20 WHERE monster_id = 371 AND grade = 3;
UPDATE monster_grades SET strength = 138, wisdom = 110, intelligence = 110, chance = 0, agility = 260, initiative = 508, damage = 50, damage_percent = 50, heals = 20 WHERE monster_id = 371 AND grade = 4;
UPDATE monster_grades SET strength = 158, wisdom = 130, intelligence = 130, chance = 0, agility = 280, initiative = 568, damage = 50, damage_percent = 50, heals = 20 WHERE monster_id = 371 AND grade = 5;
-- Edasse Le Trouble Fête
UPDATE monster_grades SET strength = 120, wisdom = 150, intelligence = 150, chance = 200, agility = 200, initiative = 670, damage = 50, damage_percent = 50 WHERE monster_id = 377 AND grade = 1;
UPDATE monster_grades SET strength = 140, wisdom = 170, intelligence = 170, chance = 220, agility = 220, initiative = 750, damage = 50, damage_percent = 50 WHERE monster_id = 377 AND grade = 2;
UPDATE monster_grades SET strength = 160, wisdom = 190, intelligence = 190, chance = 240, agility = 240, initiative = 830, damage = 50, damage_percent = 50 WHERE monster_id = 377 AND grade = 3;
UPDATE monster_grades SET strength = 180, wisdom = 210, intelligence = 210, chance = 260, agility = 260, initiative = 910, damage = 50, damage_percent = 50 WHERE monster_id = 377 AND grade = 4;
UPDATE monster_grades SET strength = 210, wisdom = 250, intelligence = 250, chance = 400, agility = 400, initiative = 1260, damage = 50, damage_percent = 50 WHERE monster_id = 377 AND grade = 5;
-- Fantôme Ardent
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 160, chance = 0, agility = 180, initiative = 490, damage = 20, damage_percent = 20 WHERE monster_id = 378 AND grade = 1;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 190, chance = 0, agility = 230, initiative = 600, damage = 20, damage_percent = 20 WHERE monster_id = 378 AND grade = 2;
UPDATE monster_grades SET strength = 210, wisdom = 210, intelligence = 220, chance = 0, agility = 280, initiative = 710, damage = 20, damage_percent = 20 WHERE monster_id = 378 AND grade = 3;
UPDATE monster_grades SET strength = 240, wisdom = 250, intelligence = 250, chance = 0, agility = 330, initiative = 820, damage = 20, damage_percent = 20 WHERE monster_id = 378 AND grade = 4;
UPDATE monster_grades SET strength = 270, wisdom = 270, intelligence = 280, chance = 0, agility = 380, initiative = 930, damage = 20, damage_percent = 20 WHERE monster_id = 378 AND grade = 5;
-- Fantôme Brave
UPDATE monster_grades SET strength = 0, wisdom = 160, intelligence = 160, chance = 0, agility = 180, initiative = 340, damage = 20, damage_percent = 20 WHERE monster_id = 379 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 180, intelligence = 180, chance = 0, agility = 200, initiative = 380, damage = 20, damage_percent = 20 WHERE monster_id = 379 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 200, chance = 0, agility = 220, initiative = 420, damage = 20, damage_percent = 20 WHERE monster_id = 379 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 220, intelligence = 220, chance = 0, agility = 240, initiative = 460, damage = 20, damage_percent = 20 WHERE monster_id = 379 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 240, intelligence = 240, chance = 0, agility = 260, initiative = 500, damage = 20, damage_percent = 20 WHERE monster_id = 379 AND grade = 5;
-- Fantôme Arepo
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 650, chance = 0, agility = 100, initiative = 750, damage = 20, damage_percent = 20 WHERE monster_id = 380 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 150, intelligence = 700, chance = 0, agility = 120, initiative = 820, damage = 20, damage_percent = 20 WHERE monster_id = 380 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 750, chance = 0, agility = 140, initiative = 890, damage = 20, damage_percent = 20 WHERE monster_id = 380 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 800, chance = 0, agility = 160, initiative = 960, damage = 20, damage_percent = 20 WHERE monster_id = 380 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 300, intelligence = 850, chance = 0, agility = 180, initiative = 1030, damage = 20, damage_percent = 20 WHERE monster_id = 380 AND grade = 5;
-- Tofu Royal
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 0, chance = 0, agility = 400, initiative = 600, damage = 500, damage_percent = 50 WHERE monster_id = 382 AND grade = 1;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 0, chance = 0, agility = 450, initiative = 700, damage = 500, damage_percent = 50 WHERE monster_id = 382 AND grade = 2;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 0, chance = 0, agility = 500, initiative = 800, damage = 500, damage_percent = 50 WHERE monster_id = 382 AND grade = 3;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 0, chance = 0, agility = 550, initiative = 900, damage = 500, damage_percent = 50 WHERE monster_id = 382 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 0, chance = 0, agility = 600, initiative = 1000, damage = 500, damage_percent = 50 WHERE monster_id = 382 AND grade = 5;
-- Aboub
UPDATE monster_grades SET strength = 170, wisdom = 170, intelligence = 170, chance = 170, agility = 170, initiative = 680 WHERE monster_id = 384 AND grade = 1;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 384 AND grade = 2;
UPDATE monster_grades SET strength = 230, wisdom = 230, intelligence = 230, chance = 230, agility = 230, initiative = 920 WHERE monster_id = 384 AND grade = 3;
UPDATE monster_grades SET strength = 270, wisdom = 270, intelligence = 270, chance = 270, agility = 270, initiative = 1080 WHERE monster_id = 384 AND grade = 4;
UPDATE monster_grades SET strength = 310, wisdom = 310, intelligence = 310, chance = 310, agility = 310, initiative = 1240 WHERE monster_id = 384 AND grade = 5;
-- Amlub
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600 WHERE monster_id = 385 AND grade = 1;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720 WHERE monster_id = 385 AND grade = 2;
UPDATE monster_grades SET strength = 210, wisdom = 210, intelligence = 210, chance = 210, agility = 210, initiative = 840 WHERE monster_id = 385 AND grade = 3;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960 WHERE monster_id = 385 AND grade = 4;
UPDATE monster_grades SET strength = 270, wisdom = 270, intelligence = 270, chance = 270, agility = 270, initiative = 1080 WHERE monster_id = 385 AND grade = 5;
-- Codem
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 250, chance = 250, agility = 150, initiative = 650 WHERE monster_id = 386 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 300, intelligence = 300, chance = 280, agility = 170, initiative = 750 WHERE monster_id = 386 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 350, intelligence = 350, chance = 310, agility = 190, initiative = 850 WHERE monster_id = 386 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 400, intelligence = 400, chance = 340, agility = 210, initiative = 950 WHERE monster_id = 386 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 450, intelligence = 450, chance = 370, agility = 230, initiative = 1050 WHERE monster_id = 386 AND grade = 5;
-- Gink
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 200, agility = 200, initiative = 700 WHERE monster_id = 387 AND grade = 1;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 250, agility = 250, initiative = 900 WHERE monster_id = 387 AND grade = 2;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 300, agility = 300, initiative = 1100 WHERE monster_id = 387 AND grade = 3;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 350, agility = 350, initiative = 1300 WHERE monster_id = 387 AND grade = 4;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 400, agility = 400, initiative = 1500 WHERE monster_id = 387 AND grade = 5;
-- Kirevam
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 388 AND grade = 1;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 388 AND grade = 2;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 388 AND grade = 3;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400 WHERE monster_id = 388 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600 WHERE monster_id = 388 AND grade = 5;
-- Let Emoliug
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 389 AND grade = 1;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 210, initiative = 1000 WHERE monster_id = 389 AND grade = 2;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 220, initiative = 1200 WHERE monster_id = 389 AND grade = 3;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 230, initiative = 1400 WHERE monster_id = 389 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 240, initiative = 1600 WHERE monster_id = 389 AND grade = 5;
-- Nebgib
UPDATE monster_grades SET strength = 150, wisdom = 200, intelligence = 200, chance = 150, agility = 150, initiative = 650 WHERE monster_id = 390 AND grade = 1;
UPDATE monster_grades SET strength = 180, wisdom = 250, intelligence = 250, chance = 200, agility = 200, initiative = 830 WHERE monster_id = 390 AND grade = 2;
UPDATE monster_grades SET strength = 210, wisdom = 300, intelligence = 300, chance = 250, agility = 250, initiative = 1010 WHERE monster_id = 390 AND grade = 3;
UPDATE monster_grades SET strength = 240, wisdom = 350, intelligence = 350, chance = 300, agility = 300, initiative = 1190 WHERE monster_id = 390 AND grade = 4;
UPDATE monster_grades SET strength = 270, wisdom = 400, intelligence = 400, chance = 350, agility = 350, initiative = 1370 WHERE monster_id = 390 AND grade = 5;
-- Nipul
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 391 AND grade = 1;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960 WHERE monster_id = 391 AND grade = 2;
UPDATE monster_grades SET strength = 280, wisdom = 280, intelligence = 280, chance = 280, agility = 280, initiative = 1120 WHERE monster_id = 391 AND grade = 3;
UPDATE monster_grades SET strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, initiative = 1280 WHERE monster_id = 391 AND grade = 4;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 1440 WHERE monster_id = 391 AND grade = 5;
-- Osurc
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 392 AND grade = 1;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 392 AND grade = 2;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 392 AND grade = 3;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400 WHERE monster_id = 392 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600 WHERE monster_id = 392 AND grade = 5;
-- Susej
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 393 AND grade = 1;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 393 AND grade = 2;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 393 AND grade = 3;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400 WHERE monster_id = 393 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600 WHERE monster_id = 393 AND grade = 5;
-- Ecureuil Chenapan
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 395 AND grade IN (1, 2, 3, 4, 5);
-- Chafer Fantassin
UPDATE monster_grades SET strength = 180, wisdom = 50, intelligence = 0, chance = 0, initiative = 180, damage = 60, damage_percent = 60 WHERE monster_id = 396 AND grade = 1;
UPDATE monster_grades SET strength = 185, wisdom = 55, intelligence = 0, chance = 0, initiative = 185, damage = 60, damage_percent = 60 WHERE monster_id = 396 AND grade = 2;
UPDATE monster_grades SET strength = 190, wisdom = 60, intelligence = 0, chance = 0, initiative = 190, damage = 60, damage_percent = 60 WHERE monster_id = 396 AND grade = 3;
UPDATE monster_grades SET strength = 195, wisdom = 65, intelligence = 0, chance = 0, initiative = 195, damage = 60, damage_percent = 60 WHERE monster_id = 396 AND grade = 4;
UPDATE monster_grades SET strength = 200, wisdom = 70, intelligence = 0, chance = 0, initiative = 200, damage = 60, damage_percent = 60 WHERE monster_id = 396 AND grade = 5;
-- Croc Gland enragé
UPDATE monster_grades SET strength = 200, wisdom = 40, intelligence = 40, chance = 0, initiative = 240 WHERE monster_id = 397 AND grade IN (1, 2, 3, 4, 5);
-- Larve Dorée
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 10, damage_percent = 10 WHERE monster_id = 411 AND grade IN (1, 2, 3, 4, 5);
-- Larve Saphir
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 50, chance = 0, initiative = 80, damage = 20, heals = 30 WHERE monster_id = 412 AND grade = 1;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 70, chance = 0, initiative = 100, damage = 20, heals = 30 WHERE monster_id = 412 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, chance = 0, initiative = 120, damage = 20, heals = 30 WHERE monster_id = 412 AND grade = 3;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 110, chance = 0, initiative = 140, damage = 20, heals = 30 WHERE monster_id = 412 AND grade = 4;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 130, chance = 0, initiative = 160, damage = 20, heals = 30 WHERE monster_id = 412 AND grade = 5;
-- Larve Rubis
UPDATE monster_grades SET strength = 100, wisdom = 80, agility = 80, initiative = 340, damage = 50, damage_percent = 50 WHERE monster_id = 413 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 90, intelligence = 90, chance = 90, agility = 90, initiative = 390, damage = 50, damage_percent = 50 WHERE monster_id = 413 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 440, damage = 50, damage_percent = 50 WHERE monster_id = 413 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 110, intelligence = 110, chance = 110, agility = 110, initiative = 490, damage = 50, damage_percent = 50 WHERE monster_id = 413 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 540, damage = 50, damage_percent = 50 WHERE monster_id = 413 AND grade = 5;
-- Larve Emeraude
UPDATE monster_grades SET strength = 100, wisdom = 30, intelligence = 0, chance = 30, initiative = 130, damage = 20, damage_percent = 20 WHERE monster_id = 414 AND grade = 1;
UPDATE monster_grades SET strength = 130, wisdom = 30, intelligence = 0, chance = 30, initiative = 160, damage = 20, damage_percent = 20 WHERE monster_id = 414 AND grade = 2;
UPDATE monster_grades SET strength = 160, wisdom = 30, intelligence = 0, chance = 30, initiative = 190, damage = 20, damage_percent = 20 WHERE monster_id = 414 AND grade = 3;
UPDATE monster_grades SET strength = 190, wisdom = 30, intelligence = 0, chance = 30, initiative = 220, damage = 20, damage_percent = 20 WHERE monster_id = 414 AND grade = 4;
UPDATE monster_grades SET strength = 220, wisdom = 30, intelligence = 0, chance = 30, initiative = 250, damage = 20, damage_percent = 20 WHERE monster_id = 414 AND grade = 5;
-- Chafer Archer de Brâkmar
UPDATE monster_grades SET strength = 900, intelligence = 900, chance = 0, agility = 900, initiative = 2700, damage = 20, damage_percent = 20 WHERE monster_id = 415 AND grade IN (1, 2, 3, 4, 5);
-- Kralamoure Géant
UPDATE monster_grades SET strength = 2000, wisdom = 2000, intelligence = 2000, chance = 2000, agility = 2000, initiative = 8000, damage = 50 WHERE monster_id = 423 AND grade = 1;
UPDATE monster_grades SET strength = 2100, wisdom = 2100, intelligence = 2100, chance = 2100, agility = 2100, initiative = 8400, damage = 50 WHERE monster_id = 423 AND grade = 2;
UPDATE monster_grades SET strength = 2200, wisdom = 2200, intelligence = 2200, chance = 2200, agility = 2200, initiative = 8800, damage = 50 WHERE monster_id = 423 AND grade = 3;
UPDATE monster_grades SET strength = 2300, wisdom = 2300, intelligence = 2300, chance = 2300, agility = 2300, initiative = 9200, damage = 50 WHERE monster_id = 423 AND grade = 4;
UPDATE monster_grades SET strength = 2400, wisdom = 2400, intelligence = 2400, chance = 2400, agility = 2400, initiative = 9600, damage = 50 WHERE monster_id = 423 AND grade = 5;
-- Gelée Citron
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 0, agility = 50, initiative = 150 WHERE monster_id = 429 AND grade = 1;
UPDATE monster_grades SET strength = 55, wisdom = 60, intelligence = 60, chance = 0, agility = 60, initiative = 175 WHERE monster_id = 429 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 70, intelligence = 70, chance = 0, agility = 70, initiative = 200 WHERE monster_id = 429 AND grade = 3;
UPDATE monster_grades SET strength = 65, wisdom = 80, intelligence = 80, chance = 0, agility = 80, initiative = 225 WHERE monster_id = 429 AND grade = 4;
UPDATE monster_grades SET strength = 70, wisdom = 90, intelligence = 90, chance = 0, agility = 90, initiative = 250 WHERE monster_id = 429 AND grade = 5;
-- Gelée Royale Citron
UPDATE monster_grades SET strength = 100, wisdom = 200, intelligence = 200, chance = 0, agility = 150, initiative = 450 WHERE monster_id = 430 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 230, intelligence = 230, chance = 0, agility = 180, initiative = 530 WHERE monster_id = 430 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 260, intelligence = 260, chance = 0, agility = 210, initiative = 610 WHERE monster_id = 430 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 290, intelligence = 290, chance = 0, agility = 240, initiative = 690 WHERE monster_id = 430 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 320, intelligence = 320, chance = 0, agility = 270, initiative = 770 WHERE monster_id = 430 AND grade = 5;
-- Bricoleur
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 30, chance = 40, agility = 50, initiative = 140 WHERE monster_id = 441 AND grade IN (1, 2, 3, 4, 5);
-- Rat d'Egoutant
UPDATE monster_grades SET strength = 80, wisdom = 50, intelligence = 50, chance = 50, agility = 50, initiative = 230 WHERE monster_id = 442 AND grade = 1;
UPDATE monster_grades SET strength = 95, wisdom = 65, intelligence = 65, chance = 65, agility = 65, initiative = 285 WHERE monster_id = 442 AND grade = 2;
UPDATE monster_grades SET strength = 110, wisdom = 80, intelligence = 80, chance = 80, agility = 70, initiative = 340 WHERE monster_id = 442 AND grade = 3;
UPDATE monster_grades SET strength = 125, wisdom = 95, intelligence = 95, chance = 95, agility = 80, initiative = 395 WHERE monster_id = 442 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 110, intelligence = 110, chance = 110, agility = 90, initiative = 450 WHERE monster_id = 442 AND grade = 5;
-- Rat d'Hyoactif
UPDATE monster_grades SET strength = 150, wisdom = 100, intelligence = 100, chance = 150, agility = 100, initiative = 500 WHERE monster_id = 449 AND grade = 1;
UPDATE monster_grades SET strength = 170, wisdom = 120, intelligence = 120, chance = 170, agility = 120, initiative = 580 WHERE monster_id = 449 AND grade = 2;
UPDATE monster_grades SET strength = 190, wisdom = 140, intelligence = 140, chance = 190, agility = 140, initiative = 660 WHERE monster_id = 449 AND grade = 3;
UPDATE monster_grades SET strength = 210, wisdom = 160, intelligence = 160, chance = 210, agility = 160, initiative = 740 WHERE monster_id = 449 AND grade = 4;
UPDATE monster_grades SET strength = 230, wisdom = 180, intelligence = 180, chance = 230, agility = 180, initiative = 820 WHERE monster_id = 449 AND grade = 5;
-- Gardienne des Egouts
UPDATE monster_grades SET strength = 900, wisdom = 600, intelligence = 600, chance = 600, agility = 600, initiative = 2700 WHERE monster_id = 450 AND grade = 1;
UPDATE monster_grades SET strength = 950, wisdom = 650, intelligence = 650, chance = 650, agility = 650, initiative = 2900 WHERE monster_id = 450 AND grade = 2;
UPDATE monster_grades SET strength = 1000, wisdom = 700, intelligence = 700, chance = 700, agility = 700, initiative = 3100 WHERE monster_id = 450 AND grade = 3;
UPDATE monster_grades SET strength = 1050, wisdom = 750, intelligence = 750, chance = 750, agility = 750, initiative = 3300 WHERE monster_id = 450 AND grade = 4;
UPDATE monster_grades SET strength = 1100, wisdom = 800, intelligence = 800, chance = 800, agility = 800, initiative = 3500 WHERE monster_id = 450 AND grade = 5;
-- Shin Larve
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 80, damage_percent = 80 WHERE monster_id = 457 AND grade = 1;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880, damage = 80, damage_percent = 80 WHERE monster_id = 457 AND grade = 2;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960, damage = 80, damage_percent = 80 WHERE monster_id = 457 AND grade = 3;
UPDATE monster_grades SET strength = 260, wisdom = 260, intelligence = 260, chance = 260, agility = 260, initiative = 1040, damage = 80, damage_percent = 80 WHERE monster_id = 457 AND grade = 4;
UPDATE monster_grades SET strength = 280, wisdom = 280, intelligence = 280, chance = 280, agility = 280, initiative = 1120, damage = 80, damage_percent = 80 WHERE monster_id = 457 AND grade = 5;
-- Frakacia Leukocytine
UPDATE monster_grades SET strength = 110, wisdom = 100, intelligence = 100, chance = 130, agility = 10, initiative = 350 WHERE monster_id = 460 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 110, wisdom = 100, chance = 130, agility = 10, initiative = 350 WHERE monster_id = 460 AND grade = 5;
-- Ogivol Scalarcin
UPDATE monster_grades SET strength = 350, wisdom = 100, intelligence = 0, chance = 0, agility = 350, initiative = 700 WHERE monster_id = 462 AND grade IN (1, 2, 3, 4, 5);
-- Fouduglen L'écureuil
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 300, initiative = 300 WHERE monster_id = 463 AND grade IN (1, 2, 3, 4, 5);
-- Rat d'Egoutant malade
UPDATE monster_grades SET intelligence = 0, chance = 0, agility = 100, initiative = 180 WHERE monster_id = 465 AND grade = 1;
UPDATE monster_grades SET strength = 80, intelligence = 0, chance = 0, agility = 100, initiative = 180 WHERE monster_id = 465 AND grade IN (2, 3, 4, 5);
-- Bandit Manchot
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 50, initiative = 50 WHERE monster_id = 466 AND grade IN (1, 2, 3, 4, 5);
-- Rose Obscure
UPDATE monster_grades SET strength = 150, wisdom = 100, intelligence = 100, chance = 0, agility = 200, initiative = 450, damage = 30, damage_percent = 30 WHERE monster_id = 467 AND grade = 1;
UPDATE monster_grades SET strength = 170, wisdom = 100, intelligence = 150, chance = 0, agility = 200, initiative = 520, damage = 30, damage_percent = 30 WHERE monster_id = 467 AND grade = 2;
UPDATE monster_grades SET strength = 190, wisdom = 100, intelligence = 200, chance = 0, agility = 200, initiative = 590, damage = 30, damage_percent = 30 WHERE monster_id = 467 AND grade = 3;
UPDATE monster_grades SET strength = 210, wisdom = 100, intelligence = 250, chance = 0, agility = 200, initiative = 660, damage = 30, damage_percent = 30 WHERE monster_id = 467 AND grade = 4;
UPDATE monster_grades SET strength = 230, wisdom = 100, intelligence = 300, chance = 0, agility = 200, initiative = 730, damage = 30, damage_percent = 30 WHERE monster_id = 467 AND grade = 5;
-- Tofu Malade
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100 WHERE monster_id = 473 AND grade IN (1, 2, 3, 4, 5);
-- Arakne Malade
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 10, damage_percent = 10 WHERE monster_id = 474 AND grade IN (1, 2, 3, 4, 5);
-- Milirat d'Egoutant malade
UPDATE monster_grades SET intelligence = 0, chance = 0, initiative = 80 WHERE monster_id = 475 AND grade = 1;
UPDATE monster_grades SET strength = 80, intelligence = 0, chance = 0, initiative = 80 WHERE monster_id = 475 AND grade IN (2, 3, 4, 5);
-- Bworker
UPDATE monster_grades SET strength = 250, wisdom = 100, intelligence = 0, chance = 0, agility = 800, initiative = 1050, damage = 10, damage_percent = 10 WHERE monster_id = 478 AND grade = 1;
UPDATE monster_grades SET strength = 300, wisdom = 150, intelligence = 0, chance = 0, agility = 850, initiative = 1150, damage = 10, damage_percent = 10 WHERE monster_id = 478 AND grade = 2;
UPDATE monster_grades SET strength = 350, wisdom = 200, intelligence = 0, chance = 0, agility = 900, initiative = 1250, damage = 10, damage_percent = 10 WHERE monster_id = 478 AND grade = 3;
UPDATE monster_grades SET strength = 400, wisdom = 250, intelligence = 0, chance = 0, agility = 950, initiative = 1350, damage = 10, damage_percent = 10 WHERE monster_id = 478 AND grade = 4;
UPDATE monster_grades SET strength = 450, wisdom = 300, intelligence = 0, chance = 0, agility = 1000, initiative = 1450, damage = 10, damage_percent = 10 WHERE monster_id = 478 AND grade = 5;
-- Mama Bwork
UPDATE monster_grades SET strength = 250, wisdom = 50, chance = 0, agility = 100, initiative = 950, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 479 AND grade = 1;
UPDATE monster_grades SET strength = 300, wisdom = 100, intelligence = 650, chance = 0, agility = 110, initiative = 1060, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 479 AND grade = 2;
UPDATE monster_grades SET strength = 350, wisdom = 150, intelligence = 700, chance = 0, agility = 120, initiative = 1170, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 479 AND grade = 3;
UPDATE monster_grades SET strength = 400, wisdom = 200, intelligence = 750, chance = 0, agility = 130, initiative = 1280, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 479 AND grade = 4;
UPDATE monster_grades SET strength = 450, wisdom = 250, intelligence = 800, chance = 0, agility = 140, initiative = 1390, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 479 AND grade = 5;
-- Qil Bil
UPDATE monster_grades SET strength = 400, intelligence = 0, chance = 0, initiative = 800 WHERE monster_id = 481 AND grade = 1;
UPDATE monster_grades SET strength = 400, intelligence = 0, chance = 0, initiative = 900 WHERE monster_id = 481 AND grade = 2;
UPDATE monster_grades SET strength = 400, intelligence = 0, chance = 0, initiative = 1000 WHERE monster_id = 481 AND grade = 3;
UPDATE monster_grades SET strength = 400, intelligence = 0, chance = 0, initiative = 1100 WHERE monster_id = 481 AND grade = 4;
UPDATE monster_grades SET strength = 400, intelligence = 0, chance = 0, initiative = 1200 WHERE monster_id = 481 AND grade = 5;
-- Craqueboule
UPDATE monster_grades SET strength = 20, wisdom = 10, intelligence = 150, chance = 0, agility = 10, initiative = 180 WHERE monster_id = 483 AND grade = 1;
UPDATE monster_grades SET strength = 24, wisdom = 15, intelligence = 160, chance = 0, agility = 14, initiative = 198 WHERE monster_id = 483 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 20, intelligence = 170, chance = 0, agility = 20, initiative = 220 WHERE monster_id = 483 AND grade = 3;
UPDATE monster_grades SET strength = 34, wisdom = 25, intelligence = 180, chance = 0, agility = 24, initiative = 238 WHERE monster_id = 483 AND grade = 4;
UPDATE monster_grades SET strength = 40, wisdom = 30, intelligence = 190, chance = 0, agility = 30, initiative = 260 WHERE monster_id = 483 AND grade = 5;
-- Bwork Elémental de Feu
UPDATE monster_grades SET strength = 700, wisdom = 100, intelligence = 100, chance = 750, agility = 100, initiative = 1650, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 484 AND grade = 1;
UPDATE monster_grades SET strength = 750, wisdom = 110, intelligence = 110, chance = 800, agility = 110, initiative = 1770, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 484 AND grade = 2;
UPDATE monster_grades SET strength = 800, wisdom = 120, intelligence = 120, chance = 850, agility = 120, initiative = 1890, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 484 AND grade = 3;
UPDATE monster_grades SET strength = 850, wisdom = 130, intelligence = 130, chance = 900, agility = 130, initiative = 2010, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 484 AND grade = 4;
UPDATE monster_grades SET strength = 900, wisdom = 140, intelligence = 140, chance = 950, agility = 140, initiative = 2130, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 484 AND grade = 5;
-- Bwork Elémental d'Eau
UPDATE monster_grades SET strength = 700, wisdom = 100, intelligence = 750, chance = 100, agility = 100, initiative = 1650, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 485 AND grade = 1;
UPDATE monster_grades SET strength = 750, wisdom = 110, intelligence = 800, chance = 110, agility = 110, initiative = 1770, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 485 AND grade = 2;
UPDATE monster_grades SET strength = 800, wisdom = 120, intelligence = 850, chance = 120, agility = 120, initiative = 1890, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 485 AND grade = 3;
UPDATE monster_grades SET strength = 850, wisdom = 130, intelligence = 900, chance = 130, agility = 130, initiative = 2010, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 485 AND grade = 4;
UPDATE monster_grades SET strength = 900, wisdom = 140, intelligence = 950, chance = 140, agility = 140, initiative = 2130, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 485 AND grade = 5;
-- Bwork Elémental d'Air
UPDATE monster_grades SET strength = 700, wisdom = 100, intelligence = 750, chance = 100, agility = 100, initiative = 1650, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 486 AND grade = 1;
UPDATE monster_grades SET strength = 750, wisdom = 110, intelligence = 800, chance = 110, agility = 110, initiative = 1770, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 486 AND grade = 2;
UPDATE monster_grades SET strength = 800, wisdom = 120, intelligence = 850, chance = 120, agility = 120, initiative = 1890, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 486 AND grade = 3;
UPDATE monster_grades SET strength = 850, wisdom = 130, intelligence = 900, chance = 130, agility = 130, initiative = 2010, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 486 AND grade = 4;
UPDATE monster_grades SET strength = 900, wisdom = 140, intelligence = 950, chance = 140, agility = 140, initiative = 2130, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 486 AND grade = 5;
-- Bwork Elémental de Terre
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 750, chance = 700, agility = 100, initiative = 1650, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 487 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 800, chance = 750, agility = 110, initiative = 1770, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 487 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 850, chance = 800, agility = 120, initiative = 1890, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 487 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 900, chance = 850, agility = 130, initiative = 2010, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 487 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 950, chance = 900, agility = 140, initiative = 2130, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 487 AND grade = 5;
-- Cybwork
UPDATE monster_grades SET strength = 700, wisdom = 100, intelligence = 300, chance = 0, agility = 20, initiative = 1020, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 488 AND grade = 1;
UPDATE monster_grades SET strength = 750, wisdom = 120, intelligence = 350, chance = 0, agility = 30, initiative = 1130, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 488 AND grade = 2;
UPDATE monster_grades SET strength = 800, wisdom = 140, intelligence = 400, chance = 0, agility = 40, initiative = 1240, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 488 AND grade = 3;
UPDATE monster_grades SET strength = 850, wisdom = 160, intelligence = 450, chance = 0, agility = 50, initiative = 1350, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 488 AND grade = 4;
UPDATE monster_grades SET strength = 900, wisdom = 180, intelligence = 500, chance = 0, agility = 60, initiative = 1460, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 488 AND grade = 5;
-- Piou Rouge
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 489 AND grade IN (1, 2, 3, 4, 5);
-- Piou Vert
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 490 AND grade IN (1, 2, 3, 4, 5);
-- Piou Bleu
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 491 AND grade IN (1, 2, 3, 4, 5);
-- Piou Rose
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 492 AND grade IN (1, 2, 3, 4, 5);
-- Piou Jaune
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 493 AND grade IN (1, 2, 3, 4, 5);
-- La Ouassingue
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 0, chance = 300, initiative = 310, damage = 30, damage_percent = 20, heals = 50 WHERE monster_id = 495 AND grade = 1;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 10, chance = 320, initiative = 350, damage = 30, damage_percent = 20, heals = 50 WHERE monster_id = 495 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 20, chance = 340, initiative = 390, damage = 30, damage_percent = 20, heals = 50 WHERE monster_id = 495 AND grade = 3;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 30, chance = 360, initiative = 430, damage = 30, damage_percent = 20, heals = 50 WHERE monster_id = 495 AND grade = 4;
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 40, chance = 380, initiative = 470, damage = 30, damage_percent = 20, heals = 50 WHERE monster_id = 495 AND grade = 5;
-- Le Ouassingue
UPDATE monster_grades SET strength = 100, wisdom = 10, intelligence = 0, chance = 10, agility = 270, initiative = 380, damage = 30, damage_percent = 20, heals = 50 WHERE monster_id = 496 AND grade = 1;
UPDATE monster_grades SET strength = 100, wisdom = 20, intelligence = 10, chance = 30, agility = 290, initiative = 430, damage = 30, damage_percent = 20, heals = 50 WHERE monster_id = 496 AND grade = 2;
UPDATE monster_grades SET strength = 100, wisdom = 30, intelligence = 20, chance = 50, agility = 310, initiative = 480, damage = 30, damage_percent = 20, heals = 50 WHERE monster_id = 496 AND grade = 3;
UPDATE monster_grades SET strength = 100, wisdom = 40, intelligence = 30, chance = 70, agility = 330, initiative = 530, damage = 30, damage_percent = 20, heals = 50 WHERE monster_id = 496 AND grade = 4;
UPDATE monster_grades SET wisdom = 50, intelligence = 40, chance = 90, agility = 350, initiative = 580, damage = 30, damage_percent = 20, heals = 50 WHERE monster_id = 496 AND grade = 5;
-- Gargrouille
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100, damage = 20, damage_percent = 20 WHERE monster_id = 498 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 25, chance = 0, agility = 120, initiative = 145, damage = 20, damage_percent = 20 WHERE monster_id = 498 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 50, chance = 0, agility = 140, initiative = 190, damage = 20, damage_percent = 20 WHERE monster_id = 498 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 75, chance = 0, agility = 160, initiative = 235, damage = 20, damage_percent = 20 WHERE monster_id = 498 AND grade = 4;
UPDATE monster_grades SET strength = 0, chance = 0, agility = 180, initiative = 280, damage = 20, damage_percent = 20 WHERE monster_id = 498 AND grade = 5;
-- Garde d'Aerdala
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100 WHERE monster_id = 508 AND grade IN (1, 2, 3, 4, 5);
-- Garde d'Aerdala
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100 WHERE monster_id = 509 AND grade IN (1, 2, 3, 4, 5);
-- Garde de Terrdala
UPDATE monster_grades SET strength = 200, intelligence = 0, chance = 0, initiative = 200 WHERE monster_id = 510 AND grade IN (1, 2, 3, 4, 5);
-- Garde de Terrdala
UPDATE monster_grades SET strength = 200, intelligence = 0, chance = 0, initiative = 200 WHERE monster_id = 511 AND grade IN (1, 2, 3, 4, 5);
-- Garde de Feudala
UPDATE monster_grades SET strength = 0, intelligence = 300, chance = 0, initiative = 300 WHERE monster_id = 512 AND grade IN (1, 2, 3, 4, 5);
-- Garde de Feudala
UPDATE monster_grades SET strength = 0, intelligence = 300, chance = 0, initiative = 300 WHERE monster_id = 513 AND grade IN (1, 2, 3, 4, 5);
-- Bulbiflore
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 5, damage_percent = 5, heals = 5 WHERE monster_id = 515 AND grade IN (1, 2, 3, 4, 5);
-- Pandit
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 10 WHERE monster_id = 517 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600, damage = 10 WHERE monster_id = 517 AND grade = 2;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720, damage = 10 WHERE monster_id = 517 AND grade = 3;
UPDATE monster_grades SET strength = 210, wisdom = 210, intelligence = 210, chance = 210, agility = 210, initiative = 840, damage = 10 WHERE monster_id = 517 AND grade = 4;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960, damage = 10 WHERE monster_id = 517 AND grade = 5;
-- Bulbuisson
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 5, damage_percent = 10 WHERE monster_id = 518 AND grade IN (1, 2, 3, 4, 5);
-- Bulbig
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 125, initiative = 125, damage = 100, damage_percent = 30 WHERE monster_id = 519 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 145, initiative = 145, damage = 100, damage_percent = 30 WHERE monster_id = 519 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 165, initiative = 165, damage = 100, damage_percent = 30 WHERE monster_id = 519 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 185, initiative = 185, damage = 100, damage_percent = 30 WHERE monster_id = 519 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 205, initiative = 205, damage = 100, damage_percent = 30 WHERE monster_id = 519 AND grade = 5;
-- Araknawa
UPDATE monster_grades SET strength = 250, intelligence = 0, chance = 0, initiative = 250, damage = 30, damage_percent = 50 WHERE monster_id = 520 AND grade = 1;
UPDATE monster_grades SET strength = 260, intelligence = 0, chance = 0, initiative = 260, damage = 30, damage_percent = 50 WHERE monster_id = 520 AND grade = 2;
UPDATE monster_grades SET strength = 270, intelligence = 0, chance = 0, initiative = 270, damage = 30, damage_percent = 50 WHERE monster_id = 520 AND grade = 3;
UPDATE monster_grades SET strength = 280, intelligence = 0, chance = 0, initiative = 280, damage = 30, damage_percent = 50 WHERE monster_id = 520 AND grade = 4;
UPDATE monster_grades SET strength = 290, intelligence = 0, chance = 0, initiative = 290, damage = 30, damage_percent = 50 WHERE monster_id = 520 AND grade = 5;
-- Cooleuvre
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 100, agility = 500, initiative = 600, damage = 10, damage_percent = 50 WHERE monster_id = 522 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, intelligence = 0, agility = 500, initiative = 600, damage = 10, damage_percent = 50 WHERE monster_id = 522 AND grade = 5;
-- Bambouto
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 10, damage_percent = 10 WHERE monster_id = 524 AND grade IN (1, 2, 3, 4, 5);
-- Braconnier
UPDATE monster_grades SET strength = 395, intelligence = 0, chance = 0, agility = 100, initiative = 495, damage = 10, damage_percent = 20 WHERE monster_id = 525 AND grade = 1;
UPDATE monster_grades SET strength = 455, intelligence = 0, chance = 0, agility = 120, initiative = 575, damage = 10, damage_percent = 20 WHERE monster_id = 525 AND grade = 2;
UPDATE monster_grades SET strength = 515, intelligence = 0, chance = 0, agility = 140, initiative = 655, damage = 10, damage_percent = 20 WHERE monster_id = 525 AND grade = 3;
UPDATE monster_grades SET strength = 575, intelligence = 0, chance = 0, agility = 160, initiative = 735, damage = 10, damage_percent = 20 WHERE monster_id = 525 AND grade = 4;
UPDATE monster_grades SET strength = 635, intelligence = 0, chance = 0, agility = 180, initiative = 815, damage = 10, damage_percent = 20 WHERE monster_id = 525 AND grade = 5;
-- Yokai Firefoux
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600 WHERE monster_id = 527 AND grade = 1;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 527 AND grade = 2;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 527 AND grade = 3;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 527 AND grade = 4;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400 WHERE monster_id = 527 AND grade = 5;
-- Soryo Firefoux
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600, damage_percent = 80 WHERE monster_id = 528 AND grade IN (1, 2, 3, 4, 5);
-- Maho Firefoux
UPDATE monster_grades SET strength = 0, wisdom = 0, intelligence = 100, chance = 100, agility = 100, initiative = 300 WHERE monster_id = 529 AND grade IN (1, 2, 3, 4, 5);
-- Kitsou Nere
UPDATE monster_grades SET strength = 100, intelligence = 0, chance = 0, initiative = 100 WHERE monster_id = 530 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET intelligence = 0, chance = 0, initiative = 100 WHERE monster_id = 530 AND grade = 5;
-- Kitsou Nae
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 50, initiative = 50 WHERE monster_id = 531 AND grade IN (1, 2, 3, 4, 5);
-- Kitsou Nufeu
UPDATE monster_grades SET strength = 0, wisdom = 0, intelligence = 200, chance = 0, agility = 0, initiative = 200 WHERE monster_id = 532 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 0, intelligence = 250, chance = 0, agility = 0, initiative = 250 WHERE monster_id = 532 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 0, chance = 0, agility = 0, initiative = 300 WHERE monster_id = 532 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 0, intelligence = 350, chance = 0, agility = 0, initiative = 350 WHERE monster_id = 532 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 0, intelligence = 400, chance = 0, agility = 0, initiative = 400 WHERE monster_id = 532 AND grade = 5;
-- Pandawa Ivre
UPDATE monster_grades SET strength = 300, intelligence = 100, chance = 0, initiative = 400, damage = 20, damage_percent = 20 WHERE monster_id = 534 AND grade = 1;
UPDATE monster_grades SET strength = 400, intelligence = 150, chance = 0, initiative = 550, damage = 20, damage_percent = 20 WHERE monster_id = 534 AND grade = 2;
UPDATE monster_grades SET strength = 500, intelligence = 200, chance = 0, initiative = 700, damage = 20, damage_percent = 20 WHERE monster_id = 534 AND grade = 3;
UPDATE monster_grades SET strength = 600, intelligence = 250, chance = 0, initiative = 850, damage = 20, damage_percent = 20 WHERE monster_id = 534 AND grade = 4;
UPDATE monster_grades SET strength = 700, intelligence = 300, chance = 0, initiative = 1000, damage = 20, damage_percent = 20 WHERE monster_id = 534 AND grade = 5;
-- Léopardo
UPDATE monster_grades SET strength = 100, wisdom = 0, intelligence = 0, chance = 0, agility = 200, initiative = 300 WHERE monster_id = 535 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 0, intelligence = 0, chance = 0, agility = 230, initiative = 350 WHERE monster_id = 535 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 0, intelligence = 0, chance = 0, agility = 260, initiative = 400 WHERE monster_id = 535 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 0, intelligence = 0, chance = 0, agility = 290, initiative = 450 WHERE monster_id = 535 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 0, intelligence = 0, chance = 0, agility = 320, initiative = 500 WHERE monster_id = 535 AND grade = 5;
-- Pandore
UPDATE monster_grades SET strength = 0, wisdom = 0, intelligence = 0, chance = 100, agility = 100, initiative = 200, damage = 15, damage_percent = 15 WHERE monster_id = 537 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 0, intelligence = 0, chance = 120, agility = 120, initiative = 240, damage = 15, damage_percent = 15 WHERE monster_id = 537 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 0, intelligence = 0, chance = 140, agility = 140, initiative = 280, damage = 15, damage_percent = 15 WHERE monster_id = 537 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 0, intelligence = 0, chance = 160, agility = 160, initiative = 320, damage = 15, damage_percent = 15 WHERE monster_id = 537 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 0, intelligence = 0, chance = 180, agility = 180, initiative = 360, damage = 15, damage_percent = 15 WHERE monster_id = 537 AND grade = 5;
-- Bambouto Sacré
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 50, initiative = 50, damage = 70, damage_percent = 50 WHERE monster_id = 546 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 55, initiative = 55, damage = 70, damage_percent = 50 WHERE monster_id = 546 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 60, initiative = 60, damage = 70, damage_percent = 50 WHERE monster_id = 546 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 65, initiative = 65, damage = 70, damage_percent = 50 WHERE monster_id = 546 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 70, initiative = 70, damage = 70, damage_percent = 50 WHERE monster_id = 546 AND grade = 5;
-- Pandalette Ivre
UPDATE monster_grades SET strength = 100, wisdom = 50, intelligence = 100, chance = 10, agility = 100, initiative = 310, damage = 20, damage_percent = 20 WHERE monster_id = 547 AND grade = 1;
UPDATE monster_grades SET strength = 250, wisdom = 100, intelligence = 150, chance = 60, agility = 150, initiative = 610, damage = 20, damage_percent = 20 WHERE monster_id = 547 AND grade = 2;
UPDATE monster_grades SET strength = 400, wisdom = 150, intelligence = 200, chance = 110, agility = 200, initiative = 910, damage = 20, damage_percent = 20 WHERE monster_id = 547 AND grade = 3;
UPDATE monster_grades SET strength = 550, wisdom = 200, intelligence = 250, chance = 160, agility = 250, initiative = 1210, damage = 20, damage_percent = 20 WHERE monster_id = 547 AND grade = 4;
UPDATE monster_grades SET strength = 700, wisdom = 250, intelligence = 300, chance = 210, agility = 300, initiative = 1510, damage = 20, damage_percent = 20 WHERE monster_id = 547 AND grade = 5;
-- Bulbambou
UPDATE monster_grades SET strength = 50, intelligence = 50, chance = 0, initiative = 100, damage = 5, damage_percent = 5, heals = 5 WHERE monster_id = 548 AND grade = 1;
UPDATE monster_grades SET strength = 70, intelligence = 70, chance = 0, initiative = 140, damage = 5, damage_percent = 5, heals = 5 WHERE monster_id = 548 AND grade = 2;
UPDATE monster_grades SET chance = 0, initiative = 180, damage = 5, damage_percent = 5, heals = 5 WHERE monster_id = 548 AND grade = 3;
UPDATE monster_grades SET strength = 110, intelligence = 110, chance = 0, initiative = 220, damage = 5, damage_percent = 5, heals = 5 WHERE monster_id = 548 AND grade = 4;
UPDATE monster_grades SET strength = 130, intelligence = 130, chance = 0, initiative = 260, damage = 5, damage_percent = 5, heals = 5 WHERE monster_id = 548 AND grade = 5;
-- Pandule
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 150, chance = 100, agility = 150, initiative = 400, damage = 40 WHERE monster_id = 549 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 250, chance = 130, agility = 200, initiative = 580, damage = 40 WHERE monster_id = 549 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 150, intelligence = 350, chance = 160, agility = 250, initiative = 760, damage = 40 WHERE monster_id = 549 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 450, chance = 190, agility = 300, initiative = 940, damage = 40 WHERE monster_id = 549 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 550, chance = 220, agility = 350, initiative = 1120, damage = 40 WHERE monster_id = 549 AND grade = 5;
-- Musha L'Oni
UPDATE monster_grades SET strength = 95, wisdom = 25, intelligence = 0, chance = 0, initiative = 95 WHERE monster_id = 552 AND grade IN (1, 2, 3, 5);
UPDATE monster_grades SET wisdom = 25, intelligence = 0, chance = 0, initiative = 95 WHERE monster_id = 552 AND grade = 4;
-- Zatoïshwan
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 180, agility = 160, initiative = 740 WHERE monster_id = 555 AND grade IN (1, 2, 3, 4, 5);
-- Pandikaze
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 20 WHERE monster_id = 566 AND grade = 1;
UPDATE monster_grades SET strength = 305, wisdom = 305, intelligence = 305, chance = 305, agility = 305, initiative = 1220, damage = 20 WHERE monster_id = 566 AND grade = 2;
UPDATE monster_grades SET strength = 310, wisdom = 310, intelligence = 310, chance = 310, agility = 310, initiative = 1240, damage = 20 WHERE monster_id = 566 AND grade = 3;
UPDATE monster_grades SET strength = 315, wisdom = 315, intelligence = 315, chance = 315, agility = 315, initiative = 1260, damage = 20 WHERE monster_id = 566 AND grade = 4;
UPDATE monster_grades SET strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, initiative = 1280, damage = 20 WHERE monster_id = 566 AND grade = 5;
-- Tanukouï San
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 0, agility = 150, initiative = 250 WHERE monster_id = 568 AND grade IN (1, 2, 3, 4, 5);
-- Idemas le Sanglant
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600 WHERE monster_id = 575 AND grade = 1;
UPDATE monster_grades SET strength = 175, wisdom = 175, intelligence = 175, chance = 175, agility = 175, initiative = 700 WHERE monster_id = 575 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 575 AND grade = 3;
UPDATE monster_grades SET strength = 225, wisdom = 225, intelligence = 225, chance = 225, agility = 225, initiative = 900 WHERE monster_id = 575 AND grade = 4;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 575 AND grade = 5;
-- Pandikaze aérien
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 30 WHERE monster_id = 578 AND grade = 1;
UPDATE monster_grades SET strength = 310, wisdom = 310, intelligence = 310, chance = 310, agility = 310, initiative = 1240, damage = 30 WHERE monster_id = 578 AND grade = 2;
UPDATE monster_grades SET strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, initiative = 1280, damage = 30 WHERE monster_id = 578 AND grade = 3;
UPDATE monster_grades SET strength = 330, wisdom = 330, intelligence = 330, chance = 330, agility = 330, initiative = 1320, damage = 30 WHERE monster_id = 578 AND grade = 4;
UPDATE monster_grades SET strength = 340, wisdom = 340, intelligence = 340, chance = 340, agility = 340, initiative = 1360, damage = 30 WHERE monster_id = 578 AND grade = 5;
-- Pandikaze vertige
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 50 WHERE monster_id = 579 AND grade IN (1, 2, 3, 4, 5);
-- Pandikwakaze
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 50, damage_percent = 50 WHERE monster_id = 580 AND grade IN (1, 2, 3, 4, 5);
-- Pandulkaze
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 350, chance = 0, initiative = 350, damage = 60, damage_percent = 60 WHERE monster_id = 581 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 60, intelligence = 360, chance = 0, initiative = 360, damage = 60, damage_percent = 60 WHERE monster_id = 581 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 70, intelligence = 370, chance = 0, initiative = 370, damage = 60, damage_percent = 60 WHERE monster_id = 581 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 80, intelligence = 380, chance = 0, initiative = 380, damage = 60, damage_percent = 60 WHERE monster_id = 581 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 90, intelligence = 390, chance = 0, initiative = 390, damage = 60, damage_percent = 60 WHERE monster_id = 581 AND grade = 5;
-- Fantôme Pandikaze
UPDATE monster_grades SET strength = 1000, wisdom = 1000, intelligence = 1000, chance = 1000, agility = 1000, initiative = 4000, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 583 AND grade = 1;
UPDATE monster_grades SET strength = 1100, wisdom = 1100, intelligence = 1100, chance = 1100, agility = 1100, initiative = 4400, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 583 AND grade = 2;
UPDATE monster_grades SET strength = 1200, wisdom = 1200, intelligence = 1200, chance = 1200, agility = 1200, initiative = 4800, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 583 AND grade = 3;
UPDATE monster_grades SET strength = 1300, wisdom = 1300, intelligence = 1300, chance = 1300, agility = 1300, initiative = 5200, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 583 AND grade = 4;
UPDATE monster_grades SET strength = 1400, wisdom = 1400, intelligence = 1400, chance = 1400, agility = 1400, initiative = 5600, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 583 AND grade = 5;
-- Fantôme Maho Firefoux
UPDATE monster_grades SET strength = 450, wisdom = 150, intelligence = 250, chance = 200, agility = 200, initiative = 1100 WHERE monster_id = 584 AND grade = 1;
UPDATE monster_grades SET strength = 500, wisdom = 175, intelligence = 270, chance = 220, agility = 220, initiative = 1210 WHERE monster_id = 584 AND grade = 2;
UPDATE monster_grades SET strength = 550, wisdom = 200, intelligence = 290, chance = 240, agility = 240, initiative = 1320 WHERE monster_id = 584 AND grade = 3;
UPDATE monster_grades SET strength = 600, wisdom = 225, intelligence = 310, chance = 260, agility = 260, initiative = 1430 WHERE monster_id = 584 AND grade = 4;
UPDATE monster_grades SET strength = 650, wisdom = 250, intelligence = 330, chance = 280, agility = 280, initiative = 1540 WHERE monster_id = 584 AND grade = 5;
-- Fantôme Soryo Firefoux
UPDATE monster_grades SET strength = 550, wisdom = 550, intelligence = 550, chance = 550, agility = 550, initiative = 2200 WHERE monster_id = 585 AND grade IN (1, 2, 3, 4, 5);
-- Fantôme Léopardo
UPDATE monster_grades SET strength = 600, wisdom = 100, intelligence = 0, chance = 0, agility = 300, initiative = 900 WHERE monster_id = 586 AND grade = 1;
UPDATE monster_grades SET strength = 650, wisdom = 150, intelligence = 0, chance = 0, agility = 320, initiative = 970 WHERE monster_id = 586 AND grade = 2;
UPDATE monster_grades SET wisdom = 200, intelligence = 0, chance = 0, agility = 340, initiative = 1040 WHERE monster_id = 586 AND grade = 3;
UPDATE monster_grades SET strength = 750, wisdom = 250, intelligence = 0, chance = 0, agility = 360, initiative = 1110 WHERE monster_id = 586 AND grade = 4;
UPDATE monster_grades SET strength = 800, wisdom = 300, intelligence = 0, chance = 0, agility = 380, initiative = 1180 WHERE monster_id = 586 AND grade = 5;
-- Fantôme Yokai Firefoux
UPDATE monster_grades SET strength = 900, wisdom = 100, intelligence = 0, chance = 0, agility = 250, initiative = 1150 WHERE monster_id = 587 AND grade = 1;
UPDATE monster_grades SET strength = 950, wisdom = 150, intelligence = 0, chance = 0, agility = 275, initiative = 1225 WHERE monster_id = 587 AND grade = 2;
UPDATE monster_grades SET strength = 1000, wisdom = 200, intelligence = 0, chance = 0, agility = 300, initiative = 1300 WHERE monster_id = 587 AND grade = 3;
UPDATE monster_grades SET strength = 1050, wisdom = 250, intelligence = 0, chance = 0, agility = 325, initiative = 1375 WHERE monster_id = 587 AND grade = 4;
UPDATE monster_grades SET strength = 1100, wisdom = 300, intelligence = 0, chance = 0, agility = 350, initiative = 1450 WHERE monster_id = 587 AND grade = 5;
-- Fantôme Tanukouï San
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 0, agility = 100, initiative = 300 WHERE monster_id = 588 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 0, agility = 120, initiative = 360 WHERE monster_id = 588 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 0, agility = 140, initiative = 420 WHERE monster_id = 588 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 0, agility = 160, initiative = 480 WHERE monster_id = 588 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 0, agility = 180, initiative = 540 WHERE monster_id = 588 AND grade = 5;
-- Fantôme Pandule
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 800, chance = 400, agility = 100, initiative = 1300, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 589 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 150, intelligence = 850, chance = 450, agility = 120, initiative = 1420, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 589 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 900, chance = 500, agility = 140, initiative = 1540, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 589 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 950, chance = 550, agility = 160, initiative = 1660, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 589 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 300, intelligence = 1000, chance = 600, agility = 180, initiative = 1780, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 589 AND grade = 5;
-- Fantôme Tanuki Chan
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 590 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600 WHERE monster_id = 590 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 590 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 590 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 590 AND grade = 5;
-- Fantôme Tanuki Chan
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 594 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600 WHERE monster_id = 594 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 594 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 594 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 594 AND grade = 5;
-- Fantôme Tanuki Chan
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 595 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600 WHERE monster_id = 595 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 595 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 595 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 595 AND grade = 5;
-- Fantôme Tanuki Chan
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 596 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600 WHERE monster_id = 596 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 596 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 596 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 596 AND grade = 5;
-- Fantôme Pandore
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 0, chance = 400, agility = 200, initiative = 600, damage = 30, damage_percent = 30 WHERE monster_id = 597 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 150, intelligence = 0, chance = 450, agility = 220, initiative = 670, damage = 30, damage_percent = 30 WHERE monster_id = 597 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 0, chance = 500, agility = 240, initiative = 740, damage = 30, damage_percent = 30 WHERE monster_id = 597 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 0, chance = 550, agility = 260, initiative = 810, damage = 30, damage_percent = 30 WHERE monster_id = 597 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 300, intelligence = 0, chance = 600, agility = 280, initiative = 880, damage = 30, damage_percent = 30 WHERE monster_id = 597 AND grade = 5;
-- Fantôme Tanuki Chan
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 598 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600 WHERE monster_id = 598 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 598 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 598 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 598 AND grade = 5;
-- Don Duss Ang
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 100, chance = 0, initiative = 100 WHERE monster_id = 600 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 60, intelligence = 120, chance = 10, initiative = 130 WHERE monster_id = 600 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 70, intelligence = 140, chance = 20, initiative = 160 WHERE monster_id = 600 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 80, intelligence = 160, chance = 30, initiative = 190 WHERE monster_id = 600 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 90, intelligence = 180, chance = 40, initiative = 220 WHERE monster_id = 600 AND grade = 5;
-- Don Dorgan
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 100, chance = 0, agility = 100, initiative = 200 WHERE monster_id = 601 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 60, intelligence = 120, chance = 0, agility = 120, initiative = 240 WHERE monster_id = 601 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 70, intelligence = 140, chance = 0, agility = 140, initiative = 280 WHERE monster_id = 601 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 80, intelligence = 160, chance = 0, agility = 160, initiative = 320 WHERE monster_id = 601 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 90, intelligence = 180, chance = 0, agility = 180, initiative = 360 WHERE monster_id = 601 AND grade = 5;
-- Cochon de Farle
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 100, chance = 0, agility = 10, initiative = 110 WHERE monster_id = 603 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 60, intelligence = 120, chance = 0, agility = 15, initiative = 135 WHERE monster_id = 603 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 70, intelligence = 140, chance = 0, agility = 20, initiative = 160 WHERE monster_id = 603 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 80, intelligence = 160, chance = 0, agility = 25, initiative = 185 WHERE monster_id = 603 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 90, intelligence = 180, chance = 0, agility = 30, initiative = 210 WHERE monster_id = 603 AND grade = 5;
-- Péki Péki
UPDATE monster_grades SET strength = 400, wisdom = 200, intelligence = 0, chance = 0, agility = 800, initiative = 1200 WHERE monster_id = 605 AND grade = 1;
UPDATE monster_grades SET strength = 410, wisdom = 220, intelligence = 0, chance = 0, agility = 850, initiative = 1260 WHERE monster_id = 605 AND grade = 2;
UPDATE monster_grades SET strength = 420, wisdom = 240, intelligence = 0, chance = 0, agility = 900, initiative = 1320 WHERE monster_id = 605 AND grade = 3;
UPDATE monster_grades SET strength = 430, wisdom = 260, intelligence = 0, chance = 0, agility = 950, initiative = 1380 WHERE monster_id = 605 AND grade = 4;
UPDATE monster_grades SET strength = 440, wisdom = 280, intelligence = 0, chance = 0, agility = 1000, initiative = 1440 WHERE monster_id = 605 AND grade = 5;
-- Guerrier Pandikaze
UPDATE monster_grades SET intelligence = 400, agility = 50, initiative = 0, damage = 30, damage_percent = 30 WHERE monster_id = 607 AND grade IN (1, 2, 3, 4, 5);
-- Maître Pandore
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 0, chance = 100, agility = 150, initiative = 250, damage = 20, damage_percent = 20 WHERE monster_id = 612 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 0, chance = 120, agility = 160, initiative = 280, damage = 20, damage_percent = 20 WHERE monster_id = 612 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 150, intelligence = 0, chance = 140, agility = 170, initiative = 310, damage = 20, damage_percent = 20 WHERE monster_id = 612 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 0, chance = 160, agility = 180, initiative = 340, damage = 20, damage_percent = 20 WHERE monster_id = 612 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 0, chance = 180, agility = 190, initiative = 370, damage = 20, damage_percent = 20 WHERE monster_id = 612 AND grade = 5;
-- Fantôme Chacha
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 300 WHERE monster_id = 616 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, wisdom = 100, agility = 100, initiative = 300 WHERE monster_id = 616 AND grade = 5;
-- Fantôme Petit Chienchien Noir
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0 WHERE monster_id = 617 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, wisdom = 100, agility = 100, initiative = 0 WHERE monster_id = 617 AND grade = 5;
-- Fantôme Wabbit
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0 WHERE monster_id = 618 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, wisdom = 100, agility = 100, initiative = 0 WHERE monster_id = 618 AND grade = 5;
-- Fantôme Bwak de Feu
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0 WHERE monster_id = 619 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, wisdom = 100, agility = 100, initiative = 0 WHERE monster_id = 619 AND grade = 5;
-- Fantôme Bwak d'Air
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0 WHERE monster_id = 620 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, wisdom = 100, agility = 100, initiative = 0 WHERE monster_id = 620 AND grade = 5;
-- Fantôme Bwak d'Eau
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0 WHERE monster_id = 621 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, wisdom = 100, agility = 100, initiative = 0 WHERE monster_id = 621 AND grade = 5;
-- Fantôme Bwak de Terre
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0 WHERE monster_id = 622 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, wisdom = 100, agility = 100, initiative = 0 WHERE monster_id = 622 AND grade = 5;
-- Fantôme Ecureuil Chenapan
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0 WHERE monster_id = 623 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, wisdom = 100, agility = 100, initiative = 0 WHERE monster_id = 623 AND grade = 5;
-- Fantôme Tortue
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0 WHERE monster_id = 624 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, wisdom = 100, agility = 100, initiative = 0 WHERE monster_id = 624 AND grade = 5;
-- Fantôme Pioute Bleu
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0 WHERE monster_id = 626 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, wisdom = 100, agility = 100, initiative = 0 WHERE monster_id = 626 AND grade = 5;
-- Fantôme Corbac
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0 WHERE monster_id = 631 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, wisdom = 100, agility = 100, initiative = 0 WHERE monster_id = 631 AND grade = 5;
-- Fantôme Nomoon
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0 WHERE monster_id = 634 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, wisdom = 100, agility = 100, initiative = 0 WHERE monster_id = 634 AND grade = 5;
-- Fantôme Péki
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0 WHERE monster_id = 635 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, wisdom = 100, agility = 100, initiative = 0 WHERE monster_id = 635 AND grade = 5;
-- Abrakne
UPDATE monster_grades SET strength = 200, wisdom = 50, intelligence = 0, chance = 0, agility = 50, initiative = 250, damage = 30, damage_percent = 30 WHERE monster_id = 650 AND grade = 1;
UPDATE monster_grades SET strength = 230, wisdom = 60, intelligence = 0, chance = 0, agility = 60, initiative = 290, damage = 30, damage_percent = 30 WHERE monster_id = 650 AND grade = 2;
UPDATE monster_grades SET strength = 260, wisdom = 70, intelligence = 0, chance = 0, agility = 70, initiative = 330, damage = 30, damage_percent = 30 WHERE monster_id = 650 AND grade = 3;
UPDATE monster_grades SET strength = 290, wisdom = 80, intelligence = 0, chance = 0, agility = 80, initiative = 370, damage = 30, damage_percent = 30 WHERE monster_id = 650 AND grade = 4;
UPDATE monster_grades SET strength = 320, wisdom = 90, intelligence = 0, chance = 0, agility = 90, initiative = 410, damage = 30, damage_percent = 30 WHERE monster_id = 650 AND grade = 5;
-- Abrakne Sombre
UPDATE monster_grades SET strength = 400, wisdom = 100, intelligence = 0, chance = 0, agility = 150, initiative = 550, damage = 60, damage_percent = 60 WHERE monster_id = 651 AND grade = 1;
UPDATE monster_grades SET strength = 450, wisdom = 150, intelligence = 0, chance = 0, agility = 170, initiative = 620, damage = 60, damage_percent = 60 WHERE monster_id = 651 AND grade = 2;
UPDATE monster_grades SET strength = 500, wisdom = 200, intelligence = 0, chance = 0, agility = 190, initiative = 690, damage = 60, damage_percent = 60 WHERE monster_id = 651 AND grade = 3;
UPDATE monster_grades SET strength = 550, wisdom = 250, intelligence = 0, chance = 0, agility = 210, initiative = 760, damage = 60, damage_percent = 60 WHERE monster_id = 651 AND grade = 4;
UPDATE monster_grades SET wisdom = 300, intelligence = 0, chance = 0, agility = 230, initiative = 830, damage = 60, damage_percent = 60 WHERE monster_id = 651 AND grade = 5;
-- Champa Rouge
UPDATE monster_grades SET strength = 0, intelligence = 150, chance = 0, initiative = 150, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 653 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 170, chance = 0, initiative = 170, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 653 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 190, chance = 0, initiative = 190, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 653 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 210, chance = 0, initiative = 210, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 653 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 230, chance = 0, initiative = 230, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 653 AND grade = 5;
-- Champa Bleu
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 654 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 110, initiative = 110, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 654 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 120, initiative = 120, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 654 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 130, initiative = 130, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 654 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 140, initiative = 140, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 654 AND grade = 5;
-- Champa Marron
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 655 AND grade IN (1, 2, 3, 4, 5);
-- Fantôme Dragoune
UPDATE monster_grades SET strength = 0, intelligence = 100, chance = 0, agility = 50, initiative = 150 WHERE monster_id = 659 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, chance = 0, agility = 50, initiative = 150 WHERE monster_id = 659 AND grade = 5;
-- Fantôme Minimino
UPDATE monster_grades SET strength = 100, intelligence = 0, chance = 0, agility = 50, initiative = 0 WHERE monster_id = 660 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET intelligence = 0, chance = 0, agility = 50, initiative = 0 WHERE monster_id = 660 AND grade = 5;
-- Fantôme Léopardo
UPDATE monster_grades SET strength = 100, intelligence = 0, chance = 0, agility = 50, initiative = 0 WHERE monster_id = 663 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET intelligence = 0, chance = 0, agility = 50, initiative = 0 WHERE monster_id = 663 AND grade = 5;
-- Fantôme Koin-Koin
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 0, agility = 400, initiative = 0 WHERE monster_id = 665 AND grade = 1;
UPDATE monster_grades SET strength = 450, wisdom = 450, intelligence = 450, chance = 0, agility = 450, initiative = 0 WHERE monster_id = 665 AND grade = 2;
UPDATE monster_grades SET strength = 500, wisdom = 500, intelligence = 500, chance = 0, agility = 500, initiative = 0 WHERE monster_id = 665 AND grade = 3;
UPDATE monster_grades SET strength = 550, wisdom = 550, intelligence = 550, chance = 0, agility = 550, initiative = 0 WHERE monster_id = 665 AND grade = 4;
UPDATE monster_grades SET strength = 600, wisdom = 600, intelligence = 600, chance = 0, agility = 600, initiative = 0 WHERE monster_id = 665 AND grade = 5;
-- Dragodinde Dorée Sauvage
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 1200, damage = 30, damage_percent = 30 WHERE monster_id = 666 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 1350, damage = 30, damage_percent = 30 WHERE monster_id = 666 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 1500, damage = 30, damage_percent = 30 WHERE monster_id = 666 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 1650, damage = 30, damage_percent = 30 WHERE monster_id = 666 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 1800, damage = 30, damage_percent = 30 WHERE monster_id = 666 AND grade = 5;
-- Gamino
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 400, chance = 100, agility = 100, initiative = 200 WHERE monster_id = 668 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 430, chance = 110, agility = 110, initiative = 220 WHERE monster_id = 668 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 460, chance = 120, agility = 120, initiative = 240 WHERE monster_id = 668 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 490, chance = 130, agility = 130, initiative = 260 WHERE monster_id = 668 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 520, chance = 140, agility = 140, initiative = 280 WHERE monster_id = 668 AND grade = 5;
-- Craqueleur Légendaire
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 400, chance = 100, agility = 400, initiative = 700, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 669 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 430, chance = 110, agility = 110, initiative = 760, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 669 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 460, chance = 120, agility = 120, initiative = 820, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 669 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 490, chance = 130, agility = 130, initiative = 880, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 669 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 520, intelligence = 140, chance = 140, agility = 140, initiative = 940, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 669 AND grade = 5;
-- Koulosse
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 0, chance = 400, agility = 400, initiative = 800 WHERE monster_id = 670 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 120, intelligence = 0, chance = 420, agility = 420, initiative = 840 WHERE monster_id = 670 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 140, intelligence = 0, chance = 440, agility = 440, initiative = 880 WHERE monster_id = 670 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 160, intelligence = 0, chance = 460, agility = 460, initiative = 920 WHERE monster_id = 670 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 180, intelligence = 0, chance = 480, agility = 480, initiative = 960 WHERE monster_id = 670 AND grade = 5;
-- Bouftou des Cavernes
UPDATE monster_grades SET strength = 200, wisdom = 50, intelligence = 0, chance = 0, agility = 100, initiative = 300 WHERE monster_id = 671 AND grade = 1;
UPDATE monster_grades SET strength = 210, wisdom = 60, intelligence = 0, chance = 0, agility = 110, initiative = 320 WHERE monster_id = 671 AND grade = 2;
UPDATE monster_grades SET strength = 220, wisdom = 70, intelligence = 0, chance = 0, agility = 120, initiative = 340 WHERE monster_id = 671 AND grade = 3;
UPDATE monster_grades SET strength = 230, wisdom = 80, intelligence = 0, chance = 0, agility = 130, initiative = 360 WHERE monster_id = 671 AND grade = 4;
UPDATE monster_grades SET strength = 240, wisdom = 90, intelligence = 0, chance = 0, agility = 140, initiative = 380 WHERE monster_id = 671 AND grade = 5;
-- Emeraude
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 673 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 110, initiative = 440 WHERE monster_id = 673 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480 WHERE monster_id = 673 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520 WHERE monster_id = 673 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560 WHERE monster_id = 673 AND grade = 5;
-- Saphira
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 200, agility = 100, initiative = 500 WHERE monster_id = 675 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 210, agility = 210, initiative = 540 WHERE monster_id = 675 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 220, agility = 220, initiative = 580 WHERE monster_id = 675 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 230, agility = 130, initiative = 620 WHERE monster_id = 675 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 240, agility = 240, initiative = 660 WHERE monster_id = 675 AND grade = 5;
-- Poupée Affamée
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 676 AND grade IN (1, 2, 3, 4, 5);
-- Rubise
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 0, chance = 100, agility = 100, initiative = 300 WHERE monster_id = 677 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 10, chance = 110, agility = 110, initiative = 340 WHERE monster_id = 677 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 20, chance = 120, agility = 120, initiative = 380 WHERE monster_id = 677 AND grade = 3;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 40, chance = 140, agility = 140, initiative = 420 WHERE monster_id = 677 AND grade = 4;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 60, chance = 160, agility = 160, initiative = 460 WHERE monster_id = 677 AND grade = 5;
-- Diamantine
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 0, chance = 100, agility = 100, initiative = 300 WHERE monster_id = 681 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 10, chance = 110, agility = 110, initiative = 340 WHERE monster_id = 681 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 20, chance = 120, agility = 120, initiative = 380 WHERE monster_id = 681 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 30, chance = 130, agility = 130, initiative = 420 WHERE monster_id = 681 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 40, chance = 140, agility = 140, initiative = 460 WHERE monster_id = 681 AND grade = 5;
-- Koalak Sanguin
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 744 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 120, initiative = 120, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 744 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 140, initiative = 140, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 744 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 160, initiative = 160, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 744 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 180, initiative = 180, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 744 AND grade = 5;
-- Warko Violet
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 600, damage = 30, damage_percent = 30 WHERE monster_id = 745 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 630, damage = 30, damage_percent = 30 WHERE monster_id = 745 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 660, damage = 30, damage_percent = 30 WHERE monster_id = 745 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 690, damage = 30, damage_percent = 30 WHERE monster_id = 745 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 720, damage = 30, damage_percent = 30 WHERE monster_id = 745 AND grade = 5;
-- Warko Marron
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 50, chance = 50, agility = 100, initiative = 200, damage = 10, damage_percent = 10 WHERE monster_id = 746 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 60, intelligence = 60, chance = 60, agility = 110, initiative = 230, damage = 10, damage_percent = 10 WHERE monster_id = 746 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 70, intelligence = 70, chance = 70, agility = 120, initiative = 260, damage = 10, damage_percent = 10 WHERE monster_id = 746 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 80, intelligence = 80, chance = 80, agility = 130, initiative = 290, damage = 10, damage_percent = 10 WHERE monster_id = 746 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 90, intelligence = 90, chance = 90, agility = 140, initiative = 320, damage = 10, damage_percent = 10 WHERE monster_id = 746 AND grade = 5;
-- DoK Alako
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 50, chance = 0, agility = 150, initiative = 200, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 747 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 60, intelligence = 60, chance = 0, agility = 170, initiative = 230, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 747 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 70, intelligence = 70, chance = 0, agility = 190, initiative = 260, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 747 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 80, intelligence = 80, chance = 0, agility = 210, initiative = 290, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 747 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 90, intelligence = 90, chance = 0, agility = 230, initiative = 320, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 747 AND grade = 5;
-- Koalak Immature
UPDATE monster_grades SET strength = 0, wisdom = 10, intelligence = 10, chance = 0, agility = 200, initiative = 210, damage = 10, damage_percent = 10 WHERE monster_id = 748 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 20, intelligence = 20, chance = 0, agility = 210, initiative = 230, damage = 10, damage_percent = 10 WHERE monster_id = 748 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 30, intelligence = 30, chance = 0, agility = 220, initiative = 250, damage = 10, damage_percent = 10 WHERE monster_id = 748 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 40, intelligence = 40, chance = 0, agility = 230, initiative = 270, damage = 10, damage_percent = 10 WHERE monster_id = 748 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 50, chance = 0, agility = 240, initiative = 290, damage = 10, damage_percent = 10 WHERE monster_id = 748 AND grade = 5;
-- Guerrier Koalak
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 200, agility = 200, initiative = 400, damage = 50, damage_percent = 30 WHERE monster_id = 749 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 230, agility = 220, initiative = 450, damage = 50, damage_percent = 30 WHERE monster_id = 749 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 260, agility = 240, initiative = 500, damage = 50, damage_percent = 30 WHERE monster_id = 749 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 290, agility = 290, initiative = 550, damage = 50, damage_percent = 30 WHERE monster_id = 749 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 320, agility = 320, initiative = 600, damage = 50, damage_percent = 30 WHERE monster_id = 749 AND grade = 5;
-- Koalak Indigo
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100 WHERE monster_id = 751 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 110, initiative = 110 WHERE monster_id = 751 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 120, initiative = 120 WHERE monster_id = 751 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 130, initiative = 130 WHERE monster_id = 751 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 140, initiative = 140 WHERE monster_id = 751 AND grade = 5;
-- Koalak Coco
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100 WHERE monster_id = 752 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 110, initiative = 110 WHERE monster_id = 752 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 120, initiative = 120 WHERE monster_id = 752 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 130, initiative = 130 WHERE monster_id = 752 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 140, initiative = 140 WHERE monster_id = 752 AND grade = 5;
-- Koalak Griotte
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100 WHERE monster_id = 753 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 110, initiative = 110 WHERE monster_id = 753 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 120, initiative = 120 WHERE monster_id = 753 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 130, initiative = 130 WHERE monster_id = 753 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 140, initiative = 140 WHERE monster_id = 753 AND grade = 5;
-- Koalak Reinette
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100 WHERE monster_id = 754 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 110, initiative = 110 WHERE monster_id = 754 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 120, initiative = 120 WHERE monster_id = 754 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 130, initiative = 130 WHERE monster_id = 754 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 140, initiative = 140 WHERE monster_id = 754 AND grade = 5;
-- Mama Koalak
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 0, chance = 100, agility = 100, initiative = 300, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 755 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 5, chance = 110, agility = 110, initiative = 335, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 755 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 10, chance = 120, agility = 120, initiative = 370, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 755 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 15, chance = 130, agility = 130, initiative = 405, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 755 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 20, chance = 140, agility = 140, initiative = 440, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 755 AND grade = 5;
-- Koalak Farouche
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 200, initiative = 200, damage = 10, damage_percent = 10 WHERE monster_id = 756 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 230, initiative = 230, damage = 10, damage_percent = 10 WHERE monster_id = 756 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 260, initiative = 260, damage = 10, damage_percent = 10 WHERE monster_id = 756 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 290, initiative = 290, damage = 10, damage_percent = 10 WHERE monster_id = 756 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 320, initiative = 320, damage = 10, damage_percent = 10 WHERE monster_id = 756 AND grade = 5;
-- Maître Koalak
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 200, chance = 100, agility = 400, initiative = 700, damage = 10, damage_percent = 10, heals = 30 WHERE monster_id = 758 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 110, intelligence = 210, chance = 110, agility = 410, initiative = 730, damage = 10, damage_percent = 10, heals = 30 WHERE monster_id = 758 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 120, intelligence = 220, chance = 120, agility = 420, initiative = 760, damage = 10, damage_percent = 10, heals = 30 WHERE monster_id = 758 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 130, intelligence = 230, chance = 130, agility = 430, initiative = 790, damage = 10, damage_percent = 10, heals = 30 WHERE monster_id = 758 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 140, intelligence = 240, chance = 140, agility = 440, initiative = 820, damage = 10, damage_percent = 10, heals = 30 WHERE monster_id = 758 AND grade = 5;
-- Chevaucheur Koalak
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 300, chance = 0, agility = 400, initiative = 700, damage = 30, damage_percent = 30 WHERE monster_id = 759 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 150, intelligence = 350, chance = 0, agility = 450, initiative = 800, damage = 30, damage_percent = 30 WHERE monster_id = 759 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 400, chance = 0, agility = 500, initiative = 900, damage = 30, damage_percent = 30 WHERE monster_id = 759 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 450, chance = 0, agility = 550, initiative = 1000, damage = 30, damage_percent = 30 WHERE monster_id = 759 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 300, intelligence = 500, chance = 0, agility = 600, initiative = 1100, damage = 30, damage_percent = 30 WHERE monster_id = 759 AND grade = 5;
-- Momie Koalak
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 200, chance = 200, agility = 100, initiative = 500, damage = 20, damage_percent = 20 WHERE monster_id = 760 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 110, intelligence = 210, chance = 210, agility = 110, initiative = 530, damage = 20, damage_percent = 20 WHERE monster_id = 760 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 120, intelligence = 220, chance = 220, agility = 120, initiative = 560, damage = 20, damage_percent = 20 WHERE monster_id = 760 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 130, intelligence = 230, chance = 230, agility = 130, initiative = 590, damage = 20, damage_percent = 20 WHERE monster_id = 760 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 140, intelligence = 240, chance = 240, agility = 140, initiative = 620, damage = 20, damage_percent = 20 WHERE monster_id = 760 AND grade = 5;
-- Fossoyeur Koalak
UPDATE monster_grades SET strength = 200, wisdom = 50, intelligence = 0, chance = 0, agility = 300, initiative = 500, damage = 25, damage_percent = 25 WHERE monster_id = 761 AND grade = 1;
UPDATE monster_grades SET strength = 210, wisdom = 60, intelligence = 0, chance = 0, agility = 310, initiative = 520, damage = 25, damage_percent = 25 WHERE monster_id = 761 AND grade = 2;
UPDATE monster_grades SET strength = 220, wisdom = 70, intelligence = 0, chance = 0, agility = 320, initiative = 540, damage = 25, damage_percent = 25 WHERE monster_id = 761 AND grade = 3;
UPDATE monster_grades SET strength = 230, wisdom = 80, intelligence = 0, chance = 0, agility = 330, initiative = 560, damage = 25, damage_percent = 25 WHERE monster_id = 761 AND grade = 4;
UPDATE monster_grades SET strength = 240, wisdom = 90, intelligence = 0, chance = 0, agility = 340, initiative = 580, damage = 25, damage_percent = 25 WHERE monster_id = 761 AND grade = 5;
-- Drakoalak
UPDATE monster_grades SET strength = 300, wisdom = 100, intelligence = 100, chance = 0, agility = 200, initiative = 600, damage = 50, damage_percent = 50 WHERE monster_id = 763 AND grade = 1;
UPDATE monster_grades SET strength = 330, wisdom = 110, intelligence = 110, chance = 0, agility = 220, initiative = 660, damage = 50, damage_percent = 50 WHERE monster_id = 763 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 120, intelligence = 120, chance = 0, agility = 240, initiative = 720, damage = 50, damage_percent = 50 WHERE monster_id = 763 AND grade = 3;
UPDATE monster_grades SET strength = 390, wisdom = 130, intelligence = 130, chance = 0, agility = 260, initiative = 780, damage = 50, damage_percent = 50 WHERE monster_id = 763 AND grade = 4;
UPDATE monster_grades SET strength = 420, wisdom = 140, intelligence = 140, chance = 0, agility = 280, initiative = 840, damage = 50, damage_percent = 50 WHERE monster_id = 763 AND grade = 5;
-- Fantôme Willy le Relou
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 765 AND grade IN (1, 2, 3, 4, 5);
-- Fantôme Bworky
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 767 AND grade IN (1, 2, 3, 4, 5);
-- Fantôme Mini Wa
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 770 AND grade IN (1, 2, 3, 4, 5);
-- Skeunk
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 100, chance = 0, agility = 200, initiative = 1200, damage = 300, damage_percent = 300, heals = 300 WHERE monster_id = 780 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 105, intelligence = 105, chance = 0, agility = 210, initiative = 1260, damage = 300, damage_percent = 300, heals = 300 WHERE monster_id = 780 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 110, intelligence = 110, chance = 0, agility = 220, initiative = 1320, damage = 300, damage_percent = 300, heals = 300 WHERE monster_id = 780 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 115, intelligence = 115, chance = 0, agility = 230, initiative = 1380, damage = 300, damage_percent = 300, heals = 300 WHERE monster_id = 780 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 120, intelligence = 120, chance = 0, agility = 240, initiative = 1440, damage = 300, damage_percent = 300, heals = 300 WHERE monster_id = 780 AND grade = 5;
-- Fauchalak
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 200, chance = 100, agility = 600, initiative = 900 WHERE monster_id = 783 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 110, intelligence = 210, chance = 110, agility = 610, initiative = 930 WHERE monster_id = 783 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 120, intelligence = 220, chance = 120, agility = 620, initiative = 960 WHERE monster_id = 783 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 130, intelligence = 230, chance = 130, agility = 630, initiative = 990 WHERE monster_id = 783 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 140, intelligence = 240, chance = 140, agility = 640, initiative = 1020 WHERE monster_id = 783 AND grade = 5;
-- Piralak
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 200, chance = 100, agility = 100, initiative = 500, damage = 10, damage_percent = 10 WHERE monster_id = 784 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 210, chance = 110, agility = 110, initiative = 540, damage = 10, damage_percent = 10 WHERE monster_id = 784 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 220, chance = 120, agility = 120, initiative = 580, damage = 10, damage_percent = 10 WHERE monster_id = 784 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 230, chance = 130, agility = 130, initiative = 620, damage = 10, damage_percent = 10 WHERE monster_id = 784 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 240, chance = 140, agility = 140, initiative = 660, damage = 10, damage_percent = 10 WHERE monster_id = 784 AND grade = 5;
-- Koalak Forestier
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 20 WHERE monster_id = 785 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 110, initiative = 440, damage = 20, damage_percent = 20 WHERE monster_id = 785 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 20, damage_percent = 20 WHERE monster_id = 785 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520, damage = 20, damage_percent = 20 WHERE monster_id = 785 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 20, damage_percent = 20 WHERE monster_id = 785 AND grade = 5;
-- Pékeualak
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 200, chance = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 10 WHERE monster_id = 786 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 110, intelligence = 210, chance = 110, agility = 110, initiative = 430, damage = 20, damage_percent = 10 WHERE monster_id = 786 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 120, intelligence = 220, chance = 120, agility = 120, initiative = 460, damage = 20, damage_percent = 10 WHERE monster_id = 786 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 130, intelligence = 230, chance = 130, agility = 130, initiative = 490, damage = 20, damage_percent = 10 WHERE monster_id = 786 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 140, intelligence = 240, chance = 140, agility = 140, initiative = 520, damage = 20, damage_percent = 10 WHERE monster_id = 786 AND grade = 5;
-- Bworkette
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 300, chance = 0, agility = 100, initiative = 500 WHERE monster_id = 792 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 320, chance = 0, agility = 110, initiative = 540 WHERE monster_id = 792 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 340, chance = 0, agility = 120, initiative = 580 WHERE monster_id = 792 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 360, chance = 0, agility = 130, initiative = 620 WHERE monster_id = 792 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 380, chance = 0, agility = 140, initiative = 660 WHERE monster_id = 792 AND grade = 5;
-- Bouftou d'Halouine
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 793 AND grade IN (1, 2, 3, 4, 5);
-- Tofu d'Halouine
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 794 AND grade IN (1, 2, 3, 4, 5);
-- Scarafeuille Noir
UPDATE monster_grades SET strength = 50, intelligence = 0, chance = 0, agility = 50, initiative = 100 WHERE monster_id = 795 AND grade = 1;
UPDATE monster_grades SET strength = 60, intelligence = 0, chance = 0, agility = 60, initiative = 120 WHERE monster_id = 795 AND grade = 2;
UPDATE monster_grades SET strength = 70, intelligence = 0, chance = 0, agility = 70, initiative = 140 WHERE monster_id = 795 AND grade = 3;
UPDATE monster_grades SET strength = 80, intelligence = 0, chance = 0, agility = 80, initiative = 160 WHERE monster_id = 795 AND grade = 4;
UPDATE monster_grades SET strength = 90, intelligence = 0, chance = 0, agility = 90, initiative = 180 WHERE monster_id = 795 AND grade = 5;
-- Tofu Noir
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 150, initiative = 150 WHERE monster_id = 796 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 160, initiative = 160 WHERE monster_id = 796 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 170, initiative = 170 WHERE monster_id = 796 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 180, initiative = 180 WHERE monster_id = 796 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 190, initiative = 190 WHERE monster_id = 796 AND grade = 5;
-- Scarabosse Doré
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 797 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 110, initiative = 440, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 797 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 797 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 797 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 797 AND grade = 5;
-- Scarafeuille Immature
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 20 WHERE monster_id = 798 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET wisdom = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 20 WHERE monster_id = 798 AND grade = 5;
-- Tournesol Affamé
UPDATE monster_grades SET strength = 20, wisdom = 10, intelligence = 10, chance = 50, agility = 50, initiative = 130, damage = 50, damage_percent = 50 WHERE monster_id = 799 AND grade = 1;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 70, agility = 55, initiative = 165, damage = 50, damage_percent = 50 WHERE monster_id = 799 AND grade = 2;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 30, agility = 60, initiative = 205, damage = 50, damage_percent = 50 WHERE monster_id = 799 AND grade = 3;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 40, chance = 110, agility = 65, initiative = 245, damage = 50, damage_percent = 50 WHERE monster_id = 799 AND grade = 4;
UPDATE monster_grades SET strength = 35, wisdom = 35, intelligence = 50, chance = 130, agility = 70, initiative = 285, damage = 50, damage_percent = 50 WHERE monster_id = 799 AND grade = 5;
-- Tofoune
UPDATE monster_grades SET strength = 0, intelligence = 10, chance = 0, agility = 200, initiative = 210 WHERE monster_id = 804 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 20, chance = 0, agility = 200, initiative = 240 WHERE monster_id = 804 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 30, chance = 0, agility = 200, initiative = 270 WHERE monster_id = 804 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 40, chance = 0, agility = 200, initiative = 300 WHERE monster_id = 804 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 50, chance = 0, agility = 200, initiative = 330 WHERE monster_id = 804 AND grade = 5;
-- Tofukaz
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 50, initiative = 50 WHERE monster_id = 806 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 60, initiative = 60 WHERE monster_id = 806 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 70, initiative = 70 WHERE monster_id = 806 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 80, initiative = 80 WHERE monster_id = 806 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 90, initiative = 90 WHERE monster_id = 806 AND grade = 5;
-- Tofu Ventripotent
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 200, initiative = 200 WHERE monster_id = 808 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 220, initiative = 220 WHERE monster_id = 808 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 240, initiative = 240 WHERE monster_id = 808 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 260, initiative = 260 WHERE monster_id = 808 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 280, initiative = 280 WHERE monster_id = 808 AND grade = 5;
-- Corbac Apprivoisé
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0, damage = 50, damage_percent = 50 WHERE monster_id = 818 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET wisdom = 100, agility = 100, initiative = 0, damage = 50, damage_percent = 50 WHERE monster_id = 818 AND grade = 5;
-- Buveur
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 819 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET wisdom = 100, agility = 100, initiative = 0, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 819 AND grade = 5;
-- Renarbo
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0, damage = 60, damage_percent = 60 WHERE monster_id = 820 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET wisdom = 100, agility = 100, initiative = 0, damage = 60, damage_percent = 60 WHERE monster_id = 820 AND grade = 5;
-- Horace le Corbac Apprivoisé
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 300, chance = 300, agility = 15, initiative = 625, damage = 100, damage_percent = 100 WHERE monster_id = 824 AND grade = 1;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 330, chance = 330, agility = 20, initiative = 700, damage = 100, damage_percent = 100 WHERE monster_id = 824 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 360, chance = 360, agility = 25, initiative = 775, damage = 100, damage_percent = 100 WHERE monster_id = 824 AND grade = 3;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 390, chance = 390, agility = 30, initiative = 850, damage = 100, damage_percent = 100 WHERE monster_id = 824 AND grade = 4;
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 420, chance = 420, agility = 35, initiative = 925, damage = 100, damage_percent = 100 WHERE monster_id = 824 AND grade = 5;
-- Minotot
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 827 AND grade = 1;
UPDATE monster_grades SET strength = 450, wisdom = 450, intelligence = 450, chance = 450, agility = 450, initiative = 1800, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 827 AND grade = 2;
UPDATE monster_grades SET strength = 500, wisdom = 500, intelligence = 500, chance = 500, agility = 500, initiative = 2000, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 827 AND grade = 3;
UPDATE monster_grades SET strength = 550, wisdom = 550, intelligence = 550, chance = 550, agility = 550, initiative = 2200, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 827 AND grade = 4;
UPDATE monster_grades SET strength = 600, wisdom = 600, intelligence = 600, chance = 600, agility = 600, initiative = 2400, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 827 AND grade = 5;
-- Serpiplume
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 150, agility = 100, initiative = 450 WHERE monster_id = 829 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 160, agility = 110, initiative = 490 WHERE monster_id = 829 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 170, agility = 120, initiative = 530 WHERE monster_id = 829 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 180, agility = 130, initiative = 570 WHERE monster_id = 829 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 190, agility = 140, initiative = 610 WHERE monster_id = 829 AND grade = 5;
-- Scaratos
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 10, chance = 10, agility = 10, initiative = 40 WHERE monster_id = 830 AND grade = 1;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 80 WHERE monster_id = 830 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 30, agility = 30, initiative = 120 WHERE monster_id = 830 AND grade = 3;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 160 WHERE monster_id = 830 AND grade = 4;
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 50, agility = 50, initiative = 200 WHERE monster_id = 830 AND grade = 5;
-- Mominotor
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 831 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480 WHERE monster_id = 831 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 520 WHERE monster_id = 831 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 560 WHERE monster_id = 831 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 600 WHERE monster_id = 831 AND grade = 5;
-- Déminoboule
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 832 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480 WHERE monster_id = 832 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560 WHERE monster_id = 832 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640 WHERE monster_id = 832 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720 WHERE monster_id = 832 AND grade = 5;
-- Minoskito
UPDATE monster_grades SET strength = 100, intelligence = 0, chance = 0, initiative = 100 WHERE monster_id = 834 AND grade = 1;
UPDATE monster_grades SET strength = 110, intelligence = 0, chance = 0, initiative = 110 WHERE monster_id = 834 AND grade = 2;
UPDATE monster_grades SET strength = 120, intelligence = 0, chance = 0, initiative = 120 WHERE monster_id = 834 AND grade = 3;
UPDATE monster_grades SET strength = 130, intelligence = 0, chance = 0, initiative = 130 WHERE monster_id = 834 AND grade = 4;
UPDATE monster_grades SET strength = 140, intelligence = 0, chance = 0, initiative = 140 WHERE monster_id = 834 AND grade = 5;
-- Mandrine
UPDATE monster_grades SET strength = 200, intelligence = 0, chance = 0, initiative = 200 WHERE monster_id = 835 AND grade = 1;
UPDATE monster_grades SET strength = 220, intelligence = 0, chance = 0, initiative = 220 WHERE monster_id = 835 AND grade = 2;
UPDATE monster_grades SET strength = 240, intelligence = 0, chance = 0, initiative = 240 WHERE monster_id = 835 AND grade = 3;
UPDATE monster_grades SET strength = 260, intelligence = 0, chance = 0, initiative = 260 WHERE monster_id = 835 AND grade = 4;
UPDATE monster_grades SET strength = 280, intelligence = 0, chance = 0, initiative = 280 WHERE monster_id = 835 AND grade = 5;
-- Kraméléhon
UPDATE monster_grades SET strength = 400, wisdom = 50, intelligence = 0, chance = 0, agility = 100, initiative = 500 WHERE monster_id = 836 AND grade = 1;
UPDATE monster_grades SET strength = 450, wisdom = 70, intelligence = 0, chance = 0, agility = 120, initiative = 570 WHERE monster_id = 836 AND grade = 2;
UPDATE monster_grades SET strength = 500, wisdom = 90, intelligence = 0, chance = 0, agility = 140, initiative = 640 WHERE monster_id = 836 AND grade = 3;
UPDATE monster_grades SET strength = 550, wisdom = 110, intelligence = 0, chance = 0, agility = 160, initiative = 710 WHERE monster_id = 836 AND grade = 4;
UPDATE monster_grades SET strength = 600, wisdom = 130, intelligence = 0, chance = 0, agility = 180, initiative = 780 WHERE monster_id = 836 AND grade = 5;
-- Dragoss Noir
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 100, chance = 20, agility = 20, initiative = 160 WHERE monster_id = 848 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 110, chance = 40, agility = 40, initiative = 230 WHERE monster_id = 848 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 120, chance = 60, agility = 60, initiative = 300 WHERE monster_id = 848 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 130, chance = 80, agility = 80, initiative = 370 WHERE monster_id = 848 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, intelligence = 140, agility = 100, initiative = 440 WHERE monster_id = 848 AND grade = 5;
-- Dragoeuf Guerrier
UPDATE monster_grades SET strength = 100, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 160, damage = 15, damage_percent = 15 WHERE monster_id = 853 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 230, damage = 15, damage_percent = 15 WHERE monster_id = 853 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 300, damage = 15, damage_percent = 15 WHERE monster_id = 853 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 370, damage = 15, damage_percent = 15 WHERE monster_id = 853 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 100, agility = 100, initiative = 440, damage = 15, damage_percent = 15 WHERE monster_id = 853 AND grade = 5;
-- Crocabulia
UPDATE monster_grades SET strength = 20, wisdom = 200, initiative = 920, damage = 50, damage_percent = 50 WHERE monster_id = 854 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 250, intelligence = 310, chance = 310, agility = 310, initiative = 970, damage = 50, damage_percent = 50 WHERE monster_id = 854 AND grade = 2;
UPDATE monster_grades SET strength = 60, intelligence = 320, chance = 320, agility = 320, initiative = 1020, damage = 50, damage_percent = 50 WHERE monster_id = 854 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 350, intelligence = 330, chance = 350, agility = 330, initiative = 1090, damage = 50, damage_percent = 50 WHERE monster_id = 854 AND grade = 4;
UPDATE monster_grades SET strength = 100, wisdom = 400, intelligence = 340, chance = 400, agility = 340, initiative = 1180, damage = 50, damage_percent = 50 WHERE monster_id = 854 AND grade = 5;
-- Dragueuse
UPDATE monster_grades SET strength = 20, wisdom = 100, intelligence = 100, chance = 200, agility = 20, initiative = 340 WHERE monster_id = 855 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 110, intelligence = 110, chance = 220, agility = 40, initiative = 410 WHERE monster_id = 855 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 120, intelligence = 120, chance = 240, agility = 60, initiative = 480 WHERE monster_id = 855 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 130, intelligence = 130, chance = 260, agility = 80, initiative = 550 WHERE monster_id = 855 AND grade = 4;
UPDATE monster_grades SET wisdom = 140, intelligence = 140, chance = 280, agility = 100, initiative = 620 WHERE monster_id = 855 AND grade = 5;
-- Dragoss Noir Eveillé
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 100, chance = 20, agility = 20, initiative = 160, damage = 50, damage_percent = 50 WHERE monster_id = 858 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 120, chance = 40, agility = 40, initiative = 240, damage = 50, damage_percent = 50 WHERE monster_id = 858 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 140, chance = 60, agility = 60, initiative = 320, damage = 50, damage_percent = 50 WHERE monster_id = 858 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 160, chance = 80, agility = 80, initiative = 400, damage = 50, damage_percent = 50 WHERE monster_id = 858 AND grade = 4;
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 180, chance = 100, agility = 100, initiative = 480, damage = 50, damage_percent = 50 WHERE monster_id = 858 AND grade = 5;
-- Dragoeuf Volant
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 400, agility = 400, initiative = 840, damage = 10, damage_percent = 10 WHERE monster_id = 862 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 450, agility = 450, initiative = 980, damage = 10, damage_percent = 10 WHERE monster_id = 862 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 500, agility = 500, initiative = 1120, damage = 10, damage_percent = 10 WHERE monster_id = 862 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 550, agility = 550, initiative = 1260, damage = 10, damage_percent = 10 WHERE monster_id = 862 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, chance = 600, agility = 600, initiative = 1400, damage = 10, damage_percent = 10 WHERE monster_id = 862 AND grade = 5;
-- Papa Nowel
UPDATE monster_grades SET strength = 3000, wisdom = 200, intelligence = 0, chance = 0, agility = 200, initiative = 3200 WHERE monster_id = 872 AND grade = 1;
UPDATE monster_grades SET strength = 3100, wisdom = 300, intelligence = 0, chance = 0, agility = 300, initiative = 3600 WHERE monster_id = 872 AND grade = 2;
UPDATE monster_grades SET strength = 3200, wisdom = 400, intelligence = 0, chance = 0, agility = 400, initiative = 4000 WHERE monster_id = 872 AND grade = 3;
UPDATE monster_grades SET strength = 3300, intelligence = 0, chance = 0, initiative = 4800 WHERE monster_id = 872 AND grade = 4;
UPDATE monster_grades SET strength = 3400, wisdom = 600, intelligence = 0, chance = 0, agility = 600, initiative = 5200 WHERE monster_id = 872 AND grade = 5;
-- Bwork
UPDATE monster_grades SET strength = 40, wisdom = 20, intelligence = 0, chance = 20, agility = 20, initiative = 80, damage = 30, damage_percent = 30 WHERE monster_id = 876 AND grade = 1;
UPDATE monster_grades SET strength = 60, wisdom = 30, intelligence = 0, chance = 30, agility = 25, initiative = 115, damage = 30, damage_percent = 30 WHERE monster_id = 876 AND grade = 2;
UPDATE monster_grades SET strength = 80, wisdom = 40, intelligence = 0, chance = 40, agility = 30, initiative = 150, damage = 30, damage_percent = 30 WHERE monster_id = 876 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 50, intelligence = 0, chance = 50, agility = 35, initiative = 165, damage = 30, damage_percent = 30 WHERE monster_id = 876 AND grade = 4;
UPDATE monster_grades SET strength = 80, wisdom = 60, intelligence = 0, chance = 60, agility = 40, initiative = 180, damage = 30, damage_percent = 30 WHERE monster_id = 876 AND grade = 5;
-- Aqualikros l'Impitoyable
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 200, agility = 20, initiative = 260, damage = 60, damage_percent = 60 WHERE monster_id = 877 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 220, agility = 40, initiative = 340, damage = 60, damage_percent = 60 WHERE monster_id = 877 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 240, agility = 60, initiative = 420, damage = 60, damage_percent = 60 WHERE monster_id = 877 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 260, agility = 80, initiative = 500, damage = 60, damage_percent = 60 WHERE monster_id = 877 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, chance = 280, agility = 100, initiative = 580, damage = 60, damage_percent = 60 WHERE monster_id = 877 AND grade = 5;
-- Dragoss Blanc Eveillé
UPDATE monster_grades SET strength = 100, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 160, damage = 50, damage_percent = 50 WHERE monster_id = 878 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 240, damage = 50, damage_percent = 50 WHERE monster_id = 878 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 320, damage = 50, damage_percent = 50 WHERE monster_id = 878 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 400, damage = 50, damage_percent = 50 WHERE monster_id = 878 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 100, agility = 100, initiative = 480, damage = 50, damage_percent = 50 WHERE monster_id = 878 AND grade = 5;
-- Dragoss Doré Eveillé
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 100, initiative = 160, damage = 50, damage_percent = 50 WHERE monster_id = 879 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 120, initiative = 240, damage = 50, damage_percent = 50 WHERE monster_id = 879 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 140, initiative = 320, damage = 50, damage_percent = 50 WHERE monster_id = 879 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 160, initiative = 400, damage = 50, damage_percent = 50 WHERE monster_id = 879 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, agility = 180, initiative = 480, damage = 50, damage_percent = 50 WHERE monster_id = 879 AND grade = 5;
-- Dragoss de Saphir
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 100, agility = 20, initiative = 160 WHERE monster_id = 884 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 110, agility = 40, initiative = 230 WHERE monster_id = 884 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 120, agility = 60, initiative = 300 WHERE monster_id = 884 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 130, agility = 80, initiative = 370 WHERE monster_id = 884 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, chance = 140, agility = 100, initiative = 440 WHERE monster_id = 884 AND grade = 5;
-- Dragoss Blanc
UPDATE monster_grades SET strength = 100, wisdom = 20, intelligence = 20, chance = 100, agility = 20, initiative = 240 WHERE monster_id = 885 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 40, intelligence = 40, chance = 110, agility = 40, initiative = 300 WHERE monster_id = 885 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 60, intelligence = 60, chance = 120, agility = 60, initiative = 360 WHERE monster_id = 885 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 80, intelligence = 80, chance = 130, agility = 80, initiative = 420 WHERE monster_id = 885 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 100, chance = 140, agility = 100, initiative = 480 WHERE monster_id = 885 AND grade = 5;
-- Dragoss Doré
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 100, initiative = 160 WHERE monster_id = 886 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 110, initiative = 230 WHERE monster_id = 886 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 120, initiative = 300 WHERE monster_id = 886 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 130, initiative = 370 WHERE monster_id = 886 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, agility = 140, initiative = 440 WHERE monster_id = 886 AND grade = 5;
-- Ignerkocropos l'Affamé
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 200, chance = 20, agility = 20, initiative = 260, damage = 60, damage_percent = 60 WHERE monster_id = 902 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 220, chance = 40, agility = 40, initiative = 340, damage = 60, damage_percent = 60 WHERE monster_id = 902 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 240, chance = 60, agility = 60, initiative = 420, damage = 60, damage_percent = 60 WHERE monster_id = 902 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 260, chance = 80, agility = 80, initiative = 500, damage = 60, damage_percent = 60 WHERE monster_id = 902 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, intelligence = 280, agility = 100, initiative = 580, damage = 60, damage_percent = 60 WHERE monster_id = 902 AND grade = 5;
-- Terraburkal le Perfide
UPDATE monster_grades SET strength = 200, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 260, damage = 60, damage_percent = 60 WHERE monster_id = 903 AND grade = 1;
UPDATE monster_grades SET strength = 220, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 340, damage = 60, damage_percent = 60 WHERE monster_id = 903 AND grade = 2;
UPDATE monster_grades SET strength = 240, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 420, damage = 60, damage_percent = 60 WHERE monster_id = 903 AND grade = 3;
UPDATE monster_grades SET strength = 260, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 500, damage = 60, damage_percent = 60 WHERE monster_id = 903 AND grade = 4;
UPDATE monster_grades SET strength = 280, wisdom = 100, agility = 100, initiative = 580, damage = 60, damage_percent = 60 WHERE monster_id = 903 AND grade = 5;
-- Dragoss de Saphir Eveillé
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 100, agility = 20, initiative = 160, damage = 50, damage_percent = 50 WHERE monster_id = 905 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 120, agility = 40, initiative = 240, damage = 50, damage_percent = 50 WHERE monster_id = 905 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 140, agility = 60, initiative = 320, damage = 50, damage_percent = 50 WHERE monster_id = 905 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 160, agility = 80, initiative = 400, damage = 50, damage_percent = 50 WHERE monster_id = 905 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, chance = 180, agility = 100, initiative = 480, damage = 50, damage_percent = 50 WHERE monster_id = 905 AND grade = 5;
-- Araknotron
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 150, initiative = 150 WHERE monster_id = 917 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 170, initiative = 170 WHERE monster_id = 917 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 190, initiative = 190 WHERE monster_id = 917 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 210, initiative = 210 WHERE monster_id = 917 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 230, initiative = 230 WHERE monster_id = 917 AND grade = 5;
-- Pichon Orange
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 20, damage_percent = 20 WHERE monster_id = 920 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 50, chance = 0, initiative = 50, damage = 20, damage_percent = 20 WHERE monster_id = 920 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 100, chance = 0, initiative = 100, damage = 20, damage_percent = 20 WHERE monster_id = 920 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 150, chance = 0, initiative = 150, damage = 20, damage_percent = 20 WHERE monster_id = 920 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 200, chance = 0, initiative = 200, damage = 20, damage_percent = 20 WHERE monster_id = 920 AND grade = 5;
-- Pichon Bleu
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 20, damage_percent = 20 WHERE monster_id = 921 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 50, initiative = 50, damage = 20, damage_percent = 20 WHERE monster_id = 921 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 100, initiative = 100, damage = 20, damage_percent = 20 WHERE monster_id = 921 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 150, initiative = 150, damage = 20, damage_percent = 20 WHERE monster_id = 921 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 200, initiative = 200, damage = 20, damage_percent = 20 WHERE monster_id = 921 AND grade = 5;
-- Pichon Blanc
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 20, damage_percent = 20 WHERE monster_id = 922 AND grade = 1;
UPDATE monster_grades SET strength = 50, intelligence = 0, chance = 0, initiative = 50, damage = 20, damage_percent = 20 WHERE monster_id = 922 AND grade = 2;
UPDATE monster_grades SET strength = 100, intelligence = 0, chance = 0, initiative = 100, damage = 20, damage_percent = 20 WHERE monster_id = 922 AND grade = 3;
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, initiative = 150, damage = 20, damage_percent = 20 WHERE monster_id = 922 AND grade = 4;
UPDATE monster_grades SET strength = 200, intelligence = 0, chance = 0, initiative = 200, damage = 20, damage_percent = 20 WHERE monster_id = 922 AND grade = 5;
-- Pichon Vert
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 20, damage_percent = 20 WHERE monster_id = 923 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 50, initiative = 50, damage = 20, damage_percent = 20 WHERE monster_id = 923 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100, damage = 20, damage_percent = 20 WHERE monster_id = 923 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 150, initiative = 150, damage = 20, damage_percent = 20 WHERE monster_id = 923 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 200, initiative = 200, damage = 20, damage_percent = 20 WHERE monster_id = 923 AND grade = 5;
-- Pichon Kloune
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 50 WHERE monster_id = 924 AND grade = 1;
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 50, agility = 50, initiative = 200, damage = 50 WHERE monster_id = 924 AND grade = 2;
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 50 WHERE monster_id = 924 AND grade = 3;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600, damage = 50 WHERE monster_id = 924 AND grade = 4;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 50 WHERE monster_id = 924 AND grade = 5;
-- Raul Mops
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 0, chance = 100, agility = 100, initiative = 200, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 926 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 0, chance = 150, agility = 150, initiative = 300, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 926 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 150, intelligence = 0, chance = 200, agility = 200, initiative = 400, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 926 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 0, chance = 250, agility = 250, initiative = 500, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 926 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 0, chance = 300, agility = 300, initiative = 600, damage = 50, damage_percent = 50, heals = 50 WHERE monster_id = 926 AND grade = 5;
-- Etoile de la Mer d'Asse
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 30, damage_percent = 30 WHERE monster_id = 927 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 50, initiative = 50, damage = 30, damage_percent = 30 WHERE monster_id = 927 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 100, initiative = 100, damage = 30, damage_percent = 30 WHERE monster_id = 927 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 150, initiative = 150, damage = 30, damage_percent = 30 WHERE monster_id = 927 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 200, initiative = 200, damage = 30, damage_percent = 30 WHERE monster_id = 927 AND grade = 5;
-- Mob l'Eponge
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 50, heals = 50 WHERE monster_id = 928 AND grade IN (1, 2, 3, 4, 5);
-- Fantôme Apero
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 650, chance = 0, agility = 100, initiative = 750, damage = 20, damage_percent = 20 WHERE monster_id = 932 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 150, intelligence = 700, chance = 0, agility = 120, initiative = 820, damage = 20, damage_percent = 20 WHERE monster_id = 932 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 750, chance = 0, agility = 140, initiative = 890, damage = 20, damage_percent = 20 WHERE monster_id = 932 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 800, chance = 0, agility = 160, initiative = 960, damage = 20, damage_percent = 20 WHERE monster_id = 932 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 300, intelligence = 850, chance = 0, agility = 180, initiative = 1030, damage = 20, damage_percent = 20 WHERE monster_id = 932 AND grade = 5;
-- Rat de Marais
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 935 AND grade = 1;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520 WHERE monster_id = 935 AND grade = 2;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640 WHERE monster_id = 935 AND grade = 3;
UPDATE monster_grades SET strength = 190, wisdom = 190, intelligence = 190, chance = 190, agility = 190, initiative = 760 WHERE monster_id = 935 AND grade = 4;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880 WHERE monster_id = 935 AND grade = 5;
-- Rat Batteur
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 200, initiative = 500 WHERE monster_id = 936 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 230, initiative = 590 WHERE monster_id = 936 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 260, initiative = 680 WHERE monster_id = 936 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 290, initiative = 750 WHERE monster_id = 936 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 320, initiative = 860 WHERE monster_id = 936 AND grade = 5;
-- Rat Klure
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 937 AND grade = 1;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520 WHERE monster_id = 937 AND grade = 2;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640 WHERE monster_id = 937 AND grade = 3;
UPDATE monster_grades SET strength = 190, wisdom = 190, intelligence = 190, chance = 190, agility = 190, initiative = 760 WHERE monster_id = 937 AND grade = 4;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880 WHERE monster_id = 937 AND grade = 5;
-- Rat Basher
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 938 AND grade = 1;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520 WHERE monster_id = 938 AND grade = 2;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640 WHERE monster_id = 938 AND grade = 3;
UPDATE monster_grades SET strength = 190, wisdom = 190, intelligence = 190, chance = 190, agility = 190, initiative = 760 WHERE monster_id = 938 AND grade = 4;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880 WHERE monster_id = 938 AND grade = 5;
-- Rat Noir
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 939 AND grade = 1;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880 WHERE monster_id = 939 AND grade = 2;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960 WHERE monster_id = 939 AND grade = 3;
UPDATE monster_grades SET strength = 260, wisdom = 260, intelligence = 260, chance = 260, agility = 260, initiative = 1040 WHERE monster_id = 939 AND grade = 4;
UPDATE monster_grades SET strength = 280, wisdom = 280, intelligence = 280, chance = 280, agility = 280, initiative = 1120 WHERE monster_id = 939 AND grade = 5;
-- Rat Blanc
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 940 AND grade = 1;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520 WHERE monster_id = 940 AND grade = 2;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640 WHERE monster_id = 940 AND grade = 3;
UPDATE monster_grades SET strength = 190, wisdom = 190, intelligence = 190, chance = 190, agility = 190, initiative = 760 WHERE monster_id = 940 AND grade = 4;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880 WHERE monster_id = 940 AND grade = 5;
-- Rat Bajoie
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 941 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480 WHERE monster_id = 941 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560 WHERE monster_id = 941 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640 WHERE monster_id = 941 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720 WHERE monster_id = 941 AND grade = 5;
-- Rat Croc
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 942 AND grade = 1;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520 WHERE monster_id = 942 AND grade = 2;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640 WHERE monster_id = 942 AND grade = 3;
UPDATE monster_grades SET strength = 190, wisdom = 190, intelligence = 190, chance = 190, agility = 190, initiative = 760 WHERE monster_id = 942 AND grade = 4;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880 WHERE monster_id = 942 AND grade = 5;
-- Sphincter Cell
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 800, initiative = 1100 WHERE monster_id = 943 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 850, initiative = 1180 WHERE monster_id = 943 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 900, initiative = 1260 WHERE monster_id = 943 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 950, initiative = 1340 WHERE monster_id = 943 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 1000, initiative = 1420 WHERE monster_id = 943 AND grade = 5;
-- Moumoule
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 1000, agility = 1000, initiative = 2000 WHERE monster_id = 954 AND grade IN (1, 2, 3, 4, 5);
-- Petit Tofu
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 20, initiative = 20, damage = 1 WHERE monster_id = 970 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 22, initiative = 22, damage = 1 WHERE monster_id = 970 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 24, initiative = 24, damage = 1 WHERE monster_id = 970 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 26, initiative = 26, damage = 1 WHERE monster_id = 970 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 28, initiative = 28, damage = 1 WHERE monster_id = 970 AND grade = 5;
-- Petit Bouftou
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 10, initiative = 10 WHERE monster_id = 971 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 11, initiative = 11 WHERE monster_id = 971 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 12, initiative = 12 WHERE monster_id = 971 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 13, initiative = 13 WHERE monster_id = 971 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 14, initiative = 14 WHERE monster_id = 971 AND grade = 5;
-- Jeune Boufton Blanc
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 15, initiative = 15 WHERE monster_id = 972 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 20, initiative = 20 WHERE monster_id = 972 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 25, initiative = 25 WHERE monster_id = 972 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 30, initiative = 30 WHERE monster_id = 972 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 35, initiative = 35 WHERE monster_id = 972 AND grade = 5;
-- Jeune Boufton Noir
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 15, initiative = 15 WHERE monster_id = 973 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 20, initiative = 20 WHERE monster_id = 973 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 25, initiative = 25 WHERE monster_id = 973 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 30, initiative = 30 WHERE monster_id = 973 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 35, initiative = 35 WHERE monster_id = 973 AND grade = 5;
-- Moskito Peureux
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 974 AND grade IN (1, 2, 3, 4, 5);
-- Larve Bleue Immature
UPDATE monster_grades SET strength = 10, intelligence = 0, chance = 0, initiative = 10 WHERE monster_id = 975 AND grade IN (1, 2, 3, 4, 5);
-- Larve Orange Immature
UPDATE monster_grades SET strength = 10, intelligence = 10, chance = 0, initiative = 20 WHERE monster_id = 976 AND grade = 1;
UPDATE monster_grades SET strength = 20, intelligence = 20, chance = 0, initiative = 40 WHERE monster_id = 976 AND grade = 2;
UPDATE monster_grades SET strength = 30, intelligence = 30, chance = 0, initiative = 60 WHERE monster_id = 976 AND grade = 3;
UPDATE monster_grades SET strength = 40, intelligence = 40, chance = 0, initiative = 80 WHERE monster_id = 976 AND grade = 4;
UPDATE monster_grades SET strength = 50, intelligence = 50, chance = 0, initiative = 100 WHERE monster_id = 976 AND grade = 5;
-- Larve Verte Immature
UPDATE monster_grades SET strength = 5, intelligence = 0, chance = 30, initiative = 35 WHERE monster_id = 977 AND grade = 1;
UPDATE monster_grades SET strength = 10, intelligence = 0, chance = 30, initiative = 40 WHERE monster_id = 977 AND grade = 2;
UPDATE monster_grades SET strength = 15, intelligence = 0, chance = 30, initiative = 45 WHERE monster_id = 977 AND grade = 3;
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 30, initiative = 50 WHERE monster_id = 977 AND grade = 4;
UPDATE monster_grades SET strength = 25, intelligence = 0, chance = 30, initiative = 55 WHERE monster_id = 977 AND grade = 5;
-- Champ Champ Vulnérable
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 10, initiative = 10 WHERE monster_id = 978 AND grade IN (1, 2, 3, 4, 5);
-- Pissenlit Diabolique Apeuré
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 2, damage_percent = 10 WHERE monster_id = 979 AND grade IN (1, 2, 3, 4, 5);
-- Rose Démoniaque Fragile
UPDATE monster_grades SET strength = 0, intelligence = 10, chance = 0, initiative = 10, damage = 2, damage_percent = 10 WHERE monster_id = 980 AND grade IN (1, 2, 3, 4, 5);
-- Petit Tournesol Sauvage
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 2, damage_percent = 10 WHERE monster_id = 981 AND grade IN (1, 2, 3, 4, 5);
-- Arakne Immature
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage_percent = 10 WHERE monster_id = 982 AND grade IN (1, 2, 3, 4, 5);
-- Jeune Sanglier
UPDATE monster_grades SET strength = 100, wisdom = 5, intelligence = 0, chance = 0, agility = 40, initiative = 140, damage = 3, damage_percent = 10 WHERE monster_id = 983 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 10, intelligence = 0, chance = 0, agility = 45, initiative = 155, damage = 3, damage_percent = 10 WHERE monster_id = 983 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 15, intelligence = 0, chance = 0, agility = 50, initiative = 170, damage = 3, damage_percent = 10 WHERE monster_id = 983 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 20, intelligence = 0, chance = 0, agility = 55, initiative = 185, damage = 3, damage_percent = 10 WHERE monster_id = 983 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 25, intelligence = 0, chance = 0, agility = 60, initiative = 200, damage = 3, damage_percent = 10 WHERE monster_id = 983 AND grade = 5;
-- Petit Chef de Guerre Bouftou
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 0, chance = 0, agility = 25, initiative = 35, damage = 5, damage_percent = 10 WHERE monster_id = 984 AND grade = 1;
UPDATE monster_grades SET strength = 15, wisdom = 15, intelligence = 0, chance = 0, agility = 30, initiative = 45, damage = 5, damage_percent = 10 WHERE monster_id = 984 AND grade = 2;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 0, chance = 0, agility = 35, initiative = 55, damage = 5, damage_percent = 10 WHERE monster_id = 984 AND grade = 3;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 0, chance = 0, agility = 40, initiative = 65, damage = 5, damage_percent = 10 WHERE monster_id = 984 AND grade = 4;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 0, chance = 0, agility = 45, initiative = 75, damage = 5, damage_percent = 10 WHERE monster_id = 984 AND grade = 5;
-- Abraknyde Sombre Irascible
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 50, damage_percent = 50 WHERE monster_id = 991 AND grade IN (1, 2, 3, 4, 5);
-- Abrakne Sombre Irascible
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 50, damage_percent = 50 WHERE monster_id = 992 AND grade IN (1, 2, 3, 4, 5);
-- Chafer Prépubère
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage_percent = 10 WHERE monster_id = 996 AND grade IN (1, 2, 3, 4, 5);
-- Crabe Imprudent
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage_percent = 20 WHERE monster_id = 998 AND grade IN (1, 2, 3, 4, 5);
-- Epouvantail d'Incarnam
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 999 AND grade IN (1, 2, 3, 4, 5);
-- Milimilou
UPDATE monster_grades SET strength = 20, wisdom = 10, intelligence = 10, chance = 12, agility = 50, initiative = 92, damage = 5, damage_percent = 30 WHERE monster_id = 1001 AND grade IN (1, 2, 3, 4, 5);
-- Epouvantail d'entraînement
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 1003 AND grade IN (1, 2, 3, 4, 5);
-- Bitouf des Plaines
UPDATE monster_grades SET strength = 300, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 600, damage = 20, damage_percent = 20 WHERE monster_id = 1019 AND grade = 1;
UPDATE monster_grades SET strength = 400, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 850, damage = 20, damage_percent = 20 WHERE monster_id = 1019 AND grade = 2;
UPDATE monster_grades SET strength = 500, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 1100, damage = 20, damage_percent = 20 WHERE monster_id = 1019 AND grade = 3;
UPDATE monster_grades SET strength = 600, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1350, damage = 20, damage_percent = 20 WHERE monster_id = 1019 AND grade = 4;
UPDATE monster_grades SET strength = 700, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1600, damage = 20, damage_percent = 20 WHERE monster_id = 1019 AND grade = 5;
-- Bitouf Aérien
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 50, damage_percent = 50 WHERE monster_id = 1020 AND grade = 1;
UPDATE monster_grades SET strength = 230, wisdom = 230, intelligence = 230, chance = 230, agility = 230, initiative = 920, damage = 50, damage_percent = 50 WHERE monster_id = 1020 AND grade = 2;
UPDATE monster_grades SET strength = 260, wisdom = 260, intelligence = 260, chance = 260, agility = 260, initiative = 1040, damage = 50, damage_percent = 50 WHERE monster_id = 1020 AND grade = 3;
UPDATE monster_grades SET strength = 290, wisdom = 290, intelligence = 290, chance = 290, agility = 290, initiative = 1160, damage = 50, damage_percent = 50 WHERE monster_id = 1020 AND grade = 4;
UPDATE monster_grades SET strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, initiative = 1280, damage = 50, damage_percent = 50 WHERE monster_id = 1020 AND grade = 5;
-- Corailleur
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 30, damage_percent = 30, heals = 20 WHERE monster_id = 1022 AND grade = 1;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880, damage = 30, damage_percent = 30, heals = 20 WHERE monster_id = 1022 AND grade = 2;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960, damage = 30, damage_percent = 30, heals = 20 WHERE monster_id = 1022 AND grade = 3;
UPDATE monster_grades SET strength = 260, wisdom = 260, intelligence = 260, chance = 260, agility = 260, initiative = 1040, damage = 30, damage_percent = 30, heals = 20 WHERE monster_id = 1022 AND grade = 4;
UPDATE monster_grades SET strength = 280, wisdom = 280, intelligence = 280, chance = 280, agility = 280, initiative = 1120, damage = 30, damage_percent = 30, heals = 20 WHERE monster_id = 1022 AND grade = 5;
-- Craqueleur Poli
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 30, damage_percent = 30 WHERE monster_id = 1025 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600, damage = 30, damage_percent = 30 WHERE monster_id = 1025 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 30, damage_percent = 30 WHERE monster_id = 1025 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000, damage = 30, damage_percent = 30 WHERE monster_id = 1025 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 30, damage_percent = 30 WHERE monster_id = 1025 AND grade = 5;
-- Craqueboule Poli
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 10, damage_percent = 10 WHERE monster_id = 1026 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 110, initiative = 440, damage = 10, damage_percent = 10 WHERE monster_id = 1026 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 10, damage_percent = 10 WHERE monster_id = 1026 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520, damage = 10, damage_percent = 10 WHERE monster_id = 1026 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 10, damage_percent = 10 WHERE monster_id = 1026 AND grade = 5;
-- Corailleur Magistral
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 1027 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 110, initiative = 440, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 1027 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 1027 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 1027 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 1027 AND grade = 5;
-- Floribonde
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 30, damage_percent = 30 WHERE monster_id = 1029 AND grade = 1;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520, damage = 30, damage_percent = 30 WHERE monster_id = 1029 AND grade = 2;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640, damage = 30, damage_percent = 30 WHERE monster_id = 1029 AND grade = 3;
UPDATE monster_grades SET strength = 190, wisdom = 190, intelligence = 190, chance = 190, agility = 190, initiative = 760, damage = 30, damage_percent = 30 WHERE monster_id = 1029 AND grade = 4;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880, damage = 30, damage_percent = 30 WHERE monster_id = 1029 AND grade = 5;
-- Bitouf Sombre
UPDATE monster_grades SET strength = 300, wisdom = 100, intelligence = 100, chance = 100, agility = 200, initiative = 700, damage = 50, damage_percent = 50 WHERE monster_id = 1041 AND grade = 1;
UPDATE monster_grades SET strength = 400, wisdom = 150, intelligence = 150, chance = 150, agility = 300, initiative = 1000, damage = 50, damage_percent = 50 WHERE monster_id = 1041 AND grade = 2;
UPDATE monster_grades SET strength = 500, wisdom = 200, intelligence = 200, chance = 200, agility = 400, initiative = 1300, damage = 50, damage_percent = 50 WHERE monster_id = 1041 AND grade = 3;
UPDATE monster_grades SET strength = 600, wisdom = 250, intelligence = 250, chance = 250, agility = 500, initiative = 1600, damage = 50, damage_percent = 50 WHERE monster_id = 1041 AND grade = 4;
UPDATE monster_grades SET strength = 700, wisdom = 300, intelligence = 300, chance = 300, agility = 600, initiative = 1900, damage = 50, damage_percent = 50 WHERE monster_id = 1041 AND grade = 5;
-- Poolay
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 400, initiative = 700, damage = 30, damage_percent = 30 WHERE monster_id = 1043 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 450, initiative = 780, damage = 30, damage_percent = 30 WHERE monster_id = 1043 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 500, initiative = 860, damage = 30, damage_percent = 30 WHERE monster_id = 1043 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 550, initiative = 940, damage = 30, damage_percent = 30 WHERE monster_id = 1043 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 600, initiative = 1020, damage = 30, damage_percent = 30 WHERE monster_id = 1043 AND grade = 5;
-- Kaskargo
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 200, initiative = 500, damage = 50, damage_percent = 50 WHERE monster_id = 1044 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 300, initiative = 750, damage = 50, damage_percent = 50 WHERE monster_id = 1044 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 400, initiative = 1000, damage = 50, damage_percent = 50 WHERE monster_id = 1044 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 500, initiative = 1250, damage = 50, damage_percent = 50 WHERE monster_id = 1044 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 600, initiative = 1500, damage = 50, damage_percent = 50 WHERE monster_id = 1044 AND grade = 5;
-- Kimbo
UPDATE monster_grades SET strength = 600, wisdom = 600, intelligence = 600, chance = 650, agility = 650, initiative = 2500 WHERE monster_id = 1045 AND grade = 1;
UPDATE monster_grades SET strength = 650, wisdom = 650, intelligence = 650, chance = 700, agility = 700, initiative = 2700 WHERE monster_id = 1045 AND grade = 2;
UPDATE monster_grades SET strength = 700, wisdom = 700, intelligence = 700, chance = 750, agility = 750, initiative = 2900 WHERE monster_id = 1045 AND grade = 3;
UPDATE monster_grades SET strength = 750, wisdom = 750, intelligence = 750, chance = 800, agility = 800, initiative = 3100 WHERE monster_id = 1045 AND grade = 4;
UPDATE monster_grades SET strength = 800, wisdom = 800, intelligence = 800, chance = 850, agility = 850, initiative = 3300 WHERE monster_id = 1045 AND grade = 5;
-- Meupette
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 200, agility = 100, initiative = 500, damage = 20, damage_percent = 20 WHERE monster_id = 1046 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 230, agility = 110, initiative = 560, damage = 20, damage_percent = 20 WHERE monster_id = 1046 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 260, agility = 120, initiative = 620, damage = 20, damage_percent = 20 WHERE monster_id = 1046 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 290, agility = 130, initiative = 680, damage = 20, damage_percent = 20 WHERE monster_id = 1046 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 320, agility = 140, initiative = 740, damage = 20, damage_percent = 20 WHERE monster_id = 1046 AND grade = 5;
-- Abrakleur Clair
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 30, damage_percent = 30 WHERE monster_id = 1047 AND grade = 1;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400, damage = 30, damage_percent = 30 WHERE monster_id = 1047 AND grade = 2;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600, damage = 30, damage_percent = 30 WHERE monster_id = 1047 AND grade = 3;
UPDATE monster_grades SET strength = 450, wisdom = 450, intelligence = 450, chance = 450, agility = 450, initiative = 1800, damage = 30, damage_percent = 30 WHERE monster_id = 1047 AND grade = 4;
UPDATE monster_grades SET strength = 500, wisdom = 500, intelligence = 500, chance = 500, agility = 500, initiative = 2000, damage = 30, damage_percent = 30 WHERE monster_id = 1047 AND grade = 5;
-- Sparo
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 20 WHERE monster_id = 1048 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600, damage = 20, damage_percent = 20 WHERE monster_id = 1048 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 20, damage_percent = 20 WHERE monster_id = 1048 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000, damage = 20, damage_percent = 20 WHERE monster_id = 1048 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 20, damage_percent = 20 WHERE monster_id = 1048 AND grade = 5;
-- Barbroussa
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 20 WHERE monster_id = 1049 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600, damage = 20, damage_percent = 20 WHERE monster_id = 1049 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 20, damage_percent = 20 WHERE monster_id = 1049 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000, damage = 20, damage_percent = 20 WHERE monster_id = 1049 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 20, damage_percent = 20 WHERE monster_id = 1049 AND grade = 5;
-- Le Flib
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 50, damage_percent = 50 WHERE monster_id = 1050 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 110, initiative = 440, damage = 50, damage_percent = 50 WHERE monster_id = 1050 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 50, damage_percent = 50 WHERE monster_id = 1050 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520, damage = 50, damage_percent = 50 WHERE monster_id = 1050 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 50, damage_percent = 50 WHERE monster_id = 1050 AND grade = 5;
-- Gourlo le Terrible
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 1051 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 110, initiative = 440 WHERE monster_id = 1051 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480 WHERE monster_id = 1051 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520 WHERE monster_id = 1051 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560 WHERE monster_id = 1051 AND grade = 5;
-- Maître Zoth
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600, damage = 50, damage_percent = 50 WHERE monster_id = 1052 AND grade = 1;
UPDATE monster_grades SET strength = 450, wisdom = 450, intelligence = 450, chance = 450, agility = 450, initiative = 1800, damage = 50, damage_percent = 50 WHERE monster_id = 1052 AND grade = 2;
UPDATE monster_grades SET strength = 500, wisdom = 500, intelligence = 500, chance = 500, agility = 500, initiative = 2000, damage = 50, damage_percent = 50 WHERE monster_id = 1052 AND grade = 3;
UPDATE monster_grades SET strength = 550, wisdom = 550, intelligence = 550, chance = 550, agility = 550, initiative = 2200, damage = 50, damage_percent = 50 WHERE monster_id = 1052 AND grade = 4;
UPDATE monster_grades SET strength = 600, wisdom = 600, intelligence = 600, chance = 600, agility = 600, initiative = 2400, damage = 50, damage_percent = 50 WHERE monster_id = 1052 AND grade = 5;
-- Gamine Zoth
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 50, damage_percent = 50 WHERE monster_id = 1053 AND grade = 1;
UPDATE monster_grades SET strength = 330, wisdom = 330, intelligence = 330, chance = 330, agility = 330, initiative = 1320, damage = 50, damage_percent = 50 WHERE monster_id = 1053 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 1440, damage = 50, damage_percent = 50 WHERE monster_id = 1053 AND grade = 3;
UPDATE monster_grades SET strength = 390, wisdom = 390, intelligence = 390, chance = 390, agility = 390, initiative = 1560, damage = 50, damage_percent = 50 WHERE monster_id = 1053 AND grade = 4;
UPDATE monster_grades SET strength = 420, wisdom = 420, intelligence = 420, chance = 420, agility = 420, initiative = 1680, damage = 50, damage_percent = 50 WHERE monster_id = 1053 AND grade = 5;
-- Guerrier Zoth
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 50, damage_percent = 50 WHERE monster_id = 1054 AND grade = 1;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400, damage = 50, damage_percent = 50 WHERE monster_id = 1054 AND grade = 2;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600, damage = 50, damage_percent = 50 WHERE monster_id = 1054 AND grade = 3;
UPDATE monster_grades SET strength = 450, wisdom = 450, intelligence = 450, chance = 450, agility = 450, initiative = 1800, damage = 50, damage_percent = 50 WHERE monster_id = 1054 AND grade = 4;
UPDATE monster_grades SET strength = 500, wisdom = 500, intelligence = 500, chance = 500, agility = 500, initiative = 2000, damage = 50, damage_percent = 50 WHERE monster_id = 1054 AND grade = 5;
-- Disciple Zoth
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 50, damage_percent = 50 WHERE monster_id = 1055 AND grade = 1;
UPDATE monster_grades SET strength = 330, wisdom = 330, intelligence = 330, chance = 330, agility = 330, initiative = 1320, damage = 50, damage_percent = 50 WHERE monster_id = 1055 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 1440, damage = 50, damage_percent = 50 WHERE monster_id = 1055 AND grade = 3;
UPDATE monster_grades SET strength = 390, wisdom = 390, intelligence = 390, chance = 390, agility = 390, initiative = 1560, damage = 50, damage_percent = 50 WHERE monster_id = 1055 AND grade = 4;
UPDATE monster_grades SET strength = 420, wisdom = 420, intelligence = 420, chance = 420, agility = 420, initiative = 1680, damage = 50, damage_percent = 50 WHERE monster_id = 1055 AND grade = 5;
-- Sergent Zoth
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 2400, damage = 50, damage_percent = 50 WHERE monster_id = 1056 AND grade = 1;
UPDATE monster_grades SET strength = 330, wisdom = 330, intelligence = 330, chance = 330, agility = 330, initiative = 2600, damage = 50, damage_percent = 50 WHERE monster_id = 1056 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 2800, damage = 50, damage_percent = 50 WHERE monster_id = 1056 AND grade = 3;
UPDATE monster_grades SET strength = 390, wisdom = 390, intelligence = 390, chance = 390, agility = 390, initiative = 3000, damage = 50, damage_percent = 50 WHERE monster_id = 1056 AND grade = 4;
UPDATE monster_grades SET strength = 420, wisdom = 420, intelligence = 420, chance = 420, agility = 420, initiative = 3200, damage = 50, damage_percent = 50 WHERE monster_id = 1056 AND grade = 5;
-- Roissingue
UPDATE monster_grades SET strength = 600, wisdom = 600, intelligence = 600, chance = 600, agility = 600, initiative = 900, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1057 AND grade = 1;
UPDATE monster_grades SET strength = 650, wisdom = 650, intelligence = 650, chance = 650, agility = 650, initiative = 1100, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1057 AND grade = 2;
UPDATE monster_grades SET strength = 700, wisdom = 700, intelligence = 700, chance = 700, agility = 700, initiative = 1300, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1057 AND grade = 3;
UPDATE monster_grades SET strength = 750, wisdom = 750, intelligence = 750, chance = 750, agility = 750, initiative = 1500, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1057 AND grade = 4;
UPDATE monster_grades SET strength = 800, wisdom = 800, intelligence = 800, chance = 800, agility = 800, initiative = 1700, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1057 AND grade = 5;
-- Tourbassingue
UPDATE monster_grades SET agility = 300, initiative = 1200, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1058 AND grade = 1;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 350, initiative = 1320, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1058 AND grade = 2;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 400, initiative = 1440, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1058 AND grade = 3;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 450, initiative = 1560, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1058 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 500, initiative = 1680, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1058 AND grade = 5;
-- Bourbassingue
UPDATE monster_grades SET agility = 600, initiative = 400, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1059 AND grade = 1;
UPDATE monster_grades SET strength = 230, wisdom = 230, intelligence = 230, chance = 230, agility = 630, initiative = 480, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1059 AND grade = 2;
UPDATE monster_grades SET strength = 260, wisdom = 260, intelligence = 260, chance = 260, agility = 660, initiative = 560, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1059 AND grade = 3;
UPDATE monster_grades SET strength = 290, wisdom = 290, intelligence = 290, chance = 290, agility = 690, initiative = 640, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1059 AND grade = 4;
UPDATE monster_grades SET strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 720, initiative = 720, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1059 AND grade = 5;
-- Crustorail Kouraçao
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 15, damage_percent = 15 WHERE monster_id = 1060 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 15, damage_percent = 15 WHERE monster_id = 1060 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 15, damage_percent = 15 WHERE monster_id = 1060 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640, damage = 15, damage_percent = 15 WHERE monster_id = 1060 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720, damage = 15, damage_percent = 15 WHERE monster_id = 1060 AND grade = 5;
-- Crustorail Malibout
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 15, damage_percent = 15 WHERE monster_id = 1061 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 15, damage_percent = 15 WHERE monster_id = 1061 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 15, damage_percent = 15 WHERE monster_id = 1061 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640, damage = 15, damage_percent = 15 WHERE monster_id = 1061 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720, damage = 15, damage_percent = 15 WHERE monster_id = 1061 AND grade = 5;
-- Crustorail Passaoh
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 15, damage_percent = 15 WHERE monster_id = 1062 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 15, damage_percent = 15 WHERE monster_id = 1062 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 15, damage_percent = 15 WHERE monster_id = 1062 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640, damage = 15, damage_percent = 15 WHERE monster_id = 1062 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720, damage = 15, damage_percent = 15 WHERE monster_id = 1062 AND grade = 5;
-- Crustorail Morito
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 15, damage_percent = 15 WHERE monster_id = 1063 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 600, damage = 15, damage_percent = 15 WHERE monster_id = 1063 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 800, damage = 15, damage_percent = 15 WHERE monster_id = 1063 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 1000, damage = 15, damage_percent = 15 WHERE monster_id = 1063 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 1200, damage = 15, damage_percent = 15 WHERE monster_id = 1063 AND grade = 5;
-- Palmifleur Kouraçao
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 20 WHERE monster_id = 1064 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600, damage = 20, damage_percent = 20 WHERE monster_id = 1064 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 20, damage_percent = 20 WHERE monster_id = 1064 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000, damage = 20, damage_percent = 20 WHERE monster_id = 1064 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 20, damage_percent = 20 WHERE monster_id = 1064 AND grade = 5;
-- Palmifleur Malibout
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 20 WHERE monster_id = 1065 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600, damage = 20, damage_percent = 20 WHERE monster_id = 1065 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 20, damage_percent = 20 WHERE monster_id = 1065 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000, damage = 20, damage_percent = 20 WHERE monster_id = 1065 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 20, damage_percent = 20 WHERE monster_id = 1065 AND grade = 5;
-- Palmifleur Passaoh
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 20 WHERE monster_id = 1066 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600, damage = 20, damage_percent = 20 WHERE monster_id = 1066 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 20, damage_percent = 20 WHERE monster_id = 1066 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000, damage = 20, damage_percent = 20 WHERE monster_id = 1066 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 20, damage_percent = 20 WHERE monster_id = 1066 AND grade = 5;
-- Palmifleur Morito
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 20 WHERE monster_id = 1067 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 480, damage = 20, damage_percent = 20 WHERE monster_id = 1067 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 560, damage = 20, damage_percent = 20 WHERE monster_id = 1067 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 640, damage = 20, damage_percent = 20 WHERE monster_id = 1067 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 720, damage = 20, damage_percent = 20 WHERE monster_id = 1067 AND grade = 5;
-- Mufafah
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 40, damage_percent = 40 WHERE monster_id = 1068 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 600, damage = 40, damage_percent = 40 WHERE monster_id = 1068 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 800, damage = 40, damage_percent = 40 WHERE monster_id = 1068 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 1000, damage = 40, damage_percent = 40 WHERE monster_id = 1068 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 1200, damage = 40, damage_percent = 40 WHERE monster_id = 1068 AND grade = 5;
-- Kido
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1069 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1069 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1069 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1069 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1069 AND grade = 5;
-- Kilibriss
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 700, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1070 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 740, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1070 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 780, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1070 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 820, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1070 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 860, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1070 AND grade = 5;
-- Silf le Rasboul Majeur
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 400, initiative = 1600 WHERE monster_id = 1071 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 410, initiative = 1720 WHERE monster_id = 1071 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 420, initiative = 1840 WHERE monster_id = 1071 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 430, initiative = 1960 WHERE monster_id = 1071 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 440, initiative = 2080 WHERE monster_id = 1071 AND grade = 5;
-- Tynril Consterné
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 400 WHERE monster_id = 1072 AND grade = 1;
UPDATE monster_grades SET strength = 430, wisdom = 430, intelligence = 430, chance = 430, agility = 430, initiative = 440 WHERE monster_id = 1072 AND grade = 2;
UPDATE monster_grades SET strength = 460, wisdom = 460, intelligence = 460, chance = 460, agility = 460, initiative = 480 WHERE monster_id = 1072 AND grade = 3;
UPDATE monster_grades SET strength = 490, wisdom = 490, intelligence = 490, chance = 490, agility = 490, initiative = 520 WHERE monster_id = 1072 AND grade = 4;
UPDATE monster_grades SET strength = 520, wisdom = 520, intelligence = 520, chance = 520, agility = 520, initiative = 560 WHERE monster_id = 1072 AND grade = 5;
-- Brouture
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 300 WHERE monster_id = 1073 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 110, initiative = 330 WHERE monster_id = 1073 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 360 WHERE monster_id = 1073 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 390 WHERE monster_id = 1073 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 420 WHERE monster_id = 1073 AND grade = 5;
-- Nerbe
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 0, chance = 100, agility = 100, initiative = 400, damage = 10, damage_percent = 10 WHERE monster_id = 1074 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 0, chance = 110, agility = 110, initiative = 440, damage = 10, damage_percent = 10 WHERE monster_id = 1074 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 0, chance = 120, agility = 120, initiative = 480, damage = 10, damage_percent = 10 WHERE monster_id = 1074 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 0, chance = 130, agility = 130, initiative = 520, damage = 10, damage_percent = 10 WHERE monster_id = 1074 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 0, chance = 140, agility = 140, initiative = 560, damage = 10, damage_percent = 10 WHERE monster_id = 1074 AND grade = 5;
-- Fécorce
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 30, damage_percent = 30 WHERE monster_id = 1075 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 110, initiative = 440, damage = 30, damage_percent = 30 WHERE monster_id = 1075 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 30, damage_percent = 30 WHERE monster_id = 1075 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520, damage = 30, damage_percent = 30 WHERE monster_id = 1075 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 30, damage_percent = 30 WHERE monster_id = 1075 AND grade = 5;
-- Chiendent
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 10, damage_percent = 10 WHERE monster_id = 1076 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 110, initiative = 480, damage = 10, damage_percent = 10 WHERE monster_id = 1076 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 560, damage = 10, damage_percent = 10 WHERE monster_id = 1076 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 640, damage = 10, damage_percent = 10 WHERE monster_id = 1076 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 720, damage = 10, damage_percent = 10 WHERE monster_id = 1076 AND grade = 5;
-- Abrakleur Sombre
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0, damage = 30, damage_percent = 30 WHERE monster_id = 1077 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 0, damage = 30, damage_percent = 30 WHERE monster_id = 1077 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 0, damage = 30, damage_percent = 30 WHERE monster_id = 1077 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 0, damage = 30, damage_percent = 30 WHERE monster_id = 1077 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 0, damage = 30, damage_percent = 30 WHERE monster_id = 1077 AND grade = 5;
-- Tynril Déconcerté
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600 WHERE monster_id = 1085 AND grade = 1;
UPDATE monster_grades SET strength = 430, wisdom = 430, intelligence = 430, chance = 430, agility = 430, initiative = 1720 WHERE monster_id = 1085 AND grade = 2;
UPDATE monster_grades SET strength = 460, wisdom = 460, intelligence = 460, chance = 460, agility = 460, initiative = 1840 WHERE monster_id = 1085 AND grade = 3;
UPDATE monster_grades SET strength = 490, wisdom = 490, intelligence = 490, chance = 490, agility = 490, initiative = 1960 WHERE monster_id = 1085 AND grade = 4;
UPDATE monster_grades SET strength = 520, wisdom = 520, intelligence = 520, chance = 520, agility = 520, initiative = 2080 WHERE monster_id = 1085 AND grade = 5;
-- Tynril Perfide
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600 WHERE monster_id = 1086 AND grade = 1;
UPDATE monster_grades SET strength = 430, wisdom = 430, intelligence = 430, chance = 430, agility = 430, initiative = 1720 WHERE monster_id = 1086 AND grade = 2;
UPDATE monster_grades SET strength = 460, wisdom = 460, intelligence = 460, chance = 460, agility = 460, initiative = 1840 WHERE monster_id = 1086 AND grade = 3;
UPDATE monster_grades SET strength = 490, wisdom = 490, intelligence = 490, chance = 490, agility = 490, initiative = 1960 WHERE monster_id = 1086 AND grade = 4;
UPDATE monster_grades SET strength = 520, wisdom = 520, intelligence = 520, chance = 520, agility = 520, initiative = 2080 WHERE monster_id = 1086 AND grade = 5;
-- Tynril Ahuri
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 400 WHERE monster_id = 1087 AND grade = 1;
UPDATE monster_grades SET strength = 430, wisdom = 430, intelligence = 430, chance = 430, agility = 430, initiative = 400 WHERE monster_id = 1087 AND grade = 2;
UPDATE monster_grades SET strength = 460, wisdom = 460, intelligence = 460, chance = 460, agility = 460, initiative = 400 WHERE monster_id = 1087 AND grade = 3;
UPDATE monster_grades SET strength = 490, wisdom = 490, intelligence = 490, chance = 490, agility = 490, initiative = 400 WHERE monster_id = 1087 AND grade = 4;
UPDATE monster_grades SET strength = 520, wisdom = 520, intelligence = 520, chance = 520, agility = 520, initiative = 400 WHERE monster_id = 1087 AND grade = 5;
-- Gardien du Pont de la Mort
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 35552 WHERE monster_id = 1094 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET wisdom = 100, agility = 100, initiative = 35552 WHERE monster_id = 1094 AND grade = 5;
-- Le Ouassingue Entourbé
UPDATE monster_grades SET strength = 100, intelligence = 0, chance = 10, agility = 270, initiative = 380, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1096 AND grade = 1;
UPDATE monster_grades SET strength = 100, wisdom = 10, intelligence = 10, chance = 30, agility = 290, initiative = 430, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1096 AND grade = 2;
UPDATE monster_grades SET strength = 100, wisdom = 20, intelligence = 20, chance = 50, agility = 310, initiative = 480, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1096 AND grade = 3;
UPDATE monster_grades SET strength = 100, wisdom = 30, intelligence = 30, chance = 70, agility = 330, initiative = 530, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1096 AND grade = 4;
UPDATE monster_grades SET wisdom = 40, intelligence = 40, chance = 90, agility = 350, initiative = 580, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 1096 AND grade = 5;
-- Disciple Zoth
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 1099 AND grade = 1;
UPDATE monster_grades SET strength = 330, wisdom = 330, intelligence = 330, chance = 330, agility = 330, initiative = 1320 WHERE monster_id = 1099 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 1440 WHERE monster_id = 1099 AND grade = 3;
UPDATE monster_grades SET strength = 390, wisdom = 390, intelligence = 390, chance = 390, agility = 390, initiative = 1560 WHERE monster_id = 1099 AND grade = 4;
UPDATE monster_grades SET strength = 420, wisdom = 420, intelligence = 420, chance = 420, agility = 420, initiative = 1680 WHERE monster_id = 1099 AND grade = 5;
-- Gamine Zoth
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 1100 AND grade = 1;
UPDATE monster_grades SET strength = 330, wisdom = 330, intelligence = 330, chance = 330, agility = 330, initiative = 1320 WHERE monster_id = 1100 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 1440 WHERE monster_id = 1100 AND grade = 3;
UPDATE monster_grades SET strength = 390, wisdom = 390, intelligence = 390, chance = 390, agility = 390, initiative = 1560 WHERE monster_id = 1100 AND grade = 4;
UPDATE monster_grades SET strength = 420, wisdom = 420, intelligence = 420, chance = 420, agility = 420, initiative = 1680 WHERE monster_id = 1100 AND grade = 5;
-- Gamine Zoth
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 1101 AND grade = 1;
UPDATE monster_grades SET strength = 330, wisdom = 330, intelligence = 330, chance = 330, agility = 330, initiative = 1320 WHERE monster_id = 1101 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 1440 WHERE monster_id = 1101 AND grade = 3;
UPDATE monster_grades SET strength = 390, wisdom = 390, intelligence = 390, chance = 390, agility = 390, initiative = 1560 WHERE monster_id = 1101 AND grade = 4;
UPDATE monster_grades SET strength = 420, wisdom = 420, intelligence = 420, chance = 420, agility = 420, initiative = 1680 WHERE monster_id = 1101 AND grade = 5;
-- Guerrier Zoth
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 1102 AND grade = 1;
UPDATE monster_grades SET strength = 330, wisdom = 330, intelligence = 330, chance = 330, agility = 330, initiative = 1320 WHERE monster_id = 1102 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 1440 WHERE monster_id = 1102 AND grade = 3;
UPDATE monster_grades SET strength = 390, wisdom = 390, intelligence = 390, chance = 390, agility = 390, initiative = 1560 WHERE monster_id = 1102 AND grade = 4;
UPDATE monster_grades SET strength = 420, wisdom = 420, intelligence = 420, chance = 420, agility = 420, initiative = 1680 WHERE monster_id = 1102 AND grade = 5;
-- Guerrier Zoth
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 1103 AND grade = 1;
UPDATE monster_grades SET strength = 330, wisdom = 330, intelligence = 330, chance = 330, agility = 330, initiative = 1320 WHERE monster_id = 1103 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 1440 WHERE monster_id = 1103 AND grade = 3;
UPDATE monster_grades SET strength = 390, wisdom = 390, intelligence = 390, chance = 390, agility = 390, initiative = 1560 WHERE monster_id = 1103 AND grade = 4;
UPDATE monster_grades SET strength = 420, wisdom = 420, intelligence = 420, chance = 420, agility = 420, initiative = 1680 WHERE monster_id = 1103 AND grade = 5;
-- Maître Zoth
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1600 WHERE monster_id = 1104 AND grade = 1;
UPDATE monster_grades SET strength = 330, wisdom = 330, intelligence = 330, chance = 330, agility = 330, initiative = 1800 WHERE monster_id = 1104 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 2000 WHERE monster_id = 1104 AND grade = 3;
UPDATE monster_grades SET strength = 390, wisdom = 390, intelligence = 390, chance = 390, agility = 390, initiative = 2200 WHERE monster_id = 1104 AND grade = 4;
UPDATE monster_grades SET strength = 420, wisdom = 420, intelligence = 420, chance = 420, agility = 420, initiative = 2400 WHERE monster_id = 1104 AND grade = 5;
-- Sergent Zoth
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 1106 AND grade = 1;
UPDATE monster_grades SET strength = 330, wisdom = 330, intelligence = 330, chance = 330, agility = 330, initiative = 1320 WHERE monster_id = 1106 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 1440 WHERE monster_id = 1106 AND grade = 3;
UPDATE monster_grades SET strength = 390, wisdom = 390, intelligence = 390, chance = 390, agility = 390, initiative = 1560 WHERE monster_id = 1106 AND grade = 4;
UPDATE monster_grades SET strength = 420, wisdom = 420, intelligence = 420, chance = 420, agility = 420, initiative = 1680 WHERE monster_id = 1106 AND grade = 5;
-- Sergent Zoth
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 1107 AND grade = 1;
UPDATE monster_grades SET strength = 330, wisdom = 330, intelligence = 330, chance = 330, agility = 330, initiative = 1320 WHERE monster_id = 1107 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 1440 WHERE monster_id = 1107 AND grade = 3;
UPDATE monster_grades SET strength = 390, wisdom = 390, intelligence = 390, chance = 390, agility = 390, initiative = 1560 WHERE monster_id = 1107 AND grade = 4;
UPDATE monster_grades SET strength = 420, wisdom = 420, intelligence = 420, chance = 420, agility = 420, initiative = 1680 WHERE monster_id = 1107 AND grade = 5;
-- Tromperelle
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 30, damage_percent = 30 WHERE monster_id = 1153 AND grade = 1;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400, damage = 30, damage_percent = 30 WHERE monster_id = 1153 AND grade = 2;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600, damage = 30, damage_percent = 30 WHERE monster_id = 1153 AND grade = 3;
UPDATE monster_grades SET strength = 450, wisdom = 450, intelligence = 450, chance = 450, agility = 450, initiative = 1800, damage = 30, damage_percent = 30 WHERE monster_id = 1153 AND grade = 4;
UPDATE monster_grades SET strength = 500, wisdom = 500, intelligence = 500, chance = 500, agility = 500, initiative = 2000, damage = 30, damage_percent = 30 WHERE monster_id = 1153 AND grade = 5;
-- Champaknyde
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 30, damage_percent = 30 WHERE monster_id = 1154 AND grade = 1;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400, damage = 30, damage_percent = 30 WHERE monster_id = 1154 AND grade = 2;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600, damage = 30, damage_percent = 30 WHERE monster_id = 1154 AND grade = 3;
UPDATE monster_grades SET strength = 450, wisdom = 450, intelligence = 450, chance = 450, agility = 450, initiative = 1800, damage = 30, damage_percent = 30 WHERE monster_id = 1154 AND grade = 4;
UPDATE monster_grades SET strength = 500, wisdom = 500, intelligence = 500, chance = 500, agility = 500, initiative = 2000, damage = 30, damage_percent = 30 WHERE monster_id = 1154 AND grade = 5;
-- Champodonte
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 30, damage_percent = 30 WHERE monster_id = 1155 AND grade = 1;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400, damage = 30, damage_percent = 30 WHERE monster_id = 1155 AND grade = 2;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600, damage = 30, damage_percent = 30 WHERE monster_id = 1155 AND grade = 3;
UPDATE monster_grades SET strength = 450, wisdom = 450, intelligence = 450, chance = 450, agility = 450, initiative = 1800, damage = 30, damage_percent = 30 WHERE monster_id = 1155 AND grade = 4;
UPDATE monster_grades SET strength = 500, wisdom = 500, intelligence = 500, chance = 500, agility = 500, initiative = 2000, damage = 30, damage_percent = 30 WHERE monster_id = 1155 AND grade = 5;
-- Champmane
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 30, damage_percent = 30 WHERE monster_id = 1156 AND grade = 1;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400, damage = 30, damage_percent = 30 WHERE monster_id = 1156 AND grade = 2;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600, damage = 30, damage_percent = 30 WHERE monster_id = 1156 AND grade = 3;
UPDATE monster_grades SET strength = 450, wisdom = 450, intelligence = 450, chance = 450, agility = 450, initiative = 1800, damage = 30, damage_percent = 30 WHERE monster_id = 1156 AND grade = 4;
UPDATE monster_grades SET strength = 500, wisdom = 500, intelligence = 500, chance = 500, agility = 500, initiative = 2000, damage = 30, damage_percent = 30 WHERE monster_id = 1156 AND grade = 5;
-- Champbis
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 30, damage_percent = 30 WHERE monster_id = 1157 AND grade = 1;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400, damage = 30, damage_percent = 30 WHERE monster_id = 1157 AND grade = 2;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600, damage = 30, damage_percent = 30 WHERE monster_id = 1157 AND grade = 3;
UPDATE monster_grades SET strength = 450, wisdom = 450, intelligence = 450, chance = 450, agility = 450, initiative = 1800, damage = 30, damage_percent = 30 WHERE monster_id = 1157 AND grade = 4;
UPDATE monster_grades SET strength = 500, wisdom = 500, intelligence = 500, chance = 500, agility = 500, initiative = 2000, damage = 30, damage_percent = 30 WHERE monster_id = 1157 AND grade = 5;
-- Champ à Gnons
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 30, damage_percent = 30 WHERE monster_id = 1158 AND grade = 1;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400, damage = 30, damage_percent = 30 WHERE monster_id = 1158 AND grade = 2;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600, damage = 30, damage_percent = 30 WHERE monster_id = 1158 AND grade = 3;
UPDATE monster_grades SET strength = 450, wisdom = 450, intelligence = 450, chance = 450, agility = 450, initiative = 1800, damage = 30, damage_percent = 30 WHERE monster_id = 1158 AND grade = 4;
UPDATE monster_grades SET strength = 500, wisdom = 500, intelligence = 500, chance = 500, agility = 500, initiative = 2000, damage = 30, damage_percent = 30 WHERE monster_id = 1158 AND grade = 5;
-- Ougah
UPDATE monster_grades SET strength = 800, wisdom = 800, intelligence = 800, chance = 800, agility = 800, initiative = 3200 WHERE monster_id = 1159 AND grade = 1;
UPDATE monster_grades SET strength = 850, wisdom = 850, intelligence = 850, chance = 850, agility = 850, initiative = 3400 WHERE monster_id = 1159 AND grade = 2;
UPDATE monster_grades SET strength = 900, wisdom = 900, intelligence = 900, chance = 900, agility = 900, initiative = 3600 WHERE monster_id = 1159 AND grade = 3;
UPDATE monster_grades SET strength = 950, wisdom = 950, intelligence = 950, chance = 950, agility = 950, initiative = 3800 WHERE monster_id = 1159 AND grade = 4;
UPDATE monster_grades SET strength = 1000, wisdom = 1000, intelligence = 1000, chance = 1000, agility = 1000, initiative = 4000 WHERE monster_id = 1159 AND grade = 5;
-- Pokipik
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 1180 AND grade IN (1, 2, 3, 4, 5);
-- Gloutoblop
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 1000, initiative = 1060 WHERE monster_id = 1181 AND grade = 1;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 25, chance = 25, agility = 1100, initiative = 1175 WHERE monster_id = 1181 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 30, agility = 1200, initiative = 1290 WHERE monster_id = 1181 AND grade = 3;
UPDATE monster_grades SET strength = 35, wisdom = 35, intelligence = 35, chance = 35, agility = 1300, initiative = 1405 WHERE monster_id = 1181 AND grade = 4;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 1400, initiative = 1520 WHERE monster_id = 1181 AND grade = 5;
-- Blopignon
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 20 WHERE monster_id = 1182 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 20, damage_percent = 20 WHERE monster_id = 1182 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 20, damage_percent = 20 WHERE monster_id = 1182 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640, damage = 20, damage_percent = 20 WHERE monster_id = 1182 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720, damage = 20, damage_percent = 20 WHERE monster_id = 1182 AND grade = 5;
-- Tronkoblop
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 100, chance = 20, agility = 20, initiative = 160, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1183 AND grade = 1;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 120, chance = 25, agility = 25, initiative = 195, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1183 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 140, chance = 30, agility = 30, initiative = 230, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1183 AND grade = 3;
UPDATE monster_grades SET strength = 35, wisdom = 35, intelligence = 160, chance = 35, agility = 35, initiative = 265, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1183 AND grade = 4;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 180, chance = 40, agility = 40, initiative = 300, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 1183 AND grade = 5;
-- Blop Coco Royal
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1184 AND grade = 1;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1184 AND grade = 2;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1184 AND grade = 3;
UPDATE monster_grades SET strength = 260, wisdom = 260, intelligence = 260, chance = 260, agility = 260, initiative = 1040, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1184 AND grade = 4;
UPDATE monster_grades SET initiative = 1120, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1184 AND grade = 5;
-- Blop Griotte Royal
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1185 AND grade = 1;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1185 AND grade = 2;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1185 AND grade = 3;
UPDATE monster_grades SET strength = 260, wisdom = 260, intelligence = 260, chance = 260, agility = 260, initiative = 1040, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1185 AND grade = 4;
UPDATE monster_grades SET initiative = 1120, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1185 AND grade = 5;
-- Blop Indigo Royal
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1186 AND grade = 1;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1186 AND grade = 2;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1186 AND grade = 3;
UPDATE monster_grades SET strength = 260, wisdom = 260, intelligence = 260, chance = 260, agility = 260, initiative = 1040, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1186 AND grade = 4;
UPDATE monster_grades SET initiative = 1120, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1186 AND grade = 5;
-- Blop Reinette Royal
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1187 AND grade = 1;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1187 AND grade = 2;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1187 AND grade = 3;
UPDATE monster_grades SET strength = 260, wisdom = 260, intelligence = 260, chance = 260, agility = 260, initiative = 1040, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1187 AND grade = 4;
UPDATE monster_grades SET initiative = 1120, damage = 33, damage_percent = 33, heals = 33 WHERE monster_id = 1187 AND grade = 5;
-- Blop Multicolore Royal
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 66, damage_percent = 66, heals = 66 WHERE monster_id = 1188 AND grade = 1;
UPDATE monster_grades SET strength = 220, wisdom = 220, intelligence = 220, chance = 220, agility = 220, initiative = 880, damage = 66, damage_percent = 66, heals = 66 WHERE monster_id = 1188 AND grade = 2;
UPDATE monster_grades SET strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, initiative = 960, damage = 66, damage_percent = 66, heals = 66 WHERE monster_id = 1188 AND grade = 3;
UPDATE monster_grades SET strength = 260, wisdom = 260, intelligence = 260, chance = 260, agility = 260, initiative = 1040, damage = 66, damage_percent = 66, heals = 66 WHERE monster_id = 1188 AND grade = 4;
UPDATE monster_grades SET strength = 280, wisdom = 280, intelligence = 280, chance = 280, agility = 280, initiative = 1120, damage = 66, damage_percent = 66, heals = 66 WHERE monster_id = 1188 AND grade = 5;
-- Père Fwetar
UPDATE monster_grades SET strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, initiative = 1280 WHERE monster_id = 1194 AND grade = 1;
UPDATE monster_grades SET strength = 340, wisdom = 340, intelligence = 340, chance = 340, agility = 340, initiative = 1320 WHERE monster_id = 1194 AND grade = 2;
UPDATE monster_grades SET strength = 360, wisdom = 360, intelligence = 360, chance = 360, agility = 360, initiative = 1360 WHERE monster_id = 1194 AND grade = 3;
UPDATE monster_grades SET strength = 380, wisdom = 380, intelligence = 380, chance = 380, agility = 380, initiative = 1400 WHERE monster_id = 1194 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1440 WHERE monster_id = 1194 AND grade = 5;
-- Boomba saoulé
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 1229 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 110, initiative = 440 WHERE monster_id = 1229 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480 WHERE monster_id = 1229 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520 WHERE monster_id = 1229 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560 WHERE monster_id = 1229 AND grade = 5;
-- Canon Dorf débutant
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 10, damage_percent = 10 WHERE monster_id = 1230 AND grade = 1;
UPDATE monster_grades SET strength = 10, intelligence = 0, chance = 0, initiative = 10, damage = 10, damage_percent = 10 WHERE monster_id = 1230 AND grade = 2;
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 0, initiative = 20, damage = 10, damage_percent = 10 WHERE monster_id = 1230 AND grade = 3;
UPDATE monster_grades SET strength = 30, intelligence = 0, chance = 0, initiative = 30, damage = 10, damage_percent = 10 WHERE monster_id = 1230 AND grade = 4;
UPDATE monster_grades SET strength = 40, intelligence = 0, chance = 0, initiative = 40, damage = 10, damage_percent = 10 WHERE monster_id = 1230 AND grade = 5;
-- Nakunbra esseulé
UPDATE monster_grades SET strength = 10, intelligence = 0, chance = 0, agility = 60, initiative = 70 WHERE monster_id = 1231 AND grade = 1;
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 0, agility = 70, initiative = 90 WHERE monster_id = 1231 AND grade = 2;
UPDATE monster_grades SET strength = 30, intelligence = 0, chance = 0, agility = 80, initiative = 110 WHERE monster_id = 1231 AND grade = 3;
UPDATE monster_grades SET strength = 40, intelligence = 0, chance = 0, agility = 90, initiative = 130 WHERE monster_id = 1231 AND grade = 4;
UPDATE monster_grades SET strength = 50, intelligence = 0, chance = 0, agility = 100, initiative = 150 WHERE monster_id = 1231 AND grade = 5;
-- Pékeutar le Tireur
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 200, chance = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 10 WHERE monster_id = 2271 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 110, intelligence = 210, chance = 110, agility = 110, initiative = 430, damage = 20, damage_percent = 10 WHERE monster_id = 2271 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 120, intelligence = 220, chance = 120, agility = 120, initiative = 460, damage = 20, damage_percent = 10 WHERE monster_id = 2271 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 130, intelligence = 230, chance = 130, agility = 130, initiative = 490, damage = 20, damage_percent = 10 WHERE monster_id = 2271 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 140, intelligence = 240, chance = 140, agility = 140, initiative = 520, damage = 20, damage_percent = 10 WHERE monster_id = 2271 AND grade = 5;
-- Sampi l'Eternel
UPDATE monster_grades SET strength = 700, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 200 WHERE monster_id = 2279 AND grade = 1;
UPDATE monster_grades SET strength = 720, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 210 WHERE monster_id = 2279 AND grade = 2;
UPDATE monster_grades SET strength = 740, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 220 WHERE monster_id = 2279 AND grade = 3;
UPDATE monster_grades SET strength = 760, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 230 WHERE monster_id = 2279 AND grade = 4;
UPDATE monster_grades SET strength = 780, wisdom = 160, intelligence = 180, chance = 180, agility = 180, initiative = 240 WHERE monster_id = 2279 AND grade = 5;
-- Scapé l'Epée
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 20, initiative = 20, damage = 30, damage_percent = 30 WHERE monster_id = 2280 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 40, initiative = 40, damage = 30, damage_percent = 30 WHERE monster_id = 2280 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 60, initiative = 60, damage = 30, damage_percent = 30 WHERE monster_id = 2280 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 80, initiative = 80, damage = 30, damage_percent = 30 WHERE monster_id = 2280 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100, damage = 30, damage_percent = 30 WHERE monster_id = 2280 AND grade = 5;
-- Scorpitène l'Enflammé
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 50, agility = 50, initiative = 200 WHERE monster_id = 2285 AND grade = 1;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 240 WHERE monster_id = 2285 AND grade = 2;
UPDATE monster_grades SET strength = 70, wisdom = 70, intelligence = 70, chance = 70, agility = 70, initiative = 280 WHERE monster_id = 2285 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 320 WHERE monster_id = 2285 AND grade = 4;
UPDATE monster_grades SET strength = 90, wisdom = 90, intelligence = 90, chance = 90, agility = 90, initiative = 360 WHERE monster_id = 2285 AND grade = 5;
-- Serpistol l'Illustre
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100 WHERE monster_id = 2286 AND grade = 1;
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 10, chance = 10, agility = 110, initiative = 130 WHERE monster_id = 2286 AND grade = 2;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 120, initiative = 160 WHERE monster_id = 2286 AND grade = 3;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 30, agility = 130, initiative = 190 WHERE monster_id = 2286 AND grade = 4;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 140, initiative = 220 WHERE monster_id = 2286 AND grade = 5;
-- Tikosto le Mousse
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 100, agility = 200, initiative = 50 WHERE monster_id = 2292 AND grade = 1;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 100, agility = 210, initiative = 55 WHERE monster_id = 2292 AND grade = 2;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 100, agility = 220, initiative = 60 WHERE monster_id = 2292 AND grade = 3;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 100, agility = 230, initiative = 65 WHERE monster_id = 2292 AND grade = 4;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, agility = 240, initiative = 70 WHERE monster_id = 2292 AND grade = 5;
-- Tronkoneuz la Tranchante
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 240, initiative = 125 WHERE monster_id = 2299 AND grade = 1;
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 260, initiative = 150 WHERE monster_id = 2299 AND grade = 2;
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 280, initiative = 175 WHERE monster_id = 2299 AND grade = 3;
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 300, initiative = 200 WHERE monster_id = 2299 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, agility = 320, initiative = 225 WHERE monster_id = 2299 AND grade = 5;
-- Wabbitud le Constant
UPDATE monster_grades SET agility = 20, initiative = 80 WHERE monster_id = 2304 AND grade = 1;
UPDATE monster_grades SET agility = 25, initiative = 85 WHERE monster_id = 2304 AND grade = 2;
UPDATE monster_grades SET agility = 30, initiative = 90 WHERE monster_id = 2304 AND grade = 3;
UPDATE monster_grades SET agility = 35, initiative = 95 WHERE monster_id = 2304 AND grade = 4;
UPDATE monster_grades SET agility = 40, initiative = 100 WHERE monster_id = 2304 AND grade = 5;
-- Warkolad l'Etreinte
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 200, chance = 200, agility = 200, initiative = 350 WHERE monster_id = 2306 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 220, chance = 220, agility = 220, initiative = 365 WHERE monster_id = 2306 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 240, chance = 240, agility = 240, initiative = 380 WHERE monster_id = 2306 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 260, agility = 260, initiative = 395 WHERE monster_id = 2306 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 280, agility = 280, initiative = 410 WHERE monster_id = 2306 AND grade = 5;
-- Arakule la Revancharde
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 2310 AND grade IN (1, 2, 3, 4, 5);
-- Boudur le Raide
UPDATE monster_grades SET strength = 20, wisdom = 10, intelligence = 50, chance = 0, initiative = 25, damage = 20, damage_percent = 20 WHERE monster_id = 2318 AND grade = 1;
UPDATE monster_grades SET strength = 30, wisdom = 10, intelligence = 70, chance = 0, initiative = 40, damage = 20, damage_percent = 20 WHERE monster_id = 2318 AND grade = 2;
UPDATE monster_grades SET strength = 40, wisdom = 10, chance = 0, initiative = 55, damage = 20, damage_percent = 20 WHERE monster_id = 2318 AND grade = 3;
UPDATE monster_grades SET strength = 50, wisdom = 10, intelligence = 110, chance = 0, initiative = 70, damage = 20, damage_percent = 20 WHERE monster_id = 2318 AND grade = 4;
UPDATE monster_grades SET strength = 60, wisdom = 10, intelligence = 130, chance = 0, initiative = 85, damage = 20, damage_percent = 20 WHERE monster_id = 2318 AND grade = 5;
-- Chamchie le Difficile
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 10, initiative = 10 WHERE monster_id = 2323 AND grade IN (1, 2, 3, 4, 5);
-- Kitsoupierre le Récipient
UPDATE monster_grades SET agility = 50, initiative = 105 WHERE monster_id = 2329 AND grade = 1;
UPDATE monster_grades SET agility = 52, initiative = 115 WHERE monster_id = 2329 AND grade = 2;
UPDATE monster_grades SET agility = 54, initiative = 125 WHERE monster_id = 2329 AND grade = 3;
UPDATE monster_grades SET agility = 56, initiative = 135 WHERE monster_id = 2329 AND grade = 4;
UPDATE monster_grades SET agility = 58, initiative = 145 WHERE monster_id = 2329 AND grade = 5;
-- Minsinistre l'Elu
UPDATE monster_grades SET strength = 250, wisdom = 20, intelligence = 20, chance = 0, agility = 20, initiative = 290, damage = 40, damage_percent = 40 WHERE monster_id = 2335 AND grade = 1;
UPDATE monster_grades SET strength = 255, wisdom = 25, intelligence = 30, chance = 0, agility = 25, initiative = 310, damage = 40, damage_percent = 40 WHERE monster_id = 2335 AND grade = 2;
UPDATE monster_grades SET strength = 260, wisdom = 30, intelligence = 40, chance = 0, agility = 30, initiative = 330, damage = 40, damage_percent = 40 WHERE monster_id = 2335 AND grade = 3;
UPDATE monster_grades SET strength = 265, wisdom = 35, intelligence = 50, chance = 0, agility = 35, initiative = 350, damage = 40, damage_percent = 40 WHERE monster_id = 2335 AND grade = 4;
UPDATE monster_grades SET strength = 270, wisdom = 40, intelligence = 60, chance = 0, agility = 40, initiative = 370, damage = 40, damage_percent = 40 WHERE monster_id = 2335 AND grade = 5;
-- Pioufe la Maquillée
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0 WHERE monster_id = 2343 AND grade IN (1, 2, 3, 4, 5);
-- Radoutable le Craint
UPDATE monster_grades SET intelligence = 0, chance = 0, agility = 100, initiative = 180 WHERE monster_id = 2350 AND grade = 1;
UPDATE monster_grades SET strength = 80, intelligence = 0, chance = 0, agility = 100, initiative = 180 WHERE monster_id = 2350 AND grade IN (2, 3, 4, 5);
-- Roz la Magicienne
UPDATE monster_grades SET strength = 0, intelligence = 10, chance = 0, initiative = 10, damage = 1 WHERE monster_id = 2352 AND grade IN (1, 2, 3, 4, 5);
-- Tofurapin le Pétri
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100 WHERE monster_id = 2356 AND grade IN (1, 2, 3, 4, 5);
-- Dragstore le Généraliste
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100, damage = 50 WHERE monster_id = 2367 AND grade IN (1, 2, 3, 4, 5);
-- Fanhopruno le Gourmet
UPDATE monster_grades SET strength = 550, wisdom = 550, intelligence = 550, chance = 550, agility = 550, initiative = 2200 WHERE monster_id = 2374 AND grade IN (1, 2, 3, 4, 5);
-- Gelaviv le Glaçon
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 10, chance = 30, agility = 5, initiative = 55, damage = 15, damage_percent = 15 WHERE monster_id = 2376 AND grade = 1;
UPDATE monster_grades SET strength = 15, wisdom = 15, intelligence = 15, chance = 40, agility = 5, initiative = 75, damage = 15, damage_percent = 15 WHERE monster_id = 2376 AND grade = 2;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 50, agility = 5, initiative = 95, damage = 15, damage_percent = 15 WHERE monster_id = 2376 AND grade = 3;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 25, chance = 60, agility = 5, initiative = 115, damage = 15, damage_percent = 15 WHERE monster_id = 2376 AND grade = 4;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 70, agility = 5, initiative = 130, damage = 15, damage_percent = 15 WHERE monster_id = 2376 AND grade = 5;
-- Draglida la Disparue
UPDATE monster_grades SET strength = 10, intelligence = 0, chance = 0, agility = 150, initiative = 125, damage = 10, damage_percent = 10 WHERE monster_id = 2379 AND grade = 1;
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 0, agility = 150, initiative = 130, damage = 10, damage_percent = 10 WHERE monster_id = 2379 AND grade = 2;
UPDATE monster_grades SET strength = 30, intelligence = 0, chance = 0, agility = 150, initiative = 135, damage = 10, damage_percent = 10 WHERE monster_id = 2379 AND grade = 3;
UPDATE monster_grades SET strength = 40, intelligence = 0, chance = 0, agility = 150, initiative = 140, damage = 10, damage_percent = 10 WHERE monster_id = 2379 AND grade = 4;
UPDATE monster_grades SET strength = 50, intelligence = 0, chance = 0, agility = 150, initiative = 145, damage = 10, damage_percent = 10 WHERE monster_id = 2379 AND grade = 5;
-- Abrakadnuzar
UPDATE monster_grades SET strength = 200, wisdom = 50, intelligence = 0, chance = 0, agility = 50, initiative = 250, damage = 30, damage_percent = 30 WHERE monster_id = 2385 AND grade = 1;
UPDATE monster_grades SET strength = 230, wisdom = 60, intelligence = 0, chance = 0, agility = 60, initiative = 290, damage = 30, damage_percent = 30 WHERE monster_id = 2385 AND grade = 2;
UPDATE monster_grades SET strength = 260, wisdom = 70, intelligence = 0, chance = 0, agility = 70, initiative = 330, damage = 30, damage_percent = 30 WHERE monster_id = 2385 AND grade = 3;
UPDATE monster_grades SET strength = 290, wisdom = 80, intelligence = 0, chance = 0, agility = 80, initiative = 370, damage = 30, damage_percent = 30 WHERE monster_id = 2385 AND grade = 4;
UPDATE monster_grades SET strength = 320, wisdom = 90, intelligence = 0, chance = 0, agility = 90, initiative = 410, damage = 30, damage_percent = 30 WHERE monster_id = 2385 AND grade = 5;
-- Abraklette le Fondant
UPDATE monster_grades SET strength = 400, wisdom = 100, intelligence = 0, chance = 0, agility = 150, initiative = 550, damage = 60, damage_percent = 60 WHERE monster_id = 2386 AND grade = 1;
UPDATE monster_grades SET strength = 450, wisdom = 150, intelligence = 0, chance = 0, agility = 170, initiative = 620, damage = 60, damage_percent = 60 WHERE monster_id = 2386 AND grade = 2;
UPDATE monster_grades SET strength = 500, wisdom = 200, intelligence = 0, chance = 0, agility = 190, initiative = 690, damage = 60, damage_percent = 60 WHERE monster_id = 2386 AND grade = 3;
UPDATE monster_grades SET strength = 550, wisdom = 250, intelligence = 0, chance = 0, agility = 210, initiative = 760, damage = 60, damage_percent = 60 WHERE monster_id = 2386 AND grade = 4;
UPDATE monster_grades SET strength = 600, wisdom = 300, intelligence = 0, chance = 0, agility = 230, initiative = 830, damage = 60, damage_percent = 60 WHERE monster_id = 2386 AND grade = 5;
-- Abrakildas le Vénérable
UPDATE monster_grades SET strength = 50, wisdom = 20, intelligence = 0, chance = 0, agility = 10, initiative = 60, damage = 30, damage_percent = 30 WHERE monster_id = 2389 AND grade = 1;
UPDATE monster_grades SET strength = 55, wisdom = 25, intelligence = 0, chance = 0, agility = 15, initiative = 70, damage = 30, damage_percent = 30 WHERE monster_id = 2389 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 30, intelligence = 0, chance = 0, agility = 20, initiative = 80, damage = 30, damage_percent = 30 WHERE monster_id = 2389 AND grade = 3;
UPDATE monster_grades SET strength = 65, wisdom = 35, intelligence = 0, chance = 0, agility = 25, initiative = 90, damage = 30, damage_percent = 30 WHERE monster_id = 2389 AND grade = 4;
UPDATE monster_grades SET strength = 70, wisdom = 40, intelligence = 0, chance = 0, agility = 30, initiative = 100, damage = 30, damage_percent = 30 WHERE monster_id = 2389 AND grade = 5;
-- Arakozette l'Intrépide
UPDATE monster_grades SET strength = 250, intelligence = 0, chance = 0, initiative = 250, damage = 30, damage_percent = 50 WHERE monster_id = 2392 AND grade = 1;
UPDATE monster_grades SET strength = 260, intelligence = 0, chance = 0, initiative = 260, damage = 30, damage_percent = 50 WHERE monster_id = 2392 AND grade = 2;
UPDATE monster_grades SET strength = 270, intelligence = 0, chance = 0, initiative = 270, damage = 30, damage_percent = 50 WHERE monster_id = 2392 AND grade = 3;
UPDATE monster_grades SET strength = 280, intelligence = 0, chance = 0, initiative = 280, damage = 30, damage_percent = 50 WHERE monster_id = 2392 AND grade = 4;
UPDATE monster_grades SET strength = 290, intelligence = 0, chance = 0, initiative = 290, damage = 30, damage_percent = 50 WHERE monster_id = 2392 AND grade = 5;
-- Araknay la Galopante
UPDATE monster_grades SET strength = 20, intelligence = 0, chance = 0, initiative = 20, damage = 5, damage_percent = 5 WHERE monster_id = 2393 AND grade = 1;
UPDATE monster_grades SET strength = 50, intelligence = 0, chance = 0, initiative = 50, damage = 5, damage_percent = 5 WHERE monster_id = 2393 AND grade = 2;
UPDATE monster_grades SET strength = 80, intelligence = 0, chance = 0, initiative = 80, damage = 5, damage_percent = 5 WHERE monster_id = 2393 AND grade = 3;
UPDATE monster_grades SET strength = 110, intelligence = 0, chance = 0, initiative = 110, damage = 5, damage_percent = 5 WHERE monster_id = 2393 AND grade = 4;
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, initiative = 150, damage = 5, damage_percent = 5 WHERE monster_id = 2393 AND grade = 5;
-- Bilvoezé le Bonimenteur
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 80, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2399 AND grade = 1;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 25, chance = 25, agility = 25, initiative = 100, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2399 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 30, agility = 30, initiative = 120, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2399 AND grade = 3;
UPDATE monster_grades SET strength = 35, wisdom = 35, intelligence = 35, chance = 35, agility = 35, initiative = 140, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2399 AND grade = 4;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 160, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2399 AND grade = 5;
-- Bi le Partageur
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 80, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2400 AND grade = 1;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 25, chance = 25, agility = 25, initiative = 100, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2400 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 30, agility = 30, initiative = 120, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2400 AND grade = 3;
UPDATE monster_grades SET strength = 35, wisdom = 35, intelligence = 35, chance = 35, agility = 35, initiative = 140, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2400 AND grade = 4;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 160, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2400 AND grade = 5;
-- Bistou le Rieur
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 20, chance = 0, agility = 14, initiative = 80, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2401 AND grade = 1;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 40, chance = 0, agility = 20, initiative = 100, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2401 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 60, chance = 0, agility = 24, initiative = 120, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2401 AND grade = 3;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 80, chance = 0, agility = 30, initiative = 140, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2401 AND grade = 4;
UPDATE monster_grades SET strength = 50, wisdom = 50, chance = 0, agility = 34, initiative = 160, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2401 AND grade = 5;
-- Blorie L'assourdissante
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 50, agility = 50, initiative = 200, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2404 AND grade = 1;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 240, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2404 AND grade = 2;
UPDATE monster_grades SET strength = 70, wisdom = 70, intelligence = 70, chance = 70, agility = 70, initiative = 280, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2404 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 320, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2404 AND grade = 4;
UPDATE monster_grades SET strength = 90, wisdom = 90, intelligence = 90, chance = 90, agility = 90, initiative = 360, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2404 AND grade = 5;
-- Blordur l'Infect
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 50, agility = 50, initiative = 200, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2405 AND grade = 1;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 240, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2405 AND grade = 2;
UPDATE monster_grades SET strength = 70, wisdom = 70, intelligence = 70, chance = 70, agility = 70, initiative = 280, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2405 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 320, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2405 AND grade = 4;
UPDATE monster_grades SET strength = 90, wisdom = 90, intelligence = 90, chance = 90, agility = 90, initiative = 360, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2405 AND grade = 5;
-- Blof l'Apathique
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 200, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2407 AND grade = 1;
UPDATE monster_grades SET strength = 25, wisdom = 25, intelligence = 25, chance = 25, agility = 25, initiative = 240, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2407 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 30, agility = 30, initiative = 280, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2407 AND grade = 3;
UPDATE monster_grades SET strength = 35, wisdom = 35, intelligence = 35, chance = 35, agility = 35, initiative = 320, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2407 AND grade = 4;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 360, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2407 AND grade = 5;
-- Bramin le Bicéphale
UPDATE monster_grades SET strength = 395, intelligence = 0, chance = 0, agility = 100, initiative = 495, damage = 10, damage_percent = 20 WHERE monster_id = 2412 AND grade = 1;
UPDATE monster_grades SET strength = 455, intelligence = 0, chance = 0, agility = 120, initiative = 575, damage = 10, damage_percent = 20 WHERE monster_id = 2412 AND grade = 2;
UPDATE monster_grades SET strength = 515, intelligence = 0, chance = 0, agility = 140, initiative = 655, damage = 10, damage_percent = 20 WHERE monster_id = 2412 AND grade = 3;
UPDATE monster_grades SET strength = 575, intelligence = 0, chance = 0, agility = 160, initiative = 735, damage = 10, damage_percent = 20 WHERE monster_id = 2412 AND grade = 4;
UPDATE monster_grades SET strength = 635, intelligence = 0, chance = 0, agility = 180, initiative = 815, damage = 10, damage_percent = 20 WHERE monster_id = 2412 AND grade = 5;
-- Buldeflore le Pénétrant
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 5, damage_percent = 5, heals = 5 WHERE monster_id = 2413 AND grade IN (1, 2, 3, 4, 5);
-- Bulsavon le Gonflé
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0, damage = 5, damage_percent = 10 WHERE monster_id = 2415 AND grade IN (1, 2, 3, 4, 5);
-- Bwormage le Respectueux
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 150, chance = 0, agility = 100, initiative = 250 WHERE monster_id = 2418 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 60, intelligence = 160, chance = 0, agility = 120, initiative = 280 WHERE monster_id = 2418 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 70, intelligence = 170, chance = 0, agility = 140, initiative = 310 WHERE monster_id = 2418 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 80, intelligence = 180, chance = 0, agility = 160, initiative = 340 WHERE monster_id = 2418 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 90, intelligence = 190, chance = 0, agility = 180, initiative = 370 WHERE monster_id = 2418 AND grade = 5;
-- Cavordemal le Sorcier
UPDATE monster_grades SET strength = 120, wisdom = 10, intelligence = 10, chance = 0, agility = 20, initiative = 150, damage = 30, damage_percent = 30 WHERE monster_id = 2420 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 20, intelligence = 20, chance = 0, agility = 40, initiative = 210, damage = 30, damage_percent = 30 WHERE monster_id = 2420 AND grade = 2;
UPDATE monster_grades SET strength = 180, wisdom = 30, intelligence = 30, chance = 0, agility = 60, initiative = 270, damage = 30, damage_percent = 30 WHERE monster_id = 2420 AND grade = 3;
UPDATE monster_grades SET strength = 210, wisdom = 40, intelligence = 40, chance = 0, agility = 80, initiative = 330, damage = 30, damage_percent = 30 WHERE monster_id = 2420 AND grade = 4;
UPDATE monster_grades SET strength = 240, wisdom = 50, intelligence = 50, chance = 0, agility = 100, initiative = 390, damage = 30, damage_percent = 30 WHERE monster_id = 2420 AND grade = 5;
-- Chamitant le Dillettante
UPDATE monster_grades SET initiative = 200 WHERE monster_id = 2423 AND grade = 1;
UPDATE monster_grades SET initiative = 210 WHERE monster_id = 2423 AND grade = 2;
UPDATE monster_grades SET initiative = 220 WHERE monster_id = 2423 AND grade = 3;
UPDATE monster_grades SET initiative = 230 WHERE monster_id = 2423 AND grade = 4;
UPDATE monster_grades SET initiative = 240 WHERE monster_id = 2423 AND grade = 5;
-- Champayt l'Odorant
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2424 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 110, initiative = 110, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2424 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 120, initiative = 120, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2424 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 130, initiative = 130, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2424 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 140, initiative = 140, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2424 AND grade = 5;
-- Chamdblé le Cultivé
UPDATE monster_grades SET strength = 0, intelligence = 150, chance = 0, initiative = 150, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2426 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 170, chance = 0, initiative = 170, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2426 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 190, chance = 0, initiative = 190, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2426 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 210, chance = 0, initiative = 210, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2426 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 230, chance = 0, initiative = 230, damage = 10, damage_percent = 10, heals = 10 WHERE monster_id = 2426 AND grade = 5;
-- Champayr le Disjoncté
UPDATE monster_grades SET initiative = 50 WHERE monster_id = 2427 AND grade = 1;
UPDATE monster_grades SET initiative = 60 WHERE monster_id = 2427 AND grade = 2;
UPDATE monster_grades SET initiative = 70 WHERE monster_id = 2427 AND grade = 3;
UPDATE monster_grades SET initiative = 80 WHERE monster_id = 2427 AND grade = 4;
UPDATE monster_grades SET initiative = 90 WHERE monster_id = 2427 AND grade = 5;
-- Crok le Beau
UPDATE monster_grades SET strength = 200, wisdom = 50, intelligence = 20, chance = 0, agility = 130, initiative = 350, damage = 40, damage_percent = 40 WHERE monster_id = 2428 AND grade = 1;
UPDATE monster_grades SET strength = 250, wisdom = 70, intelligence = 40, chance = 0, agility = 150, initiative = 440, damage = 40, damage_percent = 40 WHERE monster_id = 2428 AND grade = 2;
UPDATE monster_grades SET strength = 300, wisdom = 90, intelligence = 60, chance = 0, agility = 170, initiative = 530, damage = 40, damage_percent = 40 WHERE monster_id = 2428 AND grade = 3;
UPDATE monster_grades SET strength = 350, wisdom = 110, intelligence = 80, chance = 0, agility = 190, initiative = 620, damage = 40, damage_percent = 40 WHERE monster_id = 2428 AND grade = 4;
UPDATE monster_grades SET strength = 400, wisdom = 130, chance = 0, agility = 210, initiative = 710, damage = 40, damage_percent = 40 WHERE monster_id = 2428 AND grade = 5;
-- Koamag'oel le Défiguré
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 300, chance = 0, agility = 400, initiative = 700, damage = 30, damage_percent = 30 WHERE monster_id = 2429 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 150, intelligence = 350, chance = 0, agility = 450, initiative = 800, damage = 30, damage_percent = 30 WHERE monster_id = 2429 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 400, chance = 0, agility = 500, initiative = 900, damage = 30, damage_percent = 30 WHERE monster_id = 2429 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 450, chance = 0, agility = 550, initiative = 1000, damage = 30, damage_percent = 30 WHERE monster_id = 2429 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 300, intelligence = 500, chance = 0, agility = 600, initiative = 1100, damage = 30, damage_percent = 30 WHERE monster_id = 2429 AND grade = 5;
-- Dragtonien le Malvoyant
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 20, agility = 20, initiative = 80, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 2447 AND grade = 1;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 40, agility = 40, initiative = 160, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 2447 AND grade = 2;
UPDATE monster_grades SET strength = 60, wisdom = 60, intelligence = 60, chance = 60, agility = 60, initiative = 240, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 2447 AND grade = 3;
UPDATE monster_grades SET strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, initiative = 320, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 2447 AND grade = 4;
UPDATE monster_grades SET wisdom = 100, agility = 100, initiative = 400, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 2447 AND grade = 5;
-- Dragsta le Détendu
UPDATE monster_grades SET agility = 80, damage = 50 WHERE monster_id = 2451 AND grade = 1;
UPDATE monster_grades SET agility = 85, damage = 50 WHERE monster_id = 2451 AND grade = 2;
UPDATE monster_grades SET agility = 90, damage = 50 WHERE monster_id = 2451 AND grade = 3;
UPDATE monster_grades SET agility = 95, damage = 50 WHERE monster_id = 2451 AND grade = 4;
UPDATE monster_grades SET agility = 100, damage = 50 WHERE monster_id = 2451 AND grade = 5;
-- Dragnoute l'Irascible
UPDATE monster_grades SET strength = 10, wisdom = 10, chance = 0, agility = 150, initiative = 240, damage = 30, damage_percent = 30 WHERE monster_id = 2465 AND grade = 1;
UPDATE monster_grades SET strength = 20, wisdom = 15, chance = 0, agility = 170, initiative = 275, damage = 30, damage_percent = 30 WHERE monster_id = 2465 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 20, chance = 0, agility = 190, initiative = 310, damage = 30, damage_percent = 30 WHERE monster_id = 2465 AND grade = 3;
UPDATE monster_grades SET strength = 40, wisdom = 25, chance = 0, agility = 210, initiative = 345, damage = 30, damage_percent = 30 WHERE monster_id = 2465 AND grade = 4;
UPDATE monster_grades SET strength = 50, wisdom = 30, chance = 0, agility = 230, initiative = 380, damage = 30, damage_percent = 30 WHERE monster_id = 2465 AND grade = 5;
-- Fandanleuil le Précis
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 160, chance = 0, agility = 180, initiative = 490, damage = 20, damage_percent = 20 WHERE monster_id = 2467 AND grade = 1;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 190, chance = 0, agility = 230, initiative = 600, damage = 20, damage_percent = 20 WHERE monster_id = 2467 AND grade = 2;
UPDATE monster_grades SET strength = 210, wisdom = 210, intelligence = 220, chance = 0, agility = 280, initiative = 710, damage = 20, damage_percent = 20 WHERE monster_id = 2467 AND grade = 3;
UPDATE monster_grades SET strength = 240, wisdom = 250, intelligence = 250, chance = 0, agility = 330, initiative = 820, damage = 20, damage_percent = 20 WHERE monster_id = 2467 AND grade = 4;
UPDATE monster_grades SET strength = 270, wisdom = 270, intelligence = 280, chance = 0, agility = 380, initiative = 930, damage = 20, damage_percent = 20 WHERE monster_id = 2467 AND grade = 5;
-- Fanstatik l'Etonnant
UPDATE monster_grades SET strength = 1000, wisdom = 1000, intelligence = 1000, chance = 1000, agility = 1000, initiative = 4000, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 2469 AND grade = 1;
UPDATE monster_grades SET strength = 1100, wisdom = 1100, intelligence = 1100, chance = 1100, agility = 1100, initiative = 4400, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 2469 AND grade = 2;
UPDATE monster_grades SET strength = 1200, wisdom = 1200, intelligence = 1200, chance = 1200, agility = 1200, initiative = 4800, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 2469 AND grade = 3;
UPDATE monster_grades SET strength = 1300, wisdom = 1300, intelligence = 1300, chance = 1300, agility = 1300, initiative = 5200, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 2469 AND grade = 4;
UPDATE monster_grades SET strength = 1400, wisdom = 1400, intelligence = 1400, chance = 1400, agility = 1400, initiative = 5600, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 2469 AND grade = 5;
-- Fandouich l'Hautain
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 800, chance = 400, agility = 100, initiative = 1300, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 2471 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 150, intelligence = 850, chance = 450, agility = 120, initiative = 1420, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 2471 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 900, chance = 500, agility = 140, initiative = 1540, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 2471 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 950, chance = 550, agility = 160, initiative = 1660, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 2471 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 300, intelligence = 1000, chance = 600, agility = 180, initiative = 1780, damage = 100, damage_percent = 100, heals = 100 WHERE monster_id = 2471 AND grade = 5;
-- Fanhnatur le Simple
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 2473 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600 WHERE monster_id = 2473 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800 WHERE monster_id = 2473 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000 WHERE monster_id = 2473 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200 WHERE monster_id = 2473 AND grade = 5;
-- Fossamoel le Juteux
UPDATE monster_grades SET strength = 200, wisdom = 50, intelligence = 0, chance = 0, agility = 300, initiative = 500, damage = 25, damage_percent = 25 WHERE monster_id = 2482 AND grade = 1;
UPDATE monster_grades SET strength = 210, wisdom = 60, intelligence = 0, chance = 0, agility = 310, initiative = 520, damage = 25, damage_percent = 25 WHERE monster_id = 2482 AND grade = 2;
UPDATE monster_grades SET strength = 220, wisdom = 70, intelligence = 0, chance = 0, agility = 320, initiative = 540, damage = 25, damage_percent = 25 WHERE monster_id = 2482 AND grade = 3;
UPDATE monster_grades SET strength = 230, wisdom = 80, intelligence = 0, chance = 0, agility = 330, initiative = 560, damage = 25, damage_percent = 25 WHERE monster_id = 2482 AND grade = 4;
UPDATE monster_grades SET strength = 240, wisdom = 90, intelligence = 0, chance = 0, agility = 340, initiative = 580, damage = 25, damage_percent = 25 WHERE monster_id = 2482 AND grade = 5;
-- Fourapin le Chaud
UPDATE monster_grades SET strength = 10, wisdom = 10, intelligence = 10, chance = 0, agility = 50, initiative = 70, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 2484 AND grade = 1;
UPDATE monster_grades SET strength = 20, wisdom = 20, intelligence = 20, chance = 0, agility = 60, initiative = 100, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 2484 AND grade = 2;
UPDATE monster_grades SET strength = 30, wisdom = 30, intelligence = 30, chance = 0, agility = 70, initiative = 130, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 2484 AND grade = 3;
UPDATE monster_grades SET strength = 40, wisdom = 40, intelligence = 40, chance = 0, agility = 80, initiative = 160, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 2484 AND grade = 4;
UPDATE monster_grades SET strength = 50, wisdom = 50, intelligence = 50, chance = 0, agility = 90, initiative = 190, damage = 30, damage_percent = 30, heals = 30 WHERE monster_id = 2484 AND grade = 5;
-- Garsim le Mort
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100, damage = 20, damage_percent = 20 WHERE monster_id = 2486 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 25, chance = 0, agility = 120, initiative = 145, damage = 20, damage_percent = 20 WHERE monster_id = 2486 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 50, chance = 0, agility = 140, initiative = 190, damage = 20, damage_percent = 20 WHERE monster_id = 2486 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 75, chance = 0, agility = 160, initiative = 235, damage = 20, damage_percent = 20 WHERE monster_id = 2486 AND grade = 4;
UPDATE monster_grades SET strength = 0, chance = 0, agility = 180, initiative = 280, damage = 20, damage_percent = 20 WHERE monster_id = 2486 AND grade = 5;
-- Guerrite le Veilleur
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 200, agility = 200, initiative = 400, damage = 50, damage_percent = 30 WHERE monster_id = 2497 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 230, agility = 220, initiative = 450, damage = 50, damage_percent = 30 WHERE monster_id = 2497 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 260, agility = 240, initiative = 500, damage = 50, damage_percent = 30 WHERE monster_id = 2497 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 290, agility = 290, initiative = 550, damage = 50, damage_percent = 30 WHERE monster_id = 2497 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 320, agility = 320, initiative = 600, damage = 50, damage_percent = 30 WHERE monster_id = 2497 AND grade = 5;
-- Kanasukr le Mielleux
UPDATE monster_grades SET strength = 100, wisdom = 50, intelligence = 100, chance = 50, agility = 30, initiative = 280, damage_percent = 10 WHERE monster_id = 2503 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 70, intelligence = 120, chance = 60, agility = 40, initiative = 340, damage_percent = 10 WHERE monster_id = 2503 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 90, intelligence = 140, chance = 70, agility = 50, initiative = 400, damage_percent = 10 WHERE monster_id = 2503 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 110, intelligence = 160, chance = 80, agility = 60, initiative = 460, damage_percent = 10 WHERE monster_id = 2503 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 130, intelligence = 180, chance = 90, agility = 70, initiative = 520, damage_percent = 10 WHERE monster_id = 2503 AND grade = 5;
-- Koaskette la Chapelière
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 100, initiative = 100 WHERE monster_id = 2509 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 110, initiative = 110 WHERE monster_id = 2509 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 120, initiative = 120 WHERE monster_id = 2509 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 130, initiative = 130 WHERE monster_id = 2509 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, agility = 140, initiative = 140 WHERE monster_id = 2509 AND grade = 5;
-- Kitsoupopulère le Généreux
UPDATE monster_grades SET strength = 200, agility = 100, initiative = 365 WHERE monster_id = 2511 AND grade = 1;
UPDATE monster_grades SET strength = 205, agility = 105, initiative = 375 WHERE monster_id = 2511 AND grade = 2;
UPDATE monster_grades SET strength = 210, agility = 110, initiative = 385 WHERE monster_id = 2511 AND grade = 3;
UPDATE monster_grades SET strength = 215, agility = 115, initiative = 395 WHERE monster_id = 2511 AND grade = 4;
UPDATE monster_grades SET strength = 220, agility = 120, initiative = 405 WHERE monster_id = 2511 AND grade = 5;
-- Kitsoufre l'Explosif
UPDATE monster_grades SET intelligence = 300, agility = 120, initiative = 515 WHERE monster_id = 2512 AND grade = 1;
UPDATE monster_grades SET intelligence = 320, agility = 130, initiative = 525 WHERE monster_id = 2512 AND grade = 2;
UPDATE monster_grades SET intelligence = 340, agility = 140, initiative = 535 WHERE monster_id = 2512 AND grade = 3;
UPDATE monster_grades SET intelligence = 360, agility = 150, initiative = 545 WHERE monster_id = 2512 AND grade = 4;
UPDATE monster_grades SET intelligence = 380, agility = 160, initiative = 555 WHERE monster_id = 2512 AND grade = 5;
-- Koasossyal le Psychopathe
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 20 WHERE monster_id = 2515 AND grade = 1;
UPDATE monster_grades SET strength = 110, wisdom = 110, intelligence = 110, chance = 110, agility = 110, initiative = 440, damage = 20, damage_percent = 20 WHERE monster_id = 2515 AND grade = 2;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480, damage = 20, damage_percent = 20 WHERE monster_id = 2515 AND grade = 3;
UPDATE monster_grades SET strength = 130, wisdom = 130, intelligence = 130, chance = 130, agility = 130, initiative = 520, damage = 20, damage_percent = 20 WHERE monster_id = 2515 AND grade = 4;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560, damage = 20, damage_percent = 20 WHERE monster_id = 2515 AND grade = 5;
-- Koalastrof la Naturelle
UPDATE monster_grades SET strength = 0, wisdom = 10, intelligence = 10, chance = 0, agility = 200, initiative = 210, damage = 10, damage_percent = 10 WHERE monster_id = 2517 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 20, intelligence = 20, chance = 0, agility = 210, initiative = 230, damage = 10, damage_percent = 10 WHERE monster_id = 2517 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 30, intelligence = 30, chance = 0, agility = 220, initiative = 250, damage = 10, damage_percent = 10 WHERE monster_id = 2517 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 40, intelligence = 40, chance = 0, agility = 230, initiative = 270, damage = 10, damage_percent = 10 WHERE monster_id = 2517 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 50, chance = 0, agility = 240, initiative = 290, damage = 10, damage_percent = 10 WHERE monster_id = 2517 AND grade = 5;
-- Kolforthe l'Indécollable
UPDATE monster_grades SET strength = 200, intelligence = 0, chance = 0, initiative = 200 WHERE monster_id = 2520 AND grade IN (1, 2, 3, 4, 5);
-- Kwoanneur le Frimeur
UPDATE monster_grades SET strength = 0, intelligence = 50, chance = 0, initiative = 25, damage = 15, damage_percent = 15 WHERE monster_id = 2522 AND grade = 1;
UPDATE monster_grades SET strength = 0, intelligence = 80, chance = 0, initiative = 30, damage = 15, damage_percent = 15 WHERE monster_id = 2522 AND grade = 2;
UPDATE monster_grades SET strength = 0, intelligence = 110, chance = 0, initiative = 35, damage = 15, damage_percent = 15 WHERE monster_id = 2522 AND grade = 3;
UPDATE monster_grades SET strength = 0, intelligence = 140, chance = 0, initiative = 40, damage = 15, damage_percent = 15 WHERE monster_id = 2522 AND grade = 4;
UPDATE monster_grades SET strength = 0, intelligence = 170, chance = 0, initiative = 60, damage = 15, damage_percent = 15 WHERE monster_id = 2522 AND grade = 5;
-- Mahoku le Botté
UPDATE monster_grades SET strength = 0, intelligence = 100, chance = 100, agility = 100, initiative = 300 WHERE monster_id = 2526 AND grade IN (1, 2, 3, 4);
UPDATE monster_grades SET strength = 0, agility = 100, initiative = 300 WHERE monster_id = 2526 AND grade = 5;
-- Abrakine le Sombre
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 0, damage = 30, damage_percent = 30 WHERE monster_id = 2544 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 0, damage = 30, damage_percent = 30 WHERE monster_id = 2544 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 0, damage = 30, damage_percent = 30 WHERE monster_id = 2544 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 0, damage = 30, damage_percent = 30 WHERE monster_id = 2544 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 0, damage = 30, damage_percent = 30 WHERE monster_id = 2544 AND grade = 5;
-- Bitoven le Musicien
UPDATE monster_grades SET strength = 300, wisdom = 100, intelligence = 100, chance = 100, agility = 200, initiative = 700, damage = 50, damage_percent = 50 WHERE monster_id = 2546 AND grade = 1;
UPDATE monster_grades SET strength = 400, wisdom = 150, intelligence = 150, chance = 150, agility = 300, initiative = 1000, damage = 50, damage_percent = 50 WHERE monster_id = 2546 AND grade = 2;
UPDATE monster_grades SET strength = 500, wisdom = 200, intelligence = 200, chance = 200, agility = 400, initiative = 1300, damage = 50, damage_percent = 50 WHERE monster_id = 2546 AND grade = 3;
UPDATE monster_grades SET strength = 600, wisdom = 250, intelligence = 250, chance = 250, agility = 500, initiative = 1600, damage = 50, damage_percent = 50 WHERE monster_id = 2546 AND grade = 4;
UPDATE monster_grades SET strength = 700, wisdom = 300, intelligence = 300, chance = 300, agility = 600, initiative = 1900, damage = 50, damage_percent = 50 WHERE monster_id = 2546 AND grade = 5;
-- Boostif l'Affamé
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, agility = 10, initiative = 160, damage = 20, damage_percent = 20 WHERE monster_id = 2549 AND grade = 1;
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, agility = 12, initiative = 162, damage = 20, damage_percent = 20 WHERE monster_id = 2549 AND grade = 2;
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, agility = 14, initiative = 164, damage = 20, damage_percent = 20 WHERE monster_id = 2549 AND grade = 3;
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, agility = 16, initiative = 166, damage = 20, damage_percent = 20 WHERE monster_id = 2549 AND grade = 4;
UPDATE monster_grades SET strength = 150, intelligence = 0, chance = 0, agility = 16, initiative = 168, damage = 20, damage_percent = 20 WHERE monster_id = 2549 AND grade = 5;
-- Chamoute le Duveteux
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 30, damage_percent = 30 WHERE monster_id = 2552 AND grade = 1;
UPDATE monster_grades SET strength = 350, wisdom = 350, intelligence = 350, chance = 350, agility = 350, initiative = 1400, damage = 30, damage_percent = 30 WHERE monster_id = 2552 AND grade = 2;
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 1600, damage = 30, damage_percent = 30 WHERE monster_id = 2552 AND grade = 3;
UPDATE monster_grades SET strength = 450, wisdom = 450, intelligence = 450, chance = 450, agility = 450, initiative = 1800, damage = 30, damage_percent = 30 WHERE monster_id = 2552 AND grade = 4;
UPDATE monster_grades SET strength = 500, wisdom = 500, intelligence = 500, chance = 500, agility = 500, initiative = 2000, damage = 30, damage_percent = 30 WHERE monster_id = 2552 AND grade = 5;
-- Crathdogue le Cruel
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 30, damage_percent = 30 WHERE monster_id = 2561 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600, damage = 30, damage_percent = 30 WHERE monster_id = 2561 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 30, damage_percent = 30 WHERE monster_id = 2561 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000, damage = 30, damage_percent = 30 WHERE monster_id = 2561 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 30, damage_percent = 30 WHERE monster_id = 2561 AND grade = 5;
-- Fantoch le Pantin
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 650, chance = 0, agility = 100, initiative = 750, damage = 20, damage_percent = 20 WHERE monster_id = 2563 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 150, intelligence = 700, chance = 0, agility = 120, initiative = 820, damage = 20, damage_percent = 20 WHERE monster_id = 2563 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 750, chance = 0, agility = 140, initiative = 890, damage = 20, damage_percent = 20 WHERE monster_id = 2563 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 800, chance = 0, agility = 160, initiative = 960, damage = 20, damage_percent = 20 WHERE monster_id = 2563 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 300, intelligence = 850, chance = 0, agility = 180, initiative = 1030, damage = 20, damage_percent = 20 WHERE monster_id = 2563 AND grade = 5;
-- Kaskapointhe la Couverte
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 200, initiative = 500, damage = 50, damage_percent = 50 WHERE monster_id = 2570 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 300, initiative = 750, damage = 50, damage_percent = 50 WHERE monster_id = 2570 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 400, initiative = 1000, damage = 50, damage_percent = 50 WHERE monster_id = 2570 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 500, initiative = 1250, damage = 50, damage_percent = 50 WHERE monster_id = 2570 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 600, initiative = 1500, damage = 50, damage_percent = 50 WHERE monster_id = 2570 AND grade = 5;
-- Kilimanj'haro le Grimpeur
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 700, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 2572 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 740, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 2572 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 780, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 2572 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 820, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 2572 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 860, damage = 10, damage_percent = 10, heals = 20 WHERE monster_id = 2572 AND grade = 5;
-- Ouashouash l'Exubérant
UPDATE monster_grades SET strength = 100, intelligence = 0, chance = 10, agility = 270, initiative = 380, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 2575 AND grade = 1;
UPDATE monster_grades SET strength = 100, wisdom = 10, intelligence = 10, chance = 30, agility = 290, initiative = 430, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 2575 AND grade = 2;
UPDATE monster_grades SET strength = 100, wisdom = 20, intelligence = 20, chance = 50, agility = 310, initiative = 480, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 2575 AND grade = 3;
UPDATE monster_grades SET strength = 100, wisdom = 30, intelligence = 30, chance = 70, agility = 330, initiative = 530, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 2575 AND grade = 4;
UPDATE monster_grades SET wisdom = 40, intelligence = 40, chance = 90, agility = 350, initiative = 580, damage = 20, damage_percent = 20, heals = 20 WHERE monster_id = 2575 AND grade = 5;
-- Palmito le Menteur
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400, damage = 20, damage_percent = 20 WHERE monster_id = 2582 AND grade = 1;
UPDATE monster_grades SET strength = 150, wisdom = 150, intelligence = 150, chance = 150, agility = 150, initiative = 600, damage = 20, damage_percent = 20 WHERE monster_id = 2582 AND grade = 2;
UPDATE monster_grades SET strength = 200, wisdom = 200, intelligence = 200, chance = 200, agility = 200, initiative = 800, damage = 20, damage_percent = 20 WHERE monster_id = 2582 AND grade = 3;
UPDATE monster_grades SET strength = 250, wisdom = 250, intelligence = 250, chance = 250, agility = 250, initiative = 1000, damage = 20, damage_percent = 20 WHERE monster_id = 2582 AND grade = 4;
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 20, damage_percent = 20 WHERE monster_id = 2582 AND grade = 5;
-- Ougaould le Parasite
UPDATE monster_grades SET strength = 100, wisdom = 100, intelligence = 100, chance = 100, agility = 100, initiative = 400 WHERE monster_id = 2589 AND grade = 1;
UPDATE monster_grades SET strength = 120, wisdom = 120, intelligence = 120, chance = 120, agility = 120, initiative = 480 WHERE monster_id = 2589 AND grade = 2;
UPDATE monster_grades SET strength = 140, wisdom = 140, intelligence = 140, chance = 140, agility = 140, initiative = 560 WHERE monster_id = 2589 AND grade = 3;
UPDATE monster_grades SET strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, initiative = 640 WHERE monster_id = 2589 AND grade = 4;
UPDATE monster_grades SET strength = 180, wisdom = 180, intelligence = 180, chance = 180, agility = 180, initiative = 720 WHERE monster_id = 2589 AND grade = 5;
-- Pandimy le Contagieux
UPDATE monster_grades SET strength = 300, wisdom = 300, intelligence = 300, chance = 300, agility = 300, initiative = 1200, damage = 20 WHERE monster_id = 2593 AND grade = 1;
UPDATE monster_grades SET strength = 305, wisdom = 305, intelligence = 305, chance = 305, agility = 305, initiative = 1220, damage = 20 WHERE monster_id = 2593 AND grade = 2;
UPDATE monster_grades SET strength = 310, wisdom = 310, intelligence = 310, chance = 310, agility = 310, initiative = 1240, damage = 20 WHERE monster_id = 2593 AND grade = 3;
UPDATE monster_grades SET strength = 315, wisdom = 315, intelligence = 315, chance = 315, agility = 315, initiative = 1260, damage = 20 WHERE monster_id = 2593 AND grade = 4;
UPDATE monster_grades SET strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, initiative = 1280, damage = 20 WHERE monster_id = 2593 AND grade = 5;
-- Pangraive le Militant
UPDATE monster_grades SET strength = 0, wisdom = 50, intelligence = 150, chance = 100, agility = 150, initiative = 400, damage = 40 WHERE monster_id = 2598 AND grade = 1;
UPDATE monster_grades SET strength = 0, wisdom = 100, intelligence = 250, chance = 130, agility = 200, initiative = 580, damage = 40 WHERE monster_id = 2598 AND grade = 2;
UPDATE monster_grades SET strength = 0, wisdom = 150, intelligence = 350, chance = 160, agility = 250, initiative = 760, damage = 40 WHERE monster_id = 2598 AND grade = 3;
UPDATE monster_grades SET strength = 0, wisdom = 200, intelligence = 450, chance = 190, agility = 300, initiative = 940, damage = 40 WHERE monster_id = 2598 AND grade = 4;
UPDATE monster_grades SET strength = 0, wisdom = 250, intelligence = 550, chance = 220, agility = 350, initiative = 1120, damage = 40 WHERE monster_id = 2598 AND grade = 5;
-- Champmé le Méchant
UPDATE monster_grades SET strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, initiative = 760 WHERE monster_id = 2600 AND grade = 1;
UPDATE monster_grades SET strength = 420, wisdom = 420, intelligence = 420, chance = 420, agility = 420, initiative = 850 WHERE monster_id = 2600 AND grade = 2;
UPDATE monster_grades SET strength = 440, wisdom = 440, intelligence = 440, chance = 440, agility = 440, initiative = 940 WHERE monster_id = 2600 AND grade = 3;
UPDATE monster_grades SET strength = 460, wisdom = 460, intelligence = 460, chance = 460, agility = 460, initiative = 1030 WHERE monster_id = 2600 AND grade = 4;
UPDATE monster_grades SET strength = 480, wisdom = 480, intelligence = 480, chance = 480, agility = 480, initiative = 1120 WHERE monster_id = 2600 AND grade = 5;

-- Points de vie
-- Bwork Mage
UPDATE monster_grades SET life = 150 WHERE monster_id = 53 AND grade = 1;
UPDATE monster_grades SET life = 170 WHERE monster_id = 53 AND grade = 2;
UPDATE monster_grades SET life = 190 WHERE monster_id = 53 AND grade = 3;
UPDATE monster_grades SET life = 210 WHERE monster_id = 53 AND grade = 4;
UPDATE monster_grades SET life = 250 WHERE monster_id = 53 AND grade = 5;
-- Gelée Bleue
UPDATE monster_grades SET life = 30 WHERE monster_id = 55 AND grade = 2;
UPDATE monster_grades SET life = 40 WHERE monster_id = 55 AND grade = 3;
UPDATE monster_grades SET life = 50 WHERE monster_id = 55 AND grade = 4;
UPDATE monster_grades SET life = 60 WHERE monster_id = 55 AND grade = 5;
-- Champ Champ
UPDATE monster_grades SET life = 35 WHERE monster_id = 59 AND grade = 2;
UPDATE monster_grades SET life = 40 WHERE monster_id = 59 AND grade = 3;
UPDATE monster_grades SET life = 45 WHERE monster_id = 59 AND grade = 4;
UPDATE monster_grades SET life = 60 WHERE monster_id = 59 AND grade = 5;
-- Pissenlit Diabolique
UPDATE monster_grades SET life = 30 WHERE monster_id = 79 AND grade = 2;
UPDATE monster_grades SET life = 35 WHERE monster_id = 79 AND grade = 3;
UPDATE monster_grades SET life = 40 WHERE monster_id = 79 AND grade = 4;
UPDATE monster_grades SET life = 55 WHERE monster_id = 79 AND grade = 5;
-- Tofu
UPDATE monster_grades SET life = 12 WHERE monster_id = 98 AND grade = 2;
UPDATE monster_grades SET life = 16 WHERE monster_id = 98 AND grade = 3;
UPDATE monster_grades SET life = 20 WHERE monster_id = 98 AND grade = 4;
UPDATE monster_grades SET life = 24 WHERE monster_id = 98 AND grade = 5;
-- Bouftou
UPDATE monster_grades SET life = 60 WHERE monster_id = 101 AND grade = 1;
UPDATE monster_grades SET life = 70 WHERE monster_id = 101 AND grade = 2;
UPDATE monster_grades SET life = 90 WHERE monster_id = 101 AND grade = 4;
UPDATE monster_grades SET life = 120 WHERE monster_id = 101 AND grade = 5;
-- Prespic
UPDATE monster_grades SET life = 60 WHERE monster_id = 103 AND grade = 1;
UPDATE monster_grades SET life = 70 WHERE monster_id = 103 AND grade = 2;
UPDATE monster_grades SET life = 90 WHERE monster_id = 103 AND grade = 4;
UPDATE monster_grades SET life = 120 WHERE monster_id = 103 AND grade = 5;
-- Craqueleur
UPDATE monster_grades SET life = 300 WHERE monster_id = 106 AND grade = 1;
UPDATE monster_grades SET life = 350 WHERE monster_id = 106 AND grade = 2;
UPDATE monster_grades SET life = 400 WHERE monster_id = 106 AND grade = 3;
UPDATE monster_grades SET life = 450 WHERE monster_id = 106 AND grade = 4;
UPDATE monster_grades SET life = 500 WHERE monster_id = 106 AND grade = 5;
-- Boo
UPDATE monster_grades SET life = 111 WHERE monster_id = 112 AND grade = 2;
UPDATE monster_grades SET life = 133 WHERE monster_id = 112 AND grade = 3;
UPDATE monster_grades SET life = 155 WHERE monster_id = 112 AND grade = 4;
UPDATE monster_grades SET life = 177 WHERE monster_id = 112 AND grade = 5;
-- Flammèche Feu
UPDATE monster_grades SET life = 12 WHERE monster_id = 242 AND grade = 2;
UPDATE monster_grades SET life = 14 WHERE monster_id = 242 AND grade = 3;
UPDATE monster_grades SET life = 16 WHERE monster_id = 242 AND grade = 4;
UPDATE monster_grades SET life = 18 WHERE monster_id = 242 AND grade = 5;
UPDATE monster_grades SET life = 20 WHERE monster_id = 242 AND grade = 6;
-- Flammèche Eau
UPDATE monster_grades SET life = 12 WHERE monster_id = 243 AND grade = 2;
UPDATE monster_grades SET life = 14 WHERE monster_id = 243 AND grade = 3;
UPDATE monster_grades SET life = 16 WHERE monster_id = 243 AND grade = 4;
UPDATE monster_grades SET life = 18 WHERE monster_id = 243 AND grade = 5;
UPDATE monster_grades SET life = 20 WHERE monster_id = 243 AND grade = 6;
-- Flammèche Terre
UPDATE monster_grades SET life = 12 WHERE monster_id = 244 AND grade = 2;
UPDATE monster_grades SET life = 14 WHERE monster_id = 244 AND grade = 3;
UPDATE monster_grades SET life = 16 WHERE monster_id = 244 AND grade = 4;
UPDATE monster_grades SET life = 18 WHERE monster_id = 244 AND grade = 5;
UPDATE monster_grades SET life = 20 WHERE monster_id = 244 AND grade = 6;
-- Flammèche Air
UPDATE monster_grades SET life = 12 WHERE monster_id = 245 AND grade = 2;
UPDATE monster_grades SET life = 14 WHERE monster_id = 245 AND grade = 3;
UPDATE monster_grades SET life = 16 WHERE monster_id = 245 AND grade = 4;
UPDATE monster_grades SET life = 18 WHERE monster_id = 245 AND grade = 5;
UPDATE monster_grades SET life = 20 WHERE monster_id = 245 AND grade = 6;
-- Arakne Majeure
UPDATE monster_grades SET life = 250 WHERE monster_id = 259 AND grade = 1;
UPDATE monster_grades SET life = 275 WHERE monster_id = 259 AND grade = 2;
UPDATE monster_grades SET life = 300 WHERE monster_id = 259 AND grade = 3;
UPDATE monster_grades SET life = 325 WHERE monster_id = 259 AND grade = 4;
UPDATE monster_grades SET life = 350 WHERE monster_id = 259 AND grade = 5;
-- Coeur du village Brigandin
UPDATE monster_grades SET life = 3000 WHERE monster_id = 283 AND grade = 1;
UPDATE monster_grades SET life = 3000 WHERE monster_id = 283 AND grade = 2;
UPDATE monster_grades SET life = 3000 WHERE monster_id = 283 AND grade = 3;
UPDATE monster_grades SET life = 3000 WHERE monster_id = 283 AND grade = 4;
UPDATE monster_grades SET life = 3000 WHERE monster_id = 283 AND grade = 5;
-- Sanglier agressif
UPDATE monster_grades SET life = 1000 WHERE monster_id = 366 AND grade = 1;
UPDATE monster_grades SET life = 1000 WHERE monster_id = 366 AND grade = 2;
UPDATE monster_grades SET life = 1000 WHERE monster_id = 366 AND grade = 3;
UPDATE monster_grades SET life = 1000 WHERE monster_id = 366 AND grade = 4;
UPDATE monster_grades SET life = 1000 WHERE monster_id = 366 AND grade = 5;
-- Ecureuil Chenapan
UPDATE monster_grades SET life = 100 WHERE monster_id = 395 AND grade = 1;
UPDATE monster_grades SET life = 100 WHERE monster_id = 395 AND grade = 3;
UPDATE monster_grades SET life = 100 WHERE monster_id = 395 AND grade = 4;
UPDATE monster_grades SET life = 100 WHERE monster_id = 395 AND grade = 5;
-- Chafer Archer de Brâkmar
UPDATE monster_grades SET life = 300 WHERE monster_id = 415 AND grade = 1;
UPDATE monster_grades SET life = 300 WHERE monster_id = 415 AND grade = 2;
UPDATE monster_grades SET life = 300 WHERE monster_id = 415 AND grade = 3;
UPDATE monster_grades SET life = 300 WHERE monster_id = 415 AND grade = 4;
UPDATE monster_grades SET life = 300 WHERE monster_id = 415 AND grade = 5;
-- Poutch Ingball
UPDATE monster_grades SET life = 1500 WHERE monster_id = 494 AND grade = 3;
-- Garde d'Akwadala
UPDATE monster_grades SET life = 100 WHERE monster_id = 507 AND grade = 1;
UPDATE monster_grades SET life = 100 WHERE monster_id = 507 AND grade = 2;
UPDATE monster_grades SET life = 100 WHERE monster_id = 507 AND grade = 3;
UPDATE monster_grades SET life = 100 WHERE monster_id = 507 AND grade = 4;
UPDATE monster_grades SET life = 100 WHERE monster_id = 507 AND grade = 5;
-- Garde d'Aerdala
UPDATE monster_grades SET life = 200 WHERE monster_id = 509 AND grade = 1;
UPDATE monster_grades SET life = 200 WHERE monster_id = 509 AND grade = 3;
UPDATE monster_grades SET life = 200 WHERE monster_id = 509 AND grade = 4;
-- Garde de Terrdala
UPDATE monster_grades SET life = 400 WHERE monster_id = 511 AND grade = 1;
UPDATE monster_grades SET life = 400 WHERE monster_id = 511 AND grade = 3;
UPDATE monster_grades SET life = 400 WHERE monster_id = 511 AND grade = 5;
-- Garde de Feudala
UPDATE monster_grades SET life = 800 WHERE monster_id = 513 AND grade = 1;
UPDATE monster_grades SET life = 800 WHERE monster_id = 513 AND grade = 2;
UPDATE monster_grades SET life = 800 WHERE monster_id = 513 AND grade = 3;
UPDATE monster_grades SET life = 800 WHERE monster_id = 513 AND grade = 4;
UPDATE monster_grades SET life = 800 WHERE monster_id = 513 AND grade = 5;
-- Fantôme Tanuki Chan
UPDATE monster_grades SET life = 1100 WHERE monster_id = 594 AND grade = 2;
UPDATE monster_grades SET life = 1200 WHERE monster_id = 594 AND grade = 3;
UPDATE monster_grades SET life = 1300 WHERE monster_id = 594 AND grade = 4;
UPDATE monster_grades SET life = 1400 WHERE monster_id = 594 AND grade = 5;
-- Fantôme Bwak de Feu
UPDATE monster_grades SET life = 100 WHERE monster_id = 619 AND grade = 1;
UPDATE monster_grades SET life = 100 WHERE monster_id = 619 AND grade = 2;
UPDATE monster_grades SET life = 100 WHERE monster_id = 619 AND grade = 3;
UPDATE monster_grades SET life = 100 WHERE monster_id = 619 AND grade = 4;
UPDATE monster_grades SET life = 100 WHERE monster_id = 619 AND grade = 5;
-- Fantôme Bwak d'Air
UPDATE monster_grades SET life = 100 WHERE monster_id = 620 AND grade = 1;
UPDATE monster_grades SET life = 100 WHERE monster_id = 620 AND grade = 2;
UPDATE monster_grades SET life = 100 WHERE monster_id = 620 AND grade = 3;
UPDATE monster_grades SET life = 100 WHERE monster_id = 620 AND grade = 4;
UPDATE monster_grades SET life = 100 WHERE monster_id = 620 AND grade = 5;
-- Fantôme Bwak d'Eau
UPDATE monster_grades SET life = 100 WHERE monster_id = 621 AND grade = 1;
UPDATE monster_grades SET life = 100 WHERE monster_id = 621 AND grade = 2;
UPDATE monster_grades SET life = 100 WHERE monster_id = 621 AND grade = 3;
UPDATE monster_grades SET life = 100 WHERE monster_id = 621 AND grade = 4;
UPDATE monster_grades SET life = 100 WHERE monster_id = 621 AND grade = 5;
-- Fantôme Bwak de Terre
UPDATE monster_grades SET life = 100 WHERE monster_id = 622 AND grade = 1;
UPDATE monster_grades SET life = 100 WHERE monster_id = 622 AND grade = 2;
UPDATE monster_grades SET life = 100 WHERE monster_id = 622 AND grade = 3;
UPDATE monster_grades SET life = 100 WHERE monster_id = 622 AND grade = 4;
UPDATE monster_grades SET life = 100 WHERE monster_id = 622 AND grade = 5;
-- Fantôme Corbac
UPDATE monster_grades SET life = 80 WHERE monster_id = 631 AND grade = 1;
UPDATE monster_grades SET life = 80 WHERE monster_id = 631 AND grade = 2;
UPDATE monster_grades SET life = 80 WHERE monster_id = 631 AND grade = 3;
UPDATE monster_grades SET life = 80 WHERE monster_id = 631 AND grade = 4;
UPDATE monster_grades SET life = 80 WHERE monster_id = 631 AND grade = 5;
-- Fantôme Dragoune
UPDATE monster_grades SET life = 90 WHERE monster_id = 659 AND grade = 1;
UPDATE monster_grades SET life = 90 WHERE monster_id = 659 AND grade = 2;
UPDATE monster_grades SET life = 90 WHERE monster_id = 659 AND grade = 3;
UPDATE monster_grades SET life = 90 WHERE monster_id = 659 AND grade = 4;
UPDATE monster_grades SET life = 90 WHERE monster_id = 659 AND grade = 5;
-- Fantôme Minimino
UPDATE monster_grades SET life = 90 WHERE monster_id = 660 AND grade = 1;
UPDATE monster_grades SET life = 90 WHERE monster_id = 660 AND grade = 2;
UPDATE monster_grades SET life = 90 WHERE monster_id = 660 AND grade = 3;
UPDATE monster_grades SET life = 90 WHERE monster_id = 660 AND grade = 4;
UPDATE monster_grades SET life = 90 WHERE monster_id = 660 AND grade = 5;
-- Fantôme Léopardo
UPDATE monster_grades SET life = 80 WHERE monster_id = 663 AND grade = 1;
UPDATE monster_grades SET life = 85 WHERE monster_id = 663 AND grade = 2;
UPDATE monster_grades SET life = 90 WHERE monster_id = 663 AND grade = 3;
UPDATE monster_grades SET life = 95 WHERE monster_id = 663 AND grade = 4;
UPDATE monster_grades SET life = 100 WHERE monster_id = 663 AND grade = 5;
-- Fantôme Willy le Relou
UPDATE monster_grades SET life = 70 WHERE monster_id = 765 AND grade = 1;
UPDATE monster_grades SET life = 70 WHERE monster_id = 765 AND grade = 2;
UPDATE monster_grades SET life = 70 WHERE monster_id = 765 AND grade = 3;
UPDATE monster_grades SET life = 70 WHERE monster_id = 765 AND grade = 4;
UPDATE monster_grades SET life = 70 WHERE monster_id = 765 AND grade = 5;
-- Fantôme Bworky
UPDATE monster_grades SET life = 70 WHERE monster_id = 767 AND grade = 1;
UPDATE monster_grades SET life = 70 WHERE monster_id = 767 AND grade = 2;
UPDATE monster_grades SET life = 70 WHERE monster_id = 767 AND grade = 3;
UPDATE monster_grades SET life = 70 WHERE monster_id = 767 AND grade = 4;
UPDATE monster_grades SET life = 70 WHERE monster_id = 767 AND grade = 5;
-- Fantôme Mini Wa
UPDATE monster_grades SET life = 70 WHERE monster_id = 770 AND grade = 1;
UPDATE monster_grades SET life = 70 WHERE monster_id = 770 AND grade = 2;
UPDATE monster_grades SET life = 70 WHERE monster_id = 770 AND grade = 3;
UPDATE monster_grades SET life = 70 WHERE monster_id = 770 AND grade = 4;
UPDATE monster_grades SET life = 70 WHERE monster_id = 770 AND grade = 5;
-- Kirboule l'Erodé
UPDATE monster_grades SET life = 1380 WHERE monster_id = 826 AND grade = 1;
UPDATE monster_grades SET life = 1440 WHERE monster_id = 826 AND grade = 2;
UPDATE monster_grades SET life = 1500 WHERE monster_id = 826 AND grade = 3;
UPDATE monster_grades SET life = 1560 WHERE monster_id = 826 AND grade = 4;
UPDATE monster_grades SET life = 1620 WHERE monster_id = 826 AND grade = 5;
-- Moumoule
UPDATE monster_grades SET life = 300 WHERE monster_id = 954 AND grade = 1;
UPDATE monster_grades SET life = 350 WHERE monster_id = 954 AND grade = 2;
UPDATE monster_grades SET life = 400 WHERE monster_id = 954 AND grade = 3;
UPDATE monster_grades SET life = 450 WHERE monster_id = 954 AND grade = 4;
UPDATE monster_grades SET life = 500 WHERE monster_id = 954 AND grade = 5;
-- Silf le Rasboul Majeur
UPDATE monster_grades SET life = 8000 WHERE monster_id = 1071 AND grade = 1;
UPDATE monster_grades SET life = 8500 WHERE monster_id = 1071 AND grade = 2;
UPDATE monster_grades SET life = 9000 WHERE monster_id = 1071 AND grade = 3;
UPDATE monster_grades SET life = 9500 WHERE monster_id = 1071 AND grade = 4;
UPDATE monster_grades SET life = 10000 WHERE monster_id = 1071 AND grade = 5;
-- Tynril Consterné
UPDATE monster_grades SET life = 4000 WHERE monster_id = 1072 AND grade = 1;
UPDATE monster_grades SET life = 4300 WHERE monster_id = 1072 AND grade = 2;
UPDATE monster_grades SET life = 4600 WHERE monster_id = 1072 AND grade = 3;
UPDATE monster_grades SET life = 4900 WHERE monster_id = 1072 AND grade = 4;
UPDATE monster_grades SET life = 5200 WHERE monster_id = 1072 AND grade = 5;
-- Tynril Déconcerté
UPDATE monster_grades SET life = 4000 WHERE monster_id = 1085 AND grade = 1;
UPDATE monster_grades SET life = 4300 WHERE monster_id = 1085 AND grade = 2;
UPDATE monster_grades SET life = 4600 WHERE monster_id = 1085 AND grade = 3;
UPDATE monster_grades SET life = 4900 WHERE monster_id = 1085 AND grade = 4;
UPDATE monster_grades SET life = 5200 WHERE monster_id = 1085 AND grade = 5;
-- Tynril Perfide
UPDATE monster_grades SET life = 4000 WHERE monster_id = 1086 AND grade = 1;
UPDATE monster_grades SET life = 4300 WHERE monster_id = 1086 AND grade = 2;
UPDATE monster_grades SET life = 4600 WHERE monster_id = 1086 AND grade = 3;
UPDATE monster_grades SET life = 4900 WHERE monster_id = 1086 AND grade = 4;
UPDATE monster_grades SET life = 5200 WHERE monster_id = 1086 AND grade = 5;
-- Tynril Ahuri
UPDATE monster_grades SET life = 4000 WHERE monster_id = 1087 AND grade = 1;
UPDATE monster_grades SET life = 4300 WHERE monster_id = 1087 AND grade = 2;
UPDATE monster_grades SET life = 4600 WHERE monster_id = 1087 AND grade = 3;
UPDATE monster_grades SET life = 4900 WHERE monster_id = 1087 AND grade = 4;
UPDATE monster_grades SET life = 5200 WHERE monster_id = 1087 AND grade = 5;
-- Disciple Zoth
UPDATE monster_grades SET life = 1300 WHERE monster_id = 1099 AND grade = 1;
UPDATE monster_grades SET life = 1500 WHERE monster_id = 1099 AND grade = 2;
UPDATE monster_grades SET life = 1700 WHERE monster_id = 1099 AND grade = 3;
UPDATE monster_grades SET life = 1900 WHERE monster_id = 1099 AND grade = 4;
UPDATE monster_grades SET life = 2100 WHERE monster_id = 1099 AND grade = 5;
-- Gamine Zoth
UPDATE monster_grades SET life = 1700 WHERE monster_id = 1100 AND grade = 1;
UPDATE monster_grades SET life = 1900 WHERE monster_id = 1100 AND grade = 2;
UPDATE monster_grades SET life = 2100 WHERE monster_id = 1100 AND grade = 3;
UPDATE monster_grades SET life = 2300 WHERE monster_id = 1100 AND grade = 4;
UPDATE monster_grades SET life = 2500 WHERE monster_id = 1100 AND grade = 5;
-- Gamine Zoth
UPDATE monster_grades SET life = 1700 WHERE monster_id = 1101 AND grade = 1;
UPDATE monster_grades SET life = 1900 WHERE monster_id = 1101 AND grade = 2;
UPDATE monster_grades SET life = 2100 WHERE monster_id = 1101 AND grade = 3;
UPDATE monster_grades SET life = 2300 WHERE monster_id = 1101 AND grade = 4;
UPDATE monster_grades SET life = 2500 WHERE monster_id = 1101 AND grade = 5;
-- Guerrier Zoth
UPDATE monster_grades SET life = 1300 WHERE monster_id = 1102 AND grade = 1;
UPDATE monster_grades SET life = 1700 WHERE monster_id = 1102 AND grade = 2;
UPDATE monster_grades SET life = 2100 WHERE monster_id = 1102 AND grade = 3;
UPDATE monster_grades SET life = 2500 WHERE monster_id = 1102 AND grade = 4;
UPDATE monster_grades SET life = 2900 WHERE monster_id = 1102 AND grade = 5;
-- Guerrier Zoth
UPDATE monster_grades SET life = 1300 WHERE monster_id = 1103 AND grade = 1;
UPDATE monster_grades SET life = 1700 WHERE monster_id = 1103 AND grade = 2;
UPDATE monster_grades SET life = 2100 WHERE monster_id = 1103 AND grade = 3;
UPDATE monster_grades SET life = 2500 WHERE monster_id = 1103 AND grade = 4;
UPDATE monster_grades SET life = 2900 WHERE monster_id = 1103 AND grade = 5;
-- Maître Zoth
UPDATE monster_grades SET life = 2500 WHERE monster_id = 1104 AND grade = 1;
UPDATE monster_grades SET life = 3000 WHERE monster_id = 1104 AND grade = 2;
UPDATE monster_grades SET life = 3500 WHERE monster_id = 1104 AND grade = 3;
UPDATE monster_grades SET life = 4000 WHERE monster_id = 1104 AND grade = 4;
UPDATE monster_grades SET life = 4500 WHERE monster_id = 1104 AND grade = 5;
-- Sergent Zoth
UPDATE monster_grades SET life = 2100 WHERE monster_id = 1106 AND grade = 1;
UPDATE monster_grades SET life = 2400 WHERE monster_id = 1106 AND grade = 2;
UPDATE monster_grades SET life = 2700 WHERE monster_id = 1106 AND grade = 3;
UPDATE monster_grades SET life = 3000 WHERE monster_id = 1106 AND grade = 4;
UPDATE monster_grades SET life = 3300 WHERE monster_id = 1106 AND grade = 5;
-- Sergent Zoth
UPDATE monster_grades SET life = 2100 WHERE monster_id = 1107 AND grade = 1;
UPDATE monster_grades SET life = 2400 WHERE monster_id = 1107 AND grade = 2;
UPDATE monster_grades SET life = 2700 WHERE monster_id = 1107 AND grade = 3;
UPDATE monster_grades SET life = 3000 WHERE monster_id = 1107 AND grade = 4;
UPDATE monster_grades SET life = 3300 WHERE monster_id = 1107 AND grade = 5;
-- Jorbak
UPDATE monster_grades SET life = 5250 WHERE monster_id = 2772 AND grade = 1;
UPDATE monster_grades SET life = 5500 WHERE monster_id = 2772 AND grade = 2;
UPDATE monster_grades SET life = 5750 WHERE monster_id = 2772 AND grade = 3;
UPDATE monster_grades SET life = 6000 WHERE monster_id = 2772 AND grade = 4;
UPDATE monster_grades SET life = 6250 WHERE monster_id = 2772 AND grade = 5;

-- Points d'action et de mouvement restés à 1 sur des monstres qui doivent jouer
UPDATE monster_grades SET action_points = 5, movement_points = 4 WHERE monster_id = 53 AND grade = 1;
UPDATE monster_grades SET action_points = 6, movement_points = 5 WHERE monster_id = 53 AND grade = 3;
UPDATE monster_grades SET action_points = 6, movement_points = 6 WHERE monster_id = 594 AND grade = 1;
UPDATE monster_grades SET action_points = 7, movement_points = 7 WHERE monster_id = 594 AND grade = 2;
UPDATE monster_grades SET action_points = 8, movement_points = 8 WHERE monster_id = 594 AND grade = 3;
UPDATE monster_grades SET action_points = 9, movement_points = 9 WHERE monster_id = 594 AND grade = 4;
UPDATE monster_grades SET action_points = 10, movement_points = 10 WHERE monster_id = 594 AND grade = 5;
UPDATE monster_grades SET action_points = 5, movement_points = 3 WHERE monster_id = 826 AND grade = 1;
UPDATE monster_grades SET action_points = 5, movement_points = 3 WHERE monster_id = 826 AND grade = 2;
UPDATE monster_grades SET action_points = 5, movement_points = 3 WHERE monster_id = 826 AND grade = 3;
UPDATE monster_grades SET action_points = 5, movement_points = 3 WHERE monster_id = 826 AND grade = 4;
UPDATE monster_grades SET action_points = 5, movement_points = 3 WHERE monster_id = 826 AND grade = 5;

-- Sorts des monstres qui n'en avaient aucun
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level) VALUES
    (158, 1, 0, 261, 1),
    (158, 1, 1, 265, 1),
    (158, 2, 0, 261, 2),
    (158, 2, 1, 265, 2),
    (158, 3, 0, 261, 3),
    (158, 3, 1, 265, 3),
    (158, 4, 0, 261, 4),
    (158, 4, 1, 265, 4),
    (158, 5, 0, 261, 5),
    (158, 5, 1, 265, 5),
    (507, 1, 0, 691, 1),
    (507, 1, 1, 444, 1),
    (507, 1, 2, 72, 1),
    (507, 1, 3, 188, 1),
    (507, 1, 4, 37, 1),
    (507, 1, 5, 153, 1),
    (507, 1, 6, 530, 1),
    (507, 2, 0, 691, 2),
    (507, 2, 1, 444, 2),
    (507, 2, 2, 72, 2),
    (507, 2, 3, 188, 2),
    (507, 2, 4, 37, 2),
    (507, 2, 5, 153, 2),
    (507, 2, 6, 530, 2),
    (507, 3, 0, 691, 3),
    (507, 3, 1, 444, 3),
    (507, 3, 2, 72, 3),
    (507, 3, 3, 188, 3),
    (507, 3, 4, 37, 3),
    (507, 3, 5, 153, 3),
    (507, 3, 6, 530, 3),
    (507, 4, 0, 691, 4),
    (507, 4, 1, 444, 4),
    (507, 4, 2, 72, 4),
    (507, 4, 3, 188, 4),
    (507, 4, 4, 37, 4),
    (507, 4, 5, 153, 4),
    (507, 4, 6, 530, 4),
    (507, 5, 0, 691, 5),
    (507, 5, 1, 444, 5),
    (507, 5, 2, 72, 5),
    (507, 5, 3, 188, 5),
    (507, 5, 4, 37, 5),
    (507, 5, 5, 153, 5),
    (507, 5, 6, 530, 5),
    (511, 1, 0, 72, 1),
    (511, 1, 1, 697, 1),
    (511, 1, 2, 444, 1),
    (511, 1, 3, 188, 1),
    (511, 1, 4, 37, 1),
    (511, 1, 5, 153, 1),
    (511, 1, 6, 530, 1),
    (511, 2, 0, 72, 2),
    (511, 2, 1, 697, 2),
    (511, 2, 2, 444, 2),
    (511, 2, 3, 188, 2),
    (511, 2, 4, 37, 2),
    (511, 2, 5, 153, 2),
    (511, 2, 6, 530, 2),
    (511, 3, 0, 72, 3),
    (511, 3, 1, 697, 3),
    (511, 3, 2, 444, 3),
    (511, 3, 3, 188, 3),
    (511, 3, 4, 37, 3),
    (511, 3, 5, 153, 3),
    (511, 3, 6, 530, 3),
    (511, 4, 0, 72, 4),
    (511, 4, 1, 697, 4),
    (511, 4, 2, 444, 4),
    (511, 4, 3, 188, 4),
    (511, 4, 4, 37, 4),
    (511, 4, 5, 153, 4),
    (511, 4, 6, 530, 4),
    (511, 5, 0, 72, 5),
    (511, 5, 1, 697, 5),
    (511, 5, 2, 444, 5),
    (511, 5, 3, 188, 5),
    (511, 5, 4, 37, 5),
    (511, 5, 5, 153, 5),
    (511, 5, 6, 530, 5),
    (513, 1, 0, 72, 1),
    (513, 1, 1, 688, 1),
    (513, 1, 2, 444, 1),
    (513, 1, 3, 188, 1),
    (513, 1, 4, 37, 1),
    (513, 1, 5, 153, 1),
    (513, 1, 6, 530, 1),
    (513, 2, 0, 72, 2),
    (513, 2, 1, 688, 2),
    (513, 2, 2, 444, 2),
    (513, 2, 3, 188, 2),
    (513, 2, 4, 37, 2),
    (513, 2, 5, 153, 2),
    (513, 2, 6, 530, 2),
    (513, 3, 0, 72, 3),
    (513, 3, 1, 688, 3),
    (513, 3, 2, 444, 3),
    (513, 3, 3, 188, 3),
    (513, 3, 4, 37, 3),
    (513, 3, 5, 153, 3),
    (513, 3, 6, 530, 3),
    (513, 4, 0, 72, 4),
    (513, 4, 1, 688, 4),
    (513, 4, 2, 444, 4),
    (513, 4, 3, 188, 4),
    (513, 4, 4, 37, 4),
    (513, 4, 5, 153, 4),
    (513, 4, 6, 530, 4),
    (513, 5, 0, 72, 5),
    (513, 5, 1, 688, 5),
    (513, 5, 2, 444, 5),
    (513, 5, 3, 188, 5),
    (513, 5, 4, 37, 5),
    (513, 5, 5, 153, 5),
    (513, 5, 6, 530, 5),
    (594, 1, 0, 560, 1),
    (594, 1, 1, 564, 1),
    (594, 2, 0, 560, 2),
    (594, 2, 1, 564, 2),
    (594, 3, 0, 560, 3),
    (594, 3, 1, 564, 3),
    (594, 4, 0, 560, 4),
    (594, 4, 1, 564, 4),
    (594, 5, 0, 560, 5),
    (594, 5, 1, 564, 5),
    (826, 1, 0, 206, 1),
    (826, 1, 1, 470, 1),
    (826, 1, 2, 235, 1),
    (826, 2, 0, 206, 2),
    (826, 2, 1, 470, 2),
    (826, 2, 2, 235, 2),
    (826, 3, 0, 206, 3),
    (826, 3, 1, 470, 3),
    (826, 3, 2, 235, 3),
    (826, 4, 0, 206, 4),
    (826, 4, 1, 470, 4),
    (826, 4, 2, 235, 4),
    (826, 5, 0, 206, 5),
    (826, 5, 1, 470, 5),
    (826, 5, 2, 235, 5),
    (954, 1, 0, 767, 1),
    (954, 2, 0, 767, 2),
    (954, 3, 0, 767, 3),
    (954, 4, 0, 767, 4),
    (954, 5, 0, 767, 5),
    (1099, 1, 0, 1086, 1),
    (1099, 1, 1, 1087, 1),
    (1099, 2, 0, 1086, 2),
    (1099, 2, 1, 1087, 2),
    (1099, 3, 0, 1086, 3),
    (1099, 3, 1, 1087, 3),
    (1099, 4, 0, 1086, 4),
    (1099, 4, 1, 1087, 4),
    (1099, 5, 0, 1086, 5),
    (1099, 5, 1, 1087, 5),
    (1100, 1, 0, 1086, 1),
    (1100, 1, 1, 1087, 1),
    (1100, 2, 0, 1086, 2),
    (1100, 2, 1, 1087, 2),
    (1100, 3, 0, 1086, 3),
    (1100, 3, 1, 1087, 3),
    (1100, 4, 0, 1086, 4),
    (1100, 4, 1, 1087, 4),
    (1100, 5, 0, 1086, 5),
    (1100, 5, 1, 1087, 5),
    (1101, 1, 0, 1086, 1),
    (1101, 1, 1, 1087, 1),
    (1101, 2, 0, 1086, 2),
    (1101, 2, 1, 1087, 2),
    (1101, 3, 0, 1086, 3),
    (1101, 3, 1, 1087, 3),
    (1101, 4, 0, 1086, 4),
    (1101, 4, 1, 1087, 4),
    (1101, 5, 0, 1086, 5),
    (1101, 5, 1, 1087, 5),
    (1102, 1, 0, 1086, 1),
    (1102, 1, 1, 1087, 1),
    (1102, 2, 0, 1086, 2),
    (1102, 2, 1, 1087, 2),
    (1102, 3, 0, 1086, 3),
    (1102, 3, 1, 1087, 3),
    (1102, 4, 0, 1086, 4),
    (1102, 4, 1, 1087, 4),
    (1102, 5, 0, 1086, 5),
    (1102, 5, 1, 1087, 5),
    (1103, 1, 0, 1086, 1),
    (1103, 1, 1, 1087, 1),
    (1103, 2, 0, 1086, 2),
    (1103, 2, 1, 1087, 2),
    (1103, 3, 0, 1086, 3),
    (1103, 3, 1, 1087, 3),
    (1103, 4, 0, 1086, 4),
    (1103, 4, 1, 1087, 4),
    (1103, 5, 0, 1086, 5),
    (1103, 5, 1, 1087, 5),
    (1104, 1, 0, 1092, 1),
    (1104, 1, 1, 1093, 1),
    (1104, 2, 0, 1092, 2),
    (1104, 2, 1, 1093, 2),
    (1104, 3, 0, 1092, 3),
    (1104, 3, 1, 1093, 3),
    (1104, 4, 0, 1092, 4),
    (1104, 4, 1, 1093, 4),
    (1104, 5, 0, 1092, 5),
    (1104, 5, 1, 1093, 5),
    (1106, 1, 0, 1094, 1),
    (1106, 1, 1, 1095, 1),
    (1106, 2, 0, 1094, 2),
    (1106, 2, 1, 1095, 2),
    (1106, 3, 0, 1094, 3),
    (1106, 3, 1, 1095, 3),
    (1106, 4, 0, 1094, 4),
    (1106, 4, 1, 1095, 4),
    (1106, 5, 0, 1094, 5),
    (1106, 5, 1, 1095, 5),
    (1107, 1, 0, 1094, 1),
    (1107, 1, 1, 1095, 1),
    (1107, 2, 0, 1094, 2),
    (1107, 2, 1, 1095, 2),
    (1107, 3, 0, 1094, 3),
    (1107, 3, 1, 1095, 3),
    (1107, 4, 0, 1094, 4),
    (1107, 4, 1, 1095, 4),
    (1107, 5, 0, 1094, 5),
    (1107, 5, 1, 1095, 5),
    (1109, 1, 0, 460, 5),
    (1109, 1, 1, 623, 5),
    (1109, 2, 0, 460, 5),
    (1109, 2, 1, 623, 5),
    (1109, 3, 0, 460, 5),
    (1109, 3, 1, 623, 5),
    (1109, 4, 0, 460, 5),
    (1109, 4, 1, 623, 5),
    (1109, 5, 0, 460, 5),
    (1109, 5, 1, 623, 5),
    (1110, 1, 0, 460, 5),
    (1110, 1, 1, 623, 5),
    (1110, 2, 0, 460, 5),
    (1110, 2, 1, 623, 5),
    (1110, 3, 0, 460, 5),
    (1110, 3, 1, 623, 5),
    (1110, 4, 0, 460, 5),
    (1110, 4, 1, 623, 5),
    (1110, 5, 0, 460, 5),
    (1110, 5, 1, 623, 5);
