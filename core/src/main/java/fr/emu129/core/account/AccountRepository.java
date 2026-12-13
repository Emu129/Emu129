package fr.emu129.core.account;

import java.util.Optional;

public interface AccountRepository {

    Optional<Account> findByUsername(String username);

    Optional<Account> findById(long id);

    long count();

    Account create(String username, String passwordHash, String nickname,
                   String secretQuestion, String secretAnswer, int gmLevel);
}
