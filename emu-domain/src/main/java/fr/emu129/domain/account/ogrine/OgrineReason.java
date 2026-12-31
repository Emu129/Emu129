package fr.emu129.domain.account.ogrine;

/** Pourquoi le solde d'ogrines d'un compte a changé. Le nom est gardé dans la base. */
public enum OgrineReason {

    /** Un abonnement VIP acheté à la boutique. */
    VIP,
    /** Données ou retirées par un maître du jeu. */
    ADMINISTRATION,
    /** Gagnées à la roue du site. */
    WHEEL,
    /** Nom, sexe ou couleurs d'un personnage. */
    CHARACTER_SERVICE,
    /** Un objet d'apparat, chez un vendeur du jeu. */
    COSMETIC
}
