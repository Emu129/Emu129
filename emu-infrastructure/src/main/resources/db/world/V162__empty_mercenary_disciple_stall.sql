-- Le Disciple mercenaire (605), en 4,-21 et en 61,-13, ne vend plus rien (EMU129-337). Ses familiers et ses boucliers
-- se vendent au Duty Free ; ses 70 certificats de dragodinde ne se vendent plus, on les obtient par la capture et
-- l'élevage. Il reste en place, et on lui parle toujours.
DELETE FROM npc_sales WHERE npc_template_id = 605;
