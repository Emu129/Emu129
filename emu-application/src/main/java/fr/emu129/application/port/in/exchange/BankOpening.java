package fr.emu129.application.port.in.exchange;

import java.util.Objects;

import fr.emu129.domain.bank.Bank;

/** Ouverture du coffre en banque, demandée à un banquier. */
public sealed interface BankOpening {

    /**
     * @param bank contenu du coffre
     * @param paid kamas payés pour cette consultation
     */
    record Opened(Bank bank, long paid) implements BankOpening {
        public Opened {
            Objects.requireNonNull(bank, "bank");
        }
    }

    /** Le joueur n'a pas de quoi payer la consultation. */
    record TooExpensive(long cost) implements BankOpening {
    }

    /** Joueur absent ou déjà occupé à commercer. */
    record Refused(String reason) implements BankOpening {
        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
