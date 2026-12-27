-- Alignement (EMU129-11) : camp (0 neutre, 1 Bonta, 2 Brâkmar, 3 mercenaire), niveau d'alignement, honneur, déshonneur,
-- ailes déployées ou non, place dans la cité (numéro de spécialisation du client) et date du dernier changement de camp
-- (en millisecondes, vide pour un personnage qui n'en a jamais changé).
ALTER TABLE characters ADD COLUMN alignment INTEGER NOT NULL DEFAULT 0 CHECK (alignment BETWEEN 0 AND 3);
ALTER TABLE characters ADD COLUMN alignment_level INTEGER NOT NULL DEFAULT 0 CHECK (alignment_level BETWEEN 0 AND 100);
ALTER TABLE characters ADD COLUMN honour INTEGER NOT NULL DEFAULT 0 CHECK (honour >= 0);
ALTER TABLE characters ADD COLUMN disgrace INTEGER NOT NULL DEFAULT 0 CHECK (disgrace >= 0);
ALTER TABLE characters ADD COLUMN wings_shown BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE characters ADD COLUMN specialization INTEGER NOT NULL DEFAULT 0;
ALTER TABLE characters ADD COLUMN aligned_at BIGINT;
