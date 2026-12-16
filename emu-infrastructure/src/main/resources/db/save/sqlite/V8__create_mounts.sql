-- Dragodindes des personnages. Seules les clés auto-incrémentées diffèrent de la version PostgreSQL.
-- La race vit dans la base monde (mount_models) : pas de clé étrangère possible.
-- place : EQUIPPED (équipée), STABLE (à l'étable de l'enclos park_map_id) ou CERTIFICATE (rangée dans un
-- certificat, un objet dont l'effet 995 porte l'identifiant de la dragodinde).
-- ridden : son propriétaire la chevauche ; seulement quand elle est équipée.
CREATE TABLE mounts (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    character_id INTEGER     NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    model_id     INTEGER     NOT NULL,
    name         VARCHAR(20) NOT NULL,
    gender       INTEGER     NOT NULL CHECK (gender IN (0, 1)),
    level        INTEGER     NOT NULL CHECK (level BETWEEN 1 AND 100),
    experience   BIGINT      NOT NULL DEFAULT 0 CHECK (experience >= 0),
    place        VARCHAR(12) NOT NULL CHECK (place IN ('EQUIPPED', 'STABLE', 'CERTIFICATE')),
    park_map_id  INTEGER,
    ridden       BOOLEAN     NOT NULL DEFAULT FALSE,
    CHECK ((place = 'STABLE') = (park_map_id IS NOT NULL)),
    CHECK (NOT ridden OR place = 'EQUIPPED')
);

CREATE INDEX idx_mounts_character ON mounts (character_id);
-- Une seule dragodinde équipée par personnage.
CREATE UNIQUE INDEX uq_mounts_equipped ON mounts (character_id) WHERE place = 'EQUIPPED';

-- Part de son expérience de combat qu'un personnage donne à la dragodinde qu'il chevauche (0 à 90 %).
CREATE TABLE character_mount_settings (
    character_id     INTEGER NOT NULL PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE,
    experience_share INTEGER NOT NULL CHECK (experience_share BETWEEN 0 AND 90)
);
