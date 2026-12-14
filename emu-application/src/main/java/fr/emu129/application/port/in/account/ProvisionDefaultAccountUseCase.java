package fr.emu129.application.port.in.account;

public interface ProvisionDefaultAccountUseCase {

    /** Crée le compte s'il n'existe encore aucun compte. Renvoie vrai s'il a été créé. */
    boolean provisionIfEmpty(NewAccountCommand command);

    /**
     * Donne au compte nommé le niveau de maître du jeu configuré, s'il existe et ne l'a pas déjà.
     * Renvoie vrai si le niveau a changé.
     */
    boolean applyGameMasterLevel(String username, int gameMasterLevel);
}
