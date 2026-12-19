package fr.emu129.application.port.out;

import java.util.Optional;

import fr.emu129.domain.account.AccountId;

public interface LoginTokenStore {

    LoginToken issue(AccountId accountId);

    /** Le compte du jeton s'il est encore valable, sans le consommer. */
    Optional<AccountId> find(LoginToken token);

    /** Le jeton ne sert plus. */
    void consume(LoginToken token);
}
