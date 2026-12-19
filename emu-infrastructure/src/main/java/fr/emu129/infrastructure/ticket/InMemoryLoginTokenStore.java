package fr.emu129.infrastructure.ticket;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.LoginToken;
import fr.emu129.application.port.out.LoginTokenStore;
import fr.emu129.domain.account.AccountId;

/** Jetons de connexion du jeu navigateur, en mémoire comme les sessions du site (même processus). */
public final class InMemoryLoginTokenStore implements LoginTokenStore {

    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";
    // 24 caractères tirés parmi 36 : environ 124 bits, et le jeton (25 avec le préfixe) tient dans la clé de connexion
    private static final int TOKEN_LENGTH = 24;

    private record PendingToken(AccountId accountId, Instant expiresAt) {
    }

    private final Map<LoginToken, PendingToken> pending = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final Clock clock;
    private final Duration timeToLive;

    public InMemoryLoginTokenStore(Clock clock, Duration timeToLive) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.timeToLive = Objects.requireNonNull(timeToLive, "timeToLive");
    }

    @Override
    public LoginToken issue(AccountId accountId) {
        Instant now = clock.instant();
        pending.values().removeIf(token -> token.expiresAt().isBefore(now));
        LoginToken token = new LoginToken(LoginToken.PREFIX + randomCharacters());
        pending.put(token, new PendingToken(accountId, now.plus(timeToLive)));
        return token;
    }

    @Override
    public Optional<AccountId> find(LoginToken token) {
        PendingToken found = pending.get(token);
        if (found == null) {
            return Optional.empty();
        }
        if (found.expiresAt().isBefore(clock.instant())) {
            pending.remove(token);
            return Optional.empty();
        }
        return Optional.of(found.accountId());
    }

    @Override
    public void consume(LoginToken token) {
        pending.remove(token);
    }

    private String randomCharacters() {
        StringBuilder characters = new StringBuilder(TOKEN_LENGTH);
        for (int i = 0; i < TOKEN_LENGTH; i++) {
            characters.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return characters.toString();
    }
}
