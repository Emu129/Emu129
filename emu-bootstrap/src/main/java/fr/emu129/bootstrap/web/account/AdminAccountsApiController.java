package fr.emu129.bootstrap.web.account;

import java.util.Optional;
import java.util.function.Function;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.account.AccountUpdateResult;
import fr.emu129.application.port.in.account.AdministerAccountsUseCase;
import fr.emu129.application.port.in.account.CreateAccountResult;
import fr.emu129.application.port.in.account.NewAccountCommand;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;

import jakarta.servlet.http.HttpServletRequest;

/** L'administration des comptes depuis le site (page /admin/), réservée aux maîtres du jeu. */
@RestController
@RequestMapping("/api/admin/accounts")
class AdminAccountsApiController {

    private final AdministerAccountsUseCase administer;
    private final CurrentAccount currentAccount;
    private final WebSessions sessions;

    AdminAccountsApiController(AdministerAccountsUseCase administer, CurrentAccount currentAccount,
                               WebSessions sessions) {
        this.administer = administer;
        this.currentAccount = currentAccount;
        this.sessions = sessions;
    }

    record AccountRow(long id, String username, String nickname, int gameMasterLevel, boolean banned,
                      int characterCount) {
    }

    record NewAccount(String username, String password, String nickname, Integer gameMasterLevel,
                      String secretQuestion, String secretAnswer) {
    }

    record PasswordReset(String password) {
    }

    record BanChange(Boolean banned) {
    }

    record LevelChange(Integer level) {
    }

    @GetMapping
    ResponseEntity<Object> list(HttpServletRequest request) {
        return guarded(request, gameMaster -> ResponseEntity.ok(administer.list().stream()
                .map(summary -> new AccountRow(summary.account().id().value(), summary.account().username().value(),
                        summary.account().nickname(), summary.account().gameMasterLevel(), summary.account().banned(),
                        summary.characterCount()))
                .toList()));
    }

    @PostMapping
    ResponseEntity<Object> create(@RequestBody NewAccount account, HttpServletRequest request) {
        return guarded(request, gameMaster -> switch (administer.create(new NewAccountCommand(account.username(),
                account.password(), account.nickname(), account.secretQuestion(), account.secretAnswer(),
                account.gameMasterLevel() == null ? 0 : account.gameMasterLevel()))) {
            case CreateAccountResult.Created created -> ResponseEntity.status(HttpStatus.CREATED)
                    .body(new AccountRow(created.account().id().value(), created.account().username().value(),
                            created.account().nickname(), created.account().gameMasterLevel(), false, 0));
            case CreateAccountResult.InvalidUsername invalid -> ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_username");
            case CreateAccountResult.UsernameTaken taken -> ApiErrors.error(HttpStatus.CONFLICT, "username_taken");
            case CreateAccountResult.InvalidPassword invalid -> ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_password");
            case CreateAccountResult.InvalidNickname invalid -> ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_nickname");
            case CreateAccountResult.NicknameTaken taken -> ApiErrors.error(HttpStatus.CONFLICT, "nickname_taken");
            case CreateAccountResult.InvalidGameMasterLevel invalid ->
                    ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_game_master_level");
        });
    }

    @PostMapping("/{id:[1-9]\\d{0,17}}/password")
    ResponseEntity<Object> resetPassword(@PathVariable long id, @RequestBody PasswordReset reset,
                                         HttpServletRequest request) {
        return guarded(request, gameMaster -> {
            AccountId target = new AccountId(id);
            AccountUpdateResult result = administer.resetPassword(target, reset.password());
            if (result instanceof AccountUpdateResult.Updated) {
                sessions.closeAll(target, CurrentAccount.token(request));
            }
            return ApiErrors.of(result);
        });
    }

    @PostMapping("/{id:[1-9]\\d{0,17}}/banned")
    ResponseEntity<Object> setBanned(@PathVariable long id, @RequestBody BanChange change,
                                     HttpServletRequest request) {
        return guarded(request, gameMaster -> {
            AccountId target = new AccountId(id);
            boolean banned = Boolean.TRUE.equals(change.banned());
            AccountUpdateResult result = administer.setBanned(gameMaster.id(), target, banned);
            if (banned && result instanceof AccountUpdateResult.Updated) {
                sessions.closeAll(target, null);
            }
            return ApiErrors.of(result);
        });
    }

    @PostMapping("/{id:[1-9]\\d{0,17}}/game-master-level")
    ResponseEntity<Object> setGameMasterLevel(@PathVariable long id, @RequestBody LevelChange change,
                                              HttpServletRequest request) {
        return guarded(request, gameMaster -> ApiErrors.of(administer.setGameMasterLevel(gameMaster.id(),
                new AccountId(id), change.level() == null ? -1 : change.level())));
    }

    private ResponseEntity<Object> guarded(HttpServletRequest request,
                                           Function<Account, ResponseEntity<Object>> action) {
        Optional<Account> account = currentAccount.resolve(request);
        if (account.isEmpty()) {
            return ApiErrors.unauthorized();
        }
        if (!account.get().isGameMaster()) {
            return ApiErrors.forbidden();
        }
        return action.apply(account.get());
    }
}
