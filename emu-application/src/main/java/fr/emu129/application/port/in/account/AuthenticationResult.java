package fr.emu129.application.port.in.account;

import fr.emu129.domain.account.Account;

public sealed interface AuthenticationResult {

    record Authenticated(Account account) implements AuthenticationResult {
    }

    record InvalidCredentials() implements AuthenticationResult {
    }

    record Banned() implements AuthenticationResult {
    }
}
