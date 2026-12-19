-- Métiers des personnages. Seul le type des identifiants diffère de la version PostgreSQL.
-- job_id : métier de la base monde (table jobs), qui vit dans une autre base : pas de clé étrangère possible.
-- position : ordre d'apprentissage, qui est celui du livre des métiers du client.
-- options : options d'artisan (masque du client : 1 payant, 2 gratuit en cas d'échec, 4 ressources fournies).
CREATE TABLE character_jobs (
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    job_id       INTEGER NOT NULL CHECK (job_id > 0),
    position     INTEGER NOT NULL CHECK (position >= 0),
    level        INTEGER NOT NULL CHECK (level BETWEEN 1 AND 100),
    experience   BIGINT  NOT NULL CHECK (experience >= 0),
    options      INTEGER NOT NULL DEFAULT 0 CHECK (options >= 0),
    PRIMARY KEY (character_id, job_id)
);
