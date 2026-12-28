package fr.emu129.bootstrap.launcher;

import java.time.Duration;

/** Attente avant de relancer un serveur tombé : elle double à chaque chute, jusqu'à une minute. */
final class RestartDelay {

    private static final Duration FIRST = Duration.ofSeconds(1);
    private static final Duration LONGEST = Duration.ofMinutes(1);

    /** Un serveur qui a tenu ce temps-là allait bien : sa prochaine chute repart de la première attente. */
    private static final Duration HEALTHY = Duration.ofMinutes(2);

    private Duration next = FIRST;

    /** @param uptime temps que le serveur a tenu avant de tomber */
    Duration after(Duration uptime) {
        Duration delay = uptime.compareTo(HEALTHY) >= 0 ? FIRST : next;
        Duration doubled = delay.multipliedBy(2);
        next = doubled.compareTo(LONGEST) > 0 ? LONGEST : doubled;
        return delay;
    }
}
