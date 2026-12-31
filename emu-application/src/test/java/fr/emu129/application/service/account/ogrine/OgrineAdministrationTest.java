package fr.emu129.application.service.account.ogrine;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryOgrineLedger;
import fr.emu129.application.port.in.account.ogrine.AdministerOgrinesUseCase;
import fr.emu129.application.port.in.account.ogrine.OgrineAccount;
import fr.emu129.application.port.in.account.ogrine.OgrineAdjustment;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;

class OgrineAdministrationTest {

    private static final Instant NOW = Instant.parse("2026-12-31T00:00:00Z");
    private static final long MAX = AdministerOgrinesUseCase.MAX_AMOUNT;

    private final InMemoryOgrineLedger ledger = new InMemoryOgrineLedger();
    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final OgrineAdministration administration = new OgrineAdministration(ledger, accounts, Runnable::run,
            Clock.fixed(NOW, ZoneOffset.UTC));
    private final AccountId master = account("master", 1);
    private final AccountId player = account("player", 0);

    private AccountId account(String name, int gameMasterLevel) {
        return accounts.add(new AccountDraft(new Username(name), new PasswordHash("x"), name,
                new SecretChallenge("Q ?", "A"), gameMasterLevel)).id();
    }

    @Test
    void givesAndWithdrawsWithTheMotiveAndTheAuthor() {
        assertThat(administration.adjust(master, player, 500, " Concours "))
                .isEqualTo(new OgrineAdjustment.Adjusted(500));
        assertThat(administration.adjust(master, player, -500, "Erreur")).as("down to zero")
                .isEqualTo(new OgrineAdjustment.Adjusted(0));

        OgrineAccount account = administration.inspect(player).orElseThrow();
        assertThat(account.balance()).isZero();
        assertThat(account.movements()).containsExactly(
                new OgrineMovement(NOW, -500, OgrineReason.ADMINISTRATION, "Erreur", "master"),
                new OgrineMovement(NOW, 500, OgrineReason.ADMINISTRATION, "Concours", "master"));
    }

    @Test
    void neverWithdrawsMoreThanTheBalance() {
        administration.adjust(master, player, 100, "Concours");

        assertThat(administration.adjust(master, player, -101, "Erreur"))
                .isEqualTo(new OgrineAdjustment.NotEnoughOgrines(100));
        assertThat(ledger.balance(player)).isEqualTo(100);
    }

    @Test
    void refusesAmountsOutOfBounds() {
        for (long amount : new long[] {0, MAX + 1, -MAX - 1, Long.MIN_VALUE}) {
            assertThat(administration.adjust(master, player, amount, "Concours"))
                    .isEqualTo(new OgrineAdjustment.InvalidAmount());
        }
        assertThat(administration.adjust(master, player, MAX, "Concours"))
                .isEqualTo(new OgrineAdjustment.Adjusted(MAX));
        assertThat(administration.adjust(master, player, -MAX, "Concours"))
                .isEqualTo(new OgrineAdjustment.Adjusted(0));
    }

    @Test
    void refusesAMissingOrTooLongMotive() {
        for (String motive : new String[] {null, "", "  ", "x".repeat(OgrineMovement.MAX_DETAIL_LENGTH + 1)}) {
            assertThat(administration.adjust(master, player, 1, motive))
                    .isEqualTo(new OgrineAdjustment.InvalidMotive());
        }
        assertThat(administration.adjust(master, player, 1, "x".repeat(OgrineMovement.MAX_DETAIL_LENGTH)))
                .isEqualTo(new OgrineAdjustment.Adjusted(1));
    }

    @Test
    void anUnknownAccountGetsNothing() {
        AccountId unknown = new AccountId(999);

        assertThat(administration.adjust(master, unknown, 1, "Concours"))
                .isEqualTo(new OgrineAdjustment.AccountNotFound());
        assertThat(administration.inspect(unknown)).isEmpty();
        assertThat(ledger.balance(unknown)).isZero();
    }
}
