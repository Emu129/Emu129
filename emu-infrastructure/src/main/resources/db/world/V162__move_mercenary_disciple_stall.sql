-- Le Disciple mercenaire (605), en 4,-21 et en 61,-13, ne vend plus rien (EMU129-337). Il reste en place, et on lui
-- parle toujours. Ses familiers et ses boucliers se vendaient déjà au Duty Free ; ses 70 certificats de dragodinde
-- (type 97) y passent chez un nouveau vendeur, sur la carte des familiers. Nom dans lang/text/npc_fr.txt.

-- Coiffe et Cape du Koalak.
INSERT INTO npc_templates (id, name, gfx_id, scale_x, scale_y, gender, hat_gfx, cape_gfx) VALUES
    (2033, 'Vendeur de dragodindes', 20, 100, 100, 0, 8009, 8007);

INSERT INTO npc_placements (map_id, cell_id, template_id, orientation) VALUES (10115, 285, 2033, 1);

INSERT INTO npc_sales (npc_template_id, position, item_template_id)
SELECT 2033, ROW_NUMBER() OVER (ORDER BY i.id) - 1, i.id
FROM npc_sales s
JOIN item_templates i ON i.id = s.item_template_id
WHERE s.npc_template_id = 605 AND i.type_id = 97;

DELETE FROM npc_sales WHERE npc_template_id = 605;
