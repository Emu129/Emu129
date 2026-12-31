-- Un personnage supprimé reste un temps dans la sauvegarde, pour que la boutique puisse le rendre (EMU129-429).
-- Date de suppression en millisecondes ; NULL pour un personnage du jeu. Son nom redevient libre aussitôt.
ALTER TABLE characters ADD COLUMN deleted_at BIGINT;
DROP INDEX uq_characters_name;
CREATE UNIQUE INDEX uq_characters_name ON characters (LOWER(name)) WHERE deleted_at IS NULL;
CREATE INDEX idx_characters_deleted ON characters (deleted_at) WHERE deleted_at IS NOT NULL;
