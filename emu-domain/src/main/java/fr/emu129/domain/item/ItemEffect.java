package fr.emu129.domain.item;

import java.util.random.RandomGenerator;

/**
 * Un effet d'objet du client 1.29.1. Sur un modèle, c'est une fourchette ; sur un objet possédé, un effet
 * de caractéristique a été tiré (min = max), les autres (dégâts d'une arme…) gardent leur fourchette.
 */
public record ItemEffect(int effectId, int min, int max) {

    /**
     * Effet caché, propre au serveur : le puits de forgemagie (reliquat) d'un objet, en points de poids. Le client
     * ne le voit jamais.
     */
    public static final int FORGE_WELL = 9_999;
    /** Effet caché : le jour (depuis 1970) où une clef d'un trousseau a servi pour la dernière fois. */
    public static final int KEYRING_DAY = 9_998;

    public ItemEffect {
        if (effectId <= 0 || min > max) {
            throw new IllegalArgumentException("Invalid effect " + effectId + ": " + min + ".." + max);
        }
    }

    public static ItemEffect fixed(int effectId, int value) {
        return new ItemEffect(effectId, value, value);
    }

    /** Vrai pour un effet que le client ne doit pas voir. */
    public boolean isHidden() {
        return effectId == FORGE_WELL || effectId == KEYRING_DAY;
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
