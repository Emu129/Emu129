-- Joueurs enfermés dans la prison d'une cité (EMU129-223). Seul le type des identifiants diffère de l'autre version.
-- since : début de la peine, en millisecondes ; le grade d'alors en fixe la durée.
CREATE TABLE prisoners (
    character_id INTEGER NOT NULL PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE,
    city         VARCHAR(20) NOT NULL,
    grade        INTEGER NOT NULL,
    since        BIGINT NOT NULL
);
