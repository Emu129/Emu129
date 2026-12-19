package fr.emu129.bootstrap.web.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class LoginThrottleTest {

    private Instant now = Instant.parse("2026-12-19T12:00:00Z");
    private final LoginThrottle throttle = new LoginThrottle(new Clock() {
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
    void blocksAfterFiveFailuresForFifteenMinutes() {
        for (int i = 0; i < LoginThrottle.MAX_FAILURES; i++) {
            assertThat(throttle.isBlocked("Bob")).isFalse();
            throttle.recordFailure("bob");
        }
        assertThat(throttle.isBlocked("BOB")).isTrue();
        assertThat(throttle.isBlocked("alice")).isFalse();

        now = now.plus(LoginThrottle.WINDOW).plus(Duration.ofSeconds(1));
        assertThat(throttle.isBlocked("bob")).isFalse();
    }

    @Test
    void aSuccessfulLoginForgetsTheFailures() {
        for (int i = 0; i < LoginThrottle.MAX_FAILURES; i++) {
            throttle.recordFailure("bob");
        }
        throttle.reset("bob");
        assertThat(throttle.isBlocked("bob")).isFalse();
    }
}
