-- Objets 1.29.1 retirés des apparats : Dofus Retro les marque « ce: true », mais dans la 1.29.1 ce
-- sont des objets ordinaires qui se portent (Kaskwette, boucliers trophées, coiffes du Champion…).
-- Les apparats sont désormais les seuls objets ajoutés depuis Retro (V37).

DELETE FROM item_cosmetics WHERE template_id IN (6975, 8068, 8069, 8071, 9471, 9566, 9653, 10073, 10166, 10167, 10188);
