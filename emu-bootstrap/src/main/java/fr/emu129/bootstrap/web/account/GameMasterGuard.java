package fr.emu129.bootstrap.web.account;

import java.util.Optional;
import java.util.function.Function;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import fr.emu129.domain.account.Account;

import jakarta.servlet.http.HttpServletRequest;

/** Ne laisse passer que les requêtes d'un maître du jeu connecté au site. */
@Component
class GameMasterGuard {

    private final CurrentAccount currentAccount;

    GameMasterGuard(CurrentAccount currentAccount) {
        this.currentAccount = currentAccount;
    }

    ResponseEntity<Object> guarded(HttpServletRequest request, Function<Account, ResponseEntity<Object>> action) {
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
