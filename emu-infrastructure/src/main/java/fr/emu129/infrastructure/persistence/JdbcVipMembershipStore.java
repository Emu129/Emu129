package fr.emu129.infrastructure.persistence;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.VipMembershipStore;
import fr.emu129.domain.account.AccountId;

/** Dans la base des comptes, commune à tous les serveurs de jeu. */
public final class JdbcVipMembershipStore implements VipMembershipStore {

    private final JdbcClient jdbc;

    public JdbcVipMembershipStore(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<Instant> findExpiry(AccountId accountId) {
        return jdbc.sql("SELECT expires_at FROM account_vip WHERE account_id = ?")
                .param(accountId.value())
                .query((row, index) -> Instant.ofEpochMilli(row.getLong("expires_at")))
                .optional();
    }

    @Override
    public Instant extend(AccountId accountId, Instant now, Duration duration) {
        jdbc.sql("""
                        INSERT INTO account_vip (account_id, expires_at) VALUES (:account, :now + :added)
                        ON CONFLICT (account_id) DO UPDATE SET expires_at = :added
                        + CASE WHEN account_vip.expires_at > :now THEN account_vip.expires_at ELSE :now END""")
                .param("account", accountId.value())
                .param("now", now.toEpochMilli())
                .param("added", duration.toMillis())
                .update();
        return findExpiry(accountId).orElseThrow();
    }
}
