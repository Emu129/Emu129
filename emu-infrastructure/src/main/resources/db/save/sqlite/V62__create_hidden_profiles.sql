-- Personnages dont le joueur a masqué la page publique du site (EMU129-324) ; sans ligne, elle est visible.
CREATE TABLE hidden_profiles (
    character_id INTEGER NOT NULL PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE
);
