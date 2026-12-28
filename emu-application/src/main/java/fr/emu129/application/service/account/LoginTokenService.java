package fr.emu129.application.service.account;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.account.AuthenticationResult;
import fr.emu129.application.port.in.account.LoginTokenUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.LoginToken;
import fr.emu129.application.port.out.LoginTokenStore;
import fr.emu129.application.port.out.RememberedLoginStore;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountAuthenticated;
import fr.emu129.domain.account.AccountId;

public final class LoginTokenService implements LoginTokenUseCase {

    static final Duration RECONNECTION_TIMEOUT = Duration.ofHours(24);

    // Une clé d'Uplauncher a une empreinte sans préfixe : un jeton gardé ne peut pas passer pour une clé.
    private static final String GAME_PREFIX = "game-";
    private static final int HASH_LENGTH = 64;

    private final LoginTokenStore tokens;
    private final AccountRepository accounts;
    private final DomainEventPublisher events;
    private final RememberedLoginStore reconnections;
    private final Clock clock;

    public LoginTokenService(LoginTokenStore tokens, AccountRepository accounts, DomainEventPublisher events,
                             RememberedLoginStore reconnections, Clock clock) {
        this.tokens = Objects.requireNonNull(tokens, "tokens");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.events = Objects.requireNonNull(events, "events");
        this.reconnections = Objects.requireNonNull(reconnections, "reconnections");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public LoginToken issueLoginToken(AccountId accountId) {
        return tokens.issue(Objects.requireNonNull(accountId, "accountId"));
    }

    @Override
    public AuthenticationResult authenticateWithToken(String username, String token) {
        return authenticate(username, parse(token).flatMap(tokens::find));
    }

    @Override
    public AuthenticationResult authenticateGame(String username, String token) {
        return authenticate(username, parse(token).flatMap(sent -> tokens.find(sent)
                .or(() -> reconnections.find(hash(sent), clock.instant()))));
    }

    private AuthenticationResult authenticate(String username, Optional<AccountId> owner) {
        // le jeton ne vaut que pour le compte qui l'a demandé : le nom envoyé par le client doit être le sien
        Optional<Account> account = owner.flatMap(accounts::findById)
                .filter(candidate -> candidate.username().value().equalsIgnoreCase(
                        username == null ? "" : username.trim()));
        if (account.isEmpty()) {
            return new AuthenticationResult.InvalidCredentials();
        }
        if (account.get().banned()) {
            return new AuthenticationResult.Banned();
        }
        events.publish(new AccountAuthenticated(account.get().id(), account.get().username()));
        return new AuthenticationResult.Authenticated(account.get());
    }

    @Override
    public void keepForReconnection(AccountId accountId, String token) {
        parse(token).ifPresent(used -> {
            Instant now = clock.instant();
            Instant expiresAt = now.plus(RECONNECTION_TIMEOUT);
            reconnections.removeExpired(now);
            if (reconnections.find(hash(used), now).isPresent()) {
                reconnections.extend(hash(used), expiresAt);
            } else {
                reconnections.add(accountId, hash(used), expiresAt);
            }
            tokens.consume(used);
        });
    }

    @Override
    public void consumeLoginToken(String token) {
        parse(token).ifPresent(tokens::consume);
    }

    private static String hash(LoginToken token) {
        return (GAME_PREFIX + Sha256.hex(token.value())).substring(0, HASH_LENGTH);
    }

    private static Optional<LoginToken> parse(String token) {
        return LoginToken.looksLike(token) ? Optional.of(new LoginToken(token)) : Optional.empty();
    }
}
