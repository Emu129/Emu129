package fr.emu129.application.service.account.ogrine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryOgrineLedger;
import fr.emu129.application.fake.TestClock;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;

class OgrineTillTest {

    private static final AccountId PLAYER = new AccountId(1);

    private final InMemoryOgrineLedger ledger = new InMemoryOgrineLedger();
    private final OgrineTill till = new OgrineTill(ledger, Runnable::run, new TestClock());
    private final List<String> delivered = new ArrayList<>();

    OgrineTillTest() {
        ledger.record(PLAYER, new OgrineMovement(Instant.EPOCH, 100, OgrineReason.WHEEL, ""));
    }

    private boolean sell(long price) {
        return till.sell(PLAYER, price, OgrineReason.CHARACTER_SERVICE, "Chapeau", () -> delivered.add("hat"));
    }

    @Test
    void debitsThenDelivers() {
        assertThat(sell(100)).isTrue();
        assertThat(delivered).containsExactly("hat");
        assertThat(till.balance(PLAYER)).isZero();
    }

    @Test
    void deliversNothingWithoutEnoughOgrines() {
        assertThat(sell(101)).isFalse();
        assertThat(delivered).isEmpty();
        assertThat(till.balance(PLAYER)).isEqualTo(100);
    }

    @Test
    void givesEverythingBackWhenTheDeliveryFails() {
        String detail = "x".repeat(OgrineMovement.MAX_DETAIL_LENGTH);
        assertThatThrownBy(() -> till.sell(PLAYER, 40, OgrineReason.CHARACTER_SERVICE, detail, () -> {
            throw new IllegalStateException("database down");
        })).hasMessage("database down");

        assertThat(till.balance(PLAYER)).isEqualTo(100);
        assertThat(ledger.latest(PLAYER, 2)).extracting(OgrineMovement::amount).containsExactly(40L, -40L);
        assertThat(ledger.latest(PLAYER, 1).getFirst().detail()).startsWith(OgrineTill.REFUND);
    }
}
