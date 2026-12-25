-- Monstres que V61 a dotés d'une vie et de sorts, mais que StarLoco laisse à 1 PA et 1 PM : ils ne pouvaient rien
-- lancer (EMU129-126). Les Zoths du village prennent les points de leur jumeau de la savane, les gardes de Pandala ceux
-- des autres gardes. Le bestiaire Retro (xixou.io) donne les mêmes au Sergent Zoth et au Garde de Feudala.

-- Disciple Zoth
UPDATE monster_grades SET action_points = 10, movement_points = 5 WHERE monster_id = 1099;
-- Gamine Zoth
UPDATE monster_grades SET action_points = 10, movement_points = 4 WHERE monster_id IN (1100, 1101);
-- Guerrier Zoth
UPDATE monster_grades SET action_points = 10, movement_points = 3 WHERE monster_id IN (1102, 1103);
-- Maître Zoth
UPDATE monster_grades SET action_points = 12, movement_points = 4 WHERE monster_id = 1104;
-- Sergent Zoth
UPDATE monster_grades SET action_points = 10, movement_points = 4 WHERE monster_id IN (1106, 1107);
-- Gardes d'Akwadala, d'Aerdala, de Terrdala et de Feudala
UPDATE monster_grades SET action_points = 10, movement_points = 3 WHERE monster_id IN (507, 509, 511, 513);
-- Moumoule : bestiaire Retro
UPDATE monster_grades SET action_points = 8, movement_points = 8 WHERE monster_id = 954;
-- Flammèches de grade 6 : comme leurs autres grades
UPDATE monster_grades SET action_points = 6, movement_points = 2 WHERE monster_id IN (242, 243, 244, 245) AND grade = 6;

-- Garde d'Aerdala (509) : trois grades sur cinq n'avaient aucun sort, ils prennent ceux de son jumeau (508).
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT 509, twin.grade, twin.position, twin.spell_id, twin.spell_level
FROM monster_grade_spells twin
WHERE twin.monster_id = 508
  AND twin.grade IN (SELECT grade FROM monster_grades WHERE monster_id = 509)
  AND twin.grade NOT IN (SELECT grade FROM monster_grade_spells WHERE monster_id = 509);
