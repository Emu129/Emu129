-- Seules les clés auto-incrémentées diffèrent de la version PostgreSQL.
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

CREATE TABLE characters (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    account_id      INTEGER     NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    name            VARCHAR(20) NOT NULL,
    breed           INTEGER     NOT NULL,
    gender          INTEGER     NOT NULL,
    level           INTEGER     NOT NULL,
    primary_color   INTEGER     NOT NULL DEFAULT -1,
    secondary_color INTEGER     NOT NULL DEFAULT -1,
    tertiary_color  INTEGER     NOT NULL DEFAULT -1,
    kamas           BIGINT      NOT NULL DEFAULT 0,
    map_id          INTEGER     NOT NULL,
    cell_id         INTEGER     NOT NULL,
    created_at      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX uq_characters_name ON characters (LOWER(name));
CREATE INDEX idx_characters_account ON characters (account_id);
