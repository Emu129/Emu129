package fr.emu129.bootstrap.web.login;

import java.util.Optional;
import java.util.function.Function;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.bootstrap.web.GameMasterGuard;
import fr.emu129.domain.account.Account;

import jakarta.servlet.http.HttpServletRequest;

/** Les droits du maître du jeu lus dans sa session du site, gardée par ce processus. */
@Component
class SessionGameMasterGuard implements GameMasterGuard {

    private final CurrentAccount currentAccount;

    SessionGameMasterGuard(CurrentAccount currentAccount) {
        this.currentAccount = currentAccount;
    }

    @Override
    public ResponseEntity<Object> guarded(HttpServletRequest request,
                                          Function<Account, ResponseEntity<Object>> action) {
        Optional<Account> account = currentAccount.resolve(request);
        if (account.isEmpty()) {
            return ApiErrors.unauthorized();
        }
        if (!account.get().isGameMaster()) {
            return ApiErrors.forbidden();
        }
        return action.apply(account.get());
    }
}
