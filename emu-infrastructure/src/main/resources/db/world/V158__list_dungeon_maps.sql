-- Les cartes de donjon (EMU129-332) : un combat y propose deux challenges. dungeon_rooms n'a que les salles où une victoire
-- mène à la suivante ; il y manque les labyrinthes, les antres et la dernière salle de plusieurs donjons.
CREATE TABLE dungeon_maps (
    map_id INTEGER NOT NULL PRIMARY KEY REFERENCES maps (id)
);

-- Hors donjon malgré leur suite : Dark Vlad, les deux mines, Moon, les combats en mer et le Dardondakal.
-- La carte 9646 est une salle du donjon des Canidés rangée ailleurs.
INSERT INTO dungeon_maps (map_id)
SELECT map_id FROM dungeon_rooms
WHERE map_id NOT IN (325, 1687, 1836, 10256, 10417, 10418, 10419, 15224)
UNION
SELECT first_room_map_id FROM dungeons
UNION
SELECT m.id FROM maps m JOIN sub_areas s ON s.id = m.sub_area_id
WHERE m.id = 9646 OR s.name LIKE '//Donjon%' OR s.name LIKE 'Donjon%' OR s.name LIKE '//Repaire de Skeunk%'
    OR s.name LIKE '//Caverne du Koulosse%' OR s.name LIKE '%gelaxième dimension%'
    OR s.name IN ('Le donjon de Nowel', 'La bibliothèque du Maître Corbac', 'Le laboratoire du Tynril',
        '//Labyrinthe du Dragon Cochon', 'Le labyrinthe du Minotoror', 'L''arche d''Otomaï',
        'Belvédère d''Ilyzaelle', 'Sanctuaire de Qu''Tan', 'Sanctuaire de Pandala');
