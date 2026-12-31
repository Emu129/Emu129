-- Les ogrines, monnaie du compte commune à tous les serveurs de jeu (EMU129-349).
CREATE TABLE ogrine_balances (
    account_id INTEGER NOT NULL PRIMARY KEY REFERENCES accounts (id) ON DELETE CASCADE,
    balance    INTEGER NOT NULL CHECK (balance >= 0)
);

CREATE TABLE ogrine_movements (
    id         INTEGER      PRIMARY KEY AUTOINCREMENT,
    account_id INTEGER      NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    moved_at   INTEGER      NOT NULL,             -- millisecondes depuis 1970
    amount     INTEGER      NOT NULL,             -- négatif pour une dépense
    reason     VARCHAR(20)  NOT NULL,
    detail     VARCHAR(100) NOT NULL DEFAULT ''   -- ce qui a été acheté, ou le motif
);
CREATE INDEX idx_ogrine_movements_account ON ogrine_movements (account_id, id);
