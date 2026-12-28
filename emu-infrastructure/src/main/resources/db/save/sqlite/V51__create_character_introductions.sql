-- Personnages qui ont vu l'introduction du jeu (EMU129-207). Seul le type des identifiants diffère de l'autre version.
CREATE TABLE character_introductions (
    character_id INTEGER NOT NULL PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE
);

-- Les personnages déjà créés n'ont plus rien à découvrir.
INSERT INTO character_introductions (character_id) SELECT id FROM characters;
