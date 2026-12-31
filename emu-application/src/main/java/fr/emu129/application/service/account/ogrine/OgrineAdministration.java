package fr.emu129.application.service.account.ogrine;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import fr.emu129.application.port.in.account.ogrine.AdministerOgrinesUseCase;
import fr.emu129.application.port.in.account.ogrine.OgrineAccount;
import fr.emu129.application.port.in.account.ogrine.OgrineAdjustment;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.OgrineLedger;
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;

public final class OgrineAdministration implements AdministerOgrinesUseCase {

    private final OgrineLedger ledger;
    private final AccountRepository accounts;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    /** @param unitOfWork écritures dans la base des comptes, où sont les ogrines */
    public OgrineAdministration(OgrineLedger ledger, AccountRepository accounts, UnitOfWork unitOfWork, Clock clock) {
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Optional<OgrineAccount> inspect(AccountId target) {
        return accounts.findById(target).map(account -> new OgrineAccount(ledger.balance(target),
                ledger.latest(target, OgrineAccounts.SHOWN_MOVEMENTS)));
    }

    @Override
    public OgrineAdjustment adjust(AccountId gameMaster, AccountId target, long amount, String motive) {
        if (amount == 0 || amount > MAX_AMOUNT || amount < -MAX_AMOUNT) {
            return new OgrineAdjustment.InvalidAmount();
        }
        String shown = motive == null ? "" : motive.strip();
        if (shown.isEmpty() || shown.length() > OgrineMovement.MAX_DETAIL_LENGTH) {
            return new OgrineAdjustment.InvalidMotive();
        }
        if (accounts.findById(target).isEmpty()) {
            return new OgrineAdjustment.AccountNotFound();
        }
        String author = accounts.findById(gameMaster).orElseThrow().username().value();
        AtomicBoolean done = new AtomicBoolean();
        unitOfWork.run(() -> done.set(ledger.record(target, new OgrineMovement(clock.instant(), amount,
                OgrineReason.ADMINISTRATION, shown, author))));
        long balance = ledger.balance(target);
        return done.get() ? new OgrineAdjustment.Adjusted(balance) : new OgrineAdjustment.NotEnoughOgrines(balance);
    }
}
