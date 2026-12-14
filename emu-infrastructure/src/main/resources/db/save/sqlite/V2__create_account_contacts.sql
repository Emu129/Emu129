-- Listes d'amis et d'ennemis : elles appartiennent au compte, pas au personnage.
CREATE TABLE account_contacts (
    account_id         INTEGER     NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    contact_account_id INTEGER     NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    kind               VARCHAR(10) NOT NULL CHECK (kind IN ('FRIEND', 'ENEMY')),
    added_at           TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (account_id, contact_account_id, kind),
    CHECK (account_id <> contact_account_id)
);
