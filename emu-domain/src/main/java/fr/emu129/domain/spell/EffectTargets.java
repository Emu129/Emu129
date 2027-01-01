package fr.emu129.domain.spell;

import fr.emu129.domain.alignment.Alignment;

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
    /** N'agit que pendant les tours de table impairs. */
    public static final int ODD_ROUNDS = 256;
    /** N'agit que pendant les tours de table pairs. */
    public static final int EVEN_ROUNDS = 512;
    /** N'agit que si le lanceur est de Bonta. */
    public static final int BONTARIAN = 1024;
    /** N'agit que si le lanceur est de Brâkmar. */
    public static final int BRAKMARIAN = 2048;
    /** N'agit que si le lanceur n'est d'aucune des deux cités. */
    public static final int OF_NO_CITY = 4096;
    /** N'agit que si les cartes du lanceur font exactement une paire. */
    public static final int PAIR = 8192;
    /** N'agit que si les cartes du lanceur font deux paires. */
    public static final int TWO_PAIRS = 16384;
    /** N'agit que si les cartes du lanceur font un brelan. */
    public static final int THREE_OF_A_KIND = 32768;
    /** N'agit que si les cartes du lanceur font un carré. */
    public static final int FOUR_OF_A_KIND = 65536;
    /** N'agit que si le lanceur a plus des trois quarts de sa vie. Les suivants : un quart de moins à chaque fois. */
    public static final int UNHURT = 131072;
    public static final int HURT = 262144;
    public static final int WOUNDED = 524288;
    public static final int DYING = 1048576;
    /** Un seul jet pour tous ceux que l'effet touche, au lieu d'un par cible. */
    public static final int SAME_ROLL = 2097152;

    public static final EffectTargets ANYONE = new EffectTargets(0);

    public EffectTargets {
        if (mask < 0) {
            throw new IllegalArgumentException("Negative target mask: " + mask);
        }
    }

    public boolean onlyCaster() {
        return has(ONLY_CASTER);
    }

    /** Tous ceux que l'effet touche partagent le même jet. */
    public boolean sameRoll() {
        return has(SAME_ROLL);
    }

    /** Ces cibles, avec aussi les limites de celles-là. */
    public EffectTargets and(EffectTargets other) {
        return new EffectTargets(mask | other.mask);
    }

    /** @param round tour de table en cours, 1 au premier */
    public boolean acceptsRound(int round) {
        boolean odd = round % 2 != 0;
        return !(has(ODD_ROUNDS) && !odd) && !(has(EVEN_ROUNDS) && odd);
    }

    /** @param alignment celui du lanceur */
    public boolean acceptsCasterOf(Alignment alignment) {
        return !(has(BONTARIAN) && alignment != Alignment.BONTA)
                && !(has(BRAKMARIAN) && alignment != Alignment.BRAKMAR)
                && !(has(OF_NO_CITY) && alignment.isCity());
    }

    /** @param cards ce que valent les cartes du lanceur */
    public boolean acceptsCards(CardCombination cards) {
        return !(has(PAIR) && cards != CardCombination.PAIR)
                && !(has(TWO_PAIRS) && cards != CardCombination.TWO_PAIRS)
                && !(has(THREE_OF_A_KIND) && cards != CardCombination.THREE_OF_A_KIND)
                && !(has(FOUR_OF_A_KIND) && cards != CardCombination.FOUR_OF_A_KIND);
    }

    /** @param wounds quarts de vie perdus par le lanceur, de 0 à 3 */
    public boolean acceptsWounds(int wounds) {
        return !(has(UNHURT) && wounds != 0) && !(has(HURT) && wounds != 1) && !(has(WOUNDED) && wounds != 2)
                && !(has(DYING) && wounds != 3);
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
