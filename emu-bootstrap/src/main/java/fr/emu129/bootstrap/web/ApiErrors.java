package fr.emu129.bootstrap.web;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** Réponses d'erreur de l'API du site : un code court que le site traduit. */
public final class ApiErrors {

    private ApiErrors() {
    }

    public static ResponseEntity<Object> error(HttpStatus status, String code) {
        return ResponseEntity.status(status).body(Map.of("error", code));
    }

    public static ResponseEntity<Object> unauthorized() {
        return error(HttpStatus.UNAUTHORIZED, "not_logged_in");
    }

    public static ResponseEntity<Object> forbidden() {
        return error(HttpStatus.FORBIDDEN, "not_game_master");
    }
}
