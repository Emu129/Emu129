-- Guildes (EMU129-12). Seul le type des identifiants diffère de la version PostgreSQL.
-- name_key : le nom en minuscules ; deux guildes ne diffèrent jamais que par leurs majuscules.
-- prospecting, wisdom, pods, tax_collectors : caractéristiques des percepteurs, déjà améliorées.
-- note, information : textes de la fenêtre de guilde ; *_at en millisecondes depuis 1970.
-- size_waived : un maître du jeu dispense la guilde du nombre minimal de membres.
CREATE TABLE guilds (
    id                 INTEGER PRIMARY KEY AUTOINCREMENT,
    name               TEXT    NOT NULL,
    name_key           TEXT    NOT NULL UNIQUE,
    background         INTEGER NOT NULL,
    background_color   INTEGER NOT NULL,
    symbol             INTEGER NOT NULL,
    symbol_color       INTEGER NOT NULL,
    experience         BIGINT  NOT NULL DEFAULT 0 CHECK (experience >= 0),
    prospecting        INTEGER NOT NULL,
    wisdom             INTEGER NOT NULL,
    pods               INTEGER NOT NULL,
    tax_collectors     INTEGER NOT NULL,
    note               TEXT    NOT NULL DEFAULT '',
    note_author        TEXT    NOT NULL DEFAULT '',
    note_at            BIGINT  NOT NULL DEFAULT 0,
    information        TEXT    NOT NULL DEFAULT '',
    information_author TEXT    NOT NULL DEFAULT '',
    information_at     BIGINT  NOT NULL DEFAULT 0,
    size_waived        BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (background, background_color, symbol, symbol_color)
);

-- Un personnage a une guilde au plus. rank_id : numéro du fichier lang « ranks » du client, 1 pour le meneur.
-- rights : somme de bits du client. experience_percent : part de l'expérience de combat donnée à la guilde.
CREATE TABLE guild_members (
    character_id       INTEGER PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE,
    guild_id           INTEGER NOT NULL REFERENCES guilds (id) ON DELETE CASCADE,
    rank_id            INTEGER NOT NULL,
    rights             INTEGER NOT NULL,
    experience_percent INTEGER NOT NULL CHECK (experience_percent BETWEEN 0 AND 90),
    experience_given   BIGINT  NOT NULL DEFAULT 0 CHECK (experience_given >= 0)
);

CREATE INDEX idx_guild_members_guild ON guild_members (guild_id);

-- Sorts des percepteurs améliorés ; un sort absent est au niveau 0.
CREATE TABLE guild_spells (
    guild_id INTEGER NOT NULL REFERENCES guilds (id) ON DELETE CASCADE,
    spell_id INTEGER NOT NULL,
    level    INTEGER NOT NULL CHECK (level > 0),
    PRIMARY KEY (guild_id, spell_id)
);

-- Rangs que le meneur a renommés.
CREATE TABLE guild_rank_names (
    guild_id INTEGER NOT NULL REFERENCES guilds (id) ON DELETE CASCADE,
    rank_id  INTEGER NOT NULL,
    name     TEXT    NOT NULL,
    PRIMARY KEY (guild_id, rank_id)
);
