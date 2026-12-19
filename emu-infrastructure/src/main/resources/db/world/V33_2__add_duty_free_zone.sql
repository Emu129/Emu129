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
--   10116 amulettes,      10117 potions, Classman   10118 marteaux, pelles, haches,
--         anneaux, bottes,                                outils
--         ceintures
--
-- Chaque étal vend tous les modèles d'objets de sa catégorie, du plus bas niveau au plus haut.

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
    (2012, 'Vendeur de cosmétiques', 121, 100, 100, 1, NULL, 8334, 8333, NULL, NULL);

INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES
    (10114, 209, 2012, 1),
    (10114, 241, 809, 3),
    (10115, 195, 2009, 1),
    (10115, 227, 2010, 3),
    (10115, 221, 2011, 1),
    (10118, 239, 2005, 1),
    (10118, 152, 2006, 1),
    (10118, 236, 2007, 1),
    (10118, 242, 2008, 3),
    (10119, 239, 2000, 1),
    (10119, 152, 2001, 1),
    (10119, 236, 2002, 1),
    (10119, 242, 2003, 3),
    (10119, 326, 2004, 1);

-- Étals refaits à neuf pour les vendeurs de la zone dont la catégorie change ou s'agrandit. Le maître des clés,
-- Classman, Bricky Brock et Nounou Veauté gardent le leur.
DELETE FROM npc_sales WHERE npc_template_id IN (787, 788, 790, 791, 792, 793, 794, 812, 952, 1053, 1158);

-- Équipements : un vendeur par type d'objet (ou petit groupe de types).
INSERT INTO npc_sales (npc_template_id, position, item_template_id)
WITH stall (npc_template_id, type_id) AS (VALUES
    (791, 1),   -- Nopa Prespic : amulettes
    (792, 9),   -- Nopa Bouftou : anneaux
    (793, 11),  -- Nopa Bworker : bottes
    (794, 10),  -- Nopa Abra : ceintures
    (812, 16),  -- Vendeur de chapeaux : coiffes
    (1158, 17), -- Vendeur de capes : capes
    (1158, 81), --   et sacs à dos
    (1053, 23), -- Vendeur de Dofus
    (2000, 2),  -- arcs
    (2001, 3),  -- baguettes
    (2001, 114), --  et armes magiques
    (2002, 4),  -- bâtons
    (2003, 5),  -- dagues
    (2004, 6),  -- épées
    (2005, 7),  -- marteaux
    (2006, 8),  -- pelles
    (2007, 19), -- haches
    (2008, 20), -- outils
    (2008, 21), --   pioches
    (2008, 22), --   faux
    (2009, 82), -- boucliers
    (2010, 18), -- familiers
    (2011, 83), -- pierres d'âme
    (2011, 99), --   filets de capture
    -- Consommables
    (788, 33),  -- Takeshi No Pain : pains
    (787, 12),  -- Sister Halliwell : potions
    (787, 43),  --   d'oubli de sort
    (787, 44),  --   d'oubli de métier
    (787, 45),  --   d'oubli de maîtrise
    (787, 86),  --   d'oubli percepteur
    (787, 116), --   de familier
    (952, 13),  -- Vendeur de parchemins : d'expérience
    (952, 75),  --   de sort
    (952, 76),  --   de caractéristique
    (952, 87),  --   de recherche
    (790, 78),  -- Vendeur de runes : runes de forgemagie
    (790, 88),  --   pierres magiques (runes de métier)
    (790, 26)   --   potions de forgemagie
)
SELECT stall.npc_template_id,
       ROW_NUMBER() OVER (PARTITION BY stall.npc_template_id ORDER BY i.level, i.id) - 1,
       i.id
FROM item_templates i
JOIN stall ON stall.type_id = i.type_id;

-- Vendeur de cosmétiques : les objets vivants (obvijevants) et les objets d'apparat, c'est-à-dire les
-- amulettes, coiffes, capes, familiers et boucliers sans aucun effet, hors panoplie (ceux de Dofus Retro et
-- ceux de la 1.29.1 comme la Cape Hivernale ou le Chapeau du Papa Nowel), sauf les objets de MJ.
INSERT INTO npc_sales (npc_template_id, position, item_template_id)
SELECT 2012, ROW_NUMBER() OVER (ORDER BY i.type_id DESC, i.level, i.id) - 1, i.id
FROM item_templates i
WHERE i.type_id = 113
   OR (i.type_id IN (1, 16, 17, 18, 82)
       AND i.name NOT LIKE '%(MJ)%'
       AND NOT EXISTS (SELECT 1 FROM item_template_effects e WHERE e.template_id = i.id)
       AND NOT EXISTS (SELECT 1 FROM item_set_items s WHERE s.item_template_id = i.id));
