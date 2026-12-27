-- Mariages (EMU129-196). Seul le type des identifiants diffère de la version PostgreSQL.
-- Une ligne par couple ; le mariage disparaît avec l'un des deux personnages.
CREATE TABLE marriages (
    first_character_id  INTEGER NOT NULL PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE,
    second_character_id INTEGER NOT NULL UNIQUE REFERENCES characters (id) ON DELETE CASCADE,
    CHECK (first_character_id <> second_character_id)
);
