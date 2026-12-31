package fr.emu129.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.OgrineLedger;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;

/** Dans la base des comptes, commune à tous les serveurs de jeu. */
public final class JdbcOgrineLedger implements OgrineLedger {

    private final JdbcClient jdbc;

    public JdbcOgrineLedger(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public long balance(AccountId accountId) {
        return jdbc.sql("SELECT balance FROM ogrine_balances WHERE account_id = ?")
                .param(accountId.value()).query(Long.class).optional().orElse(0L);
    }

    @Override
    public boolean record(AccountId accountId, OgrineMovement movement) {
        if (movement.amount() > 0) {
            credit(accountId, movement.amount());
        } else if (!debit(accountId, -movement.amount())) {
            return false;
        }
        jdbc.sql("""
                        INSERT INTO ogrine_movements (account_id, moved_at, amount, reason, detail, author)
                        VALUES (?, ?, ?, ?, ?, ?)""")
                .params(accountId.value(), movement.at().toEpochMilli(), movement.amount(), movement.reason().name(),
                        movement.detail(), movement.author())
                .update();
        return true;
    }

    private void credit(AccountId accountId, long amount) {
        jdbc.sql("""
                        INSERT INTO ogrine_balances (account_id, balance) VALUES (?, ?)
                        ON CONFLICT (account_id) DO UPDATE SET balance = ogrine_balances.balance + excluded.balance""")
                .params(accountId.value(), amount).update();
    }

    /** Le contrôle et le débit ne font qu'une requête : deux achats en même temps ne dépensent pas deux fois. */
    private boolean debit(AccountId accountId, long amount) {
        return jdbc.sql("UPDATE ogrine_balances SET balance = balance - ? WHERE account_id = ? AND balance >= ?")
                .params(amount, accountId.value(), amount).update() == 1;
    }

    @Override
    public List<OgrineMovement> latest(AccountId accountId, int limit) {
        return jdbc.sql("""
                        SELECT moved_at, amount, reason, detail, author FROM ogrine_movements
                        WHERE account_id = ? ORDER BY id DESC LIMIT ?""")
                .params(accountId.value(), limit)
                .query((row, index) -> new OgrineMovement(Instant.ofEpochMilli(row.getLong("moved_at")),
                        row.getLong("amount"), OgrineReason.valueOf(row.getString("reason")),
                        row.getString("detail"), row.getString("author")))
                .list();
    }
}
