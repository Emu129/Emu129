package fr.emu129.application.port.in.account;

/** Issue d'une modification de compte, depuis l'espace joueur ou l'administration. */
public sealed interface AccountUpdateResult {

    record Updated() implements AccountUpdateResult {
    }

    record AccountNotFound() implements AccountUpdateResult {
    }

    /** Le mot de passe actuel donné ne correspond pas. */
    record WrongPassword() implements AccountUpdateResult {
    }

    /** Le nouveau mot de passe ne respecte pas les règles (longueur). */
    record InvalidPassword() implements AccountUpdateResult {
    }

    /** Niveau de maître du jeu hors de 0 à 10. */
    record InvalidGameMasterLevel() implements AccountUpdateResult {
    }

    /** Un maître du jeu ne peut pas se bannir ni se retirer ses propres droits. */
    record NotAllowedOnSelf() implements AccountUpdateResult {
    }
}
