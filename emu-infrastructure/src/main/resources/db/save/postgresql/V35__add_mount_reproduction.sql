-- Reproduction des dragodindes. Identique sur SQLite et PostgreSQL.
ALTER TABLE mounts ADD COLUMN castrated BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE mounts ADD COLUMN reproductions INTEGER NOT NULL DEFAULT 0;
-- Races des 14 ancêtres séparées par des virgules, 0 pour un inconnu ; NULL quand aucun n'est connu.
ALTER TABLE mounts ADD COLUMN ancestors VARCHAR(100);
-- Gestation : son début (secondes depuis 1970) et le père tel qu'il était alors. NULL hors gestation.
ALTER TABLE mounts ADD COLUMN pregnant_since BIGINT;
ALTER TABLE mounts ADD COLUMN father_model_id INTEGER;
ALTER TABLE mounts ADD COLUMN father_ancestors VARCHAR(100);
