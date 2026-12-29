package fr.emu129.bootstrap.web;

import java.util.function.Function;

import org.springframework.http.ResponseEntity;

import fr.emu129.domain.account.Account;
import jakarta.servlet.http.HttpServletRequest;

/** Ne laisse passer que les requêtes d'un joueur connecté au site, d'où que vienne son identité. */
public interface AccountGuard {

    ResponseEntity<Object> signedIn(HttpServletRequest request, Function<Account, ResponseEntity<Object>> action);
}
