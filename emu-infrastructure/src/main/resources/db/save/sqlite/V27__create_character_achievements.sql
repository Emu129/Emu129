-- Succès des personnages (EMU129-62). Seul le type des identifiants diffère de la version PostgreSQL.
-- achievement_id, objective_id : numéros du fichier lang « achievements » du client.
-- earned_at : moment où le succès a été obtenu, en millisecondes depuis 1970.
-- reward_claimed : sa récompense a été reçue, ou il n'en a pas.
CREATE TABLE character_achievements (
    character_id   INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    achievement_id INTEGER NOT NULL CHECK (achievement_id > 0),
    earned_at      BIGINT NOT NULL,
    reward_claimed BOOLEAN NOT NULL,
    PRIMARY KEY (character_id, achievement_id)
);

-- Progression des objectifs commencés.
CREATE TABLE character_achievement_objectives (
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    objective_id INTEGER NOT NULL CHECK (objective_id > 0),
    progress     INTEGER NOT NULL CHECK (progress > 0),
    PRIMARY KEY (character_id, objective_id)
);
