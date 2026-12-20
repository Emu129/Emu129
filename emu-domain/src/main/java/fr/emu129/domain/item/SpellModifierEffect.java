package fr.emu129.domain.item;

/**
 * Les effets d'objet qui modifient un sort de classe (281 à 292) : « Augmente la portée du sort #1 de #3 »… Le
 * client lit le sort dans le premier paramètre et la valeur dans le troisième. Un {@link ItemEffect} n'a que deux
 * valeurs : on y range le sort en minimum et le sort plus la valeur en maximum, ce qui garde min ≤ max (les valeurs
 * sont positives) et laisse l'effet tel quel aux jets et à la forgemagie.
 */
public final class SpellModifierEffect {

    public static final int FIRST = 281;
    public static final int LAST = 292;

    private SpellModifierEffect() {
    }

    public static boolean is(int effectId) {
        return effectId >= FIRST && effectId <= LAST;
    }

    public static ItemEffect of(int effectId, int spellId, int value) {
        if (!is(effectId) || value < 0) {
            throw new IllegalArgumentException("Not a spell modifier: " + effectId + " " + value);
        }
        return new ItemEffect(effectId, spellId, spellId + value);
    }

    public static int spellId(ItemEffect effect) {
        return effect.min();
    }

    public static int value(ItemEffect effect) {
        return effect.max() - effect.min();
    }
}
