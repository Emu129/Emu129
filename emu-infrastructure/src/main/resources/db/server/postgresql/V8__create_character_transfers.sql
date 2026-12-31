-- Les personnages qu'un compte propose de donner à un autre, tant que celui-ci n'a pas répondu (EMU129-430).
CREATE TABLE character_transfers (
    character_id        BIGINT NOT NULL PRIMARY KEY REFERENCES characters (id) ON DELETE CASCADE,
    receiver_account_id BIGINT NOT NULL
);
CREATE INDEX idx_character_transfers_receiver ON character_transfers (receiver_account_id);
