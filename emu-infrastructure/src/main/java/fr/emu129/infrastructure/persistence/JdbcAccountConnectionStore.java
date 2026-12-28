package fr.emu129.infrastructure.persistence;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.AccountConnectionStore;
import fr.emu129.domain.account.AccountConnection;
import fr.emu129.domain.account.AccountId;

/** Dans la base des comptes, commune à tous les serveurs de jeu. */
public final class JdbcAccountConnectionStore implements AccountConnectionStore {

    private final JdbcClient jdbc;

    public JdbcAccountConnectionStore(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<AccountConnection> findLast(AccountId accountId) {
        return jdbc.sql("SELECT connected_at, masked_address FROM account_connections WHERE account_id = ?")
                .param(accountId.value())
                .query((row, index) -> new AccountConnection(Instant.ofEpochMilli(row.getLong("connected_at")),
                        row.getString("masked_address")))
                .optional();
    }

    @Override
    public void saveLast(AccountId accountId, AccountConnection connection) {
        jdbc.sql("""
                        INSERT INTO account_connections (account_id, connected_at, masked_address) VALUES (?, ?, ?)
                        ON CONFLICT (account_id) DO UPDATE
                        SET connected_at = excluded.connected_at, masked_address = excluded.masked_address""")
                .params(accountId.value(), connection.at().toEpochMilli(), connection.maskedAddress())
                .update();
    }
}
