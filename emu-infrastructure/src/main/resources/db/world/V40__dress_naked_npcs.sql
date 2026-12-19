-- PNJ nus : les PNJ dessinés avec un corps de classe (apparence 10 à 121) et sans aucun objet porté.
-- Les données d'origine (iCore) les laissent à « 0,0,0,0,0 », et la zone Duty Free n'avait donné qu'une arme
-- (invisible sur le personnage en 1.29) à ses vendeurs. On leur met une coiffe et une cape en rapport avec leur
-- rôle ou leur région, parfois un bouclier ou un familier. Les colonnes *_gfx contiennent des modèles d'objets.
-- Les PNJ qui avaient déjà des objets ne changent pas, ni ceux dont le dessin porte déjà sa tenue (9000 et plus).

-- Fryda Griffe-de-la-Nuit (Brâkmar, porte-malheur) : Corbacoiffe, Cape Brâkmarienne, Vilain Petit Corbac
UPDATE npc_templates SET hat_gfx = 2546, cape_gfx = 2118, pet_gfx = 7703 WHERE id = 258;
-- Kazzy Duno (Brâkmar, caïd) : Kraignosse, Cape Brâkmarienne
UPDATE npc_templates SET hat_gfx = 2104, cape_gfx = 2118 WHERE id = 261;
-- Mimi Fista (Brâkmar) : Makroute Sombre, Cape Brâkmarienne
UPDATE npc_templates SET hat_gfx = 2094, cape_gfx = 2118 WHERE id = 268;
-- Vagabond (Brâkmar, mendiant) : Cache Oreilles, La Guenille
UPDATE npc_templates SET hat_gfx = 6802, cape_gfx = 2386 WHERE id = 269;
-- Dainde Porteplume (Brâkmar, bibliothèque) : Chapeau Pointu, Cape Brâkmarienne
UPDATE npc_templates SET hat_gfx = 629, cape_gfx = 2118 WHERE id = 802;
-- Rihine Pléhouverte (temple Sacrieur) : Caracoiffe, Cape Sanguine
UPDATE npc_templates SET hat_gfx = 2531, cape_gfx = 2383 WHERE id = 427;
-- Marlonebrando Peule (temple Xélor) : Abracaska, Cape Maj'Hic
UPDATE npc_templates SET hat_gfx = 2410, cape_gfx = 779 WHERE id = 437;
-- Edmondo Peule (temple Enutrof) : Chapeau du Mineur Sombre, Cape de Bou
UPDATE npc_templates SET hat_gfx = 6477, cape_gfx = 2380 WHERE id = 440;
-- Marp (Astrub, Osamodas chez elle) : Coiffe du Bouftou, Cape Bouffante
UPDATE npc_templates SET hat_gfx = 2411, cape_gfx = 2414 WHERE id = 453;
-- Seria (Astrub, boutique) : Chapeau de l'Aventurier, Cape de l'Aventurier
UPDATE npc_templates SET hat_gfx = 2474, cape_gfx = 2473 WHERE id = 455;
-- Phite Pouque (Astrub, tailleuse) : Champcoiffe, Cape du Champ Champ
UPDATE npc_templates SET hat_gfx = 6921, cape_gfx = 6922 WHERE id = 470;
-- Jim Fleps (Astrub, méfiant) : Casque des Mercenaires d'Astrub, Cape des Mercenaires d'Astrub
UPDATE npc_templates SET hat_gfx = 6863, cape_gfx = 6886 WHERE id = 476;
-- Ticra (Astrub, petite archère) : Petit Arc de Boisaille, L'Araknacoiffe, Cape de Bowisse
UPDATE npc_templates SET weapon_gfx = 88, hat_gfx = 6913, cape_gfx = 744 WHERE id = 483;
-- Clint Pot (Astrub, bois d'Arash) : Clint, La Guenille
UPDATE npc_templates SET hat_gfx = 2157, cape_gfx = 2386 WHERE id = 485;
-- Nibé Lulle (Astrub, alchimiste) : Abracaska, Abracape
UPDATE npc_templates SET hat_gfx = 2410, cape_gfx = 948 WHERE id = 486;
-- Diver Birel (Astrub, contour) : Coiffe Champêtre, Capouze des Champs
UPDATE npc_templates SET hat_gfx = 6797, cape_gfx = 6795 WHERE id = 490;
-- Touh Flowa (Astrub, sieste) : Bob du Paysan, Cape du Champ Champ
UPDATE npc_templates SET hat_gfx = 8125, cape_gfx = 6922 WHERE id = 492;
-- Sadadi Sama (Astrub, fleurs) : Citwouille, Cape du Champ Champ
UPDATE npc_templates SET hat_gfx = 976, cape_gfx = 6922 WHERE id = 496;
-- Gasdaure (Astrub, souterrains) : Casque des Mercenaires d'Astrub, Cape des Mercenaires d'Astrub, Bouclier de Sidimote enfoncé
UPDATE npc_templates SET hat_gfx = 6863, cape_gfx = 6886, shield_gfx = 7069 WHERE id = 505;
-- Louse Degraine (Astrub, champs) : Coiffe Champêtre, Capouze des Champs
UPDATE npc_templates SET hat_gfx = 6797, cape_gfx = 6795 WHERE id = 524;
-- Gwenolaz Barnumuze (Astrub) : Oreilles de Lapineupe, Cape Bouffante
UPDATE npc_templates SET hat_gfx = 1907, cape_gfx = 2414 WHERE id = 545;
-- Chipo Atufe (Astrub, mineur) : Chapeau du Mineur Sombre, La Guenille
UPDATE npc_templates SET hat_gfx = 6477, cape_gfx = 2386 WHERE id = 596;
-- Cirle Drawde (Astrub, apprenti alchimiste) : Cache Oreilles, Abracape
UPDATE npc_templates SET hat_gfx = 6802, cape_gfx = 948 WHERE id = 599;
-- Latem Sa (Astrub, apprenti) : Chapeau de l'Aventurier, Cape de l'Aventurier
UPDATE npc_templates SET hat_gfx = 2474, cape_gfx = 2473 WHERE id = 600;
-- Brookite Pyrite (Astrub, famille de patrouilleurs) : Casque, Cape des Mercenaires d'Astrub
UPDATE npc_templates SET hat_gfx = 1019, cape_gfx = 6886 WHERE id = 616;
-- Fleurawa la Marchande (Pandala, boissons) : Bandeau Pandawushu, Cape Pandawushu
UPDATE npc_templates SET hat_gfx = 7177, cape_gfx = 7174 WHERE id = 631;
-- Bazarwa la Marchande (Pandala) : Chapeau Akwadala, Cape Akwadala
UPDATE npc_templates SET hat_gfx = 7226, cape_gfx = 7230 WHERE id = 661;
-- Pladawa (Pandala) : Chapeau Terrdala, Cape Terrdala
UPDATE npc_templates SET hat_gfx = 7227, cape_gfx = 7231 WHERE id = 662;
-- Pandalida (Pandala, chanteuse) : Chapeau Aerdala, Cape Aerdala
UPDATE npc_templates SET hat_gfx = 7229, cape_gfx = 7233 WHERE id = 1090;
-- Jissey Pandamme (Pandala) : Chapeau Feudala, Cape Feudala
UPDATE npc_templates SET hat_gfx = 7228, cape_gfx = 7232 WHERE id = 1140;
-- Kartier Tremai (Madrestam, bâtisseur) : Casque, La Guenille
UPDATE npc_templates SET hat_gfx = 1019, cape_gfx = 2386 WHERE id = 739;
-- Guedin Loursgro (Madrestam, docker) : Coiffe de l'Homme Ours, Cape de l'Homme Ours
UPDATE npc_templates SET hat_gfx = 6719, cape_gfx = 6720 WHERE id = 744;
-- Degui Quetiristou (Astrub, château d'Allister) : Shako, Cape de Bonne Espérance
UPDATE npc_templates SET hat_gfx = 2070, cape_gfx = 790 WHERE id = 747;
-- Hector Nowel (île de Nowel) : Chapeau du Papa Nowel, Cape du Papa Nowel
UPDATE npc_templates SET hat_gfx = 8334, cape_gfx = 8333 WHERE id = 795;
-- Valcor (château d'Amakna) : Casque, Cape de Bonne Espérance, Bouclier du Captain Amakna
UPDATE npc_templates SET hat_gfx = 1019, cape_gfx = 790, shield_gfx = 9021 WHERE id = 803;
-- Piélant (Astrub, explorateur) : Chapeau de l'Aventurier, Cape de l'Aventurier
UPDATE npc_templates SET hat_gfx = 2474, cape_gfx = 2473 WHERE id = 806;
-- Maskara (Astrub, gardienne des fleurs de Sadida) : Masque Kanniboule, Cape du Champ Champ
UPDATE npc_templates SET hat_gfx = 1088, cape_gfx = 6922 WHERE id = 807;
-- Koka Dekolak (Astrub, fournitures de Koalak) : Coiffe du Koalak, Cape du Koalak
UPDATE npc_templates SET hat_gfx = 8009, cape_gfx = 8007 WHERE id = 808;
-- Polka Merer (éleveuse d'Otomaï) : Coiffe du Bouftou, Cape Bouffante, Marcassin
UPDATE npc_templates SET hat_gfx = 2411, cape_gfx = 2414, pet_gfx = 7707 WHERE id = 929;
-- Riyou Tchevlakouk (Bonta, ami des bêtes) : Coiffe du Prespic, Cape Bontarienne, Chienchien
UPDATE npc_templates SET hat_gfx = 6926, cape_gfx = 2119, pet_gfx = 1711 WHERE id = 1100;
-- Ecaline (taverne de la Bagrutte) : Choipo Podlard, Cape Ellinie
UPDATE npc_templates SET hat_gfx = 698, cape_gfx = 773 WHERE id = 1108;
-- Kate Woumane (taverne de la Bagrutte) : Champo, Cape Ulais, Bouclier Taverne
UPDATE npc_templates SET hat_gfx = 2097, cape_gfx = 774, shield_gfx = 9003 WHERE id = 1109;
-- Pavu Papry (territoire des Bandits) : Fourbacoiffe, Fourbacapa
UPDATE npc_templates SET hat_gfx = 6764, cape_gfx = 6763 WHERE id = 1162;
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
