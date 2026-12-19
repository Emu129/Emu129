-- Zone Duty Free du serveur de test d'Ankama : neuf cartes en 0,0 (10114 à 10122), rangées en carré de trois
-- sur trois autour de la carte du zaap (10114). Elles étaient déjà en base avec une partie de leurs PNJ, mais
-- presque pas reliées entre elles, sans zaap, et avec des étals mélangés (le vendeur de runes vendait des
-- armes, celui de capes des runes).
--
--   10122 coiffes, capes  10121 clés, parchemins   10120 runes, Dofus
--   10115 boucliers,      10114 zaap, cosmétiques,  10119 arcs, baguettes, bâtons,
--         familiers,            Nounou Veauté             dagues, épées
--         pierres d'âme,
--         pain
--   10116 amulettes,      10117 potions, potions    10118 marteaux, pelles, haches,
--         anneaux, bottes,      d'oubli, Classman         outils
--         ceintures
--
-- Chaque étal vend tous les modèles d'objets de sa catégorie, du plus bas niveau au plus haut, sans les armes
-- éthérées (« et: true » dans items_fr : les armes aux noms tirés au hasard, 3 504 modèles). Un étal garde au
-- plus 150 objets : au-delà, la catégorie est partagée entre deux vendeurs, par niveau (1-50 et 51 et plus), ou en
-- deux moitiés quand presque tout est du niveau 1 (objets d'apparat, potions d'oubli de sort). Les objets
-- d'apparat (sans effet, hors panoplie) ne sont vendus que par les vendeurs de cosmétiques.

-- Sous-zone à part, pour que le client nomme la zone (elle est aussi ajoutée à lang/text/maps_fr.txt).
INSERT INTO sub_areas (id, area_id, name) VALUES (537, 0, 'Zone Duty Free');

UPDATE maps SET sub_area_id = 537 WHERE id BETWEEN 10114 AND 10122;

-- Sorties entre les neuf cartes (cinq existaient déjà) : on arrive sur le sol, juste devant la sortie d'en face.
INSERT INTO map_exits (map_id, cell_id, target_map_id, target_cell_id) VALUES
    (10114, 21, 10121, 426),
    (10114, 334, 10115, 317),
    (10114, 454, 10117, 47),
    (10115, 21, 10122, 426),
    (10115, 347, 10114, 306),
    (10115, 457, 10116, 50),
    (10116, 22, 10115, 427),
    (10116, 231, 10117, 190),
    (10117, 19, 10114, 424),
    (10117, 218, 10116, 201),
    (10117, 289, 10118, 248),
    (10118, 22, 10119, 427),
    (10118, 276, 10117, 259),
    (10119, 247, 10114, 230),
    (10119, 457, 10118, 50),
    (10121, 247, 10122, 230),
    (10121, 456, 10114, 49),
    (10122, 260, 10121, 219),
    (10122, 456, 10115, 49);

-- Le zaap de la carte 10114 (cellule 268) : on y arrive depuis n'importe quel autre zaap.
INSERT INTO waypoints (map_id, arrival_cell_id) VALUES (10114, 239);

-- Nouveaux vendeurs (noms dans lang/text/npc_fr.txt). Objets portés : modèles d'objets, comme les autres PNJ.
INSERT INTO npc_templates (id, name, gfx_id, scale_x, scale_y, gender, weapon_gfx, hat_gfx, cape_gfx, pet_gfx,
                           shield_gfx) VALUES
    (2000, 'Vendeur d''arcs', 90, 100, 100, 0, 88, NULL, NULL, NULL, NULL),
    (2001, 'Vendeur de baguettes', 71, 100, 100, 1, 132, NULL, NULL, NULL, NULL),
    (2002, 'Vendeur de bâtons', 101, 100, 100, 1, 138, NULL, NULL, NULL, NULL),
    (2003, 'Vendeur de dagues', 41, 100, 100, 1, 94, NULL, NULL, NULL, NULL),
    (2004, 'Vendeur d''épées', 80, 100, 100, 0, 40, NULL, NULL, NULL, NULL),
    (2005, 'Vendeur de marteaux', 50, 100, 100, 0, 144, NULL, NULL, NULL, NULL),
    (2006, 'Vendeur de pelles', 30, 100, 100, 0, 150, NULL, NULL, NULL, NULL),
    (2007, 'Vendeur de haches', 111, 100, 100, 1, 454, NULL, NULL, NULL, NULL),
    (2008, 'Vendeur d''outils', 31, 100, 100, 1, 489, NULL, NULL, NULL, NULL),
    (2009, 'Vendeur de boucliers', 10, 100, 100, 0, NULL, NULL, NULL, NULL, 6986),
    (2010, 'Vendeur de familiers', 21, 100, 100, 1, NULL, NULL, NULL, 1711, NULL),
    (2011, 'Vendeur de pierres d''âme', 60, 100, 100, 0, NULL, NULL, NULL, NULL, NULL),
    (2012, 'Vendeur de cosmétiques', 121, 100, 100, 1, NULL, 8334, 8333, NULL, NULL),
    (2013, 'Vendeur de coiffes d''apparat (1/2)', 120, 100, 100, 0, NULL, 6662, NULL, NULL, NULL),
    (2014, 'Vendeur de coiffes d''apparat (2/2)', 91, 100, 100, 1, NULL, 6660, NULL, NULL, NULL),
    (2015, 'Vendeur de capes d''apparat', 61, 100, 100, 1, NULL, NULL, 6801, NULL, NULL),
    (2016, 'Vendeur de boucliers d''apparat (1/2)', 11, 100, 100, 1, NULL, NULL, NULL, NULL, 7079),
    (2017, 'Vendeur de boucliers d''apparat (2/2)', 110, 100, 100, 0, NULL, NULL, NULL, NULL, 9566),
    (2018, 'Vendeur d''amulettes 1-50', 20, 100, 100, 0, NULL, NULL, NULL, NULL, NULL),
    (2019, 'Vendeur d''amulettes 51-200', 21, 100, 100, 1, NULL, NULL, NULL, NULL, NULL),
    (2020, 'Vendeur d''anneaux 1-50', 40, 100, 100, 0, NULL, NULL, NULL, NULL, NULL),
    (2021, 'Vendeur d''anneaux 51-200', 41, 100, 100, 1, NULL, NULL, NULL, NULL, NULL),
    (2022, 'Vendeur de bottes 1-50', 70, 100, 100, 0, NULL, NULL, NULL, NULL, NULL),
    (2023, 'Vendeur de bottes 51-200', 71, 100, 100, 1, NULL, NULL, NULL, NULL, NULL),
    (2024, 'Vendeur de ceintures 1-50', 100, 100, 100, 0, NULL, NULL, NULL, NULL, NULL),
    (2025, 'Vendeur de ceintures 51-200', 101, 100, 100, 1, NULL, NULL, NULL, NULL, NULL),
    (2026, 'Vendeur de coiffes 1-50', 120, 100, 100, 0, NULL, 629, NULL, NULL, NULL),
    (2027, 'Vendeur de coiffes 51-200', 121, 100, 100, 1, NULL, 698, NULL, NULL, NULL),
    (2028, 'Vendeur de capes 1-50', 80, 100, 100, 0, NULL, NULL, 774, NULL, NULL),
    (2029, 'Vendeur de capes 51-200', 81, 100, 100, 1, NULL, NULL, 6800, NULL, NULL),
    (2030, 'Vendeur de potions d''oubli', 50, 100, 100, 0, NULL, NULL, NULL, NULL, NULL),
    (2031, 'Vendeur de potions d''oubli de sort (1/2)', 51, 100, 100, 1, NULL, NULL, NULL, NULL, NULL),
    (2032, 'Vendeur de potions d''oubli de sort (2/2)', 30, 100, 100, 0, NULL, NULL, NULL, NULL, NULL);

-- Les Nopa (amulettes, anneaux, bottes, ceintures), le vendeur de chapeaux et celui de capes laissent leur place
-- aux vendeurs par tranche de niveau ; leurs étals restent tels quels (le vendeur de capes tient aussi une
-- boutique en 8731).
DELETE FROM npc_placements WHERE map_id = 10116 OR (map_id = 10122 AND template_id IN (812, 1158));

INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES
    (10114, 241, 809, 3),
    (10114, 209, 2012, 1),
    (10114, 295, 2013, 1),
    (10114, 168, 2014, 1),
    (10114, 313, 2015, 3),
    (10114, 221, 2016, 1),
    (10114, 136, 2017, 1),
    (10115, 195, 2009, 1),
    (10115, 227, 2010, 3),
    (10115, 221, 2011, 1),
    (10116, 136, 2018, 1),
    (10116, 199, 2019, 1),
    (10116, 209, 2020, 1),
    (10116, 269, 2021, 1),
    (10116, 281, 2022, 3),
    (10116, 153, 2023, 1),
    (10116, 341, 2024, 1),
    (10116, 192, 2025, 1),
    (10117, 226, 2030, 1),
    (10117, 298, 2031, 1),
    (10117, 166, 2032, 1),
    (10118, 239, 2005, 1),
    (10118, 152, 2006, 1),
    (10118, 236, 2007, 1),
    (10118, 242, 2008, 3),
    (10119, 239, 2000, 1),
    (10119, 152, 2001, 1),
    (10119, 236, 2002, 1),
    (10119, 242, 2003, 3),
    (10119, 326, 2004, 1),
    (10122, 227, 2026, 1),
    (10122, 281, 2027, 3),
    (10122, 166, 2028, 1),
    (10122, 299, 2029, 1);

-- Étals refaits à neuf pour les vendeurs de la zone dont la catégorie change ou s'agrandit. Le maître des clés,
-- Classman, Bricky Brock et Nounou Veauté gardent le leur.
DELETE FROM npc_sales WHERE npc_template_id IN (787, 788, 790, 952, 1053);

-- Un étal par type d'objet (ou petit groupe de types), éventuellement limité à une tranche de niveau.
-- apparel : 1 pour les objets d'apparat, 0 pour les autres.
INSERT INTO npc_sales (npc_template_id, position, item_template_id)
WITH ethereal (first_id, last_id) AS (VALUES
    (2711, 2802), (2898, 2997), (3103, 3202), (3210, 3355), (3359, 3646), (3653, 4240), (4243, 4380),
    (4383, 4683), (4685, 5121), (5123, 5998), (6000, 6437)
),
item AS (
    SELECT i.id, i.type_id, i.level,
           CASE WHEN i.type_id IN (1, 16, 17, 18, 82)
                     AND i.name NOT LIKE '%(MJ)%'
                     AND NOT EXISTS (SELECT 1 FROM item_template_effects e WHERE e.template_id = i.id)
                     AND NOT EXISTS (SELECT 1 FROM item_set_items s WHERE s.item_template_id = i.id)
                THEN 1 ELSE 0 END AS apparel
    FROM item_templates i
    WHERE NOT EXISTS (SELECT 1 FROM ethereal WHERE i.id BETWEEN ethereal.first_id AND ethereal.last_id)
),
stall (npc_template_id, type_id, apparel, min_level, max_level) AS (VALUES
    -- Équipement
    (2018, 1, 0, 0, 50),     -- amulettes
    (2019, 1, 0, 51, 999),
    (2020, 9, 0, 0, 50),     -- anneaux
    (2021, 9, 0, 51, 999),
    (2022, 11, 0, 0, 50),    -- bottes
    (2023, 11, 0, 51, 999),
    (2024, 10, 0, 0, 50),    -- ceintures
    (2025, 10, 0, 51, 999),
    (2026, 16, 0, 0, 50),    -- coiffes
    (2027, 16, 0, 51, 999),
    (2028, 17, 0, 0, 50),    -- capes
    (2028, 81, 0, 0, 50),    --   et sacs à dos
    (2029, 17, 0, 51, 999),
    (2029, 81, 0, 51, 999),
    (1053, 23, 0, 0, 999),   -- Vendeur de Dofus
    (2000, 2, 0, 0, 999),    -- arcs
    (2001, 3, 0, 0, 999),    -- baguettes
    (2001, 114, 0, 0, 999),  --   et armes magiques
    (2002, 4, 0, 0, 999),    -- bâtons
    (2003, 5, 0, 0, 999),    -- dagues
    (2004, 6, 0, 0, 999),    -- épées
    (2005, 7, 0, 0, 999),    -- marteaux
    (2006, 8, 0, 0, 999),    -- pelles
    (2007, 19, 0, 0, 999),   -- haches
    (2008, 20, 0, 0, 999),   -- outils
    (2008, 21, 0, 0, 999),   --   pioches
    (2008, 22, 0, 0, 999),   --   faux
    (2009, 82, 0, 0, 999),   -- boucliers
    (2010, 18, 0, 0, 999),   -- familiers
    (2011, 83, 0, 0, 999),   -- pierres d'âme
    (2011, 99, 0, 0, 999),   --   filets de capture
    -- Cosmétiques
    (2012, 113, 0, 0, 999),  -- objets vivants (obvijevants)
    (2012, 1, 1, 0, 999),    -- amulettes d'apparat
    (2012, 18, 1, 0, 999),   -- familiers d'apparat
    (2015, 17, 1, 0, 999),   -- capes d'apparat
    -- Consommables
    (788, 33, 0, 0, 999),    -- Takeshi No Pain : pains
    (787, 12, 0, 0, 999),    -- Sister Halliwell : potions
    (787, 116, 0, 0, 999),   --   de familier
    (2030, 44, 0, 0, 999),   -- potions d'oubli de métier
    (2030, 45, 0, 0, 999),   --   de maîtrise
    (2030, 86, 0, 0, 999),   --   de percepteur
    (952, 13, 0, 0, 999),    -- Vendeur de parchemins : d'expérience
    (952, 75, 0, 0, 999),    --   de sort
    (952, 76, 0, 0, 999),    --   de caractéristique
    (952, 87, 0, 0, 999),    --   de recherche
    (790, 78, 0, 0, 999),    -- Vendeur de runes : runes de forgemagie
    (790, 88, 0, 0, 999),    --   pierres magiques (runes de métier)
    (790, 26, 0, 0, 999)     --   potions de forgemagie
)
SELECT stall.npc_template_id,
       ROW_NUMBER() OVER (PARTITION BY stall.npc_template_id ORDER BY item.level, item.id) - 1,
       item.id
FROM item
JOIN stall ON stall.type_id = item.type_id AND stall.apparel = item.apparel
          AND item.level BETWEEN stall.min_level AND stall.max_level;

-- Catégories presque toutes du niveau 1, partagées en deux moitiés dans l'ordre des modèles.
INSERT INTO npc_sales (npc_template_id, position, item_template_id)
WITH half (type_id, apparel, first_npc, second_npc) AS (VALUES
    (16, 1, 2013, 2014),  -- coiffes d'apparat
    (82, 1, 2016, 2017),  -- boucliers d'apparat
    (43, 0, 2031, 2032)   -- potions d'oubli de sort
),
item AS (
    SELECT i.id, i.type_id,
           CASE WHEN NOT EXISTS (SELECT 1 FROM item_template_effects e WHERE e.template_id = i.id)
                     AND NOT EXISTS (SELECT 1 FROM item_set_items s WHERE s.item_template_id = i.id)
                     AND i.name NOT LIKE '%(MJ)%'
                     AND i.type_id IN (16, 82)
                THEN 1 ELSE 0 END AS apparel
    FROM item_templates i
    WHERE i.type_id IN (16, 43, 82)
),
ranked AS (
    SELECT item.id, half.first_npc, half.second_npc,
           ROW_NUMBER() OVER (PARTITION BY half.type_id ORDER BY item.id) AS item_rank,
           (COUNT(*) OVER (PARTITION BY half.type_id) + 1) / 2 AS first_count
    FROM item
    JOIN half ON half.type_id = item.type_id AND half.apparel = item.apparel
)
SELECT CASE WHEN item_rank <= first_count THEN first_npc ELSE second_npc END,
       CASE WHEN item_rank <= first_count THEN item_rank - 1 ELSE item_rank - 1 - first_count END,
       id
FROM ranked;
