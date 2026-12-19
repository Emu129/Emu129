package fr.emu129.application.port.out;

import fr.emu129.domain.account.AccountId;

/** Ferme les connexions ouvertes d'un compte (connexion et jeu), par exemple quand il est banni. */
public interface AccountDisconnector {

    void disconnect(AccountId accountId);
}
