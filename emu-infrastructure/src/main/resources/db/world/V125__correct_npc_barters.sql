-- Trocs et boutiques de la foire (EMU129-211).
-- Trocs repris de StarLoco que le PNJ contredit lui-même dans sa phrase : c'est elle qui fait foi.
UPDATE npc_barter_costs SET quantity = 5 WHERE npc_template_id = 97 AND position = 0 AND item_template_id = 394;
UPDATE npc_barter_costs SET quantity = 5 WHERE npc_template_id = 51 AND position = 1 AND item_template_id = 287;
UPDATE npc_barter_costs SET quantity = 10 WHERE npc_template_id = 129 AND position = 0 AND item_template_id = 847;
-- Loopine : 70 glands, et non 70 tiges de pissenlit.
UPDATE npc_barter_costs SET item_template_id = 393 WHERE npc_template_id = 101 AND position = 0 AND item_template_id = 373;
-- Elya Wood : un champignon contre sa tailladeuse de baguette, et non l'inverse.
UPDATE npc_barters SET item_template_id = 499 WHERE npc_template_id = 46 AND position = 1;
UPDATE npc_barter_costs SET item_template_id = 290 WHERE npc_template_id = 46 AND position = 1 AND item_template_id = 499;

-- Trocs annoncés par les PNJ et confirmés par le guide de Gamosaurus, qui manquaient.
INSERT INTO npc_barters (npc_template_id, position, item_template_id, quantity) VALUES
    -- Agrid Shakoku : hache, amulette du bûcheron et sève d'Abraknyde retravaillée.
    (59, 2, 454, 1), (59, 3, 783, 1), (59, 4, 501, 1),
    -- Charlotte : ficelle en lin.
    (23, 0, 420, 1),
    -- Mori Arty : sa cape (d'après le seul guide, son menu « Échanger » étant dans le client).
    (90, 0, 778, 1);
INSERT INTO npc_barter_costs (npc_template_id, position, item_template_id, quantity) VALUES
    (59, 2, 307, 10), (59, 3, 307, 100), (59, 4, 436, 1),
    (23, 0, 285, 1),
    (90, 0, 306, 80);

-- Boutiques de la foire du Trool, d'après JeuxOnLine.
INSERT INTO npc_sales (npc_template_id, position, item_template_id) VALUES
    -- Maxims : frites, burger, hot dog.
    (397, 0, 6670), (397, 1, 6669), (397, 2, 6668),
    -- Bullie Duble : sucettes et shigekax.
    (401, 0, 6667), (401, 1, 6666), (401, 2, 992), (401, 3, 991), (401, 4, 990), (401, 5, 989),
    -- Sû Benhir : ballons et boule à neige.
    (402, 0, 6648), (402, 1, 6649), (402, 2, 6650), (402, 3, 6651), (402, 4, 6652),
    -- Miss Reeze Teurf : glaces.
    (404, 0, 6643), (404, 1, 6644), (404, 2, 6646), (404, 3, 6647);
