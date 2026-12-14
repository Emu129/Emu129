package fr.emu129.domain.item;

import java.util.random.RandomGenerator;

/**
 * Un effet d'objet du client 1.29.1. Sur un modèle, c'est une fourchette ; sur un objet possédé, un effet
 * de caractéristique a été tiré (min = max), les autres (dégâts d'une arme…) gardent leur fourchette.
 */
public record ItemEffect(int effectId, int min, int max) {

    public ItemEffect {
        if (effectId <= 0 || min > max) {
            throw new IllegalArgumentException("Invalid effect " + effectId + ": " + min + ".." + max);
        }
    }

    public static ItemEffect fixed(int effectId, int value) {
        return new ItemEffect(effectId, value, value);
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
