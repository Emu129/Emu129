-- Seize salles de donjon restées sans monstre depuis l'import des cartes (EMU129-336) : on les traversait sans combat.

-- Donjon des Firefoux : six salles de huit monstres, à faire dans l'ordre de son choix avant Péki Péki. Compositions du
-- guide de JeuxOnLine. Sa salle 1 suit celle du Touchparak (8338) et sa salle 5 précède Dikaprio (8344) ; il ne dit pas
-- quelles cartes sont les quatre autres.
INSERT INTO fixed_monster_groups (id, map_id, cell_id, motionless, return_seconds) VALUES
    (10383, 8338, 239, FALSE, NULL), (10384, 8340, 239, FALSE, NULL), (10385, 8342, 238, FALSE, NULL),
    (10386, 8345, 239, FALSE, NULL), (10387, 8344, 238, FALSE, NULL), (10388, 8347, 239, FALSE, NULL);

-- 527 Yokai, 528 Soryo et 529 Maho Firefoux, 535 Léopardo, 599 Zilla.
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    (10383, 0, 599, 1, 5), (10383, 1, 527, 1, 5), (10383, 2, 527, 1, 5), (10383, 3, 529, 1, 5),
    (10383, 4, 529, 1, 5), (10383, 5, 528, 1, 5), (10383, 6, 528, 1, 5), (10383, 7, 528, 1, 5),
    (10384, 0, 599, 1, 5), (10384, 1, 527, 1, 5), (10384, 2, 527, 1, 5), (10384, 3, 535, 1, 5),
    (10384, 4, 535, 1, 5), (10384, 5, 535, 1, 5), (10384, 6, 529, 1, 5), (10384, 7, 529, 1, 5),
    (10385, 0, 599, 1, 5), (10385, 1, 527, 1, 5), (10385, 2, 527, 1, 5), (10385, 3, 527, 1, 5),
    (10385, 4, 528, 1, 5), (10385, 5, 528, 1, 5), (10385, 6, 535, 1, 5), (10385, 7, 535, 1, 5),
    (10386, 0, 599, 1, 5), (10386, 1, 529, 1, 5), (10386, 2, 529, 1, 5), (10386, 3, 529, 1, 5),
    (10386, 4, 535, 1, 5), (10386, 5, 535, 1, 5), (10386, 6, 528, 1, 5), (10386, 7, 528, 1, 5),
    (10387, 0, 599, 1, 5), (10387, 1, 529, 1, 5), (10387, 2, 529, 1, 5), (10387, 3, 529, 1, 5),
    (10387, 4, 529, 1, 5), (10387, 5, 528, 1, 5), (10387, 6, 528, 1, 5), (10387, 7, 528, 1, 5),
    (10388, 0, 599, 1, 5), (10388, 1, 527, 1, 5), (10388, 2, 527, 1, 5), (10388, 3, 527, 1, 5),
    (10388, 4, 535, 1, 5), (10388, 5, 535, 1, 5), (10388, 6, 535, 1, 5), (10388, 7, 535, 1, 5);

-- Ailleurs, des groupes au hasard, avec les espèces publiées par le projet StarLoco pour ces cartes : quatre salles du
-- labyrinthe du Koulosse, deux de celui du Skeunk (réglées comme leur voisine 8975), les trois cachots des Bworks, et le
-- sous-sol où l'on tombe depuis la deuxième salle des Scarafeuilles.
-- On repart de zéro au cas où un maître du jeu aurait déjà réglé l'une de ces cartes.
DELETE FROM map_monster_candidates
WHERE map_id IN (8956, 8959, 8960, 8961, 8974, 8976, 9761, 9762, 9763, 9777);
DELETE FROM map_monster_spawns
WHERE map_id IN (8956, 8959, 8960, 8961, 8974, 8976, 9761, 9762, 9763, 9777);
INSERT INTO map_monster_spawns (map_id, group_count, max_group_size) VALUES
    (8956, 2, 8), (8959, 2, 8), (8960, 2, 8), (8961, 2, 8), (8974, 3, 8), (8976, 3, 8),
    (9761, 1, 2), (9762, 1, 2), (9763, 1, 2), (9777, 3, 1);

INSERT INTO map_monster_candidates (map_id, position, monster_id, grade)
SELECT s.map_id, ROW_NUMBER() OVER (PARTITION BY s.map_id ORDER BY g.monster_id, g.grade) - 1, g.monster_id, g.grade
FROM map_monster_spawns s JOIN monster_grades g
    ON (s.map_id IN (8956, 8959, 8960, 8961) AND g.monster_id IN (671, 672, 747))
    OR (s.map_id IN (8974, 8976) AND g.monster_id IN (747, 749, 755, 756, 783, 784, 785, 786))
    OR (s.map_id IN (9761, 9762, 9763) AND g.monster_id = 791)
    OR (s.map_id = 9777 AND g.monster_id IN (795, 798))
WHERE g.grade BETWEEN 1 AND 5;

-- Comme dans les autres salles de donjon, aucun archimonstre.
INSERT INTO archmonster_barred_maps (map_id)
SELECT map_id FROM map_monster_spawns
WHERE map_id IN (8956, 8959, 8960, 8961, 8974, 8976, 9761, 9762, 9763, 9777)
    AND map_id NOT IN (SELECT map_id FROM archmonster_barred_maps);

-- Les fiches du site montrent ces salles à leur place. Celles des Firefoux se font dans l'ordre de son choix.
UPDATE dungeon_guides SET free_order = TRUE WHERE dungeon_id = 14;
DELETE FROM dungeon_guide_rooms WHERE (dungeon_id = 14 AND position > 0) OR (dungeon_id = 28 AND position > 8);
INSERT INTO dungeon_guide_rooms (dungeon_id, position, map_id) VALUES
    (14, 1, 8338), (14, 2, 8340), (14, 3, 8342), (14, 4, 8345), (14, 5, 8344), (14, 6, 8347), (14, 7, 8357),
    (28, 9, 8974), (28, 10, 8975), (28, 11, 8976), (28, 12, 8977);
