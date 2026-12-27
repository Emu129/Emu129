-- Points de caractéristiques gagnés par parchemin, déjà comptés dans strength, vitality… Ceux pris avant restent inconnus.
ALTER TABLE characters ADD COLUMN scrolled_strength INTEGER NOT NULL DEFAULT 0 CHECK (scrolled_strength >= 0);
ALTER TABLE characters ADD COLUMN scrolled_vitality INTEGER NOT NULL DEFAULT 0 CHECK (scrolled_vitality >= 0);
ALTER TABLE characters ADD COLUMN scrolled_wisdom INTEGER NOT NULL DEFAULT 0 CHECK (scrolled_wisdom >= 0);
ALTER TABLE characters ADD COLUMN scrolled_chance INTEGER NOT NULL DEFAULT 0 CHECK (scrolled_chance >= 0);
ALTER TABLE characters ADD COLUMN scrolled_agility INTEGER NOT NULL DEFAULT 0 CHECK (scrolled_agility >= 0);
ALTER TABLE characters ADD COLUMN scrolled_intelligence INTEGER NOT NULL DEFAULT 0 CHECK (scrolled_intelligence >= 0);
