-- Donjon d'Incarnam (EMU129-462) : 5, 6, 7 et 8 monstres dans ses quatre salles, comme dans le Retro. Compositions du
-- guide de xixou.io ; les grades ajoutés suivent ceux des monstres déjà dans ces salles.
DELETE FROM fixed_monster_group_members
WHERE group_id IN (SELECT id FROM fixed_monster_groups WHERE map_id = 10362) AND monster_id = 986;

INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade)
-- Salle 1 : Petit Tofu.
SELECT id, 4, 970, 1, 3 FROM fixed_monster_groups WHERE map_id = 10360
UNION ALL
-- Salle 3 : Chafer Prépubère et Jeune Boufton Noir, à la place du Bworkepik (niveau 22 au moins).
SELECT id, 0, 996, 1, 1 FROM fixed_monster_groups WHERE map_id = 10362
UNION ALL
SELECT id, 6, 973, 3, 4 FROM fixed_monster_groups WHERE map_id = 10362
UNION ALL
-- Salle 4 : Larve Orange Immature.
SELECT id, 7, 976, 1, 2 FROM fixed_monster_groups WHERE map_id = 10363;
