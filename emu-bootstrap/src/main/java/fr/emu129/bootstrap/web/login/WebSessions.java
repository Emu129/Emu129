package fr.emu129.bootstrap.web.login;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.WebSessionStore;
import fr.emu129.domain.account.AccountId;

/**
 * Sessions du site : un jeton aléatoire par connexion, oublié après trente jours sans visite. La base n'en garde que
 * l'empreinte : une session survit au redémarrage du serveur, et une copie de la base ne permet pas de s'en servir.
 */
final class WebSessions {

    static final Duration IDLE_TIMEOUT = Duration.ofDays(30);

    /** Une session n'est prolongée qu'une fois par heure : pas d'écriture en base à chaque page. */
    static final Duration EXTENSION_INTERVAL = Duration.ofHours(1);

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();
    private final WebSessionStore store;
    private final Clock clock;

    WebSessions(WebSessionStore store, Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    String open(AccountId accountId) {
        Instant now = clock.instant();
        store.removeExpired(now);
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        store.add(accountId, hash(token), now.plus(IDLE_TIMEOUT));
        return token;
    }

    /** Le compte de ce jeton, s'il est encore valable ; chaque usage repousse l'expiration. */
    Optional<AccountId> resolve(String token) {
        if (token == null || token.isEmpty()) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        String tokenHash = hash(token);
        Optional<WebSessionStore.StoredSession> session = store.find(tokenHash, now);
        Instant extended = now.plus(IDLE_TIMEOUT);
        if (session.isPresent() && !session.get().expiresAt().plus(EXTENSION_INTERVAL).isAfter(extended)) {
            store.extend(tokenHash, extended);
        }
        return session.map(WebSessionStore.StoredSession::accountId);
    }

    void close(String token) {
        if (token != null) {
            store.remove(hash(token));
        }
    }

    /** Ferme toutes les sessions du compte, sauf éventuellement celle qui fait la demande. */
    void closeAll(AccountId accountId, String except) {
        store.removeAllExcept(accountId, except == null ? "" : hash(except));
    }

    // Un jeton tiré au hasard est impossible à deviner : pas besoin de bcrypt
    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
