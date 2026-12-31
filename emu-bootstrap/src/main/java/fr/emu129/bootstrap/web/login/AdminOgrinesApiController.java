package fr.emu129.bootstrap.web.login;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.account.ogrine.AdministerOgrinesUseCase;
import fr.emu129.application.port.in.account.ogrine.OgrineAccount;
import fr.emu129.application.port.in.account.ogrine.OgrineAdjustment;
import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;

import jakarta.servlet.http.HttpServletRequest;

/** Les ogrines d'un compte vues par un maître du jeu (page /admin/). */
@RestController
@RequestMapping("/api/admin/accounts/{id:[1-9]\\d{0,17}}/ogrines")
class AdminOgrinesApiController {

    private final AdministerOgrinesUseCase administer;
    private final SessionGameMasterGuard guard;

    AdminOgrinesApiController(AdministerOgrinesUseCase administer, SessionGameMasterGuard guard) {
        this.administer = administer;
        this.guard = guard;
    }

    /** @param author maître du jeu ; vide si le compte a agi lui-même */
    record MovementRow(Instant at, long amount, String reason, String detail, String author) {

        static MovementRow of(OgrineMovement movement) {
            return new MovementRow(movement.at(), movement.amount(), movement.reason().name(), movement.detail(),
                    movement.author());
        }
    }

    record AccountOgrines(long balance, List<MovementRow> movements) {

        static AccountOgrines of(OgrineAccount account) {
            return new AccountOgrines(account.balance(), account.movements().stream().map(MovementRow::of).toList());
        }
    }

    record Adjustment(Long amount, String motive) {
    }

    record NewBalance(long balance) {
    }

    @GetMapping
    ResponseEntity<Object> inspect(@PathVariable long id, HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> administer.inspect(new AccountId(id))
                .<ResponseEntity<Object>>map(account -> ResponseEntity.ok(AccountOgrines.of(account)))
                .orElseGet(AdminOgrinesApiController::accountNotFound));
    }

    @PostMapping
    ResponseEntity<Object> adjust(@PathVariable long id, @RequestBody Adjustment wanted, HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> switch (administer.adjust(gameMaster.id(), new AccountId(id),
                wanted.amount() == null ? 0 : wanted.amount(), wanted.motive())) {
            case OgrineAdjustment.Adjusted adjusted -> ResponseEntity.ok(new NewBalance(adjusted.balance()));
            case OgrineAdjustment.AccountNotFound missing -> accountNotFound();
            case OgrineAdjustment.InvalidAmount invalid ->
                    ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_ogrine_amount");
            case OgrineAdjustment.InvalidMotive invalid -> ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_motive");
            case OgrineAdjustment.NotEnoughOgrines poor -> ApiErrors.error(HttpStatus.CONFLICT, "balance_too_low");
        });
    }

    private static ResponseEntity<Object> accountNotFound() {
        return ApiErrors.error(HttpStatus.NOT_FOUND, "account_not_found");
    }
}
