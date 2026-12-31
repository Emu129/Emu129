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
        NO_MORE_SLOTS,
        /** Aucun personnage du compte ne porte ce nom. */
        CHARACTER_NOT_FOUND,
        /** Le compte a déjà tous les personnages que ses emplacements permettent. */
        ACCOUNT_FULL,
        /** Le personnage est en jeu. */
        CHARACTER_IN_GAME,
        /** Le personnage porte un objet lié au compte, qui ne peut pas le suivre. */
        BOUND_ITEMS,
        /** Aucun autre compte ne porte ce pseudo. */
        RECEIVER_NOT_FOUND,
        /** La proposition n'existe plus, ou ne concerne pas ce compte. */
        TRANSFER_NOT_FOUND,
        /** Le compte qui donne le personnage n'a plus assez d'ogrines. */
        SENDER_CANNOT_PAY,
        NOT_GUILD_LEADER,
        INVALID_NAME,
        NAME_TAKEN
    }

    public ShopReceipt {
        Objects.requireNonNull(outcome, "outcome");
    }
}
