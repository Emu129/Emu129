package fr.emu129.server.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.OptionalLong;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import fr.emu129.server.protocol.Keys;

/**
 * Tickets à usage unique qui font passer un compte du serveur de connexion au serveur de jeu.
 * Les deux serveurs vivent dans le même processus : le ticket reste en mémoire.
 */
@Component
public class GameTicketRegistry {

    private static final Duration TTL = Duration.ofMinutes(1);

    private record Pending(long accountId, Instant expiresAt) {
    }

    private final Map<String, Pending> tickets = new ConcurrentHashMap<>();
    private final Clock clock = Clock.systemUTC();

    public String issue(long accountId) {
        Instant now = clock.instant();
        tickets.values().removeIf(p -> p.expiresAt().isBefore(now));
        String ticket = Keys.randomLetters(16);
        tickets.put(ticket, new Pending(accountId, now.plus(TTL)));
        return ticket;
    }

    public OptionalLong consume(String ticket) {
        Pending pending = tickets.remove(ticket);
        if (pending == null || pending.expiresAt().isBefore(clock.instant())) {
            return OptionalLong.empty();
        }
        return OptionalLong.of(pending.accountId());
    }
}
