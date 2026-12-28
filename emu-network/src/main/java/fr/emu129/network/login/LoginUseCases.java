package fr.emu129.network.login;

import java.util.Objects;

import fr.emu129.application.port.in.account.AuthenticateAccountUseCase;
import fr.emu129.application.port.in.account.LoginTokenUseCase;

/** Cas d'usage dont le serveur de connexion a besoin. */
public record LoginUseCases(AuthenticateAccountUseCase authenticateAccount,
                            LoginTokenUseCase loginTokens) {

    public LoginUseCases {
        Objects.requireNonNull(authenticateAccount, "authenticateAccount");
        Objects.requireNonNull(loginTokens, "loginTokens");
    }
}
