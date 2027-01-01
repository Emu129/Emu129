-- Les quêtes des bots (EMU129-455) : leur avancée dans la tour d'une saison. Mêmes colonnes que character_quests.
CREATE TABLE bot_quests (
    character_id         BIGINT       NOT NULL REFERENCES bot_characters (id) ON DELETE CASCADE,
    quest_id             INTEGER      NOT NULL CHECK (quest_id > 0),
    position             INTEGER      NOT NULL CHECK (position >= 0),
    step_id              INTEGER      NOT NULL CHECK (step_id > 0),
    completed_objectives VARCHAR(500) NOT NULL DEFAULT '',
    finished             BOOLEAN      NOT NULL DEFAULT FALSE,
    finished_at          BIGINT       NOT NULL DEFAULT 0,
    PRIMARY KEY (character_id, quest_id)
);
