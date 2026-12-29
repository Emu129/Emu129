package fr.emu129.bootstrap.web.login;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.account.AccountUpdateResult;
import fr.emu129.application.port.in.account.AuthenticateAccountUseCase;
import fr.emu129.application.port.in.account.AuthenticationResult;
import fr.emu129.application.port.in.account.LoginTokenUseCase;
import fr.emu129.application.port.in.account.ManageOwnAccountUseCase;
import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.domain.account.Account;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * L'espace joueur du site (page /compte/) : connexion avec les identifiants du jeu, puis son compte, ses
 * personnages, son mot de passe et sa question secrète. Le site relaie /api/ jusqu'ici.
 */
@RestController
@RequestMapping("/api")
class AccountApiController {

    private final AuthenticateAccountUseCase authenticate;
    private final ManageOwnAccountUseCase ownAccount;
    private final CurrentAccount currentAccount;
    private final WebSessions sessions;
    private final LoginThrottle throttle;
    private final LoginTokenUseCase loginTokens;

    AccountApiController(AuthenticateAccountUseCase authenticate, ManageOwnAccountUseCase ownAccount,
                         CurrentAccount currentAccount, WebSessions sessions, LoginThrottle throttle,
                         LoginTokenUseCase loginTokens) {
        this.authenticate = authenticate;
        this.ownAccount = ownAccount;
        this.currentAccount = currentAccount;
        this.sessions = sessions;
        this.throttle = throttle;
        this.loginTokens = loginTokens;
    }

    record LoginRequest(String username, String password) {
    }

    record Me(long id, String username, String nickname, int gameMasterLevel, boolean gameMaster) {

        static Me of(Account account) {
            return new Me(account.id().value(), account.username().value(), account.nickname(),
                    account.gameMasterLevel(), account.isGameMaster());
        }
    }

    /** @param server serveur de jeu où il vit */
    record CharacterView(int server, String name, int breed, int level) {
    }

    record AccountView(Me account, String secretQuestion, List<CharacterView> characters) {
    }

    record PlayToken(String username, String token) {
    }

    record PasswordChange(String currentPassword, String newPassword) {
    }

    record SecretChange(String currentPassword, String question, String answer) {
    }

    @PostMapping("/session")
    ResponseEntity<Object> login(@RequestBody LoginRequest login, HttpServletRequest request,
                                 HttpServletResponse response) {
        if (throttle.isBlocked(login.username())) {
            return ApiErrors.error(HttpStatus.TOO_MANY_REQUESTS, "too_many_attempts");
        }
        return switch (authenticate.authenticate(login.username(), login.password() == null ? "" : login.password())) {
            case AuthenticationResult.Authenticated authenticated -> {
                throttle.reset(login.username());
                String token = sessions.open(authenticated.account().id());
                CurrentAccount.writeCookie(request, response, token);
                yield ResponseEntity.ok(Me.of(authenticated.account()));
            }
            case AuthenticationResult.InvalidCredentials invalid -> {
                throttle.recordFailure(login.username());
                yield ApiErrors.error(HttpStatus.UNAUTHORIZED, "invalid_credentials");
            }
            case AuthenticationResult.Banned banned -> ApiErrors.error(HttpStatus.FORBIDDEN, "banned");
        };
    }

    @GetMapping("/session")
    ResponseEntity<Object> session(HttpServletRequest request, HttpServletResponse response) {
        return currentAccount.resolveAndRenew(request, response)
                .<ResponseEntity<Object>>map(account -> ResponseEntity.ok(Me.of(account)))
                .orElseGet(ApiErrors::unauthorized);
    }

    /**
     * 204 pour un maître du jeu connecté, 401 sinon connecté, 403 pour un joueur. Le nginx du site s'en sert
     * (auth_request) pour ne servir les pages du wiki réservées aux maîtres du jeu qu'à eux.
     */
    @GetMapping("/session/game-master")
    ResponseEntity<Object> gameMaster(HttpServletRequest request) {
        return currentAccount.resolve(request)
                .map(account -> account.isGameMaster() ? ResponseEntity.noContent().build() : ApiErrors.forbidden())
                .orElseGet(ApiErrors::unauthorized);
    }

    /**
     * Jeton à usage unique pour la page /play (même domaine, donc avec le cookie de session) : le client navigateur
     * l'envoie au serveur de connexion à la place du mot de passe. 401 sans session : la page garde le login classique.
     */
    @PostMapping("/session/play-token")
    ResponseEntity<Object> playToken(HttpServletRequest request, HttpServletResponse response) {
        return currentAccount.resolveAndRenew(request, response)
                .<ResponseEntity<Object>>map(account -> ResponseEntity.ok(new PlayToken(account.username().value(),
                        loginTokens.issueLoginToken(account.id()).value())))
                .orElseGet(ApiErrors::unauthorized);
    }

    @DeleteMapping("/session")
    ResponseEntity<Object> logout(HttpServletRequest request, HttpServletResponse response) {
        CurrentAccount.tokens(request).forEach(sessions::close);
        CurrentAccount.clearCookie(request, response);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/account")
    ResponseEntity<Object> account(HttpServletRequest request) {
        return currentAccount.resolve(request)
                .flatMap(account -> ownAccount.overview(account.id()))
                .<ResponseEntity<Object>>map(overview -> ResponseEntity.ok(new AccountView(
                        Me.of(overview.account()),
                        overview.account().secretChallenge().question(),
                        overview.characters().entrySet().stream()
                                .flatMap(server -> server.getValue().stream()
                                        .map(character -> new CharacterView(server.getKey(), character.name(),
                                                character.breedId(), character.level())))
                                .toList())))
                .orElseGet(ApiErrors::unauthorized);
    }

    @PostMapping("/account/password")
    ResponseEntity<Object> changePassword(@RequestBody PasswordChange change, HttpServletRequest request) {
        return currentAccount.resolve(request).map(account -> {
            AccountUpdateResult result = ownAccount.changePassword(account.id(), change.currentPassword(),
                    change.newPassword());
            if (result instanceof AccountUpdateResult.Updated) {
                // les autres navigateurs connectés avec l'ancien mot de passe sont déconnectés
                sessions.closeAll(account.id(), currentAccount.token(request));
            }
            return AccountErrors.of(result);
        }).orElseGet(ApiErrors::unauthorized);
    }

    @PostMapping("/account/secret")
    ResponseEntity<Object> changeSecret(@RequestBody SecretChange change, HttpServletRequest request) {
        return currentAccount.resolve(request)
                .map(account -> AccountErrors.of(ownAccount.changeSecretChallenge(account.id(), change.currentPassword(),
                        change.question(), change.answer())))
                .orElseGet(ApiErrors::unauthorized);
    }
}
