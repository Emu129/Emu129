-- Les bots de ce serveur (EMU129-412). Ils se relaient en jeu et gardent leur identité, leur niveau et leurs biens.
-- À part des personnages des joueurs : ni classements, ni comptes, ni statistiques ne peuvent les rencontrer.
CREATE TABLE bot_characters (
    id                    BIGINT      NOT NULL PRIMARY KEY,
    name                  VARCHAR(20) NOT NULL,
    breed                 INTEGER     NOT NULL,
    gender                INTEGER     NOT NULL CHECK (gender IN (0, 1)),
    level                 INTEGER     NOT NULL CHECK (level >= 1),
    experience            BIGINT      NOT NULL,
    characteristic_points INTEGER     NOT NULL,
    spell_points          INTEGER     NOT NULL,
    color_1               INTEGER,
    color_2               INTEGER,
    color_3               INTEGER,
    kamas                 BIGINT      NOT NULL CHECK (kamas >= 0),
    map_id                INTEGER     NOT NULL,
    cell_id               INTEGER     NOT NULL,
    strength              INTEGER     NOT NULL,
    vitality              INTEGER     NOT NULL,
    wisdom                INTEGER     NOT NULL,
    chance                INTEGER     NOT NULL,
    agility               INTEGER     NOT NULL,
    intelligence          INTEGER     NOT NULL,
    life_lost             INTEGER     NOT NULL CHECK (life_lost >= 0)
);
CREATE UNIQUE INDEX uq_bot_characters_name ON bot_characters (LOWER(name));

CREATE TABLE bot_spells (
    bot_id   BIGINT  NOT NULL REFERENCES bot_characters (id) ON DELETE CASCADE,
    spell_id INTEGER NOT NULL,
    level    INTEGER NOT NULL,
    position INTEGER NOT NULL,
    PRIMARY KEY (bot_id, spell_id)
);

-- effects : un effet par ligne, « numéro,minimum,maximum,texte ».
CREATE TABLE bot_items (
    id          BIGINT  NOT NULL PRIMARY KEY,
    bot_id      BIGINT  NOT NULL REFERENCES bot_characters (id) ON DELETE CASCADE,
    template_id INTEGER NOT NULL,
    quantity    INTEGER NOT NULL CHECK (quantity >= 1),
    position    INTEGER,
    effects     TEXT    NOT NULL
);
CREATE INDEX idx_bot_items_bot ON bot_items (bot_id);
