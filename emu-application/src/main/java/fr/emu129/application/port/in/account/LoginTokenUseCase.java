package fr.emu129.application.port.in.account;

import fr.emu129.application.port.out.LoginToken;
import fr.emu129.domain.account.AccountId;

/** Connexion au jeu navigateur avec la session du site, sans ressaisir le mot de passe. */
public interface LoginTokenUseCase {

    LoginToken issueLoginToken(AccountId accountId);

    /**
     * Vérifie le jeton pour ce nom de compte sans le consommer : le client le renvoie tel quel s'il doit se
     * reconnecter (connexion précédente coupée).
     */
    AuthenticationResult authenticateWithToken(String username, String token);

    void consumeLoginToken(String token);
}
