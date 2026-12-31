package fr.emu129.bootstrap.web.login;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.account.ogrine.OgrineWheelUseCase;
import fr.emu129.application.port.in.account.ogrine.WheelSpin;
import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.domain.account.ogrine.OgrineWheel;

import jakarta.servlet.http.HttpServletRequest;

/** La roue du site (page /wheel/). */
@RestController
@RequestMapping("/api")
class WheelApiController {

    private final OgrineWheelUseCase wheel;
    private final CurrentAccount currentAccount;
    private final Clock clock;

    WheelApiController(OgrineWheelUseCase wheel, CurrentAccount currentAccount, Clock clock) {
        this.wheel = wheel;
        this.currentAccount = currentAccount;
        this.clock = clock;
    }

    /** @param chance en pour cent */
    record PrizeView(long ogrines, int chance) {

        static PrizeView of(OgrineWheel.Prize prize) {
            return new PrizeView(prize.ogrines(), prize.chance());
        }
    }

    record WheelView(List<PrizeView> prizes) {
    }

    /** @param waitMillis temps avant le prochain tour ; 0 si le tour du jour reste à jouer */
    record TurnView(long waitMillis) {
    }

    record WonView(long ogrines, long balance, long waitMillis) {
    }

    @GetMapping("/wheel")
    WheelView wheel() {
        return new WheelView(wheel.prizes().stream().map(PrizeView::of).toList());
    }

    @GetMapping("/account/wheel")
    ResponseEntity<Object> turn(HttpServletRequest request) {
        return currentAccount.resolve(request)
                .<ResponseEntity<Object>>map(account -> ResponseEntity.ok(new TurnView(
                        wheel.nextSpinOf(account.id()).map(this::millisUntil).orElse(0L))))
                .orElseGet(ApiErrors::unauthorized);
    }

    @PostMapping("/account/wheel")
    ResponseEntity<Object> spin(HttpServletRequest request) {
        return currentAccount.resolve(request).map(account -> switch (wheel.spin(account.id())) {
            case WheelSpin.Won won -> ResponseEntity.<Object>ok(new WonView(won.prize().ogrines(), won.balance(),
                    millisUntil(won.nextSpinAt())));
            case WheelSpin.AlreadySpun spun -> ApiErrors.error(HttpStatus.CONFLICT, "already_spun");
        }).orElseGet(ApiErrors::unauthorized);
    }

    private long millisUntil(Instant instant) {
        return Math.max(0, Duration.between(clock.instant(), instant).toMillis());
    }
}
