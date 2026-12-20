-- Quêtes des personnages (EMU129-5). Seul le type des identifiants diffère de la version PostgreSQL.
-- quest_id, step_id : quête et étape de la base monde (tables quests, quest_steps), qui vit dans une autre base :
-- pas de clé étrangère possible.
-- position : ordre dans lequel le personnage a commencé ses quêtes, qui est celui de son journal.
-- completed_objectives : objectifs déjà remplis de l'étape en cours, séparés par des virgules (vide sinon).
-- finished : la quête est terminée ; step_id est alors sa dernière étape.
CREATE TABLE character_quests (
    character_id         INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    quest_id             INTEGER NOT NULL CHECK (quest_id > 0),
    position             INTEGER NOT NULL CHECK (position >= 0),
    step_id              INTEGER NOT NULL CHECK (step_id > 0),
    completed_objectives VARCHAR(500) NOT NULL DEFAULT '',
    finished             BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (character_id, quest_id)
);
