package fr.emu129.bootstrap.web.login;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.account.RememberedLoginUseCase;
import fr.emu129.bootstrap.web.ApiErrors;

/**
 * « Rester connecté » dans l'Uplauncher. Il échange le jeton de jeu reçu à la connexion (mot de passe ou Authelia)
 * contre une clé durable, qu'il envoie ensuite dans l'en-tête Authorization pour obtenir un jeton à chaque partie.
 */
@RestController
@RequestMapping("/api/launcher")
class LauncherApiController {

    private static final String BEARER = "Bearer ";

    private final RememberedLoginUseCase logins;

    LauncherApiController(RememberedLoginUseCase logins) {
        this.logins = logins;
    }

    record LoginRequest(String username, String token) {
    }

    record Login(String username, String key) {
    }

    record PlayToken(String username, String token) {
    }

    @PostMapping("/login")
    ResponseEntity<Object> login(@RequestBody LoginRequest request) {
        return logins.remember(request.username(), request.token())
                .<ResponseEntity<Object>>map(login -> ResponseEntity.ok()
                        .header(HttpHeaders.CACHE_CONTROL, "no-store")
                        .body(new Login(login.username().value(), login.key())))
                .orElseGet(ApiErrors::unauthorized);
    }

    @PostMapping("/play-token")
    ResponseEntity<Object> playToken(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, defaultValue = "") String authorization) {
        return logins.play(key(authorization))
                .<ResponseEntity<Object>>map(access -> ResponseEntity.ok()
                        .header(HttpHeaders.CACHE_CONTROL, "no-store")
                        .body(new PlayToken(access.username().value(), access.token().value())))
                .orElseGet(ApiErrors::unauthorized);
    }

    @DeleteMapping("/login")
    ResponseEntity<Object> logout(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, defaultValue = "") String authorization) {
        logins.forget(key(authorization));
        return ResponseEntity.noContent().build();
    }

    private static String key(String authorization) {
        return authorization.startsWith(BEARER) ? authorization.substring(BEARER.length()) : "";
    }
}
