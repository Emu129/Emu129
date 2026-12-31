package fr.emu129.application.service.account.ogrine;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.account.ogrine.OgrineWheelUseCase;
import fr.emu129.application.port.in.account.ogrine.WheelSpin;
import fr.emu129.application.port.out.OgrineLedger;
import fr.emu129.application.port.out.OgrineWheelSpins;
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.account.ogrine.OgrineWheel;

/** Le serveur tire le lot et le crédite aussitôt : la page ne fait que l'animer. */
public final class OgrineWheelSpinner implements OgrineWheelUseCase {

    /** Le tour revient à minuit, heure de Paris. */
    private static final ZoneId ZONE = ZoneId.of("Europe/Paris");

    private final OgrineWheel wheel;
    private final OgrineWheelSpins spins;
    private final OgrineLedger ledger;
    private final UnitOfWork unitOfWork;
    private final RandomGenerator random;
    private final Clock clock;

    /** @param unitOfWork écritures dans la base des comptes, où sont les tours et les ogrines */
    public OgrineWheelSpinner(OgrineWheel wheel, OgrineWheelSpins spins, OgrineLedger ledger, UnitOfWork unitOfWork,
                              RandomGenerator random, Clock clock) {
        this.wheel = Objects.requireNonNull(wheel, "wheel");
        this.spins = Objects.requireNonNull(spins, "spins");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.random = Objects.requireNonNull(random, "random");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public List<OgrineWheel.Prize> prizes() {
        return wheel.prizes();
    }

    @Override
    public Optional<Instant> nextSpinOf(AccountId accountId) {
        LocalDate today = dayOf(clock.instant());
        return spins.hasSpun(accountId, today) ? Optional.of(dayAfter(today)) : Optional.empty();
    }

    @Override
    public WheelSpin spin(AccountId accountId) {
        Instant now = clock.instant();
        LocalDate today = dayOf(now);
        OgrineWheel.Prize prize = wheel.prizeAt(random.nextInt(OgrineWheel.TOTAL_CHANCE));
        AtomicBoolean won = new AtomicBoolean();
        unitOfWork.run(() -> {
            if (spins.claim(accountId, today, prize.ogrines())) {
                ledger.record(accountId, new OgrineMovement(now, prize.ogrines(), OgrineReason.WHEEL, ""));
                won.set(true);
            }
        });
        return won.get() ? new WheelSpin.Won(prize, ledger.balance(accountId), dayAfter(today))
                : new WheelSpin.AlreadySpun(dayAfter(today));
    }

    private static LocalDate dayOf(Instant instant) {
        return LocalDate.ofInstant(instant, ZONE);
    }

    private static Instant dayAfter(LocalDate day) {
        return day.plusDays(1).atStartOfDay(ZONE).toInstant();
    }
}
