package fr.emu129.bootstrap.web;

import java.util.function.Function;

import org.springframework.http.ResponseEntity;

import fr.emu129.domain.account.Account;
import jakarta.servlet.http.HttpServletRequest;

/** Ne laisse passer que les requêtes d'un maître du jeu, d'où que vienne son identité. */
public interface GameMasterGuard extends AccountGuard {

    default ResponseEntity<Object> guarded(HttpServletRequest request,
                                           Function<Account, ResponseEntity<Object>> action) {
        return signedIn(request, account -> account.isGameMaster() ? action.apply(account) : ApiErrors.forbidden());
    }
}
