package fr.emu129.bootstrap.web.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;

class WebSessionsTest {

    private Instant now = Instant.parse("2026-12-19T12:00:00Z");
    private final WebSessions sessions = new WebSessions(new Clock() {
        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    });

    @Test
    void aTokenLeadsToItsAccountUntilClosed() {
        String token = sessions.open(new AccountId(7));

        assertThat(sessions.resolve(token)).contains(new AccountId(7));
        assertThat(sessions.resolve("other")).isEmpty();
        assertThat(sessions.resolve(null)).isEmpty();

        sessions.close(token);
        assertThat(sessions.resolve(token)).isEmpty();
    }

    @Test
    void expiresAfterADayWithoutActivityButEachUseExtendsIt() {
        String token = sessions.open(new AccountId(7));

        now = now.plus(Duration.ofHours(20));
        assertThat(sessions.resolve(token)).isPresent();
        now = now.plus(Duration.ofHours(20));
        assertThat(sessions.resolve(token)).isPresent();
        now = now.plus(Duration.ofHours(25));
        assertThat(sessions.resolve(token)).isEmpty();
    }

    @Test
    void closesEveryOtherSessionOfAnAccount() {
        String kept = sessions.open(new AccountId(7));
        String other = sessions.open(new AccountId(7));
        String stranger = sessions.open(new AccountId(8));

        sessions.closeAll(new AccountId(7), kept);

        assertThat(sessions.resolve(kept)).isPresent();
        assertThat(sessions.resolve(other)).isEmpty();
        assertThat(sessions.resolve(stranger)).isPresent();
    }
}
