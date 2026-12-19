-- Vendeurs de la zone Duty Free (PNJ créés pour le serveur, 2000 et plus) : ils n'avaient qu'une arme, invisible
-- sur le personnage en 1.29, ou rien du tout, et apparaissaient nus. On leur met une coiffe et une cape en rapport
-- avec ce qu'ils vendent. Les PNJ officiels restent tels que sur l'officiel. Les colonnes *_gfx contiennent des
-- modèles d'objets.

-- Vendeur d'arcs (duty free, arcs) : Coiffe de Robbie Capuche, Cape de Bowisse
UPDATE npc_templates SET hat_gfx = 8636, cape_gfx = 744 WHERE id = 2000;
-- Vendeur de baguettes (duty free, baguettes) : Chapeau Pointu, Abracape
UPDATE npc_templates SET hat_gfx = 629, cape_gfx = 948 WHERE id = 2001;
-- Vendeur de bâtons (duty free, bâtons) : Champcoiffe, Cape du Champ Champ
UPDATE npc_templates SET hat_gfx = 6921, cape_gfx = 6922 WHERE id = 2002;
-- Vendeur de dagues (duty free, dagues) : Fourbacoiffe, Fourbacapa
UPDATE npc_templates SET hat_gfx = 6764, cape_gfx = 6763 WHERE id = 2003;
-- Vendeur d'épées (duty free, épées) : Casque du Craqueleur, Craquelocape
UPDATE npc_templates SET hat_gfx = 6930, cape_gfx = 6931 WHERE id = 2004;
-- Vendeur de marteaux (duty free, marteaux) : Lorko Kasko, Cape de Bou
UPDATE npc_templates SET hat_gfx = 709, cape_gfx = 2380 WHERE id = 2005;
-- Vendeur de pelles (duty free, pelles) : Chapeau du Mineur Sombre, La Guenille
UPDATE npc_templates SET hat_gfx = 6477, cape_gfx = 2386 WHERE id = 2006;
-- Vendeur de haches (duty free, haches) : Coiffe de l'Homme Ours, Cape de l'Homme Ours
UPDATE npc_templates SET hat_gfx = 6719, cape_gfx = 6720 WHERE id = 2007;
-- Vendeur d'outils (duty free, outils) : Bob du Paysan, Capouze des Champs
UPDATE npc_templates SET hat_gfx = 8125, cape_gfx = 6795 WHERE id = 2008;
-- Vendeur de boucliers (duty free, boucliers) : Casque, Cape des Mercenaires d'Astrub
UPDATE npc_templates SET hat_gfx = 1019, cape_gfx = 6886 WHERE id = 2009;
-- Vendeur de familiers (duty free, familiers) : Coiffe du Bouftou, Cape Bouffante
UPDATE npc_templates SET hat_gfx = 2411, cape_gfx = 2414 WHERE id = 2010;
-- Vendeur de pierres d'âme (duty free, pierres d'âme) : Coiffe du Mulou, Cape du Mulou
UPDATE npc_templates SET hat_gfx = 6952, cape_gfx = 6954 WHERE id = 2011;
-- Vendeur de coiffes d'apparat (1/2) (duty free, coiffes d'apparat) : Cape Banale
UPDATE npc_templates SET cape_gfx = 6800 WHERE id = 2013;
-- Vendeur de coiffes d'apparat (2/2) (duty free, coiffes d'apparat) : La cape rouge
UPDATE npc_templates SET cape_gfx = 8521 WHERE id = 2014;
-- Vendeur de capes d'apparat (duty free, capes d'apparat) : Cache Oreilles
UPDATE npc_templates SET hat_gfx = 6802 WHERE id = 2015;
-- Vendeur de boucliers d'apparat (1/2) (duty free, boucliers d'apparat) : Coiffe en Mousse, Cape en Mousse
UPDATE npc_templates SET hat_gfx = 8259, cape_gfx = 8258 WHERE id = 2016;
-- Vendeur de boucliers d'apparat (2/2) (duty free, boucliers d'apparat) : Maskananas, Capananas
UPDATE npc_templates SET hat_gfx = 7422, cape_gfx = 7999 WHERE id = 2017;
-- Vendeur d'amulettes 1-50 (duty free, amulettes 1-50) : Coiffe du Bouftou, Cape Bouffante
UPDATE npc_templates SET hat_gfx = 2411, cape_gfx = 2414 WHERE id = 2018;
-- Vendeur d'amulettes 51-200 (duty free, amulettes 51-200) : Dragocoiffe Dorée, Gelocape
UPDATE npc_templates SET hat_gfx = 6472, cape_gfx = 2446 WHERE id = 2019;
-- Vendeur d'anneaux 1-50 (duty free, anneaux 1-50) : Champcoiffe, Cape du Champ Champ
UPDATE npc_templates SET hat_gfx = 6921, cape_gfx = 6922 WHERE id = 2020;
-- Vendeur d'anneaux 51-200 (duty free, anneaux 51-200) : Coiffe du Koulosse, Cape du Boufcoul
UPDATE npc_templates SET hat_gfx = 7887, cape_gfx = 7884 WHERE id = 2021;
-- Vendeur de bottes 1-50 (duty free, bottes 1-50) : Coiffe du Prespic, Cape du Prespic
UPDATE npc_templates SET hat_gfx = 6926, cape_gfx = 6927 WHERE id = 2022;
-- Vendeur de bottes 51-200 (duty free, bottes 51-200) : Scaracoiffe Dorée, Scaracape Dorée
UPDATE npc_templates SET hat_gfx = 8116, cape_gfx = 8117 WHERE id = 2023;
-- Vendeur de ceintures 1-50 (duty free, ceintures 1-50) : Larvacoiffe, Cape de Bowisse
UPDATE npc_templates SET hat_gfx = 7109, cape_gfx = 744 WHERE id = 2024;
-- Vendeur de ceintures 51-200 (duty free, ceintures 51-200) : Coiffe du Kitsou, Cape du Kitsou
UPDATE npc_templates SET hat_gfx = 7339, cape_gfx = 7340 WHERE id = 2025;
-- Vendeur de coiffes 1-50 (duty free, coiffes 1-50) : Cape Ellinie
UPDATE npc_templates SET cape_gfx = 773 WHERE id = 2026;
-- Vendeur de coiffes 51-200 (duty free, coiffes 51-200) : Gelocape
UPDATE npc_templates SET cape_gfx = 2446 WHERE id = 2027;
-- Vendeur de capes 1-50 (duty free, capes 1-50) : Chapeau de l'Aventurier
UPDATE npc_templates SET hat_gfx = 2474 WHERE id = 2028;
-- Vendeur de capes 51-200 (duty free, capes 51-200) : Dragocoiffe Dorée
UPDATE npc_templates SET hat_gfx = 6472 WHERE id = 2029;
-- Vendeur de potions d'oubli (duty free, potions d'oubli) : Abracaska, Abracapa
UPDATE npc_templates SET hat_gfx = 2410, cape_gfx = 2413 WHERE id = 2030;
-- Vendeur de potions d'oubli de sort (1/2) (duty free, potions d'oubli de sort) : Kwakoiffe de Flammes, Kwape de Flammes
UPDATE npc_templates SET hat_gfx = 2409, cape_gfx = 2412 WHERE id = 2031;
-- Vendeur de potions d'oubli de sort (2/2) (duty free, potions d'oubli de sort) : Kwakoiffe de Glace, Kwape de Glace
UPDATE npc_templates SET hat_gfx = 2535, cape_gfx = 2534 WHERE id = 2032;
