-- Sessions du site, gardées au redémarrage du serveur. Seule l'empreinte SHA-256 du jeton est gardée ; expires_at est
-- en secondes.
CREATE TABLE web_sessions (
    token_hash CHAR(64) NOT NULL PRIMARY KEY,
    account_id INTEGER NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    expires_at BIGINT NOT NULL
);

CREATE INDEX idx_web_sessions_account ON web_sessions (account_id);
