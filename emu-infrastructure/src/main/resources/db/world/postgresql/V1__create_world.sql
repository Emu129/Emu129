-- Base monde : données fixes du jeu, recréables à tout moment depuis l'archive.
CREATE TABLE maps (
    id             INTEGER     NOT NULL PRIMARY KEY,
    version        VARCHAR(20) NOT NULL,
    encryption_key TEXT        NOT NULL,
    width          INTEGER     NOT NULL,
    height         INTEGER     NOT NULL,
    x              INTEGER     NOT NULL,
    y              INTEGER     NOT NULL,
    sub_area_id    INTEGER     NOT NULL,
    cell_data      TEXT        NOT NULL
);

CREATE TABLE experience_levels (
    level                INTEGER NOT NULL PRIMARY KEY,
    character_experience BIGINT  NOT NULL
);
