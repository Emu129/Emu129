-- Potions des ordres de Bonta et Brâkmar (EMU129-218).
-- CAMOUFLAGE : dessin pris (9900 est vide : le personnage est caché), puis 0 s'il tombe au premier pas ou 1 s'il ne tombe
-- qu'au premier combat. Les dessins 9900 à 9907 sont ajoutés à notre client.
-- STAND_GUARD : nombre de cases auquel le personnage attaque de lui-même un ennemi. Aucune source ne le donne : déduit du
-- rang de la potion.
INSERT INTO item_use_actions (template_id, position, action, first_value, second_value) VALUES
    (9869, 1, 'CAMOUFLAGE', 9900, 1),
    (9888, 1, 'CAMOUFLAGE', 9900, 0),
    (9870, 1, 'CAMOUFLAGE', 9901, 0),
    (9882, 1, 'CAMOUFLAGE', 9902, 0),
    (9883, 1, 'CAMOUFLAGE', 9903, 0),
    (9884, 1, 'CAMOUFLAGE', 9904, 0),
    (9885, 1, 'CAMOUFLAGE', 9905, 0),
    (9886, 1, 'CAMOUFLAGE', 9906, 0),
    (9887, 1, 'CAMOUFLAGE', 9907, 0),
    (9558, 1, 'REVEAL_CAMOUFLAGED', 0, 0),
    (9038, 1, 'STAND_GUARD', 2, 0),
    (9040, 1, 'STAND_GUARD', 3, 0),
    (9041, 1, 'STAND_GUARD', 4, 0),
    (9042, 1, 'STAND_GUARD', 5, 0),
    (9043, 1, 'STAND_GUARD', 6, 0);
