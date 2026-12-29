-- Nowel du Dofus Retro (EMU129-316).
-- Généré par tools/generate_retro_content_migration.py avec tools/retro_content/christmas.json :
-- textes du Dofus Retro 1.50 et base publique de StarLoco. Estimé, faute de source : expérience et kamas des monstres, niveaux de chasseur.

INSERT INTO monsters (id, name, gfx_id, color_1, color_2, color_3, alignment, min_kamas, max_kamas, capturable) VALUES
    (2819, 'Minotoboule de Nowel', 1254, NULL, NULL, NULL, -1, 1000, 2000, FALSE);

INSERT INTO monster_grades VALUES
    (2819, 1, 400, 6000, 13, 5, 4280, 500000, 300, 200, 300, 300, 300, 60, 20, 10, 50, 40, 125, 125, 0, 0, 0),
    (2819, 2, 410, 6100, 13, 5, 4420, 525000, 330, 220, 330, 330, 330, 60, 20, 10, 50, 40, 131, 131, 0, 0, 0),
    (2819, 3, 420, 6200, 13, 5, 4560, 550000, 360, 240, 360, 360, 360, 60, 20, 10, 50, 40, 137, 137, 0, 0, 0),
    (2819, 4, 430, 6300, 13, 5, 4700, 575000, 390, 260, 390, 390, 390, 60, 20, 10, 50, 40, 143, 143, 0, 0, 0),
    (2819, 5, 440, 6400, 13, 5, 4840, 600000, 420, 280, 420, 420, 420, 60, 20, 10, 50, 40, 150, 150, 0, 0, 0);

INSERT INTO monster_grade_spells VALUES
    (2819, 1, 0, 616, 1),
    (2819, 1, 1, 1943, 1),
    (2819, 1, 2, 1944, 1),
    (2819, 1, 3, 1945, 1),
    (2819, 2, 0, 616, 2),
    (2819, 2, 1, 1943, 2),
    (2819, 2, 2, 1944, 2),
    (2819, 2, 3, 1945, 2),
    (2819, 3, 0, 616, 3),
    (2819, 3, 1, 1943, 3),
    (2819, 3, 2, 1944, 3),
    (2819, 3, 3, 1945, 3),
    (2819, 4, 0, 616, 4),
    (2819, 4, 1, 1943, 4),
    (2819, 4, 2, 1944, 4),
    (2819, 4, 3, 1945, 4),
    (2819, 5, 0, 616, 5),
    (2819, 5, 1, 1943, 5),
    (2819, 5, 2, 1944, 5),
    (2819, 5, 3, 1945, 5);

INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability, drop_condition, condition_value) VALUES
    (2819, 6962, 100.0, 0, 1, 'PERMANENT', 'NONE', NULL),
    (2819, 6963, 100.0, 0, 1, 'PERMANENT', 'NONE', NULL),
    (2819, 10921, 100.0, 0, 1, 'PERMANENT', 'NONE', NULL),
    (2819, 11732, 100.0, 0, 1, 'PERMANENT', 'NONE', NULL);
