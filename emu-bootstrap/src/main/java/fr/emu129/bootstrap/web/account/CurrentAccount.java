package fr.emu129.bootstrap.web.account;

import java.time.Duration;
import java.util.Arrays;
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
    private static final String COOKIE_PATH = "/api";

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

    static String token(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        return Arrays.stream(cookies).filter(cookie -> COOKIE.equals(cookie.getName()))
                .map(Cookie::getValue).findFirst().orElse(null);
    }

    static void writeCookie(HttpServletRequest request, HttpServletResponse response, String token) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(request, token, WebSessions.IDLE_TIMEOUT).toString());
    }

    static void clearCookie(HttpServletRequest request, HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(request, "", Duration.ZERO).toString());
    }

    private static ResponseCookie cookie(HttpServletRequest request, String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE, value)
                .httpOnly(true)
                .secure(isHttps(request))
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build();
    }

    // Derrière le nginx du site, la requête arrive en http : l'en-tête dit si le visiteur était en https
    private static boolean isHttps(HttpServletRequest request) {
        return request.isSecure() || "https".equalsIgnoreCase(request.getHeader("X-Forwarded-Proto"));
    }
}
