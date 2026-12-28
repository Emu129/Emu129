-- Carte de conquête corrigée (EMU129-254).

-- Astrub ne se prend pas, et aucune carte de l'Île des naufragés ni de la Mer d'Otomaï n'accepte de prisme.
DELETE FROM conquest_neighbours
WHERE sub_area_id IN (SELECT id FROM sub_areas WHERE area_id = 18) OR sub_area_id IN (451, 452);
DELETE FROM conquest_territories
WHERE sub_area_id IN (SELECT id FROM sub_areas WHERE area_id = 18) OR sub_area_id IN (451, 452);

-- Zones oubliées, dont les cartes acceptent un prisme : ponts de Pandala et de Grobe, villages des éleveurs.
INSERT INTO conquest_territories (sub_area_id) VALUES
    (143), (182), (465), (476);

-- Leurs voisines, et celles qui ne se touchaient qu'à travers une zone qui ne se prend pas : le berceau et la plaine des
-- Porkass, Madrestam et le pont de Pandala, Sufokia et Otomaï.
INSERT INTO conquest_neighbours (sub_area_id, neighbour_id) VALUES
    (143, 105), (143, 1), (1, 143), (182, 235), (465, 453), (465, 454), (476, 105), (476, 107),
    (476, 152), (30, 178), (178, 30), (32, 453), (453, 32), (32, 454), (454, 32);

-- Un village est toujours à une cité (1 Bonta, 2 Brâkmar) : au départ, celle que servaient ses gardiens d'origine. Ceux de
-- Feudala et de Terrdala servaient les deux ; ils vont à Brâkmar, pour l'équilibre.
ALTER TABLE conquest_villages ADD COLUMN founder INTEGER NOT NULL DEFAULT 1 CHECK (founder IN (1, 2));
UPDATE conquest_villages SET founder = 2 WHERE sub_area_id IN (62, 116, 118);
