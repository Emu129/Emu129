package fr.emu129.infrastructure.persistence;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.WebSessionStore;
import fr.emu129.domain.account.AccountId;

/** SQL standard uniquement : identique sur SQLite et PostgreSQL. Les dates sont en secondes depuis 1970. */
public final class JdbcWebSessionStore implements WebSessionStore {

    private final JdbcClient jdbc;

    public JdbcWebSessionStore(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public void add(AccountId accountId, String tokenHash, Instant expiresAt) {
        jdbc.sql("INSERT INTO web_sessions (token_hash, account_id, expires_at) VALUES (?, ?, ?)")
                .params(tokenHash, accountId.value(), expiresAt.getEpochSecond())
                .update();
    }

    @Override
    public Optional<StoredSession> find(String tokenHash, Instant now) {
        return jdbc.sql("SELECT account_id, expires_at FROM web_sessions WHERE token_hash = ? AND expires_at > ?")
                .params(tokenHash, now.getEpochSecond())
                .query((row, index) -> new StoredSession(new AccountId(row.getLong("account_id")),
                        Instant.ofEpochSecond(row.getLong("expires_at"))))
                .optional();
    }

    @Override
    public void extend(String tokenHash, Instant expiresAt) {
        jdbc.sql("UPDATE web_sessions SET expires_at = ? WHERE token_hash = ?")
                .params(expiresAt.getEpochSecond(), tokenHash)
                .update();
    }

    @Override
    public void remove(String tokenHash) {
        jdbc.sql("DELETE FROM web_sessions WHERE token_hash = ?").param(tokenHash).update();
    }

    @Override
    public void removeAllExcept(AccountId accountId, String keptTokenHash) {
        jdbc.sql("DELETE FROM web_sessions WHERE account_id = ? AND token_hash <> ?")
                .params(accountId.value(), keptTokenHash)
                .update();
    }

    @Override
    public void removeExpired(Instant now) {
        jdbc.sql("DELETE FROM web_sessions WHERE expires_at <= ?").param(now.getEpochSecond()).update();
    }
}
