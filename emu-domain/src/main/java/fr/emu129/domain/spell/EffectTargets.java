package fr.emu129.domain.spell;

/**
 * Qui un effet de sort peut toucher dans sa zone. Le client 1.29 ne le dit pas : par défaut un effet touche
 * tous les combattants de sa zone, alliés et lanceur compris. Les sorts qui ne visent qu'un camp (Guide de
 * Bravoure, les armures Féca…) portent ces drapeaux, repris de la colonne {@code effectTarget} des émulateurs
 * historiques (iCore, Ancestra).
 *
 * @param mask somme des drapeaux ci-dessous, 0 pour tout le monde
 */
public record EffectTargets(int mask) {

    /** Ne touche pas les alliés du lanceur (lui compris). */
    public static final int NOT_ALLIES = 1;
    /** Ne touche pas le lanceur. */
    public static final int NOT_CASTER = 2;
    /** Ne touche pas les ennemis du lanceur. */
    public static final int NOT_ENEMIES = 4;
    /** Ne touche que les invocations. */
    public static final int ONLY_SUMMONS = 8;
    /** Ne touche pas les invocations. */
    public static final int NOT_SUMMONS = 16;
    /** Ne touche que le lanceur, même hors de la zone. */
    public static final int ONLY_CASTER = 32;

    /** Ne touche que le lanceur, et seulement s'il se vise lui-même. */
    public static final int AIMED_AT_SELF = 64;
    /** Ne touche personne si le lanceur se vise lui-même. */
    public static final int AIMED_ELSEWHERE = 128;

    public static final EffectTargets ANYONE = new EffectTargets(0);

    public EffectTargets {
        if (mask < 0) {
            throw new IllegalArgumentException("Negative target mask: " + mask);
        }
    }

    public boolean onlyCaster() {
        return has(ONLY_CASTER);
    }

    /** @param atSelf le lanceur vise sa propre case */
    public boolean acceptsAim(boolean atSelf) {
        return !(has(AIMED_AT_SELF) && !atSelf) && !(has(AIMED_ELSEWHERE) && atSelf);
    }

    /**
     * Vrai si l'effet peut toucher ce combattant.
     *
     * @param isCaster c'est le lanceur
     * @param isAlly   il est dans le camp du lanceur (le lanceur l'est)
     * @param isSummon c'est une invocation
     */
    public boolean accepts(boolean isCaster, boolean isAlly, boolean isSummon) {
        return !(has(NOT_ALLIES) && isAlly)
                && !(has(NOT_CASTER) && isCaster)
                && !(has(NOT_ENEMIES) && !isAlly)
                && !(has(ONLY_SUMMONS) && !isSummon)
                && !(has(NOT_SUMMONS) && isSummon)
                && !(has(ONLY_CASTER) && !isCaster)
                && !(has(AIMED_AT_SELF) && !isCaster);
    }

    private boolean has(int flag) {
        return (mask & flag) != 0;
    }
}
