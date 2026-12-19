package fr.emu129.infrastructure.ticket;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.LoginToken;
import fr.emu129.domain.account.AccountId;

class InMemoryLoginTokenStoreTest {

    private static final AccountId ACCOUNT = new AccountId(7);

    @Test
    void tokenIsValidUntilConsumed() {
        InMemoryLoginTokenStore store = new InMemoryLoginTokenStore(Clock.systemUTC(), Duration.ofMinutes(5));
        LoginToken token = store.issue(ACCOUNT);
        assertThat(store.find(token)).contains(ACCOUNT);
        assertThat(store.find(token)).contains(ACCOUNT);
        store.consume(token);
        assertThat(store.find(token)).isEmpty();
    }

    @Test
    void tokenFitsTheConnectionKeyAndIsUnpredictable() {
        InMemoryLoginTokenStore store = new InMemoryLoginTokenStore(Clock.systemUTC(), Duration.ofMinutes(5));
        LoginToken first = store.issue(ACCOUNT);
        assertThat(first.value()).startsWith(LoginToken.PREFIX).hasSizeLessThanOrEqualTo(32)
                .matches("~[a-z0-9]{24}");
        assertThat(store.issue(ACCOUNT)).isNotEqualTo(first);
    }

    @Test
    void expiredTokenIsRefused() {
        Instant issuedAt = Instant.parse("2026-01-01T00:00:00Z");
        MutableClock clock = new MutableClock(issuedAt);
        InMemoryLoginTokenStore store = new InMemoryLoginTokenStore(clock, Duration.ofMinutes(5));
        LoginToken token = store.issue(ACCOUNT);
        clock.now = issuedAt.plusSeconds(301);
        assertThat(store.find(token)).isEmpty();
    }

    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        @Override
        public ZoneId getZone() {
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
    }
}
