package fr.emu129.application.service.account;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.account.AuthenticateAccountUseCase;
import fr.emu129.application.port.in.account.AuthenticationResult;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.PasswordHasher;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountAuthenticated;
import fr.emu129.domain.account.Username;

public final class AuthenticateAccountService implements AuthenticateAccountUseCase {

    private final AccountRepository accounts;
    private final PasswordHasher passwordHasher;
    private final DomainEventPublisher events;

    public AuthenticateAccountService(AccountRepository accounts, PasswordHasher passwordHasher,
                                      DomainEventPublisher events) {
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
        this.events = Objects.requireNonNull(events, "events");
    }

    @Override
    public AuthenticationResult authenticate(String username, String plainPassword) {
        Optional<Account> account = parseUsername(username).flatMap(accounts::findByUsername)
                .filter(candidate -> passwordHasher.matches(plainPassword, candidate.passwordHash()));
        if (account.isEmpty()) {
            return new AuthenticationResult.InvalidCredentials();
        }
        if (account.get().banned()) {
            return new AuthenticationResult.Banned();
        }
        events.publish(new AccountAuthenticated(account.get().id(), account.get().username()));
        return new AuthenticationResult.Authenticated(account.get());
    }

    private static Optional<Username> parseUsername(String raw) {
        try {
            return Optional.of(new Username(raw));
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }
}
