-- « Rester connecté » dans l'Uplauncher. Seule l'empreinte SHA-256 de la clé est gardée ; expires_at est en secondes.
CREATE TABLE remembered_logins (
    key_hash   CHAR(64) NOT NULL PRIMARY KEY,
    account_id INTEGER NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    expires_at BIGINT NOT NULL
);

CREATE INDEX idx_remembered_logins_account ON remembered_logins (account_id);
