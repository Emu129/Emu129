package fr.emu129.bootstrap.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class RestartDelayTest {

    private static final Duration AT_ONCE = Duration.ZERO;

    private final RestartDelay delay = new RestartDelay();

    @Test
    void doublesAtEachFallUpToAMinute() {
        assertThat(IntStream.range(0, 8).mapToObj(fall -> delay.after(AT_ONCE).toSeconds()))
                .containsExactly(1L, 2L, 4L, 8L, 16L, 32L, 60L, 60L);
    }

    @Test
    void startsAgainAfterAServerThatHeldLongEnough() {
        delay.after(AT_ONCE);
        delay.after(AT_ONCE);
        assertThat(delay.after(Duration.ofMinutes(2))).isEqualTo(Duration.ofSeconds(1));
        assertThat(delay.after(Duration.ofMinutes(2).minusNanos(1))).isEqualTo(Duration.ofSeconds(2));
    }
}
