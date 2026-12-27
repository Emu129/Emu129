-- Tous les équipements en butin, comme sur Temporis Retro (EMU129-162). Chaque ligne de monster_drops dit quand elle
-- compte : PERMANENT, toujours ; ALL_ITEMS, seulement si emu.drops.all-items est activé. Les butins d'avant restent
-- permanents et gardent leur taux.
ALTER TABLE monster_drops ADD COLUMN availability VARCHAR(20) NOT NULL DEFAULT 'PERMANENT'
    CHECK (availability IN ('PERMANENT', 'ALL_ITEMS'));

-- Règle de Temporis Retro : un équipement tombe sur les monstres de sa tranche de niveau (plus ou moins 5), et celui
-- d'une panoplie de monstre sur la famille de ce monstre. Aucun seuil de prospection. Les taux de Temporis ne sont pas
-- publiés. Ici, moins un objet a de monstres, plus il y tombe : 10 % partagés entre eux, de 0,2 à 2 % chacun. Les
-- tables all_items_* ne servent qu'à ce calcul.

-- Équipements concernés : ceux qui se portent et ont un effet, sans les objets d'apparat, les outils, les Dofus, les
-- familiers ni les armes éthérées (effet 812).
CREATE TABLE all_items_equipment (
    item_template_id INTEGER NOT NULL PRIMARY KEY,
    level            INTEGER NOT NULL
);

INSERT INTO all_items_equipment (item_template_id, level)
SELECT i.id, i.level
FROM item_templates i
WHERE i.type_id IN (1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 16, 17, 19, 22, 81, 82)
  AND EXISTS (SELECT 1 FROM item_template_effects e WHERE e.template_id = i.id)
  AND NOT EXISTS (SELECT 1 FROM item_template_effects e WHERE e.template_id = i.id AND e.effect_id = 812)
  AND i.id NOT IN (SELECT template_id FROM item_cosmetics)
  -- Objets de niveau 1 qu'on n'obtient nulle part (essais, boucliers brisés, armes d'initié).
  AND (i.level > 1
       OR i.id IN (SELECT item_template_id FROM recipe_ingredients)
       OR i.id IN (SELECT item_template_id FROM item_set_items)
       OR i.id IN (SELECT item_template_id FROM monster_drops))
  -- Objets de maître du jeu et doublons : Clint, Le Ramboton, Pattes d'Ecaflip.
  AND i.id NOT IN (2157, 8575, 8956, 8957, 8958, 8959, 8960, 8961, 8962, 8963, 8964, 8965);

-- Monstres concernés : ceux qu'on rencontre et qui rapportent de l'expérience. Niveau : le milieu de leurs grades.
CREATE TABLE all_items_monsters (
    monster_id INTEGER NOT NULL PRIMARY KEY,
    level      INTEGER NOT NULL
);

INSERT INTO all_items_monsters (monster_id, level)
SELECT g.monster_id, (MIN(g.level) + MAX(g.level)) / 2
FROM monster_grades g
WHERE g.monster_id IN (SELECT monster_id FROM map_monster_candidates
                       UNION SELECT monster_id FROM fixed_monster_group_members)
GROUP BY g.monster_id
HAVING MAX(g.experience) > 0;

-- Famille de monstres de chaque panoplie de monstre.
CREATE TABLE all_items_set_monsters (
    set_id     INTEGER NOT NULL,
    monster_id INTEGER NOT NULL,
    PRIMARY KEY (set_id, monster_id)
);

INSERT INTO all_items_set_monsters (set_id, monster_id) VALUES
    -- Panoplie du Bouftou
    (1, 101), (1, 134), (1, 147), (1, 148), (1, 149), (1, 671), (1, 793),
    -- Panoplie du Kwak de Flammes
    (2, 83),
    -- Panoplie de l'Abraknyde
    (3, 47), (3, 173), (3, 253), (3, 254), (3, 256), (3, 257), (3, 258), (3, 260), (3, 650), (3, 651), (3, 917), (3, 991), (3, 992),
    -- Panoplie du Bouftou Royal
    (4, 101), (4, 134), (4, 147), (4, 148), (4, 149), (4, 671), (4, 793),
    -- Panoplie Gelax
    (6, 55), (6, 56), (6, 57), (6, 58), (6, 85), (6, 86), (6, 429), (6, 430),
    -- Panoplie du Corbac
    (8, 281), (8, 289), (8, 818), (8, 819), (8, 820), (8, 824),
    -- Panoplie Tortue
    (9, 220), (9, 221), (9, 222), (9, 223),
    -- Panoplie Végétatif
    (10, 48), (10, 78), (10, 79), (10, 467), (10, 799),
    -- Panoplie du Wabbit
    (11, 64), (11, 65), (11, 68), (11, 72), (11, 96), (11, 97), (11, 99), (11, 179), (11, 180), (11, 181),
    -- Panoplie du Kwak de Glace
    (13, 84),
    -- Panoplie du Kwak de Terre
    (14, 235),
    -- Panoplie du Kwak du Vent
    (15, 81),
    -- Panoplie Fourbasse
    (16, 217), (16, 228), (16, 229), (16, 231), (16, 1229), (16, 1230), (16, 1231),
    -- Panoplie du Chef Bwork
    (19, 53), (19, 74), (19, 478), (19, 479), (19, 484), (19, 485), (19, 486), (19, 487), (19, 488), (19, 792), (19, 876),
    -- Panoplie du Chef Crocodaille
    (20, 261), (20, 263),
    -- Panoplie du Sanglier
    (21, 104), (21, 297), (21, 983),
    -- Panoplie Arakne
    (22, 52), (22, 255), (22, 259), (22, 474),
    -- Panoplie Moskito
    (23, 61),
    -- Panoplie Champ Champ
    (24, 59), (24, 978),
    -- Panoplie du Bandit
    (25, 118), (25, 119), (25, 153), (25, 155), (25, 466),
    -- Panoplie du Craqueleur
    (26, 106), (26, 293), (26, 295), (26, 483), (26, 669), (26, 826),
    -- Panoplie du Scarafeuille Vert
    (27, 240),
    -- Panoplie du Scarafeuille Rouge
    (28, 194),
    -- Panoplie du Scarafeuille Blanc
    (29, 241),
    -- Panoplie du Scarafeuille Bleu
    (30, 198),
    -- Panoplie du Prespic
    (31, 103),
    -- Panoplie du Mulou
    (32, 102), (32, 159), (32, 232), (32, 1001),
    -- Panoplie Larvesque
    (33, 31), (33, 34), (33, 46), (33, 412), (33, 413), (33, 414), (33, 457),
    -- Panoplie du Wa
    (40, 64), (40, 65), (40, 68), (40, 72), (40, 96), (40, 97), (40, 99), (40, 179), (40, 180), (40, 181),
    -- Panoplie du Kitsou
    (41, 523), (41, 530), (41, 531), (41, 532),
    -- Panoplie Dindo
    (42, 171), (42, 200), (42, 666),
    -- Panoplie du Boufcool
    (43, 101), (43, 134), (43, 147), (43, 148), (43, 149), (43, 671), (43, 793),
    -- Panoplie du Koulosse
    (44, 670), (44, 744), (44, 745), (44, 746), (44, 747), (44, 748), (44, 749), (44, 751), (44, 752), (44, 753), (44, 754), (44, 755), (44, 756), (44, 758), (44, 759), (44, 760), (44, 761), (44, 763), (44, 783), (44, 784), (44, 785), (44, 786),
    -- Panoplie du Koalak
    (46, 744), (46, 745), (46, 746), (46, 747), (46, 748), (46, 749), (46, 751), (46, 752), (46, 753), (46, 754), (46, 755), (46, 756), (46, 758), (46, 759), (46, 760), (46, 761), (46, 763), (46, 783), (46, 784), (46, 785), (46, 786),
    -- Panoplie du Scarafeuille Noir
    (49, 795),
    -- Panoplie du Tofu
    (50, 98), (50, 382), (50, 473), (50, 794), (50, 796), (50, 800), (50, 804), (50, 806), (50, 807), (50, 808),
    -- Panoplie Scarabosse Doré
    (51, 194), (51, 198), (51, 240), (51, 241), (51, 795), (51, 797), (51, 798),
    -- Panoplie du Craqueleur Légendaire
    (52, 106), (52, 293), (52, 295), (52, 483), (52, 669), (52, 826),
    -- Panoplie du Minotoror
    (54, 121), (54, 668), (54, 827), (54, 829), (54, 830), (54, 831), (54, 832), (54, 834), (54, 835), (54, 836),
    -- Panoplie du Meulou
    (55, 102), (55, 159), (55, 232), (55, 1001),
    -- Panoplie du Dragoeuf
    (56, 75), (56, 76), (56, 82), (56, 87), (56, 88), (56, 89), (56, 90), (56, 91), (56, 93), (56, 94), (56, 95), (56, 170), (56, 848), (56, 853), (56, 854), (56, 855), (56, 858), (56, 862), (56, 877), (56, 878), (56, 879), (56, 884), (56, 885), (56, 886), (56, 902), (56, 903), (56, 905),
    -- Panoplie du Minotot
    (57, 121), (57, 668), (57, 827), (57, 829), (57, 830), (57, 831), (57, 832), (57, 834), (57, 835), (57, 836),
    -- Panoplie du Dragon Cochon
    (58, 113), (58, 123), (58, 600), (58, 601), (58, 603),
    -- Panoplie du Mominotor
    (59, 121), (59, 668), (59, 827), (59, 829), (59, 830), (59, 831), (59, 832), (59, 834), (59, 835), (59, 836),
    -- Panoplie du Piou Rouge
    (60, 489),
    -- Panoplie du Piou Bleu
    (61, 491),
    -- Panoplie du Piou Violet
    (62, 236),
    -- Panoplie Ancestrale
    (65, 47), (65, 173), (65, 253), (65, 254), (65, 256), (65, 257), (65, 258), (65, 260), (65, 650), (65, 651), (65, 917), (65, 991), (65, 992),
    -- Panoplie du Chêne Mou
    (66, 47), (66, 173), (66, 253), (66, 254), (66, 256), (66, 257), (66, 258), (66, 260), (66, 650), (66, 651), (66, 917), (66, 991), (66, 992),
    -- Panoplie du Rat Blanc
    (67, 442), (67, 449), (67, 465), (67, 935), (67, 936), (67, 937), (67, 938), (67, 939), (67, 940), (67, 941), (67, 942),
    -- Panoplie du Rat Noir
    (68, 442), (68, 449), (68, 465), (68, 935), (68, 936), (68, 937), (68, 938), (68, 939), (68, 940), (68, 941), (68, 942),
    -- Panoplie du Piou Rose
    (70, 492),
    -- Panoplie du Piou Vert
    (71, 490),
    -- Panoplie du Piou Jaune
    (72, 493),
    -- Panoplie du Zoth Zotheur
    (93, 1052), (93, 1053), (93, 1054), (93, 1055), (93, 1056), (93, 1099), (93, 1100), (93, 1101), (93, 1102), (93, 1103), (93, 1104), (93, 1106), (93, 1107),
    -- Panoplie du Zothuliste
    (94, 1052), (94, 1053), (94, 1054), (94, 1055), (94, 1056), (94, 1099), (94, 1100), (94, 1101), (94, 1102), (94, 1103), (94, 1104), (94, 1106), (94, 1107),
    -- Panoplie du Zothicien
    (95, 1052), (95, 1053), (95, 1054), (95, 1055), (95, 1056), (95, 1099), (95, 1100), (95, 1101), (95, 1102), (95, 1103), (95, 1104), (95, 1106), (95, 1107),
    -- Panoplie Ventouse
    (97, 423),
    -- Panoplie Blop Griotte
    (98, 275), (98, 279), (98, 1185),
    -- Panoplie Blop Reinette
    (99, 276), (99, 280), (99, 1187),
    -- Panoplie Blop Coco
    (100, 273), (100, 278), (100, 1184),
    -- Panoplie Blop Indigo
    (101, 274), (101, 277), (101, 1186),
    -- Panoplie Blop Griotte Royale
    (102, 1185),
    -- Panoplie Blop Reinette Royale
    (103, 1187),
    -- Panoplie Blop Coco Royale
    (104, 1184),
    -- Panoplie Blop Indigo Royale
    (105, 1186),
    -- Panoplie Blop Multicolore Royale
    (106, 1188),
    -- Panoplie du Bworker Berserker
    (108, 53), (108, 74), (108, 478), (108, 479), (108, 484), (108, 485), (108, 486), (108, 487), (108, 488), (108, 792), (108, 876),
    -- Panoplie du Bworker Gladiateur
    (109, 53), (109, 74), (109, 478), (109, 479), (109, 484), (109, 485), (109, 486), (109, 487), (109, 488), (109, 792), (109, 876),
    -- Panoplie Ougah
    (118, 1159),
    -- Panoplignon
    (119, 1153), (119, 1154), (119, 1155), (119, 1156), (119, 1157), (119, 1158), (119, 1159),
    -- Panoplycélium
    (121, 1153), (121, 1154), (121, 1155), (121, 1156), (121, 1157), (121, 1158);

-- Couples possibles, et l'écart à combler : 0 si le monstre convient, sinon ce qui le sépare de la règle.
CREATE TABLE all_items_candidates (
    monster_id       INTEGER NOT NULL,
    item_template_id INTEGER NOT NULL,
    level            INTEGER NOT NULL,
    gap              INTEGER NOT NULL,
    PRIMARY KEY (monster_id, item_template_id)
);

-- Panoplies de monstre : les membres de la famille qui ont au moins la moitié du niveau de l'objet.
INSERT INTO all_items_candidates (monster_id, item_template_id, level, gap)
SELECT DISTINCT m.monster_id, e.item_template_id, e.level,
       CASE WHEN m.level * 2 >= e.level THEN 0 ELSE e.level - m.level * 2 END
FROM all_items_equipment e
JOIN item_set_items s ON s.item_template_id = e.item_template_id
JOIN all_items_set_monsters f ON f.set_id = s.set_id
JOIN all_items_monsters m ON m.monster_id = f.monster_id;

-- Les autres : les monstres de la tranche de niveau.
INSERT INTO all_items_candidates (monster_id, item_template_id, level, gap)
SELECT m.monster_id, e.item_template_id, e.level,
       CASE WHEN ABS(m.level - e.level) <= 5 THEN 0 ELSE ABS(m.level - e.level) - 5 END
FROM all_items_equipment e
CROSS JOIN all_items_monsters m
WHERE NOT EXISTS (SELECT 1 FROM item_set_items s JOIN all_items_set_monsters f ON f.set_id = s.set_id
                  WHERE s.item_template_id = e.item_template_id);

-- Chaque équipement va aux monstres d'écart nul ou, s'il n'y en a pas, aux plus proches.
CREATE TABLE all_items_choices (
    monster_id       INTEGER NOT NULL,
    item_template_id INTEGER NOT NULL,
    PRIMARY KEY (monster_id, item_template_id)
);

INSERT INTO all_items_choices (monster_id, item_template_id)
SELECT c.monster_id, c.item_template_id
FROM all_items_candidates c
JOIN (SELECT item_template_id, MIN(gap) AS gap FROM all_items_candidates GROUP BY item_template_id) nearest
  ON nearest.item_template_id = c.item_template_id AND nearest.gap = c.gap;

-- Un butin déjà là reste tel quel.
INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability)
SELECT c.monster_id, c.item_template_id,
       CASE WHEN n.monsters <= 5 THEN 2 WHEN n.monsters >= 50 THEN 0.2 ELSE ROUND(10.0 / n.monsters, 2) END,
       0, 1, 'ALL_ITEMS'
FROM all_items_choices c
JOIN (SELECT item_template_id, COUNT(*) AS monsters FROM all_items_choices GROUP BY item_template_id) n
  ON n.item_template_id = c.item_template_id
WHERE NOT EXISTS (SELECT 1 FROM monster_drops d
                  WHERE d.monster_id = c.monster_id AND d.item_template_id = c.item_template_id);

DROP TABLE all_items_choices;
DROP TABLE all_items_candidates;
DROP TABLE all_items_set_monsters;
DROP TABLE all_items_monsters;
DROP TABLE all_items_equipment;
