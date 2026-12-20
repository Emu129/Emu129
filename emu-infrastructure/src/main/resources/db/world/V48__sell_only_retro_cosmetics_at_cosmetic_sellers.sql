-- Vendeurs d'apparat du Duty Free (EMU129-41) : V39 classait en apparat tout objet sans effet et hors panoplie,
-- si bien que des objets 1.29 ordinaires (Cape Bontarienne, Chapeau du Marié, Bouclier hispanique, boucliers
-- trophées…) étaient vendus comme apparats. Les apparats sont désormais les objets d'item_cosmetics (les 616
-- objets Retro de V37) ; les objets 1.29 retournent sur les étals ordinaires de leur catégorie.

DELETE FROM npc_sales WHERE npc_template_id IN (2009, 2010, 2012, 2013, 2014, 2015, 2016, 2017, 2018, 2019,
                                                2026, 2027, 2028, 2029);

INSERT INTO npc_sales (npc_template_id, position, item_template_id)
WITH item AS (
    SELECT i.id, i.type_id, i.level,
           CASE WHEN EXISTS (SELECT 1 FROM item_cosmetics c WHERE c.template_id = i.id) THEN 1 ELSE 0 END AS apparel
    FROM item_templates i
    WHERE i.type_id IN (1, 16, 17, 18, 81, 82, 113)
),
stall (npc_template_id, type_id, apparel, min_level, max_level) AS (VALUES
    (2018, 1, 0, 0, 50),     -- amulettes
    (2019, 1, 0, 51, 999),
    (2026, 16, 0, 0, 50),    -- coiffes
    (2027, 16, 0, 51, 999),
    (2028, 17, 0, 0, 50),    -- capes
    (2028, 81, 0, 0, 50),    --   et sacs à dos
    (2029, 17, 0, 51, 999),
    (2029, 81, 0, 51, 999),
    (2009, 82, 0, 0, 999),   -- boucliers
    (2010, 18, 0, 0, 999),   -- familiers
    (2012, 113, 0, 0, 999),  -- objets vivants (obvijevants)
    (2012, 1, 1, 0, 999),    -- amulettes d'apparat
    (2012, 18, 1, 0, 999),   -- familiers d'apparat
    (2015, 17, 1, 0, 999)    -- capes d'apparat
)
SELECT stall.npc_template_id,
       ROW_NUMBER() OVER (PARTITION BY stall.npc_template_id ORDER BY item.level, item.id) - 1,
       item.id
FROM item
JOIN stall ON stall.type_id = item.type_id AND stall.apparel = item.apparel
          AND item.level BETWEEN stall.min_level AND stall.max_level;

-- Coiffes et boucliers d'apparat : deux vendeurs chacun, moitié par moitié dans l'ordre des modèles.
INSERT INTO npc_sales (npc_template_id, position, item_template_id)
WITH half (type_id, first_npc, second_npc) AS (VALUES
    (16, 2013, 2014),
    (82, 2016, 2017)
),
ranked AS (
    SELECT i.id, half.first_npc, half.second_npc,
           ROW_NUMBER() OVER (PARTITION BY half.type_id ORDER BY i.id) AS item_rank,
           (COUNT(*) OVER (PARTITION BY half.type_id) + 1) / 2 AS first_count
    FROM item_templates i
    JOIN item_cosmetics c ON c.template_id = i.id
    JOIN half ON half.type_id = i.type_id
)
SELECT CASE WHEN item_rank <= first_count THEN first_npc ELSE second_npc END,
       CASE WHEN item_rank <= first_count THEN item_rank - 1 ELSE item_rank - 1 - first_count END,
       id
FROM ranked;
