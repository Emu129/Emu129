package fr.emu129.network.login;

import java.util.Objects;

import fr.emu129.application.port.in.account.AuthenticateAccountUseCase;
import fr.emu129.application.port.in.account.LoginTokenUseCase;
import fr.emu129.application.port.in.account.VipMembershipUseCase;
import fr.emu129.application.port.out.CharacterCountStore;

/** Cas d'usage dont le serveur de connexion a besoin. */
public record LoginUseCases(AuthenticateAccountUseCase authenticateAccount,
                            LoginTokenUseCase loginTokens,
                            CharacterCountStore characterCounts,
                            VipMembershipUseCase vipMemberships) {

    public LoginUseCases {
        Objects.requireNonNull(authenticateAccount, "authenticateAccount");
        Objects.requireNonNull(loginTokens, "loginTokens");
        Objects.requireNonNull(characterCounts, "characterCounts");
        Objects.requireNonNull(vipMemberships, "vipMemberships");
    }
}
