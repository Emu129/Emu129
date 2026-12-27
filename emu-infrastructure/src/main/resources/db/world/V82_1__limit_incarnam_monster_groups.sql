-- Groupes de monstres d'Incarnam (EMU129-191) : quatre monstres au plus par groupe.
UPDATE map_monster_spawns SET max_group_size = 4
WHERE max_group_size > 4
  AND map_id IN (SELECT m.id FROM maps m JOIN sub_areas s ON s.id = m.sub_area_id WHERE s.area_id = 45);

-- Les dix cartes de l'épouvantail d'Incarnam (999), dans les pitons rocheux : un seul monstre, toujours au même
-- endroit, à la place des groupes tirés au hasard. L'identifiant du groupe est celui de sa carte.
DELETE FROM map_monster_candidates
WHERE map_id IN (10305, 10321, 10322, 10324, 10326, 10327, 10328, 10329, 10330, 10331);
DELETE FROM map_monster_spawns
WHERE map_id IN (10305, 10321, 10322, 10324, 10326, 10327, 10328, 10329, 10330, 10331);

-- Un groupe immobile ne se promène pas autour de sa place ; les gardiens de donjon continuent de le faire.
ALTER TABLE fixed_monster_groups ADD COLUMN motionless BOOLEAN NOT NULL DEFAULT FALSE;

INSERT INTO fixed_monster_groups (id, map_id, cell_id, motionless) VALUES
    (10305, 10305, 279, TRUE),
    (10321, 10321, 279, TRUE),
    (10322, 10322, 279, TRUE),
    (10324, 10324, 279, TRUE),
    (10326, 10326, 279, TRUE),
    (10327, 10327, 279, TRUE),
    (10328, 10328, 279, TRUE),
    (10329, 10329, 279, TRUE),
    (10330, 10330, 279, TRUE),
    (10331, 10331, 279, TRUE);

INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade) VALUES
    (10305, 0, 999, 1, 1),
    (10321, 0, 999, 1, 1),
    (10322, 0, 999, 1, 1),
    (10324, 0, 999, 1, 1),
    (10326, 0, 999, 1, 1),
    (10327, 0, 999, 1, 1),
    (10328, 0, 999, 1, 1),
    (10329, 0, 999, 1, 1),
    (10330, 0, 999, 1, 1),
    (10331, 0, 999, 1, 1);
