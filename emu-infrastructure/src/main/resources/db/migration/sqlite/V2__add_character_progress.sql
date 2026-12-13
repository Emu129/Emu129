-- Expérience et points à répartir. Les personnages existants reçoivent les points de leur niveau.
ALTER TABLE characters ADD COLUMN experience BIGINT NOT NULL DEFAULT 0;
ALTER TABLE characters ADD COLUMN characteristic_points INTEGER NOT NULL DEFAULT 0;
ALTER TABLE characters ADD COLUMN spell_points INTEGER NOT NULL DEFAULT 0;
UPDATE characters SET characteristic_points = (level - 1) * 5, spell_points = level - 1;
