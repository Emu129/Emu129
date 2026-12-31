package fr.emu129.application.port.in.account.ogrine;

/** Issue d'un don ou d'un retrait d'ogrines par un maître du jeu. */
public sealed interface OgrineAdjustment {

    record Adjusted(long balance) implements OgrineAdjustment {
    }

    record AccountNotFound() implements OgrineAdjustment {
    }

    /** Montant nul, ou au-delà de {@link AdministerOgrinesUseCase#MAX_AMOUNT}. */
    record InvalidAmount() implements OgrineAdjustment {
    }

    /** Motif vide ou trop long. */
    record InvalidMotive() implements OgrineAdjustment {
    }

    /** Le compte n'en a pas autant : rien n'est retiré. */
    record NotEnoughOgrines(long balance) implements OgrineAdjustment {
    }
}
