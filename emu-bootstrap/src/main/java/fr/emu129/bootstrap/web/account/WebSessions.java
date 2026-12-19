package fr.emu129.bootstrap.web.account;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.domain.account.AccountId;

/**
 * Sessions du site, gardées en mémoire : un jeton aléatoire par connexion, oublié après une journée sans
 * activité ou au redémarrage du serveur (il suffit alors de se reconnecter).
 */
final class WebSessions {

    static final Duration IDLE_TIMEOUT = Duration.ofHours(24);

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final Clock clock;

    WebSessions(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    String open(AccountId accountId) {
        purgeExpired();
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, new Session(accountId, clock.instant()));
        return token;
    }

    /** Le compte de ce jeton, s'il est encore valable ; chaque usage repousse l'expiration. */
    Optional<AccountId> resolve(String token) {
        if (token == null || token.isEmpty()) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        Session session = sessions.computeIfPresent(token,
                (key, current) -> current.isExpiredAt(now) ? null : new Session(current.accountId(), now));
        return Optional.ofNullable(session).map(Session::accountId);
    }

    void close(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    /** Ferme toutes les sessions du compte, sauf éventuellement celle qui fait la demande. */
    void closeAll(AccountId accountId, String except) {
        sessions.entrySet().removeIf(entry -> entry.getValue().accountId().equals(accountId)
                && !entry.getKey().equals(except));
    }

    private void purgeExpired() {
        Instant now = clock.instant();
        sessions.values().removeIf(session -> session.isExpiredAt(now));
    }

    private record Session(AccountId accountId, Instant lastSeen) {

        boolean isExpiredAt(Instant now) {
            return lastSeen.plus(IDLE_TIMEOUT).isBefore(now);
        }
    }
}
