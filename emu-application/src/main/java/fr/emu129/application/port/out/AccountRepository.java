package fr.emu129.application.port.out;

import java.util.Optional;

import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.Username;

public interface AccountRepository {

    Optional<Account> findByUsername(Username username);

    Optional<Account> findById(AccountId id);

    long count();

    Account add(AccountDraft draft);

    void updateGameMasterLevel(AccountId id, int gameMasterLevel);
}
