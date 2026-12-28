package fr.emu129.application.port.out;

import java.util.Optional;

import fr.emu129.domain.account.AccountConnection;
import fr.emu129.domain.account.AccountId;

/** La dernière entrée en jeu de chaque compte, dans la base commune des comptes. */
public interface AccountConnectionStore {

    Optional<AccountConnection> findLast(AccountId accountId);

    void saveLast(AccountId accountId, AccountConnection connection);
}
