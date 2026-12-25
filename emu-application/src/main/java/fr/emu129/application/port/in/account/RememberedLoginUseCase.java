package fr.emu129.application.port.in.account;

import java.util.Optional;

import fr.emu129.application.port.out.LoginToken;
import fr.emu129.domain.account.Username;

/** « Rester connecté » dans l'Uplauncher : une clé durable, qui donne un jeton de jeu à chaque partie. */
public interface RememberedLoginUseCase {

    /** La clé n'est donnée qu'ici : le serveur n'en garde que l'empreinte. */
    record RememberedLogin(Username username, String key) {
    }

    record PlayAccess(Username username, LoginToken token) {
    }

    /** Échange un jeton de jeu, qui ne sert plus ensuite, contre une clé. Vide si le jeton ne vaut rien. */
    Optional<RememberedLogin> remember(String username, String loginToken);

    /** Vide si la clé est inconnue, expirée ou annulée. Chaque usage repousse l'expiration. */
    Optional<PlayAccess> play(String key);

    void forget(String key);
}
