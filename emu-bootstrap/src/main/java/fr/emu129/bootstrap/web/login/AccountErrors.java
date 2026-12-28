package fr.emu129.bootstrap.web.login;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import fr.emu129.application.port.in.account.AccountUpdateResult;
import fr.emu129.bootstrap.web.ApiErrors;

/** La réponse HTTP d'un changement de compte. */
final class AccountErrors {

    private AccountErrors() {
    }

    static ResponseEntity<Object> of(AccountUpdateResult result) {
        return switch (result) {
            case AccountUpdateResult.Updated updated -> ResponseEntity.noContent().build();
            case AccountUpdateResult.AccountNotFound notFound ->
                    ApiErrors.error(HttpStatus.NOT_FOUND, "account_not_found");
            case AccountUpdateResult.WrongPassword wrong -> ApiErrors.error(HttpStatus.BAD_REQUEST, "wrong_password");
            case AccountUpdateResult.InvalidPassword invalid ->
                    ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_password");
            case AccountUpdateResult.InvalidGameMasterLevel invalid ->
                    ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_game_master_level");
            case AccountUpdateResult.NotAllowedOnSelf self ->
                    ApiErrors.error(HttpStatus.BAD_REQUEST, "not_allowed_on_self");
        };
    }
}
