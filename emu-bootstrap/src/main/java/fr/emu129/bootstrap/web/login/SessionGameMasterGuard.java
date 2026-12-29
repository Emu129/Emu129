package fr.emu129.bootstrap.web.login;

import java.util.function.Function;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.bootstrap.web.GameMasterGuard;
import fr.emu129.domain.account.Account;

import jakarta.servlet.http.HttpServletRequest;

/** Le compte connecté et ses droits de maître du jeu, lus dans sa session du site, gardée par ce processus. */
@Component
class SessionGameMasterGuard implements GameMasterGuard {

    private final CurrentAccount currentAccount;

    SessionGameMasterGuard(CurrentAccount currentAccount) {
        this.currentAccount = currentAccount;
    }

    @Override
    public ResponseEntity<Object> signedIn(HttpServletRequest request,
                                           Function<Account, ResponseEntity<Object>> action) {
        return currentAccount.resolve(request).map(action).orElseGet(ApiErrors::unauthorized);
    }
}
