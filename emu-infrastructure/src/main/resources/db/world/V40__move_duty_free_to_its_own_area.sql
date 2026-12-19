-- La zone Duty Free n'est ni à Amakna ni à Incarnam : elle a sa propre zone (aussi ajoutée à
-- lang/text/maps_fr.txt), toujours sur le continent pour que le client garde sa carte du monde.
INSERT INTO areas (id, super_area_id, name) VALUES (48, 0, 'Duty Free');

UPDATE sub_areas SET area_id = 48 WHERE id = 537;
