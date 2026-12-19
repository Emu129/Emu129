package fr.emu129.bootstrap.web.account;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import fr.emu129.application.port.in.account.AccountUpdateResult;

/** Réponses d'erreur de l'API des comptes : un code court que le site traduit. */
final class ApiErrors {

    private ApiErrors() {
    }

    static ResponseEntity<Object> error(HttpStatus status, String code) {
        return ResponseEntity.status(status).body(Map.of("error", code));
    }

    static ResponseEntity<Object> unauthorized() {
        return error(HttpStatus.UNAUTHORIZED, "not_logged_in");
    }

    static ResponseEntity<Object> forbidden() {
        return error(HttpStatus.FORBIDDEN, "not_game_master");
    }

    static ResponseEntity<Object> of(AccountUpdateResult result) {
        return switch (result) {
            case AccountUpdateResult.Updated updated -> ResponseEntity.noContent().build();
            case AccountUpdateResult.AccountNotFound notFound -> error(HttpStatus.NOT_FOUND, "account_not_found");
            case AccountUpdateResult.WrongPassword wrong -> error(HttpStatus.BAD_REQUEST, "wrong_password");
            case AccountUpdateResult.InvalidPassword invalid -> error(HttpStatus.BAD_REQUEST, "invalid_password");
            case AccountUpdateResult.InvalidGameMasterLevel invalid ->
                    error(HttpStatus.BAD_REQUEST, "invalid_game_master_level");
            case AccountUpdateResult.NotAllowedOnSelf self -> error(HttpStatus.BAD_REQUEST, "not_allowed_on_self");
        };
    }
}
