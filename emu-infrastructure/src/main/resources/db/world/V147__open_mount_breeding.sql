-- EMU129-287 : l'élevage du Dofus Retro 1.50.
-- Les nouveaux objets d'enclos ne lient plus leur gain à leur résistance : le Retro l'écrit sur l'objet (« Efficacité »).
-- Les objets de la 1.29 gardent le leur, déduit de leur résistance.
ALTER TABLE breeding_items ADD COLUMN gain INTEGER CHECK (gain > 0);

INSERT INTO breeding_items (template_id, kind, durability, gain) VALUES
    (20283, 'DRINKING_TROUGH', 500, 10), (20284, 'DRINKING_TROUGH', 1000, 30),
    (20285, 'DRINKING_TROUGH', 2000, 20), (20286, 'DRINKING_TROUGH', 1000, 70),
    (20287, 'DRINKING_TROUGH', 4000, 50), (20288, 'DRINKING_TROUGH', 2500, 100),
    (20289, 'DRINKING_TROUGH', 5500, 70), (20290, 'DRINKING_TROUGH', 3500, 120),
    (20291, 'DRINKING_TROUGH', 3500, 120), (20292, 'DRINKING_TROUGH', 7000, 90),
    (20293, 'DRINKING_TROUGH', 7000, 90), (20294, 'SLAPPER', 250, 10),
    (20295, 'SLAPPER', 800, 30), (20296, 'SLAPPER', 600, 50),
    (20297, 'SLAPPER', 800, 80), (20298, 'SLAPPER', 1500, 70),
    (20299, 'SLAPPER', 1250, 130), (20300, 'SLAPPER', 3000, 90),
    (20301, 'SLAPPER', 2250, 150), (20302, 'SLAPPER', 2250, 150),
    (20303, 'SLAPPER', 4500, 110), (20304, 'SLAPPER', 4500, 110),
    (20305, 'STROKER', 250, 10), (20306, 'STROKER', 800, 30),
    (20307, 'STROKER', 600, 50), (20308, 'STROKER', 800, 80),
    (20309, 'STROKER', 1500, 70), (20310, 'STROKER', 1250, 130),
    (20311, 'STROKER', 3000, 90), (20312, 'STROKER', 2250, 150),
    (20313, 'STROKER', 2250, 150), (20314, 'STROKER', 4500, 110),
    (20315, 'STROKER', 4500, 110), (20316, 'DRAGOBUTT', 750, 10),
    (20317, 'DRAGOBUTT', 1000, 40), (20318, 'DRAGOBUTT', 2000, 30),
    (20319, 'DRAGOBUTT', 1500, 70), (20320, 'DRAGOBUTT', 5000, 50),
    (20321, 'DRAGOBUTT', 3250, 100), (20322, 'DRAGOBUTT', 7500, 70),
    (20323, 'DRAGOBUTT', 5000, 120), (20324, 'DRAGOBUTT', 5000, 120),
    (20325, 'DRAGOBUTT', 10000, 90), (20326, 'DRAGOBUTT', 10000, 90),
    (20327, 'MANGER', 750, 10), (20328, 'MANGER', 1000, 40),
    (20329, 'MANGER', 2000, 30), (20330, 'MANGER', 1500, 70),
    (20331, 'MANGER', 5000, 50), (20332, 'MANGER', 3250, 100),
    (20333, 'MANGER', 7500, 70), (20334, 'MANGER', 5000, 120),
    (20335, 'MANGER', 5000, 120), (20336, 'MANGER', 10000, 90),
    (20337, 'MANGER', 10000, 90), (20338, 'LIGHTNING_THROWER', 750, 10),
    (20339, 'LIGHTNING_THROWER', 1000, 30), (20340, 'LIGHTNING_THROWER', 2000, 20),
    (20341, 'LIGHTNING_THROWER', 1500, 70), (20342, 'LIGHTNING_THROWER', 5000, 50),
    (20343, 'LIGHTNING_THROWER', 3250, 100), (20344, 'LIGHTNING_THROWER', 7500, 70),
    (20345, 'LIGHTNING_THROWER', 5000, 120), (20346, 'LIGHTNING_THROWER', 5000, 120),
    (20347, 'LIGHTNING_THROWER', 10000, 90), (20348, 'LIGHTNING_THROWER', 10000, 90);

-- Les certificats de monture ne pèsent plus rien ; les nôtres n'ont jamais expiré.
UPDATE item_templates SET weight = 0 WHERE type_id = 97;

-- La Potion Kraméléhone n'existait qu'en boutique : ici les alchimistes la préparent (recette choisie par nous).
INSERT INTO item_use_actions (template_id, position, action, first_value, second_value) VALUES
    (2, 1, 'CHAMELEON_MOUNT', 0, 0);
