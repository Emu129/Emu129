-- Zaaps découverts par chaque personnage (EMU129-204). Seul le type des identifiants diffère de l'autre version.
-- map_id -1 : il les connaît tous.
CREATE TABLE character_zaaps (
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    map_id       INTEGER NOT NULL,
    PRIMARY KEY (character_id, map_id)
);

-- Les personnages d'avant la découverte des zaaps les gardent tous.
INSERT INTO character_zaaps (character_id, map_id) SELECT id, -1 FROM characters;
