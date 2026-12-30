-- Les métiers des bots (EMU129-413), dans l'ordre où ils les ont appris.
CREATE TABLE bot_jobs (
    bot_id     BIGINT  NOT NULL REFERENCES bot_characters (id) ON DELETE CASCADE,
    job_id     INTEGER NOT NULL,
    position   INTEGER NOT NULL,
    level      INTEGER NOT NULL CHECK (level BETWEEN 1 AND 100),
    experience BIGINT  NOT NULL CHECK (experience >= 0),
    PRIMARY KEY (bot_id, job_id)
);
