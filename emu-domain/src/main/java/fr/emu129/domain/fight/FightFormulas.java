package fr.emu129.domain.fight;

import java.util.List;

import fr.emu129.domain.monster.Resistances;

/** Les calculs du combat 1.29 : dégâts, soins, coups critiques et tacle. */
public final class FightFormulas {

    private static final int PERCENT = 100;
    /** Le n d'un coup critique ne descend jamais sous 2 : au mieux une chance sur deux. */
    private static final int MIN_CRITICAL_RATE = 2;
    private static final double CRITICAL_AGILITY_FACTOR = 2.9901;
    private static final int CRITICAL_AGILITY_OFFSET = 12;
    private static final int TACKLE_OFFSET = 25;
    private static final int TACKLE_SCALE = 300;
    private static final int MIN_ESCAPE = 10;
    private static final int MAX_ESCAPE = 90;

    private FightFormulas() {
    }

    /** Jet de dégâts renforcé par la caractéristique de l'élément, le pourcentage et les dommages fixes. */
    public static int damage(int roll, Element element, FighterStats caster) {
        int boost = Math.max(0, element.boost(caster) + caster.damagePercent());
        return Math.max(0, roll * (PERCENT + boost) / PERCENT + caster.damage());
    }

    /** Dégâts encaissés après la résistance en pourcentage (négative : faiblesse) puis la réduction fixe. */
    public static int afterResistances(int damage, Element element, Resistances resistances, FighterStats target) {
        int percent = Math.min(PERCENT, element.resistancePercent(resistances));
        return Math.max(0, damage * (PERCENT - percent) / PERCENT - element.fixedReduction(target));
    }

    /** Jet de soin renforcé par l'intelligence et les soins fixes. */
    public static int heal(int roll, FighterStats caster) {
        return Math.max(0, roll * (PERCENT + Math.max(0, caster.intelligence())) / PERCENT + caster.heals());
    }

    /**
     * Le n du « 1 chance sur n » de coup critique, une fois les bonus et l'agilité comptés.
     *
     * @param baseRate n du niveau de sort, 0 si le sort ne fait jamais de coup critique
     * @return 0 si jamais
     */
    public static int criticalRate(int baseRate, FighterStats caster) {
        if (baseRate <= 0) {
            return 0;
        }
        int withBonus = Math.max(1, baseRate - caster.criticalHits());
        int agility = Math.max(0, caster.agility());
        int rate = (int) (withBonus * CRITICAL_AGILITY_FACTOR / Math.log(agility + CRITICAL_AGILITY_OFFSET));
        return Math.max(MIN_CRITICAL_RATE, rate);
    }

    /**
     * Chance, en pourcentage, de quitter le contact des ennemis sans être taclé : l'agilité de celui qui part
     * face à la somme de celles des ennemis qui le touchent, entre 10 et 90 %.
     */
    public static int escapeChance(int agility, List<Integer> enemyAgilities) {
        int own = Math.max(0, agility);
        int enemies = enemyAgilities.stream().mapToInt(value -> Math.max(0, value)).sum();
        int chance = TACKLE_SCALE * (own + TACKLE_OFFSET) / (own + enemies + 2 * TACKLE_OFFSET) - PERCENT;
        return Math.clamp(chance, MIN_ESCAPE, MAX_ESCAPE);
    }
}
