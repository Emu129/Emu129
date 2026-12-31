-- Les emplacements de personnage achetés en plus sur ce serveur (EMU129-426).
CREATE TABLE character_slots (
    account_id BIGINT  NOT NULL PRIMARY KEY,
    bought     INTEGER NOT NULL CHECK (bought > 0)
);
