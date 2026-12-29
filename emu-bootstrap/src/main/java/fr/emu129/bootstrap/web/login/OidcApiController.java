package fr.emu129.bootstrap.web.login;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

import fr.emu129.application.port.in.account.AdministerAccountsUseCase;
import fr.emu129.application.port.in.account.CreateAccountResult;
import fr.emu129.application.port.in.account.NewAccountCommand;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.Username;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Connexion au site par Authelia (ou un autre fournisseur OpenID Connect). Le bouton de la page Mon compte mène à
 * /api/oidc/login, qui renvoie vers le fournisseur ; celui-ci ramène le joueur sur /api/oidc/callback, qui ouvre
 * une session du site pour le compte du jeu du même nom. La page /play s'en sert ensuite pour entrer en jeu.
 *
 * <p>Avec silent=true, le site fait le même trajet dans un cadre caché : un joueur déjà connecté chez le fournisseur
 * l'est aussitôt sur le site, sinon rien ne se passe. Le site relit ensuite /api/session pour savoir.
 */
@RestController
@RequestMapping("/api/oidc")
class OidcApiController {

    static final String STATE_COOKIE = "emu129_oidc";
    /** À part : un essai silencieux ne doit pas annuler une connexion en cours dans un autre onglet. */
    static final String SILENT_STATE_COOKIE = "emu129_oidc_silent";
    private static final String STATE_COOKIE_PATH = "/api/oidc";
    private static final String DEFAULT_NEXT = "/account/";
    private static final String ERROR_PAGE = "/account/?oidc_error=";
    private static final Logger LOGGER = LoggerFactory.getLogger(OidcApiController.class);

    private final OidcLogin oidc;
    private final AccountRepository accounts;
    private final AdministerAccountsUseCase administration;
    private final WebSessions sessions;
    private final SecureRandom random = new SecureRandom();

    OidcApiController(OidcLogin oidc, AccountRepository accounts, AdministerAccountsUseCase administration,
                      WebSessions sessions) {
        this.oidc = oidc;
        this.accounts = accounts;
        this.administration = administration;
        this.sessions = sessions;
    }

    record OidcSettings(boolean enabled, String label, boolean silentLogin) {
    }

    /** Ce que le site propose : le bouton, son texte, et la connexion silencieuse. */
    @GetMapping
    OidcSettings settings() {
        return new OidcSettings(oidc.enabled(), oidc.enabled() ? oidc.buttonLabel() : null, oidc.enabled());
    }

    @GetMapping("/login")
    ResponseEntity<Object> login(@RequestParam(name = "next", required = false) String next,
                                 @RequestParam(name = "silent", defaultValue = "false") boolean silent,
                                 HttpServletRequest request, HttpServletResponse response) {
        if (!oidc.enabled()) {
            return ApiErrors.error(HttpStatus.NOT_FOUND, "oidc_disabled");
        }
        try {
            OidcLogin.Start start = oidc.start(safeNext(next), silent);
            response.addHeader(HttpHeaders.SET_COOKIE,
                    stateCookie(request, stateCookieName(silent), start.state(), 600).toString());
            return ResponseEntity.status(HttpStatus.FOUND).location(start.authorizationUri()).build();
        } catch (OidcLogin.OidcException e) {
            return failure(silent, e.code());
        }
    }

    @GetMapping("/callback")
    ResponseEntity<Object> callback(@RequestParam(name = "state", required = false) String state,
                                    @RequestParam(name = "code", required = false) String code,
                                    @RequestParam(name = "error", required = false) String error,
                                    HttpServletRequest request, HttpServletResponse response) {
        if (!oidc.enabled()) {
            return ApiErrors.error(HttpStatus.NOT_FOUND, "oidc_disabled");
        }
        boolean silent = state != null && state.equals(cookieValue(request, SILENT_STATE_COOKIE).orElse(null));
        response.addHeader(HttpHeaders.SET_COOKIE, stateCookie(request, stateCookieName(silent), "", 0).toString());
        // Le state doit être celui que ce navigateur a reçu en partant : un lien de retour forgé ne connecte personne
        if (!silent && (state == null || !state.equals(cookieValue(request, STATE_COOKIE).orElse(null)))) {
            return redirect(ERROR_PAGE + "invalid_state");
        }
        try {
            OidcLogin.Completion completion = oidc.complete(state, error == null ? code : null);
            // (un refus chez le fournisseur arrive avec error et sans code : complete l'a déjà signalé)
            Account account = accountOf(completion.identity(), oidc.createAccounts() && !silent);
            String token = sessions.open(account.id());
            CurrentAccount.writeCookie(request, response, token);
            LOGGER.info("Account {} logged in on the website with OpenID Connect", account.username().value());
            return silent ? silentEnd() : sameSiteRedirect(completion.next());
        } catch (OidcLogin.OidcException e) {
            return failure(silent, e.code());
        }
    }

    // Une simple visite du site ne crée pas de compte : il faut avoir cliqué sur le bouton
    private Account accountOf(OidcLogin.Identity identity, boolean createMissing) throws OidcLogin.OidcException {
        Username username;
        try {
            username = new Username(identity.username());
        } catch (IllegalArgumentException e) {
            throw new OidcLogin.OidcException("invalid_username");
        }
        Optional<Account> existing = accounts.findByUsername(username);
        Account account;
        if (existing.isPresent()) {
            account = existing.get();
        } else if (createMissing) {
            account = create(username);
        } else {
            throw new OidcLogin.OidcException("no_game_account");
        }
        if (account.banned()) {
            throw new OidcLogin.OidcException("banned");
        }
        return account;
    }

    // Le mot de passe et la réponse secrète sont aléatoires : ce compte se connecte par le fournisseur, et un maître
    // du jeu peut toujours lui donner un mot de passe depuis l'administration.
    private Account create(Username username) throws OidcLogin.OidcException {
        String value = username.value();
        String nickname = value.substring(0, 1).toUpperCase(Locale.ROOT) + value.substring(1);
        CreateAccountResult result = administration.create(new NewAccountCommand(value, randomSecret(), nickname,
                "Compte créé par la connexion " + oidc.buttonLabel().replaceFirst("^Se connecter avec ", ""),
                randomSecret(), 0));
        if (result instanceof CreateAccountResult.Created created) {
            LOGGER.info("Account {} created by an OpenID Connect login", value);
            return created.account();
        }
        LOGGER.warn("OpenID Connect: account {} could not be created: {}", value, result);
        throw new OidcLogin.OidcException("account_creation_failed");
    }

    private String randomSecret() {
        byte[] bytes = new byte[18];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Seulement une page du site : jamais une autre adresse, pour ne pas servir de relais vers un autre site. */
    static String safeNext(String next) {
        if (next == null || !next.startsWith("/") || next.startsWith("//") || next.contains("\\")
                || next.startsWith("/api/") || next.chars().anyMatch(Character::isISOControl)) {
            return DEFAULT_NEXT;
        }
        return next;
    }

    private static ResponseEntity<Object> failure(boolean silent, String code) {
        return silent ? silentEnd() : redirect(ERROR_PAGE + code);
    }

    // La même page vide que la connexion ait réussi ou non : le site relit /api/session quand le cadre a fini
    private static ResponseEntity<Object> silentEnd() {
        return ResponseEntity.ok()
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body("<!DOCTYPE html><title>Connexion</title>");
    }

    private static ResponseEntity<Object> redirect(String location) {
        return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, location).build();
    }

    /**
     * Le cookie de session est SameSite=Strict : sur une redirection qui vient du fournisseur, le navigateur ne
     * l'enverrait pas à la page suivante (le wiki des maîtres du jeu le demande dès le chargement). Une petite page
     * du site fait donc la dernière étape, qui part alors du site lui-même.
     */
    private static ResponseEntity<Object> sameSiteRedirect(String next) {
        String target = HtmlUtils.htmlEscape(next);
        String page = "<!DOCTYPE html><html lang=\"fr\"><head><meta charset=\"utf-8\">"
                + "<meta http-equiv=\"refresh\" content=\"0;url=" + target + "\"><title>Connexion</title></head>"
                + "<body><p>Connexion réussie. <a href=\"" + target + "\">Continuer</a></p></body></html>";
        return ResponseEntity.ok()
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(page);
    }

    // Lax et pas Strict : le retour du fournisseur est une navigation venue d'un autre site
    private static ResponseCookie stateCookie(HttpServletRequest request, String name, String value,
                                              long maxAgeSeconds) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(request.isSecure() || "https".equalsIgnoreCase(request.getHeader("X-Forwarded-Proto")))
                .sameSite("Lax")
                .path(STATE_COOKIE_PATH)
                .maxAge(maxAgeSeconds)
                .build();
    }

    private static String stateCookieName(boolean silent) {
        return silent ? SILENT_STATE_COOKIE : STATE_COOKIE;
    }

    private static Optional<String> cookieValue(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName()) && !cookie.getValue().isEmpty()) {
                return Optional.of(cookie.getValue());
            }
        }
        return Optional.empty();
    }
}
