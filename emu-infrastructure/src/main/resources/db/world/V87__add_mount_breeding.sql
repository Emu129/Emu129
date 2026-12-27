-- Élevage des dragodindes : objets d'élevage, générations des races et enclos où les dragodindes vivent en liberté.

-- Génération d'une race (1 à 10) : elle fixe l'énergie et la maturité maximales. La Dorée fait exception, avec
-- autant de maturité qu'une dixième génération (JeuxOnLine, « Les Dragodindes »).
ALTER TABLE mount_models ADD COLUMN generation INTEGER NOT NULL DEFAULT 1 CHECK (generation BETWEEN 1 AND 10);
ALTER TABLE mount_models ADD COLUMN max_maturity INTEGER NOT NULL DEFAULT 1000 CHECK (max_maturity > 0);

UPDATE mount_models SET generation = 2, max_maturity = 2000
WHERE id IN (33, 38, 46);
UPDATE mount_models SET generation = 3, max_maturity = 3000
WHERE id IN (3, 17);
UPDATE mount_models SET generation = 4, max_maturity = 4000
WHERE id IN (12, 34, 36, 42, 44, 51, 62);
UPDATE mount_models SET generation = 5, max_maturity = 5000
WHERE id IN (19, 22);
UPDATE mount_models SET generation = 6, max_maturity = 6000
WHERE id IN (40, 41, 48, 49, 53, 54, 64, 65, 70, 71, 76);
UPDATE mount_models SET generation = 7, max_maturity = 7000
WHERE id IN (15, 16);
UPDATE mount_models SET generation = 8, max_maturity = 8000
WHERE id IN (9, 11, 37, 39, 45, 47, 52, 61, 63, 66, 67, 68, 69, 72, 73);
UPDATE mount_models SET generation = 9, max_maturity = 9000
WHERE id IN (21, 23);
UPDATE mount_models SET generation = 10, max_maturity = 10000
WHERE id IN (35, 43, 50, 55, 56, 57, 58, 59, 60, 77, 78, 79, 80, 82, 83, 84, 85, 86, 87);
UPDATE mount_models SET max_maturity = 10000 WHERE id = 18;

-- Objets d'élevage (type 93) : ce que chacun travaille et le nombre d'usages qu'il supporte (effet 812).
CREATE TABLE breeding_items (
    template_id INTEGER     NOT NULL PRIMARY KEY REFERENCES item_templates (id),
    kind        VARCHAR(20) NOT NULL CHECK (kind IN ('SLAPPER', 'STROKER', 'LIGHTNING_THROWER', 'DRAGOBUTT',
                                                     'DRINKING_TROUGH', 'MANGER')),
    durability  INTEGER     NOT NULL CHECK (durability > 0)
);

INSERT INTO breeding_items (template_id, kind, durability) VALUES
    (7590, 'DRINKING_TROUGH', 100),
    (7591, 'DRINKING_TROUGH', 270),
    (7592, 'DRINKING_TROUGH', 450),
    (7593, 'DRINKING_TROUGH', 150),
    (7594, 'DRINKING_TROUGH', 3000),
    (7595, 'DRINKING_TROUGH', 200),
    (7596, 'DRINKING_TROUGH', 1500),
    (7597, 'DRINKING_TROUGH', 1500),
    (7598, 'DRINKING_TROUGH', 3000),
    (7599, 'DRINKING_TROUGH', 5000),
    (7600, 'DRINKING_TROUGH', 300),
    (7601, 'DRINKING_TROUGH', 400),
    (7602, 'DRINKING_TROUGH', 600),
    (7603, 'DRINKING_TROUGH', 5000),
    (7604, 'DRINKING_TROUGH', 9000),
    (7605, 'DRINKING_TROUGH', 1500),
    (7606, 'MANGER', 1500),
    (7607, 'MANGER', 100),
    (7608, 'MANGER', 270),
    (7609, 'MANGER', 1500),
    (7610, 'MANGER', 450),
    (7611, 'MANGER', 5000),
    (7612, 'MANGER', 450),
    (7613, 'MANGER', 3000),
    (7614, 'MANGER', 150),
    (7615, 'MANGER', 200),
    (7616, 'MANGER', 1500),
    (7617, 'MANGER', 600),
    (7618, 'MANGER', 400),
    (7619, 'MANGER', 600),
    (7620, 'MANGER', 5000),
    (7621, 'MANGER', 5000),
    (7622, 'STROKER', 150),
    (7623, 'STROKER', 100),
    (7624, 'STROKER', 100),
    (7625, 'SLAPPER', 1500),
    (7626, 'SLAPPER', 150),
    (7627, 'SLAPPER', 270),
    (7628, 'STROKER', 1500),
    (7629, 'SLAPPER', 1500),
    (7634, 'DRAGOBUTT', 1500),
    (7635, 'DRAGOBUTT', 100),
    (7636, 'DRAGOBUTT', 100),
    (7637, 'DRAGOBUTT', 150),
    (7673, 'DRINKING_TROUGH', 9000),
    (7674, 'DRINKING_TROUGH', 9000),
    (7675, 'DRINKING_TROUGH', 350),
    (7676, 'DRINKING_TROUGH', 9000),
    (7677, 'DRINKING_TROUGH', 3000),
    (7678, 'DRINKING_TROUGH', 600),
    (7679, 'DRINKING_TROUGH', 9000),
    (7682, 'DRINKING_TROUGH', 250),
    (7683, 'MANGER', 9000),
    (7684, 'MANGER', 9000),
    (7685, 'MANGER', 9000),
    (7686, 'MANGER', 9000),
    (7687, 'MANGER', 500),
    (7688, 'MANGER', 9000),
    (7689, 'MANGER', 250),
    (7690, 'MANGER', 350),
    (7691, 'DRAGOBUTT', 700),
    (7692, 'DRAGOBUTT', 9000),
    (7693, 'DRAGOBUTT', 450),
    (7694, 'DRAGOBUTT', 9000),
    (7695, 'DRAGOBUTT', 1500),
    (7696, 'DRAGOBUTT', 3000),
    (7697, 'DRAGOBUTT', 350),
    (7698, 'DRAGOBUTT', 5000),
    (7699, 'DRAGOBUTT', 3000),
    (7700, 'DRAGOBUTT', 8000),
    (7733, 'STROKER', 100),
    (7734, 'STROKER', 100),
    (7735, 'STROKER', 100),
    (7736, 'STROKER', 100),
    (7737, 'STROKER', 350),
    (7738, 'STROKER', 500),
    (7739, 'STROKER', 1500),
    (7740, 'STROKER', 1500),
    (7741, 'STROKER', 1500),
    (7742, 'STROKER', 1500),
    (7743, 'STROKER', 3000),
    (7744, 'STROKER', 5000),
    (7745, 'STROKER', 9000),
    (7746, 'STROKER', 9000),
    (7755, 'SLAPPER', 3000),
    (7756, 'SLAPPER', 5000),
    (7757, 'SLAPPER', 450),
    (7758, 'SLAPPER', 3000),
    (7759, 'SLAPPER', 100),
    (7760, 'SLAPPER', 200),
    (7761, 'SLAPPER', 1500),
    (7762, 'SLAPPER', 600),
    (7763, 'SLAPPER', 300),
    (7764, 'SLAPPER', 400),
    (7765, 'SLAPPER', 5000),
    (7766, 'SLAPPER', 9000),
    (7767, 'SLAPPER', 9000),
    (7768, 'SLAPPER', 9000),
    (7769, 'SLAPPER', 350),
    (7770, 'SLAPPER', 9000),
    (7771, 'SLAPPER', 250),
    (7772, 'SLAPPER', 3000),
    (7773, 'SLAPPER', 500),
    (7774, 'SLAPPER', 8000),
    (7775, 'LIGHTNING_THROWER', 100),
    (7776, 'LIGHTNING_THROWER', 270),
    (7777, 'LIGHTNING_THROWER', 1500),
    (7778, 'LIGHTNING_THROWER', 3000),
    (7779, 'LIGHTNING_THROWER', 5000),
    (7780, 'LIGHTNING_THROWER', 450),
    (7781, 'LIGHTNING_THROWER', 3000),
    (7782, 'LIGHTNING_THROWER', 150),
    (7783, 'LIGHTNING_THROWER', 200),
    (7784, 'LIGHTNING_THROWER', 1500),
    (7785, 'LIGHTNING_THROWER', 300),
    (7786, 'LIGHTNING_THROWER', 400),
    (7787, 'LIGHTNING_THROWER', 600),
    (7788, 'LIGHTNING_THROWER', 5000),
    (7789, 'LIGHTNING_THROWER', 8000),
    (7790, 'LIGHTNING_THROWER', 9000),
    (7791, 'LIGHTNING_THROWER', 9000),
    (7792, 'LIGHTNING_THROWER', 350),
    (7793, 'LIGHTNING_THROWER', 9000),
    (7794, 'LIGHTNING_THROWER', 3000),
    (7795, 'LIGHTNING_THROWER', 500),
    (7796, 'LIGHTNING_THROWER', 9000),
    (7797, 'LIGHTNING_THROWER', 250),
    (7798, 'LIGHTNING_THROWER', 1500);

-- L'enclos de la carte 957 n'en est pas un : ni barrière ni sol d'enclos dans le dessin du client. Celui de
-- Brâkmar (8851), aux mangeoires, manquait.
DELETE FROM mount_parks WHERE map_id = 957;
INSERT INTO mount_parks (map_id, cell_id, size) VALUES (8851, 578, 10);

-- Dans un enclos public, chacun laisse jusqu'à dix dragodindes. spawn_cell_id : la cellule où elles entrent.
ALTER TABLE mount_parks ADD COLUMN spawn_cell_id INTEGER NOT NULL DEFAULT 0 CHECK (spawn_cell_id >= 0);
UPDATE mount_parks SET size = 10;
UPDATE mount_parks SET spawn_cell_id = 567 WHERE map_id = 8743;
UPDATE mount_parks SET spawn_cell_id = 543 WHERE map_id = 8744;
UPDATE mount_parks SET spawn_cell_id = 271 WHERE map_id = 8745;
UPDATE mount_parks SET spawn_cell_id = 246 WHERE map_id = 8746;
UPDATE mount_parks SET spawn_cell_id = 579 WHERE map_id = 8747;
UPDATE mount_parks SET spawn_cell_id = 512 WHERE map_id = 8748;
UPDATE mount_parks SET spawn_cell_id = 578 WHERE map_id = 8749;
UPDATE mount_parks SET spawn_cell_id = 432 WHERE map_id = 8750;
UPDATE mount_parks SET spawn_cell_id = 412 WHERE map_id = 8751;
UPDATE mount_parks SET spawn_cell_id = 564 WHERE map_id = 8752;
UPDATE mount_parks SET spawn_cell_id = 511 WHERE map_id = 8848;
UPDATE mount_parks SET spawn_cell_id = 542 WHERE map_id = 8851;

-- Objets d'élevage des cités, posés d'avance : ils ne s'usent pas et personne ne les retire.
CREATE TABLE mount_park_fixtures (
    map_id      INTEGER NOT NULL REFERENCES mount_parks (map_id),
    cell_id     INTEGER NOT NULL CHECK (cell_id >= 0),
    template_id INTEGER NOT NULL REFERENCES breeding_items (template_id),
    PRIMARY KEY (map_id, cell_id)
);

INSERT INTO mount_park_fixtures (map_id, cell_id, template_id) VALUES
    (8743, 268, 7761),
    (8743, 320, 7761),
    (8743, 327, 7761),
    (8743, 415, 7761),
    (8743, 454, 7761),
    (8743, 457, 7761),
    (8743, 486, 7761),
    (8743, 583, 7761),
    (8744, 250, 7741),
    (8744, 362, 7741),
    (8744, 378, 7741),
    (8744, 383, 7741),
    (8744, 412, 7741),
    (8744, 492, 7741),
    (8744, 513, 7741),
    (8744, 545, 7741),
    (8745, 250, 7784),
    (8745, 266, 7784),
    (8745, 364, 7784),
    (8745, 379, 7784),
    (8745, 412, 7784),
    (8745, 507, 7784),
    (8745, 510, 7784),
    (8745, 587, 7784),
    (8746, 249, 7695),
    (8746, 325, 7695),
    (8746, 356, 7695),
    (8746, 377, 7695),
    (8746, 455, 7695),
    (8746, 526, 7695),
    (8746, 548, 7695),
    (8746, 560, 7695),
    (8747, 228, 7596),
    (8747, 253, 7596),
    (8747, 269, 7596),
    (8747, 340, 7596),
    (8747, 380, 7596),
    (8747, 401, 7596),
    (8747, 467, 7596),
    (8747, 581, 7596),
    (8748, 99, 7761),
    (8748, 213, 7761),
    (8748, 265, 7761),
    (8748, 325, 7761),
    (8748, 393, 7761),
    (8748, 403, 7761),
    (8748, 433, 7761),
    (8748, 583, 7761),
    (8749, 159, 7695),
    (8749, 290, 7695),
    (8749, 305, 7695),
    (8749, 376, 7695),
    (8749, 474, 7695),
    (8749, 490, 7695),
    (8749, 505, 7695),
    (8750, 64, 7596),
    (8750, 174, 7596),
    (8750, 196, 7596),
    (8750, 286, 7596),
    (8750, 320, 7596),
    (8750, 363, 7596),
    (8750, 472, 7596),
    (8751, 158, 7741),
    (8751, 235, 7741),
    (8751, 286, 7741),
    (8751, 363, 7741),
    (8751, 366, 7741),
    (8751, 475, 7741),
    (8751, 490, 7741),
    (8751, 523, 7741),
    (8752, 210, 7784),
    (8752, 232, 7784),
    (8752, 341, 7784),
    (8752, 420, 7784),
    (8752, 449, 7784),
    (8752, 473, 7784),
    (8752, 562, 7784),
    (8848, 120, 7616),
    (8848, 172, 7616),
    (8848, 215, 7616),
    (8848, 231, 7616),
    (8848, 311, 7616),
    (8848, 340, 7616),
    (8848, 363, 7616),
    (8848, 490, 7616),
    (8851, 101, 7616),
    (8851, 190, 7616),
    (8851, 230, 7616),
    (8851, 309, 7616),
    (8851, 380, 7616),
    (8851, 394, 7616),
    (8851, 507, 7616);

-- Un objet d'élevage neuf a toute sa résistance : trois modèles donnaient une fourchette.
UPDATE item_template_effects SET min_value = max_value
WHERE effect_id = 812 AND template_id IN (SELECT template_id FROM breeding_items);
