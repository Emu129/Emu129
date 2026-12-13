-- Seules les clés auto-incrémentées diffèrent de la version PostgreSQL.
CREATE TABLE accounts (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    username        VARCHAR(32)  NOT NULL UNIQUE COLLATE NOCASE,
    password_hash   VARCHAR(100) NOT NULL,
    nickname        VARCHAR(32)  NOT NULL,
    secret_question VARCHAR(100) NOT NULL DEFAULT '',
    secret_answer   VARCHAR(100) NOT NULL DEFAULT '',
    gm_level        INTEGER      NOT NULL DEFAULT 0,
    banned          BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE characters (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    account_id INTEGER     NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    name       VARCHAR(20) NOT NULL UNIQUE COLLATE NOCASE,
    breed      INTEGER     NOT NULL,
    sex        INTEGER     NOT NULL,
    level      INTEGER     NOT NULL,
    gfx_id     INTEGER     NOT NULL,
    color1     INTEGER     NOT NULL DEFAULT -1,
    color2     INTEGER     NOT NULL DEFAULT -1,
    color3     INTEGER     NOT NULL DEFAULT -1,
    kamas      BIGINT      NOT NULL DEFAULT 0,
    map_id     INTEGER     NOT NULL,
    cell_id    INTEGER     NOT NULL,
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_characters_account ON characters (account_id);
