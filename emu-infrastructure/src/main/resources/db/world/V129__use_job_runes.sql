-- Runes de métier (EMU129-219) : le métier vient de la condition de chaque rune ; celle du Bricoleur (65) n'en a pas.
INSERT INTO item_use_actions (template_id, position, action, first_value, second_value) VALUES
    (7461, 1, 'SHARE_CRAFT_POSITION', 24, 0), (7462, 1, 'SHARE_CRAFT_POSITION', 28, 0),
    (7463, 1, 'SHARE_CRAFT_POSITION', 26, 0), (7464, 1, 'SHARE_CRAFT_POSITION', 16, 0),
    (7465, 1, 'SHARE_CRAFT_POSITION', 56, 0), (7466, 1, 'SHARE_CRAFT_POSITION', 25, 0),
    (7467, 1, 'SHARE_CRAFT_POSITION', 2, 0), (7468, 1, 'SHARE_CRAFT_POSITION', 41, 0),
    (7469, 1, 'SHARE_CRAFT_POSITION', 15, 0), (7470, 1, 'SHARE_CRAFT_POSITION', 11, 0),
    (7471, 1, 'SHARE_CRAFT_POSITION', 60, 0), (7472, 1, 'SHARE_CRAFT_POSITION', 17, 0),
    (7473, 1, 'SHARE_CRAFT_POSITION', 31, 0), (7474, 1, 'SHARE_CRAFT_POSITION', 14, 0),
    (7475, 1, 'SHARE_CRAFT_POSITION', 20, 0), (7476, 1, 'SHARE_CRAFT_POSITION', 58, 0),
    (7477, 1, 'SHARE_CRAFT_POSITION', 36, 0), (7478, 1, 'SHARE_CRAFT_POSITION', 13, 0),
    (7479, 1, 'SHARE_CRAFT_POSITION', 19, 0), (7480, 1, 'SHARE_CRAFT_POSITION', 18, 0),
    (7481, 1, 'SHARE_CRAFT_POSITION', 27, 0), (7482, 1, 'SHARE_CRAFT_POSITION', 44, 0),
    (7483, 1, 'SHARE_CRAFT_POSITION', 43, 0), (7484, 1, 'SHARE_CRAFT_POSITION', 45, 0),
    (7485, 1, 'SHARE_CRAFT_POSITION', 47, 0), (7486, 1, 'SHARE_CRAFT_POSITION', 46, 0),
    (7487, 1, 'SHARE_CRAFT_POSITION', 48, 0), (7488, 1, 'SHARE_CRAFT_POSITION', 49, 0),
    (7489, 1, 'SHARE_CRAFT_POSITION', 50, 0), (7490, 1, 'SHARE_CRAFT_POSITION', 62, 0),
    (7491, 1, 'SHARE_CRAFT_POSITION', 63, 0), (7492, 1, 'SHARE_CRAFT_POSITION', 64, 0),
    (8377, 1, 'SHARE_CRAFT_POSITION', 65, 0);
-- Suite des potions de l'EMU129-218 : le parchemin de camouflage a le même texte que la potion de camouflage total. La
-- lotion de Mylaise donne l'allure d'une prêtresse que le client dessine et que rien d'autre n'emploie : déduit.
INSERT INTO item_use_actions (template_id, position, action, first_value, second_value) VALUES
    (2064, 1, 'CAMOUFLAGE', 9900, 1),
    (10044, 1, 'CHANGE_LOOK', 9103, 0);
