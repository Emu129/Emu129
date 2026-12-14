-- Sauvegarde des joueurs. Seules les clés auto-incrémentées diffèrent de la version PostgreSQL.
CREATE TABLE accounts (
    id                INTEGER PRIMARY KEY AUTOINCREMENT,
    username          VARCHAR(32)  NOT NULL UNIQUE,
    password_hash     VARCHAR(100) NOT NULL,
    nickname          VARCHAR(32)  NOT NULL,
    secret_question   VARCHAR(100) NOT NULL DEFAULT '',
    secret_answer     VARCHAR(100) NOT NULL DEFAULT '',
    game_master_level INTEGER      NOT NULL DEFAULT 0,
    banned            BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Couleurs en RGB, NULL pour celles de la classe. La carte est vérifiée par le serveur au chargement :
-- elle vit dans la base monde, une clé étrangère est impossible.
CREATE TABLE characters (
    id                    INTEGER PRIMARY KEY AUTOINCREMENT,
    account_id            INTEGER     NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    name                  VARCHAR(20) NOT NULL,
    breed                 INTEGER     NOT NULL,
    gender                INTEGER     NOT NULL CHECK (gender IN (0, 1)),
    level                 INTEGER     NOT NULL CHECK (level >= 1),
    experience            BIGINT      NOT NULL DEFAULT 0,
    characteristic_points INTEGER     NOT NULL DEFAULT 0,
    spell_points          INTEGER     NOT NULL DEFAULT 0,
    color_1               INTEGER,
    color_2               INTEGER,
    color_3               INTEGER,
    kamas                 BIGINT      NOT NULL DEFAULT 0,
    map_id                INTEGER     NOT NULL,
    cell_id               INTEGER     NOT NULL,
    created_at            TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX uq_characters_name ON characters (LOWER(name));
CREATE INDEX idx_characters_account ON characters (account_id);
