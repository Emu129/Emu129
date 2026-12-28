-- Comptes qui ne veulent pas être prévenus quand un ami se connecte (EMU129-236).
CREATE TABLE declined_friend_alerts (
    account_id BIGINT NOT NULL PRIMARY KEY REFERENCES accounts (id) ON DELETE CASCADE
);
