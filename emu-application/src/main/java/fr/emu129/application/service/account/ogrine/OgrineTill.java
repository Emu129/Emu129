package fr.emu129.application.service.account.ogrine;

import java.time.Clock;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import fr.emu129.application.port.out.OgrineLedger;
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;

/**
 * Fait payer en ogrines ce qu'un serveur de jeu livre. Les ogrines et la sauvegarde d'un serveur ne sont pas dans la
 * même base : on débite d'abord, et on rend tout si la livraison échoue.
 */
public final class OgrineTill {

    static final String REFUND = "Remboursement : ";

    private final OgrineLedger ledger;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    /** @param unitOfWork écritures dans la base des comptes, où sont les ogrines */
    public OgrineTill(OgrineLedger ledger, UnitOfWork unitOfWork, Clock clock) {
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public long balance(AccountId accountId) {
        return ledger.balance(accountId);
    }

    /**
     * @param detail   ce qui est acheté, tel que l'historique du compte le montre
     * @param delivery donne ce qui est acheté ; une exception rend les ogrines et remonte à l'appelant
     * @return faux si le compte n'a pas assez d'ogrines : rien n'est débité ni livré
     */
    public boolean sell(AccountId accountId, long price, OgrineReason reason, String detail, Runnable delivery) {
        if (!move(accountId, -price, reason, detail)) {
            return false;
        }
        boolean delivered = false;
        try {
            delivery.run();
            delivered = true;
        } finally {
            if (!delivered) {
                move(accountId, price, reason, shortened(REFUND + detail));
            }
        }
        return true;
    }

    private boolean move(AccountId accountId, long amount, OgrineReason reason, String detail) {
        AtomicBoolean done = new AtomicBoolean();
        unitOfWork.run(() -> done.set(ledger.record(accountId,
                new OgrineMovement(clock.instant(), amount, reason, detail))));
        return done.get();
    }

    private static String shortened(String detail) {
        return detail.substring(0, Math.min(detail.length(), OgrineMovement.MAX_DETAIL_LENGTH));
    }
}
