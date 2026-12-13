package fr.emu129.domain.account;

/** Identifiant technique d'un compte. */
public record AccountId(long value) {

    public AccountId {
        if (value <= 0) {
            throw new IllegalArgumentException("Account id must be positive: " + value);
        }
    }
}
