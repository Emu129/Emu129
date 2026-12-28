package fr.emu129.application.port.out;

import fr.emu129.domain.account.AccountId;

/**
 * Tout ce que le serveur de connexion demande à un serveur de jeu. Il n'en connaît rien d'autre, pour que les
 * deux puissent tourner dans des processus séparés.
 */
public interface GameServerLink {

    /** Port sur lequel le serveur de jeu attend les joueurs. */
    int port();

    /** Nombre de personnages du compte sur ce serveur. */
    int countCharacters(AccountId accountId);

    /**
     * Ferme la connexion au jeu du compte, ce qui déclenche sa sortie de jeu habituelle.
     * Renvoie {@code true} s'il en avait une.
     */
    boolean disconnect(AccountId accountId);
}
