package fr.emu129.application.port.out;

import java.util.Optional;

import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.Username;

public interface AccountRepository {

    Optional<Account> findByUsername(Username username);

    Optional<Account> findById(AccountId id);

    /** Le compte qui porte ce pseudo, sans tenir compte des majuscules. */
    Optional<Account> findByNickname(String nickname);

    long count();

    Account add(AccountDraft draft);

    void updateGameMasterLevel(AccountId id, int gameMasterLevel);
}
