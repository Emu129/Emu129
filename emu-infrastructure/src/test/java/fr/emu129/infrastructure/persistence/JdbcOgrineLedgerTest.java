package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;

class JdbcOgrineLedgerTest {

    private static final Instant NOW = Instant.parse("2026-12-31T00:00:00Z");

    @TempDir
    private Path directory;

    private JdbcOgrineLedger ledger;
    private AccountId player;

    @BeforeEach
    void createSave() {
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("test.db"));
        TestSave.create(dataSource);
        JdbcClient jdbc = JdbcClient.create(dataSource);
        ledger = new JdbcOgrineLedger(jdbc);
        player = new JdbcAccountRepository(jdbc).add(new AccountDraft(new Username("player"), new PasswordHash("hash"),
                "Player", new SecretChallenge("Q ?", "A"), 0)).id();
    }

    private static OgrineMovement movement(long amount, String detail) {
        return new OgrineMovement(NOW, amount, OgrineReason.VIP, detail);
    }

    @Test
    void keepsTheBalanceAndTheHistory() {
        assertThat(ledger.balance(player)).isZero();
        assertThat(ledger.latest(player, 10)).isEmpty();

        assertThat(ledger.record(player, movement(50, "first"))).isTrue();
        assertThat(ledger.record(player, movement(20, "second"))).isTrue();
        assertThat(ledger.record(player, movement(-70, "third"))).isTrue();

        assertThat(ledger.balance(player)).isZero();
        assertThat(ledger.latest(player, 2)).containsExactly(movement(-70, "third"), movement(20, "second"));
    }

    @Test
    void neverGoesBelowZero() {
        assertThat(ledger.record(player, movement(-1, "nothing yet"))).isFalse();
        ledger.record(player, movement(50, "gain"));

        assertThat(ledger.record(player, movement(-51, "too much"))).isFalse();

        assertThat(ledger.balance(player)).isEqualTo(50);
        assertThat(ledger.latest(player, 10)).containsExactly(movement(50, "gain"));
    }
}
