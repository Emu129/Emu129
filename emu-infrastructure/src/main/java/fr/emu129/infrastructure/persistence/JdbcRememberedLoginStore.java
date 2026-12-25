package fr.emu129.infrastructure.persistence;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.RememberedLoginStore;
import fr.emu129.domain.account.AccountId;

/** SQL standard uniquement : identique sur SQLite et PostgreSQL. Les dates sont en secondes depuis 1970. */
public final class JdbcRememberedLoginStore implements RememberedLoginStore {

    private final JdbcClient jdbc;

    public JdbcRememberedLoginStore(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public void add(AccountId accountId, String keyHash, Instant expiresAt) {
        jdbc.sql("INSERT INTO remembered_logins (key_hash, account_id, expires_at) VALUES (?, ?, ?)")
                .params(keyHash, accountId.value(), expiresAt.getEpochSecond())
                .update();
    }

    @Override
    public Optional<AccountId> find(String keyHash, Instant now) {
        return jdbc.sql("SELECT account_id FROM remembered_logins WHERE key_hash = ? AND expires_at > ?")
                .params(keyHash, now.getEpochSecond())
                .query(Long.class)
                .optional()
                .map(AccountId::new);
    }

    @Override
    public void extend(String keyHash, Instant expiresAt) {
        jdbc.sql("UPDATE remembered_logins SET expires_at = ? WHERE key_hash = ?")
                .params(expiresAt.getEpochSecond(), keyHash)
                .update();
    }

    @Override
    public void remove(String keyHash) {
        jdbc.sql("DELETE FROM remembered_logins WHERE key_hash = ?").param(keyHash).update();
    }

    @Override
    public void removeAll(AccountId accountId) {
        jdbc.sql("DELETE FROM remembered_logins WHERE account_id = ?").param(accountId.value()).update();
    }

    @Override
    public void removeExpired(Instant now) {
        jdbc.sql("DELETE FROM remembered_logins WHERE expires_at <= ?").param(now.getEpochSecond()).update();
    }
}
