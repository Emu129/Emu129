package fr.emu129.network.login;

import java.util.Objects;

import fr.emu129.application.port.in.account.AuthenticateAccountUseCase;
import fr.emu129.application.port.in.account.IssueGameTicketUseCase;
import fr.emu129.application.port.in.account.LoginTokenUseCase;
import fr.emu129.application.port.in.character.CountCharactersUseCase;

/** Cas d'usage dont le serveur de connexion a besoin. */
public record LoginUseCases(AuthenticateAccountUseCase authenticateAccount,
                            CountCharactersUseCase countCharacters,
                            IssueGameTicketUseCase issueGameTicket,
                            LoginTokenUseCase loginTokens) {

    public LoginUseCases {
        Objects.requireNonNull(authenticateAccount, "authenticateAccount");
        Objects.requireNonNull(countCharacters, "countCharacters");
        Objects.requireNonNull(issueGameTicket, "issueGameTicket");
        Objects.requireNonNull(loginTokens, "loginTokens");
    }
}
