-- L'Halouine (EMU129-315). Les zones des monstres, les masques et leurs recettes viennent du Retro 1.50. Choisi, faute de
-- source : le contenu des deux cadeaux, et la chance qu'un masque attire un cadeau.

-- Pendant l'événement, un monstre de cette sous-zone laisse la place à un autre, du même niveau.
CREATE TABLE event_monsters (
    event          VARCHAR(20) NOT NULL,
    sub_area_id    INTEGER     NOT NULL REFERENCES sub_areas (id),
    monster_id     INTEGER     NOT NULL REFERENCES monsters (id),
    replacement_id INTEGER     NOT NULL REFERENCES monsters (id),
    PRIMARY KEY (event, sub_area_id, monster_id)
);
-- Ce que devient celui qui affronte ce monstre maudit sans protection.
CREATE TABLE monster_curses (
    monster_id       INTEGER NOT NULL PRIMARY KEY REFERENCES monsters (id),
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id)
);
-- Un masque posé sur une coiffe attire un cadeau, une fois sur « one_in » combats gagnés.
CREATE TABLE event_masks (
    item_template_id INTEGER     NOT NULL PRIMARY KEY REFERENCES item_templates (id),
    event            VARCHAR(20) NOT NULL,
    gift_template_id INTEGER     NOT NULL REFERENCES item_templates (id),
    one_in           INTEGER     NOT NULL CHECK (one_in > 0)
);
-- Un monstre unique qui se promène dans ces sous-zones pendant l'événement.
CREATE TABLE event_wanderers (
    event       VARCHAR(20) NOT NULL,
    monster_id  INTEGER     NOT NULL REFERENCES monsters (id),
    sub_area_id INTEGER     NOT NULL REFERENCES sub_areas (id),
    PRIMARY KEY (event, monster_id, sub_area_id)
);

INSERT INTO event_wanderers (event, monster_id, sub_area_id) VALUES
    ('HALLOWEEN', 3019, 3),
    ('HALLOWEEN', 3019, 5),
    ('HALLOWEEN', 3019, 482),
    ('HALLOWEEN', 3019, 485);

-- La Tête de Citwouille qui protège des malédictions est neuve quand on la trouve.
UPDATE item_template_effects SET min_value = 300 WHERE template_id = 8162 AND effect_id = 812;

-- Ces deux-là hantaient les cartes toute l'année.
UPDATE map_monster_candidates SET monster_id = 101 WHERE monster_id = 793;
UPDATE map_monster_candidates SET monster_id = 98 WHERE monster_id = 794;

INSERT INTO event_monsters (event, sub_area_id, monster_id, replacement_id) VALUES
    ('HALLOWEEN', 4, 101, 793),
    ('HALLOWEEN', 5, 101, 793),
    ('HALLOWEEN', 278, 101, 793),
    ('HALLOWEEN', 92, 101, 793),
    ('HALLOWEEN', 13, 101, 793),
    ('HALLOWEEN', 173, 101, 793),
    ('HALLOWEEN', 30, 101, 793),
    ('HALLOWEEN', 98, 98, 794),
    ('HALLOWEEN', 3, 98, 794),
    ('HALLOWEEN', 101, 98, 794),
    ('HALLOWEEN', 92, 98, 794),
    ('HALLOWEEN', 173, 98, 794),
    ('HALLOWEEN', 30, 98, 794),
    ('HALLOWEEN', 97, 104, 2964),
    ('HALLOWEEN', 482, 104, 2964),
    ('HALLOWEEN', 4, 104, 2964),
    ('HALLOWEEN', 485, 104, 2964),
    ('HALLOWEEN', 22, 104, 2964),
    ('HALLOWEEN', 2, 106, 2965),
    ('HALLOWEEN', 33, 47, 2966),
    ('HALLOWEEN', 4, 47, 2966),
    ('HALLOWEEN', 22, 47, 2966),
    ('HALLOWEEN', 486, 47, 2966),
    ('HALLOWEEN', 169, 47, 2966),
    ('HALLOWEEN', 170, 47, 2966),
    ('HALLOWEEN', 6, 396, 2967),
    ('HALLOWEEN', 69, 102, 2968);

INSERT INTO monster_curses (monster_id, item_template_id) VALUES
    (793, 8169),
    (794, 8170),
    (2964, 13101),
    (2965, 13102),
    (2966, 13103),
    (2967, 13104),
    (2968, 13105);
INSERT INTO item_template_effects (template_id, position, effect_id, min_value, max_value) VALUES
    (8169, 0, 811, 3, 3),
    (8170, 0, 811, 3, 3),
    (13106, 0, 2149, 30, 30),
    (13107, 0, 2149, 30, 30),
    (13108, 0, 2149, 30, 30),
    (13109, 0, 2149, 30, 30),
    (13110, 0, 2149, 30, 30),
    (13111, 0, 2149, 30, 30),
    (13112, 0, 2149, 30, 30);

INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight) VALUES
    (793, 302, 3, 100, 1),
    (793, 8162, 100, 0, 1),
    (793, 13100, 25, 100, 1),
    (794, 302, 3, 100, 1),
    (794, 8162, 100, 0, 1),
    (794, 13100, 25, 100, 1);

INSERT INTO event_masks (item_template_id, event, gift_template_id, one_in) VALUES
    (13106, 'HALLOWEEN', 8168, 15),
    (13107, 'HALLOWEEN', 8168, 15),
    (13108, 'HALLOWEEN', 8168, 15),
    (13109, 'HALLOWEEN', 8168, 10),
    (13110, 'HALLOWEEN', 8168, 10),
    (13111, 'HALLOWEEN', 8168, 10),
    (13112, 'HALLOWEEN', 8168, 7);

-- Le cadeau d'Halouine : une friandise, des plus courantes (Banane) aux plus rares (Melon).
INSERT INTO item_surprises (template_id, gift_template_id, weight) VALUES
    (8168, 8948, 3),
    (8168, 8949, 6),
    (8168, 8950, 6),
    (8168, 8951, 6),
    (8168, 8952, 6),
    (8168, 8953, 1),
    (8168, 8954, 6),
    (8168, 8955, 1),
    (8168, 9636, 3),
    (8168, 9637, 3),
    (8168, 9638, 3),
    (8168, 9639, 3),
    (8168, 9640, 3),
-- Le cadeau ensorcelé du Jack'O Lent et Terne : un masque, ou plus rarement la Cagoule du Défunt.
    (13366, 13106, 3),
    (13366, 13107, 3),
    (13366, 13108, 3),
    (13366, 13109, 2),
    (13366, 13110, 2),
    (13366, 13111, 2),
    (13366, 13112, 1),
    (13366, 13425, 1);
