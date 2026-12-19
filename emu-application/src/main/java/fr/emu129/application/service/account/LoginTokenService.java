package fr.emu129.application.service.account;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.account.AuthenticationResult;
import fr.emu129.application.port.in.account.LoginTokenUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.LoginToken;
import fr.emu129.application.port.out.LoginTokenStore;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountAuthenticated;
import fr.emu129.domain.account.AccountId;

public final class LoginTokenService implements LoginTokenUseCase {

    private final LoginTokenStore tokens;
    private final AccountRepository accounts;
    private final DomainEventPublisher events;

    public LoginTokenService(LoginTokenStore tokens, AccountRepository accounts, DomainEventPublisher events) {
        this.tokens = Objects.requireNonNull(tokens, "tokens");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.events = Objects.requireNonNull(events, "events");
    }

    @Override
    public LoginToken issueLoginToken(AccountId accountId) {
        return tokens.issue(Objects.requireNonNull(accountId, "accountId"));
    }

    @Override
    public AuthenticationResult authenticateWithToken(String username, String token) {
        // le jeton ne vaut que pour le compte qui l'a demandé : le nom envoyé par le client doit être le sien
        Optional<Account> account = parse(token).flatMap(tokens::find).flatMap(accounts::findById)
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
    public void consumeLoginToken(String token) {
        parse(token).ifPresent(tokens::consume);
    }

    private static Optional<LoginToken> parse(String token) {
        return LoginToken.looksLike(token) ? Optional.of(new LoginToken(token)) : Optional.empty();
    }
}
