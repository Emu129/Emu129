-- Les monstres immobiles (coquilles, totems, branches, arbres) avaient -1 PM ou PA : le serveur refusait leurs
-- grades, et le combat s'arrêtait net quand on les invoquait. Ils ont simplement 0 point.
UPDATE monster_grades SET movement_points = 0 WHERE movement_points < 0;
UPDATE monster_grades SET action_points = 0 WHERE action_points < 0;
