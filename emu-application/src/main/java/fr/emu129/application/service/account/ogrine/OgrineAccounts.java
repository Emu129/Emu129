package fr.emu129.application.service.account.ogrine;

import java.util.Objects;

import fr.emu129.application.port.in.account.ogrine.OgrineAccount;
import fr.emu129.application.port.in.account.ogrine.OgrineAccountUseCase;
import fr.emu129.application.port.out.OgrineLedger;
import fr.emu129.domain.account.AccountId;

public final class OgrineAccounts implements OgrineAccountUseCase {

    /** Mouvements montrés : plusieurs mois de roue. */
    static final int SHOWN_MOVEMENTS = 100;

    private final OgrineLedger ledger;

    public OgrineAccounts(OgrineLedger ledger) {
        this.ledger = Objects.requireNonNull(ledger, "ledger");
    }

    @Override
    public OgrineAccount accountOf(AccountId accountId) {
        return new OgrineAccount(ledger.balance(accountId), ledger.latest(accountId, SHOWN_MOVEMENTS));
    }
}
