-- Dofus et familiers en butin quand emu.drops.all-items est activé (EMU129-164), en plus des équipements de V68. Leur
-- niveau (1 ou 6) ne dit rien de leur valeur, d'où une règle à part : les familiers sur tous les monstres qu'on
-- rencontre et qui rapportent de l'expérience, les Dofus sur ceux de niveau 150 et plus (milieu de leurs grades).
-- 0,02 % chacun, sans seuil de prospection. Un butin déjà là reste tel quel.
INSERT INTO monster_drops (monster_id, item_template_id, percent, threshold, max_per_fight, availability)
SELECT m.monster_id, i.id, 0.02, 0, 1, 'ALL_ITEMS'
FROM item_templates i
CROSS JOIN (SELECT g.monster_id, (MIN(g.level) + MAX(g.level)) / 2 AS level
            FROM monster_grades g
            WHERE g.monster_id IN (SELECT monster_id FROM map_monster_candidates
                                   UNION SELECT monster_id FROM fixed_monster_group_members)
            GROUP BY g.monster_id
            HAVING MAX(g.experience) > 0) m
WHERE (i.type_id = 18 OR (i.type_id = 23 AND m.level >= 150))
  -- Sans effet : familiers de maître du jeu et Mini Champion.
  AND EXISTS (SELECT 1 FROM item_template_effects e WHERE e.template_id = i.id)
  AND i.id NOT IN (SELECT template_id FROM item_cosmetics)
  AND NOT EXISTS (SELECT 1 FROM monster_drops d WHERE d.monster_id = m.monster_id AND d.item_template_id = i.id);
