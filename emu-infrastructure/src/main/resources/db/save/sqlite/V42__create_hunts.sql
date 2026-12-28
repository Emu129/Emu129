-- Traques (EMU129-179). Seul le type des identifiants et des dates diffère de la version PostgreSQL.
-- Le dernier contrat de chaque chasseur sur chaque cible ; il disparaît avec l'un des deux personnages.
CREATE TABLE hunts (
    hunter_id  INTEGER     NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    target_id  INTEGER     NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    started_at INTEGER     NOT NULL,
    outcome    VARCHAR(10) NOT NULL CHECK (outcome IN ('RUNNING', 'WON', 'LOST', 'ABANDONED')),
    PRIMARY KEY (hunter_id, target_id),
    CHECK (hunter_id <> target_id)
);
