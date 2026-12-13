package fr.emu129.application.port.in.account;

public interface ProvisionDefaultAccountUseCase {

    /** Crée le compte s'il n'existe encore aucun compte. Renvoie vrai s'il a été créé. */
    boolean provisionIfEmpty(NewAccountCommand command);
}
