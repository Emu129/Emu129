-- Titres des personnages. Seul le type des identifiants diffère de la version PostgreSQL.
-- title_id : entrée PT[id] du fichier lang « titles » (lang/text/titles_fr.txt), qui vit hors de la base :
-- pas de clé étrangère possible. parameter remplace le « %1 » du titre ('' s'il n'en a pas).
-- worn : le titre que le personnage porte, au plus un.
CREATE TABLE character_titles (
    character_id INTEGER     NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    title_id     INTEGER     NOT NULL CHECK (title_id > 0),
    parameter    VARCHAR(30) NOT NULL DEFAULT '',
    worn         BOOLEAN     NOT NULL DEFAULT FALSE,
    PRIMARY KEY (character_id, title_id)
);

CREATE UNIQUE INDEX uq_character_titles_worn ON character_titles (character_id) WHERE worn;
