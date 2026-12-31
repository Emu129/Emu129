package fr.emu129.network.transport;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class SlowMessagesTest {

    private final AtomicLong now = new AtomicLong();
    private final SlowMessages messages = new SlowMessages(now::get);

    private void pass(long millis) {
        now.addAndGet(Duration.ofMillis(millis).toNanos());
    }

    /** Ce que slf4j-simple écrit pendant cette action. */
    private static String logsOf(Runnable action) {
        PrintStream original = System.err;
        ByteArrayOutputStream logs = new ByteArrayOutputStream();
        System.setErr(new PrintStream(logs, true, StandardCharsets.UTF_8));
        try {
            action.run();
        } finally {
            System.setErr(original);
        }
        return logs.toString(StandardCharsets.UTF_8);
    }

    @Test
    void aQuickMessageLeavesNoTrace() {
        assertThat(logsOf(() -> messages.time("game", "1.2.3.4:5", "GA001", () -> {
            pass(999);
            messages.inspect();
        }))).isEmpty();
    }

    @Test
    void aSlowMessageIsLoggedOnceWhileItWaitsWithThePlaceAndOnceWhenItEnds() {
        String logs = logsOf(() -> messages.time("game", "1.2.3.4:5", "DR1|2", () -> {
            pass(1_000);
            messages.inspect();
            pass(500);
            messages.inspect();
        }));

        assertThat(logs).containsOnlyOnce("[game] 1.2.3.4:5 is still waiting for 'DR1|2'")
                .contains("at fr.emu129.network.transport.SlowMessagesTest")
                .containsOnlyOnce("[game] 1.2.3.4:5 waited 1500 ms for 'DR1|2'");
    }

    @Test
    void aMessageThatFailsIsNoLongerWatchedAndItsTicketStaysSecret() {
        String logs = logsOf(() -> {
            try {
                messages.time("game", "1.2.3.4:5", "ATsecret", () -> {
                    pass(1_000);
                    throw new IllegalStateException("boom");
                });
            } catch (IllegalStateException expected) {
                messages.inspect();
            }
        });

        assertThat(logs).contains("waited 1000 ms").doesNotContain("still waiting", "secret");
    }
}
