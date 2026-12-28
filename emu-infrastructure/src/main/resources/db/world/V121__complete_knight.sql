-- Chevalier de niveau 200, qui défend les neutres agressés (EMU129-206) : ce grade n'avait qu'un point de vie et aucun
-- sort. Sa vie, ses PA et ses PM suivent la progression régulière des cinq autres (375 points de vie, 1 PA et 1 PM par
-- grade) ; ses sorts sont les mêmes, au niveau suivant quand il existe.
UPDATE monster_grades SET life = 2175, action_points = 10, movement_points = 9
WHERE monster_id = 394 AND grade = 6;

INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT s.monster_id, 6, s.position, s.spell_id,
       (SELECT MAX(l.grade) FROM spell_levels l WHERE l.spell_id = s.spell_id AND l.grade <= 6)
FROM monster_grade_spells s
WHERE s.monster_id = 394 AND s.grade = 5;
