package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;

/**
 * Tout ce que le serveur de connexion demande à un serveur de jeu. Il n'en connaît rien d'autre, pour que les
 * deux puissent tourner dans des processus séparés. Un serveur de jeu arrêté ne provoque jamais d'erreur ici.
 */
public interface GameServerLink {

    /** Le serveur de jeu accueille-t-il des joueurs en ce moment ? */
    boolean online();

    /** Ouvre l'entrée du serveur de jeu à ce compte ; vide si le serveur est hors ligne. */
    Optional<GameAdmission> admit(AccountId accountId);

    /** Personnages du compte sur ce serveur ; aucun s'il est hors ligne. */
    List<CharacterSummary> characters(AccountId accountId);

    /**
     * Ferme la connexion au jeu du compte, ce qui déclenche sa sortie de jeu habituelle.
     * Renvoie {@code true} s'il en avait une.
     */
    boolean disconnect(AccountId accountId);
}
