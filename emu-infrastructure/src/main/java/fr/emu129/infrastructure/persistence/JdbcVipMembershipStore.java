package fr.emu129.infrastructure.persistence;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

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
    public Set<AccountId> findActive(Instant now) {
        return jdbc.sql("SELECT account_id FROM account_vip WHERE expires_at > ?")
                .param(now.toEpochMilli())
                .query((row, index) -> new AccountId(row.getLong("account_id")))
                .set();
    }
}
