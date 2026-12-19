-- Le Duty Free a sa propre super-zone, la 2, à côté du continent amaknien (0) et de la zone de départ (3,
-- Incarnam). Le client charge la carte du monde d'une super-zone depuis clips/maps/<super-zone>.swf : il fournit
-- 2.swf, l'enclos fortifié de trois cartes sur trois autour de 0,0 du Duty Free. Elle est aussi déclarée dans
-- lang/text/maps_fr.txt.
INSERT INTO super_areas (id, name) VALUES (2, 'Duty Free');

UPDATE areas SET super_area_id = 2 WHERE id = 48;
