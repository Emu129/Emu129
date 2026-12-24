-- Niveaux de grades de monstres alignés sur la lang du client (lang/text/monsters_fr.txt). L'ancien dump doublait
-- celui du grade 5 de plusieurs monstres (Chafer Lancier : 96 au lieu de 48) et donnait 39 à tous les Wo Wabbits.
-- Les Dopeuls (160 à 169), qui n'apparaissent pas en jeu, restent à revoir avec leurs autres caractéristiques.

-- Wo Wabbit
UPDATE monster_grades SET level = 35 WHERE monster_id = 97 AND grade = 1;
UPDATE monster_grades SET level = 37 WHERE monster_id = 97 AND grade = 2;
UPDATE monster_grades SET level = 41 WHERE monster_id = 97 AND grade = 4;
UPDATE monster_grades SET level = 43 WHERE monster_id = 97 AND grade = 5;
-- Chafer Lancier
UPDATE monster_grades SET level = 48 WHERE monster_id = 290 AND grade = 5;
-- Chafer Archer
UPDATE monster_grades SET level = 48 WHERE monster_id = 291 AND grade = 5;
-- Chafer d'élite
UPDATE monster_grades SET level = 52 WHERE monster_id = 292 AND grade = 5;
-- Fantôme Ardent
UPDATE monster_grades SET level = 73 WHERE monster_id = 378 AND grade = 5;
-- Fantôme Brave
UPDATE monster_grades SET level = 73 WHERE monster_id = 379 AND grade = 5;
-- La Ouassingue
UPDATE monster_grades SET level = 48 WHERE monster_id = 495 AND grade = 5;
-- Craqueboule d'Or
UPDATE monster_grades SET level = 40 WHERE monster_id = 702 AND grade = 4;
-- Dike Tarak (copie)
UPDATE monster_grades SET level = 5 WHERE monster_id = 771 AND grade = 4;
-- Tofoune
UPDATE monster_grades SET level = 48 WHERE monster_id = 804 AND grade = 5;
-- Tofu Mutant
UPDATE monster_grades SET level = 28 WHERE monster_id = 805 AND grade = 5;
-- Tofuzmo
UPDATE monster_grades SET level = 48 WHERE monster_id = 807 AND grade = 5;
-- Prespic
UPDATE monster_grades SET level = 5 WHERE monster_id = 2767 AND grade = 1;
UPDATE monster_grades SET level = 5 WHERE monster_id = 2767 AND grade = 2;

-- Chafer Lancier : points de vie et expérience officiels de Dofus Retro, comme les autres monstres depuis V30.
UPDATE monster_grades SET life = 390, experience = 8500 WHERE monster_id = 290 AND grade = 1;
UPDATE monster_grades SET life = 410, experience = 9000 WHERE monster_id = 290 AND grade = 2;
UPDATE monster_grades SET life = 430, experience = 9500 WHERE monster_id = 290 AND grade = 3;
UPDATE monster_grades SET life = 450, experience = 10000 WHERE monster_id = 290 AND grade = 4;
UPDATE monster_grades SET life = 470, experience = 10500 WHERE monster_id = 290 AND grade = 5;

-- Tofu du donjon des Tofus (43) : l'expérience officielle du Tofu (98) aux mêmes niveaux. Il en gardait une de
-- l'ancien dump, vingt fois trop faible.
UPDATE monster_grades SET experience = 101 WHERE monster_id = 43 AND grade = 2;
UPDATE monster_grades SET experience = 182 WHERE monster_id = 43 AND grade = 3;
UPDATE monster_grades SET experience = 263 WHERE monster_id = 43 AND grade = 4;
UPDATE monster_grades SET experience = 344 WHERE monster_id = 43 AND grade = 5;
UPDATE monster_grades SET experience = 425 WHERE monster_id = 43 AND grade = 6;
