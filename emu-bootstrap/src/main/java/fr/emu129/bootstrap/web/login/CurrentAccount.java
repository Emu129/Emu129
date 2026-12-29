package fr.emu129.bootstrap.web.login;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.domain.account.Account;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Le compte connecté au site, lu dans le cookie de session. Le cookie est HttpOnly et SameSite=Strict : les
 * scripts n'y ont pas accès et un autre site ne peut pas agir à la place du joueur.
 */
@Component
class CurrentAccount {

    static final String COOKIE = "emu129_session";
    // "/" et pas "/api" : le site protège aussi ses pages du wiki des maîtres du jeu avec ce cookie
    private static final String COOKIE_PATH = "/";
    // Chemin des premiers cookies : effacé à chaque connexion et déconnexion
    private static final String LEGACY_COOKIE_PATH = "/api";

    private final WebSessions sessions;
    private final AccountRepository accounts;

    CurrentAccount(WebSessions sessions, AccountRepository accounts) {
        this.sessions = sessions;
        this.accounts = accounts;
    }

    /** Relu à chaque requête : un compte banni ou supprimé perd aussitôt l'accès. */
    Optional<Account> resolve(HttpServletRequest request) {
        String token = token(request);
        Optional<Account> account = sessions.resolve(token).flatMap(accounts::findById);
        if (account.isEmpty() || account.get().banned()) {
            sessions.close(token);
            return Optional.empty();
        }
        return account;
    }

    /**
     * Le compte connecté, dont le cookie repart pour trente jours. Le site le demande à chaque page : tant que le
     * joueur revient, il reste connecté.
     */
    Optional<Account> resolveAndRenew(HttpServletRequest request, HttpServletResponse response) {
        Optional<Account> account = resolve(request);
        if (account.isPresent()) {
            writeCookie(request, response, token(request));
        }
        return account;
    }

    /**
     * Le jeton de session encore valable parmi les cookies reçus. Un navigateur peut en envoyer plusieurs du même
     * nom (un ancien cookie sur /api passe avant celui de /) : on garde le premier que les sessions connaissent.
     */
    String token(HttpServletRequest request) {
        List<String> tokens = tokens(request);
        return tokens.stream().filter(token -> sessions.resolve(token).isPresent()).findFirst()
                .orElse(tokens.isEmpty() ? null : tokens.get(0));
    }

    static List<String> tokens(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return List.of();
        }
        return Arrays.stream(cookies).filter(cookie -> COOKIE.equals(cookie.getName()))
                .map(Cookie::getValue).toList();
    }

    static void writeCookie(HttpServletRequest request, HttpServletResponse response, String token) {
        response.addHeader(HttpHeaders.SET_COOKIE,
                cookie(request, token, COOKIE_PATH, WebSessions.IDLE_TIMEOUT).toString());
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(request, "", LEGACY_COOKIE_PATH, Duration.ZERO).toString());
    }

    static void clearCookie(HttpServletRequest request, HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(request, "", COOKIE_PATH, Duration.ZERO).toString());
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(request, "", LEGACY_COOKIE_PATH, Duration.ZERO).toString());
    }

    private static ResponseCookie cookie(HttpServletRequest request, String value, String path, Duration maxAge) {
        return ResponseCookie.from(COOKIE, value)
                .httpOnly(true)
                .secure(isHttps(request))
                .sameSite("Strict")
                .path(path)
                .maxAge(maxAge)
                .build();
    }

    // Derrière le nginx du site, la requête arrive en http : l'en-tête dit si le visiteur était en https
    private static boolean isHttps(HttpServletRequest request) {
        return request.isSecure() || "https".equalsIgnoreCase(request.getHeader("X-Forwarded-Proto"));
    }
}
