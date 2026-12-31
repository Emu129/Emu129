package fr.emu129.application.port.in.shop;

import java.util.Objects;

/**
 * Issue d'un achat à la boutique. Sauf {@link Outcome#DONE}, rien n'est débité.
 *
 * @param balance ogrines qui restent au compte
 */
public record ShopReceipt(Outcome outcome, long balance) {

    public enum Outcome {
        DONE,
        NOT_FOR_SALE,
        NOT_ENOUGH_OGRINES,
        /** Le compte a déjà acheté tous les emplacements en vente. */
        NO_MORE_SLOTS
    }

    public ShopReceipt {
        Objects.requireNonNull(outcome, "outcome");
    }
}
