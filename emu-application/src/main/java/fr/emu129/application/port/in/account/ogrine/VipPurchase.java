package fr.emu129.application.port.in.account.ogrine;

import java.time.Instant;

/** Issue de l'achat d'un abonnement VIP. */
public sealed interface VipPurchase {

    /** @param expiresAt nouvelle fin de l'abonnement */
    record Bought(long balance, Instant expiresAt) implements VipPurchase {
    }

    /** Cette durée n'est pas en vente. */
    record NotForSale() implements VipPurchase {
    }

    record NotEnoughOgrines() implements VipPurchase {
    }

    /** Un maître du jeu est déjà VIP sans limite de temps. */
    record AlreadyUnlimited() implements VipPurchase {
    }
}
