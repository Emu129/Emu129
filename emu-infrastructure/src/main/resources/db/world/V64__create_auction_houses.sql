-- Hôtels de vente : un marché par carte, tenu par son vendeur. Taxe en pour cent du prix demandé, niveau maximal
-- des objets, ventes simultanées par compte, durée d'une vente en heures. Données d'iCore 0.2.7.
CREATE TABLE auction_houses (
    map_id           INTEGER PRIMARY KEY REFERENCES maps (id),
    npc_template_id  INTEGER NOT NULL REFERENCES npc_templates (id),
    tax_percent      INTEGER NOT NULL CHECK (tax_percent BETWEEN 0 AND 100),
    max_item_level   INTEGER NOT NULL CHECK (max_item_level > 0),
    max_listings     INTEGER NOT NULL CHECK (max_listings > 0),
    listing_hours    INTEGER NOT NULL CHECK (listing_hours > 0)
);

-- Types d'objets que chaque hôtel accepte.
CREATE TABLE auction_house_item_types (
    map_id       INTEGER NOT NULL REFERENCES auction_houses (map_id),
    item_type_id INTEGER NOT NULL REFERENCES item_types (id),
    PRIMARY KEY (map_id, item_type_id)
);

INSERT INTO auction_houses (map_id, npc_template_id, tax_percent, max_item_level, max_listings, listing_hours) VALUES
    (2221, 575, 1, 1000, 20, 320), -- Vendeur Boulanger de Bonta
    (3412, 1221, 5, 35, 5, 72), -- Vendeur Fées d'artifice
    (4098, 567, 1, 1000, 20, 320), -- Vendeur Forgeron de Bonta
    (4172, 571, 1, 1000, 20, 320), -- Vendeur Tailleur de Bonta
    (4174, 569, 1, 1000, 20, 320), -- Vendeur Sculpteur de Bonta
    (4178, 578, 1, 1000, 20, 320), -- Vendeur Bûcheron de Bonta
    (4179, 568, 1, 1000, 20, 320), -- Vendeur Mineur de Bonta
    (4183, 573, 1, 1000, 20, 320), -- Vendeur Cordonnier de Bonta
    (4216, 572, 1, 1000, 20, 320), -- Vendeur Bijoutier de Bonta
    (4232, 720, 1, 1000, 20, 320), -- Vendeur Bricoleur de Bonta
    (4247, 579, 1, 1000, 20, 320), -- Vendeur de Poisson de Bonta
    (4262, 574, 1, 1000, 20, 320), -- Vendeur de Ressources de Bonta
    (4271, 570, 1, 1000, 20, 320), -- Vendeur Alchimiste de Bonta
    (4287, 580, 1, 1000, 20, 320), -- Vendeur de Viande de Bonta
    (4299, 576, 1, 1000, 20, 320), -- Vendeur Paysan de Bonta
    (4562, 587, 1, 1000, 20, 320), -- Vendeur Cordonnier de Brâkmar
    (4588, 585, 1, 1000, 20, 320), -- Vendeur Tailleur de Brâkmar
    (4595, 592, 1, 1000, 20, 320), -- Vendeur de Viande de Brâkmar
    (4607, 584, 1, 1000, 20, 320), -- Vendeur Alchimiste de Brâkmar
    (4615, 593, 1, 1000, 20, 320), -- Vendeur de Poisson de Brâkmar
    (4618, 583, 1, 1000, 20, 320), -- Vendeur Sculpteur de Brâkmar
    (4622, 586, 1, 1000, 20, 320), -- Vendeur Bijoutier de Brâkmar
    (4627, 721, 1, 1000, 20, 320), -- Vendeur Bricoleur de Brâkmar
    (4629, 590, 1, 1000, 20, 320), -- Vendeur Paysan de Brâkmar
    (4630, 589, 1, 1000, 20, 320), -- Vendeur Boulanger de Brâkmar
    (4646, 588, 1, 1000, 20, 320), -- Vendeur de Ressources de Brâkmar
    (5112, 591, 1, 1000, 20, 320), -- Vendeur Bûcheron de Brâkmar
    (5311, 582, 1, 1000, 20, 320), -- Vendeur Mineur de Brâkmar
    (5317, 581, 1, 1000, 20, 320), -- Vendeur Forgeron de Brâkmar
    (6159, 722, 1, 1000, 20, 320), -- Vendeur Milice de Bonta
    (6167, 723, 1, 1000, 20, 320), -- Milice de Brâkmar
    (7289, 554, 5, 35, 5, 72), -- Vendeur Bûcheron d'Astrub
    (7348, 562, 5, 35, 5, 72), -- Vendeur Pêcheur d'Astrub
    (7350, 563, 5, 35, 5, 72), -- Vendeur Chasseur d'Astrub
    (7397, 551, 5, 35, 5, 72), -- Vendeur Paysan d'Astrub
    (7413, 546, 5, 35, 5, 72), -- Vendeur de Ressources d'Astrub
    (7443, 550, 5, 35, 5, 72), -- Vendeur Mineur d'Astrub
    (7501, 559, 5, 35, 5, 72), -- Vendeur Poissonnier d'Astrub
    (7510, 561, 5, 35, 5, 72), -- Vendeur Boulanger d'Astrub
    (7511, 547, 5, 35, 5, 72), -- Vendeur Forgeron d'Astrub
    (7512, 548, 5, 35, 5, 72), -- Vendeur Sculpteur d'Astrub
    (7513, 560, 5, 35, 5, 72), -- Vendeur Tailleur d'Astrub
    (7514, 555, 5, 35, 5, 72), -- Vendeur Bijoutier d'Astrub
    (7515, 553, 5, 35, 5, 72), -- Vendeur Boucher d'Astrub
    (7516, 557, 5, 35, 5, 72), -- Vendeur Alchimiste d'Astrub
    (7602, 552, 5, 35, 5, 72), -- Vendeur Cordonnier d'Astrub
    (8039, 678, 5, 35, 5, 72), -- Vendeur Bouclier de Pandala
    (8482, 699, 1, 1000, 20, 320), -- Vendeur d'âmes de Brâkmar
    (8753, 715, 1, 1000, 20, 320), -- Vendeur Animaux de Brâkmar
    (8754, 717, 1, 1000, 20, 320), -- Vendeur Documents de Brâkmar
    (8756, 719, 1, 1000, 20, 320), -- Vendeur Runes de Brâkmar
    (8757, 718, 1, 1000, 20, 320), -- Vendeur Runes de Bonta
    (8759, 714, 1, 1000, 20, 320), -- Vendeur Animaux de Bonta
    (8760, 716, 1, 1000, 20, 320), -- Vendeur de Documents de Bonta
    (10129, 698, 1, 1000, 20, 320), -- Vendeur d'âmes de Bonta
    (12262, 1220, 5, 35, 5, 72); -- Vendeur Bricoleur d'Astrub

INSERT INTO auction_house_item_types (map_id, item_type_id) VALUES
    (2221, 33), (2221, 42), (3412, 74), (4098, 5), (4098, 6), (4098, 7),
    (4098, 8), (4098, 19), (4098, 20), (4098, 21), (4098, 22), (4172, 16),
    (4172, 17), (4172, 81), (4174, 2), (4174, 3), (4174, 4), (4178, 38),
    (4178, 95), (4178, 96), (4178, 98), (4178, 108), (4179, 39), (4179, 40),
    (4179, 50), (4179, 51), (4179, 88), (4183, 10), (4183, 11), (4216, 1),
    (4216, 9), (4232, 84), (4232, 93), (4232, 112), (4232, 114), (4247, 41),
    (4247, 49), (4247, 62), (4262, 15), (4262, 35), (4262, 36), (4262, 46),
    (4262, 47), (4262, 48), (4262, 53), (4262, 54), (4262, 55), (4262, 56),
    (4262, 57), (4262, 58), (4262, 59), (4262, 65), (4262, 68), (4262, 103),
    (4262, 104), (4262, 105), (4262, 106), (4262, 107), (4262, 109), (4262, 110),
    (4262, 111), (4271, 12), (4271, 14), (4271, 26), (4271, 43), (4271, 44),
    (4271, 45), (4271, 66), (4271, 70), (4271, 71), (4271, 86), (4287, 63),
    (4287, 64), (4287, 69), (4299, 34), (4299, 52), (4299, 60), (4562, 10),
    (4562, 11), (4588, 16), (4588, 17), (4588, 81), (4595, 63), (4595, 64),
    (4595, 69), (4607, 12), (4607, 14), (4607, 26), (4607, 43), (4607, 44),
    (4607, 45), (4607, 66), (4607, 70), (4607, 71), (4607, 86), (4615, 41),
    (4615, 49), (4615, 62), (4618, 2), (4618, 3), (4618, 4), (4622, 1),
    (4622, 9), (4627, 84), (4627, 93), (4627, 112), (4627, 114), (4629, 34),
    (4629, 52), (4629, 60), (4630, 33), (4630, 42), (4646, 15), (4646, 35),
    (4646, 36), (4646, 46), (4646, 47), (4646, 48), (4646, 53), (4646, 54),
    (4646, 55), (4646, 56), (4646, 57), (4646, 58), (4646, 59), (4646, 65),
    (4646, 68), (4646, 103), (4646, 104), (4646, 105), (4646, 106), (4646, 107),
    (4646, 109), (4646, 110), (4646, 111), (5112, 38), (5112, 95), (5112, 96),
    (5112, 98), (5112, 108), (5311, 39), (5311, 40), (5311, 50), (5311, 51),
    (5311, 88), (5317, 5), (5317, 6), (5317, 7), (5317, 8), (5317, 19),
    (5317, 20), (5317, 21), (5317, 22), (6159, 87), (6167, 87), (7289, 38),
    (7289, 95), (7289, 96), (7289, 98), (7289, 108), (7348, 28), (7348, 41),
    (7348, 49), (7348, 62), (7350, 28), (7350, 63), (7350, 64), (7350, 69),
    (7397, 34), (7397, 52), (7397, 60), (7413, 15), (7413, 35), (7413, 36),
    (7413, 46), (7413, 47), (7413, 48), (7413, 53), (7413, 54), (7413, 55),
    (7413, 56), (7413, 57), (7413, 58), (7413, 59), (7413, 65), (7413, 68),
    (7413, 103), (7413, 104), (7413, 105), (7413, 106), (7413, 107), (7413, 109),
    (7413, 110), (7413, 111), (7443, 39), (7443, 40), (7443, 50), (7443, 51),
    (7443, 88), (7501, 41), (7501, 49), (7501, 62), (7510, 33), (7510, 42),
    (7511, 5), (7511, 6), (7511, 7), (7511, 8), (7511, 19), (7511, 20),
    (7511, 21), (7511, 22), (7512, 2), (7512, 3), (7512, 4), (7513, 16),
    (7513, 17), (7513, 81), (7514, 1), (7514, 9), (7515, 63), (7515, 64),
    (7515, 69), (7516, 12), (7516, 14), (7516, 26), (7516, 43), (7516, 44),
    (7516, 45), (7516, 66), (7516, 70), (7516, 71), (7516, 86), (7602, 10),
    (7602, 11), (8039, 82), (8482, 83), (8482, 85), (8753, 18), (8753, 72),
    (8753, 77), (8753, 90), (8753, 97), (8753, 113), (8753, 116), (8754, 13),
    (8754, 25), (8754, 73), (8754, 75), (8754, 76), (8756, 78), (8757, 78),
    (8759, 18), (8759, 72), (8759, 77), (8759, 90), (8759, 97), (8759, 113),
    (8759, 116), (8760, 13), (8760, 25), (8760, 73), (8760, 75), (8760, 76),
    (10129, 83), (10129, 85), (12262, 84), (12262, 93), (12262, 112), (12262, 114);
