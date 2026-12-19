-- Forgemagie. Généré par archives/legacy-tools/generate_forgemagic_migration.py (lang du client et iCore 0.2.7).

-- Ateliers de forgemagie : le type d'objet que chacun améliore.
CREATE TABLE forge_skills (
    skill_id     INTEGER NOT NULL PRIMARY KEY REFERENCES job_skills (skill_id),
    item_type_id INTEGER NOT NULL
);

-- Runes : l'effet qu'elles ajoutent, de combien, et leur poids (puissance de la rune).
CREATE TABLE forge_runes (
    item_template_id INTEGER NOT NULL PRIMARY KEY REFERENCES item_templates (id),
    effect_id        INTEGER NOT NULL,
    amount           INTEGER NOT NULL CHECK (amount > 0),
    weight           INTEGER NOT NULL CHECK (weight > 0)
);

-- Potions de forgemagie : l'effet de dégâts élémentaires qui remplace les dégâts neutres d'une arme.
CREATE TABLE forge_potions (
    item_template_id INTEGER NOT NULL PRIMARY KEY REFERENCES item_templates (id),
    effect_id        INTEGER NOT NULL
);

INSERT INTO forge_skills (skill_id, item_type_id) VALUES
    (163, 11),
    (168, 9),
    (166, 16),
    (167, 81),
    (169, 1),
    (165, 17),
    (164, 10),
    (116, 7),
    (1, 5),
    (113, 6),
    (115, 19),
    (117, 8),
    (118, 2),
    (120, 4),
    (119, 3);

INSERT INTO forge_runes (item_template_id, effect_id, amount, weight) VALUES
    (1519, 118, 1, 1),
    (1521, 124, 1, 6),
    (1522, 126, 1, 1),
    (1523, 125, 3, 1),
    (1524, 119, 1, 1),
    (1525, 123, 1, 1),
    (1545, 118, 3, 3),
    (1546, 124, 3, 18),
    (1547, 126, 3, 3),
    (1548, 125, 10, 10),
    (1549, 119, 3, 3),
    (1550, 123, 3, 10),
    (1551, 118, 10, 10),
    (1552, 124, 10, 50),
    (1553, 126, 10, 10),
    (1554, 125, 30, 10),
    (1555, 119, 10, 10),
    (1556, 123, 10, 10),
    (1557, 111, 1, 100),
    (1558, 128, 1, 90),
    (7433, 115, 1, 30),
    (7434, 178, 1, 20),
    (7435, 112, 1, 20),
    (7436, 138, 1, 2),
    (7437, 220, 1, 2),
    (7438, 117, 1, 50),
    (7442, 182, 1, 30),
    (7443, 158, 10, 1),
    (7444, 158, 30, 1),
    (7445, 158, 100, 1),
    (7446, 225, 1, 15),
    (7447, 226, 1, 2),
    (7448, 174, 10, 1),
    (7449, 174, 30, 3),
    (7450, 174, 100, 10),
    (7451, 176, 1, 5),
    (7452, 243, 1, 4),
    (7453, 242, 1, 4),
    (7454, 241, 1, 4),
    (7455, 240, 1, 4),
    (7456, 244, 1, 4),
    (7457, 213, 1, 5),
    (7458, 212, 1, 5),
    (7459, 210, 1, 5),
    (7460, 214, 1, 5),
    (7560, 211, 1, 5),
    (8379, 125, 10, 10),
    (10662, 176, 3, 15);

INSERT INTO forge_potions (item_template_id, effect_id) VALUES
    (1333, 99),
    (1335, 96),
    (1337, 98),
    (1338, 97),
    (1340, 97),
    (1341, 96),
    (1342, 98),
    (1343, 99),
    (1345, 99),
    (1346, 96),
    (1347, 98),
    (1348, 97);
