package fr.emu129.infrastructure.ticket;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.GameTicket;
import fr.emu129.domain.account.AccountId;

class InMemoryGameTicketStoreTest {

    private static final AccountId ACCOUNT = new AccountId(7);

    @Test
    void ticketIsSingleUse() {
        InMemoryGameTicketStore store = new InMemoryGameTicketStore(Clock.systemUTC(), Duration.ofMinutes(1));
        GameTicket ticket = store.issue(ACCOUNT);
        assertThat(store.redeem(ticket)).contains(ACCOUNT);
        assertThat(store.redeem(ticket)).isEmpty();
    }

    @Test
    void expiredTicketIsRefused() {
        Instant issuedAt = Instant.parse("2026-01-01T00:00:00Z");
        MutableClock clock = new MutableClock(issuedAt);
        InMemoryGameTicketStore store = new InMemoryGameTicketStore(clock, Duration.ofMinutes(1));
        GameTicket ticket = store.issue(ACCOUNT);
        clock.now = issuedAt.plusSeconds(61);
        assertThat(store.redeem(ticket)).isEmpty();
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
