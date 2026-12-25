package fr.emu129.domain.exchange;

/** Ce que le client d'un artisan lui donne pour son travail. */
public enum CraftPayment {

    /** Dû dès que la recette est tentée. */
    ALWAYS,
    /** Dû seulement si la recette réussit. */
    ON_SUCCESS
}
