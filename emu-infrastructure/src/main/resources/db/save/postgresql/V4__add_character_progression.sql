-- Points investis dans chaque caractéristique (hors équipement), et sorts connus des personnages.
ALTER TABLE characters ADD COLUMN strength INTEGER NOT NULL DEFAULT 0;
ALTER TABLE characters ADD COLUMN vitality INTEGER NOT NULL DEFAULT 0;
ALTER TABLE characters ADD COLUMN wisdom INTEGER NOT NULL DEFAULT 0;
ALTER TABLE characters ADD COLUMN chance INTEGER NOT NULL DEFAULT 0;
ALTER TABLE characters ADD COLUMN agility INTEGER NOT NULL DEFAULT 0;
ALTER TABLE characters ADD COLUMN intelligence INTEGER NOT NULL DEFAULT 0;

-- Le sort vit dans la base monde : pas de clé étrangère possible. position : case de la barre de sorts
-- (1 à 24), 0 si le sort n'y est pas.
CREATE TABLE character_spells (
    character_id BIGINT  NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    spell_id     INTEGER NOT NULL,
    level        INTEGER NOT NULL CHECK (level BETWEEN 1 AND 6),
    position     INTEGER NOT NULL DEFAULT 0 CHECK (position BETWEEN 0 AND 24),
    PRIMARY KEY (character_id, spell_id)
);
