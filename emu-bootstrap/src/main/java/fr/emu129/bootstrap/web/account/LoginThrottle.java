package fr.emu129.bootstrap.web.account;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Freine les essais de mots de passe sur le site : après cinq échecs en quinze minutes pour un même nom de
 * compte, les connexions par le site sont refusées jusqu'à ce que les plus anciens échecs aient quinze minutes.
 * Le jeu lui-même n'est pas concerné.
 */
final class LoginThrottle {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();
    private final Clock clock;

    LoginThrottle(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    boolean isBlocked(String username) {
        Deque<Instant> recent = failures.get(key(username));
        if (recent == null) {
            return false;
        }
        synchronized (recent) {
            prune(recent, clock.instant());
            return recent.size() >= MAX_FAILURES;
        }
    }

    void recordFailure(String username) {
        Instant now = clock.instant();
        Deque<Instant> recent = failures.computeIfAbsent(key(username), ignored -> new ArrayDeque<>());
        synchronized (recent) {
            prune(recent, now);
            recent.addLast(now);
        }
        if (failures.size() > 10_000) {
            failures.values().removeIf(deque -> {
                synchronized (deque) {
                    prune(deque, now);
                    return deque.isEmpty();
                }
            });
        }
    }

    void reset(String username) {
        failures.remove(key(username));
    }

    private static void prune(Deque<Instant> recent, Instant now) {
        Instant limit = now.minus(WINDOW);
        while (!recent.isEmpty() && recent.peekFirst().isBefore(limit)) {
            recent.pollFirst();
        }
    }

    private static String key(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
