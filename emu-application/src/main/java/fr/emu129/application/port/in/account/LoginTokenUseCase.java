package fr.emu129.application.port.in.account;

import fr.emu129.application.port.out.LoginToken;
import fr.emu129.domain.account.AccountId;

/** Connexion au jeu navigateur avec la session du site, sans ressaisir le mot de passe. */
public interface LoginTokenUseCase {

    LoginToken issueLoginToken(AccountId accountId);

    /** Vérifie, sans le consommer, un jeton qui n'a pas encore servi. */
    AuthenticationResult authenticateWithToken(String username, String token);

    /**
     * Vérifie le jeton envoyé par le jeu : jamais utilisé, ou gardé pour se reconnecter. Le client 1.29 renvoie
     * celui du départ pour changer de personnage ou de serveur, et après une coupure.
     */
    AuthenticationResult authenticateGame(String username, String token);

    /** Le jeu est entré avec ce jeton : il ne sert plus qu'à s'y reconnecter. */
    void keepForReconnection(AccountId accountId, String token);

    /** Le jeton, échangé contre autre chose, ne sert plus. */
    void consumeLoginToken(String token);
}
