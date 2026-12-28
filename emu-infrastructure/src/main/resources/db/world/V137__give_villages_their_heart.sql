-- Un village de conquête n'a pas de prisme (EMU129-255) : il se prend en battant son cœur. Le client a deux cœurs par
-- village, un pour chaque cité ; celui du camp qui tient le village se dresse au fond de la salle.
ALTER TABLE conquest_villages RENAME COLUMN prism_map_id TO heart_map_id;
ALTER TABLE conquest_villages RENAME COLUMN prism_cell_id TO heart_cell_id;
ALTER TABLE conquest_villages ADD COLUMN bonta_heart_id INTEGER REFERENCES monsters (id);
ALTER TABLE conquest_villages ADD COLUMN brakmar_heart_id INTEGER REFERENCES monsters (id);
UPDATE conquest_villages SET bonta_heart_id = 363, brakmar_heart_id = 364 WHERE sub_area_id = 62;
UPDATE conquest_villages SET bonta_heart_id = 283, brakmar_heart_id = 284 WHERE sub_area_id = 76;
UPDATE conquest_villages SET bonta_heart_id = 540, brakmar_heart_id = 542 WHERE sub_area_id = 115;
UPDATE conquest_villages SET bonta_heart_id = 538, brakmar_heart_id = 545 WHERE sub_area_id = 116;
UPDATE conquest_villages SET bonta_heart_id = 541, brakmar_heart_id = 544 WHERE sub_area_id = 117;
UPDATE conquest_villages SET bonta_heart_id = 539, brakmar_heart_id = 543 WHERE sub_area_id = 118;
UPDATE conquest_villages SET bonta_heart_id = 1110, brakmar_heart_id = 1109 WHERE sub_area_id = 468;

-- Le cœur se tient là où était le prisme ; selon le camp du village, le serveur montre celui de Bonta ou son double.
INSERT INTO fixed_monster_groups (id, map_id, cell_id, motionless)
    SELECT (SELECT MAX(id) FROM fixed_monster_groups) + ROW_NUMBER() OVER (ORDER BY sub_area_id),
           heart_map_id, heart_cell_id, TRUE
    FROM conquest_villages;
INSERT INTO fixed_monster_group_members (group_id, position, monster_id, min_grade, max_grade)
    SELECT g.id, 0, v.bonta_heart_id, 1, 1
    FROM conquest_villages v JOIN fixed_monster_groups g ON g.map_id = v.heart_map_id AND g.cell_id = v.heart_cell_id;

-- Un cœur ne bouge ni n'attaque : il n'a aucun PA. Comme deux d'entre eux l'avaient déjà, aucun n'a de caractéristiques
-- (c'était la valeur passe-partout de l'ancien dump) ni de sorts.
UPDATE monster_grades SET strength = 0, intelligence = 0, chance = 0, initiative = 0
WHERE monster_id IN (SELECT bonta_heart_id FROM conquest_villages UNION SELECT brakmar_heart_id FROM conquest_villages);
DELETE FROM monster_grade_spells
WHERE monster_id IN (SELECT bonta_heart_id FROM conquest_villages UNION SELECT brakmar_heart_id FROM conquest_villages);
