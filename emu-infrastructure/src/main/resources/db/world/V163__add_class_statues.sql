-- Chaque classe a sa statue à Incarnam et sur le continent (EMU129-348). Relevées sur les cartes du client : dessins 3670 à
-- 3690 à Incarnam, objets « Statue de classe » (1845 à 1862, et 2319 pour le Pandawa, dont la statue est à Pandala) ailleurs.
-- Les cellules sont celles où l'on arrive, au pied de la statue.
CREATE TABLE class_statues (
    breed_id         INTEGER NOT NULL PRIMARY KEY,
    incarnam_map_id  INTEGER NOT NULL REFERENCES maps (id),
    incarnam_cell_id INTEGER NOT NULL,
    astrub_map_id    INTEGER NOT NULL REFERENCES maps (id),
    astrub_cell_id   INTEGER NOT NULL
);

INSERT INTO class_statues (breed_id, incarnam_map_id, incarnam_cell_id, astrub_map_id, astrub_cell_id) VALUES
    (1, 10300, 323, 7398, 284),
    (2, 10284, 372, 7545, 325),
    (3, 10299, 271, 7442, 242),
    (4, 10285, 263, 7392, 297),
    (5, 10298, 300, 7332, 310),
    (6, 10276, 296, 7446, 314),
    (7, 10283, 299, 7361, 222),
    (8, 10294, 280, 7427, 267),
    (9, 10292, 284, 7378, 322),
    (10, 10279, 254, 7395, 372),
    (11, 10296, 243, 7336, 198),
    (12, 10289, 236, 8035, 370);

-- « Oui ! Je veux me rendre à Astrub. » (Avaulé Ganymede) menait au zaap : chacun arrive à la statue de sa classe.
DELETE FROM dialog_answer_effects WHERE answer_id = 3373;
INSERT INTO dialog_answer_services (answer_id, service) VALUES (3373, 'GO_TO_ASTRUB_STATUE');

-- Les chemins de l'Osamodas et de l'Enutrof étaient mêlés : la carte (-2,2) de l'un menait chez l'autre.
UPDATE map_exits SET target_map_id = 10323, target_cell_id = 303 WHERE map_id = 10284 AND cell_id = 276;
UPDATE map_exits SET target_map_id = 10299, target_cell_id = 436 WHERE map_id = 10330 AND cell_id = 434;

-- Passages qu'aucun soleil ne montre, entre Incarnam et le reste du monde : le Crâ tombait à Otomaï à deux pas de sa
-- statue, d'autres partaient à Astrub sans Ganymede, et des cases au pied des statues d'Astrub ramenaient à Incarnam, chez
-- une autre classe parfois, sans limite de niveau.
DELETE FROM map_exits WHERE (map_id = 10292 AND cell_id = 430)
    OR (map_id = 10286 AND cell_id = 225)
    OR (map_id = 10318 AND cell_id = 320)
    OR (map_id = 7361 AND cell_id = 192)
    OR (map_id = 7378 AND cell_id = 279)
    OR (map_id = 7395 AND cell_id = 357)
    OR (map_id = 7427 AND cell_id = 224)
    OR (map_id = 7446 AND cell_id = 271);
