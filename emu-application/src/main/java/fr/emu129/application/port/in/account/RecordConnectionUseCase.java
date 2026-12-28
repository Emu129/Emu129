package fr.emu129.application.port.in.account;

import java.util.Optional;

import fr.emu129.domain.account.AccountConnection;
import fr.emu129.domain.account.AccountId;

/** Retient l'entrée en jeu d'un compte et rend la précédente, que le client montre au joueur. */
public interface RecordConnectionUseCase {

    /** @return vide à la première entrée en jeu du compte */
    Optional<AccountConnection> recordConnection(AccountId accountId, String maskedAddress);
}
