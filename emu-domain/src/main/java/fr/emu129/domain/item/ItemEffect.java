package fr.emu129.domain.item;

import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Un effet d'objet du client 1.29.1. Sur un modèle, c'est une fourchette ; sur un objet possédé, un effet
 * de caractéristique a été tiré (min = max), les autres (dégâts d'une arme…) gardent leur fourchette.
 *
 * @param text nom que porte l'effet (celui de l'artisan qui a signé) ; vide pour les autres
 */
public record ItemEffect(int effectId, int min, int max, String text) {

    /** « Fabriqué par : … » et « Modifié par : … » : l'artisan qui a posé une rune de signature. */
    public static final int CRAFTED_BY = 988;
    public static final int MODIFIED_BY = 985;

    /**
     * Effet caché, propre au serveur : le puits de forgemagie (reliquat) d'un objet, en points de poids. Le client
     * ne le voit jamais.
     */
    public static final int FORGE_WELL = 9_999;
    /** Effet caché : le jour (depuis 1970) où une clef d'un trousseau a servi pour la dernière fois. */
    public static final int KEYRING_DAY = 9_998;
    /** Effet caché : les repas d'un familier qui comptent pour son prochain gain. */
    public static final int PET_MEALS = 9_997;
    /** Effet caché : le modèle du familier dont un objet est le fantôme. */
    public static final int GHOST_OF = 9_996;

    /** Effet caché : le modèle du familier que garde le chanil contre ce certificat. */
    public static final int KENNEL_PET = 9_995;

    /** Effet caché : l'expérience d'une arme qui transforme son porteur. */
    public static final int INCARNATION_EXPERIENCE = 9_994;

    /** Lié au personnage : l'objet ne change jamais de main. Le client 1.29 n'a pas cet effet, le texte est le nôtre. */
    public static final int BOUND = 3_040;
    /** Lié au compte, comme tout achat en ogrines : il ne passe qu'entre les personnages de ce compte, par la banque. */
    public static final int ACCOUNT_BOUND = 3_043;

    public ItemEffect {
        if (effectId <= 0 || min > max) {
            throw new IllegalArgumentException("Invalid effect " + effectId + ": " + min + ".." + max);
        }
        Objects.requireNonNull(text, "text");
    }

    public ItemEffect(int effectId, int min, int max) {
        this(effectId, min, max, "");
    }

    /** @param effectId {@link #CRAFTED_BY} ou {@link #MODIFIED_BY} */
    public static ItemEffect signature(int effectId, String artisan) {
        return new ItemEffect(effectId, 0, 0, artisan);
    }

    public static ItemEffect fixed(int effectId, int value) {
        return new ItemEffect(effectId, value, value);
    }

    /** Vrai pour un effet que le client ne doit pas voir. */
    public boolean isHidden() {
        return effectId >= INCARNATION_EXPERIENCE && effectId <= FORGE_WELL;
    }

    public boolean isFixed() {
        return min == max;
    }

    /** Valeur définitive d'un effet de caractéristique ; les autres effets restent tels quels. */
    public ItemEffect roll(RandomGenerator random) {
        if (isFixed() || StatEffect.fromEffectId(effectId).isEmpty()) {
            return this;
        }
        return fixed(effectId, random.nextInt(min, max + 1));
    }

    /** Valeur la plus haute de la fourchette (jet parfait). */
    public ItemEffect perfect() {
        return StatEffect.fromEffectId(effectId).isPresent() ? fixed(effectId, max) : this;
    }
}
