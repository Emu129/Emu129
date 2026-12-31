package fr.emu129.application.service.account.ogrine;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryOgrineLedger;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.account.ogrine.WheelSpin;
import fr.emu129.application.port.out.OgrineWheelSpins;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.account.ogrine.OgrineWheel;
import fr.emu129.domain.account.ogrine.OgrineWheel.Prize;

class OgrineWheelSpinnerTest {

    private static final AccountId PLAYER = new AccountId(1);
    private static final AccountId OTHER = new AccountId(2);
    private static final Prize SMALL = new Prize(10, 60);
    private static final Prize BIG = new Prize(100, 40);
    /** 23 h 59 à Paris, l'hiver. */
    private static final Instant EVENING = Instant.parse("2026-12-31T22:59:00Z");
    private static final Instant MIDNIGHT = Instant.parse("2026-12-31T23:00:00Z");

    private final InMemoryOgrineLedger ledger = new InMemoryOgrineLedger();
    private final TestClock clock = new TestClock();
    private int roll = 60;
    private final OgrineWheelSpinner wheel = new OgrineWheelSpinner(new OgrineWheel(List.of(SMALL, BIG)),
            new InMemorySpins(), ledger, Runnable::run, new RandomGenerator() {
                @Override
                public long nextLong() {
                    throw new UnsupportedOperationException();
                }

                @Override
                public int nextInt(int bound) {
                    assertThat(bound).isEqualTo(100);
                    return roll;
                }
            }, clock);

    OgrineWheelSpinnerTest() {
        clock.advance(Duration.between(clock.instant(), EVENING));
    }

    @Test
    void theDrawnPrizeGoesToTheBalanceAndTheHistory() {
        assertThat(wheel.prizes()).containsExactly(SMALL, BIG);
        assertThat(wheel.nextSpinOf(PLAYER)).isEmpty();

        assertThat(wheel.spin(PLAYER)).isEqualTo(new WheelSpin.Won(BIG, 100, MIDNIGHT));

        assertThat(ledger.latest(PLAYER, 5))
                .containsExactly(new OgrineMovement(EVENING, 100, OgrineReason.WHEEL, ""));
        assertThat(wheel.nextSpinOf(PLAYER)).contains(MIDNIGHT);
    }

    @Test
    void theSecondSpinOfTheDayGivesNothing() {
        wheel.spin(PLAYER);

        assertThat(wheel.spin(PLAYER)).isEqualTo(new WheelSpin.AlreadySpun(MIDNIGHT));
        assertThat(ledger.balance(PLAYER)).isEqualTo(100);
        assertThat(wheel.nextSpinOf(OTHER)).as("one spin for each account").isEmpty();
    }

    @Test
    void theSpinComesBackAtMidnightInParisAndDoesNotPileUp() {
        wheel.spin(PLAYER);
        clock.advance(Duration.ofMinutes(1));
        roll = 59;

        assertThat(wheel.nextSpinOf(PLAYER)).isEmpty();
        assertThat(wheel.spin(PLAYER)).isEqualTo(new WheelSpin.Won(SMALL, 110, Instant.parse("2027-01-01T23:00:00Z")));

        clock.advance(Duration.ofDays(10));
        assertThat(wheel.spin(PLAYER)).isInstanceOf(WheelSpin.Won.class);
        assertThat(wheel.spin(PLAYER)).isInstanceOf(WheelSpin.AlreadySpun.class);
    }

    private static final class InMemorySpins implements OgrineWheelSpins {

        private final Set<String> days = new HashSet<>();

        @Override
        public boolean hasSpun(AccountId accountId, LocalDate day) {
            return days.contains(accountId + " " + day);
        }

        @Override
        public boolean claim(AccountId accountId, LocalDate day, long ogrines) {
            return days.add(accountId + " " + day);
        }
    }
}
