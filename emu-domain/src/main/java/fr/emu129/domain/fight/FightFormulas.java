package fr.emu129.domain.fight;

import java.util.List;
import java.util.random.RandomGenerator;

import fr.emu129.domain.monster.Resistances;

/** Les calculs du combat 1.29 : dégâts, soins, coups critiques, tacle et retraits de PA ou de PM. */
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
    private static final double BASE_LOSS_CHANCE = 0.5;
    private static final int WISDOM_PER_REMOVAL = 4;
    private static final int MAX_PLAYER_RESISTANCE = 50;
    private static final int PUSH_BASE = 8;
    private static final int PUSH_LEVEL_DIVISOR = 50;

    private FightFormulas() {
    }

    /** Jet de dégâts renforcé par la caractéristique de l'élément, le pourcentage et les dommages fixes. */
    public static int damage(int roll, Element element, FighterStats caster) {
        int boost = Math.max(0, element.boost(caster) + caster.damagePercent());
        return Math.max(0, roll * (PERCENT + boost) / PERCENT + caster.damage());
    }

    /** Dégâts encaissés par ce combattant : un joueur n'a jamais plus de 50 % de résistance, quoi qu'il porte. */
    public static int afterResistances(int damage, Element element, Fighter target) {
        int limit = target.combatant() instanceof Combatant.Player ? MAX_PLAYER_RESISTANCE : PERCENT;
        return afterResistances(damage, element, target.resistances(), target.stats(), limit);
    }

    /** Dégâts encaissés après la résistance en pourcentage (négative : faiblesse) puis la réduction fixe. */
    public static int afterResistances(int damage, Element element, Resistances resistances, FighterStats target) {
        return afterResistances(damage, element, resistances, target, PERCENT);
    }

    private static int afterResistances(int damage, Element element, Resistances resistances, FighterStats target,
                                        int limit) {
        int percent = Math.min(limit, element.resistancePercent(resistances));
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

    /**
     * Retrait esquivable de PA ou de PM : chaque point part avec une chance de 50 % × (retrait du lanceur /
     * esquive de la cible) × (points qui restent à la cible / ses points du tour), au plus 100 %. Le retrait
     * vaut 1 + sagesse / 4, l'esquive 1 + l'esquive de la cible.
     *
     * @param current points qui restent à la cible (ceux de son tour si elle ne joue pas)
     * @param total   points de la cible à chacun de ses tours
     * @return les points perdus ; le reste est esquivé
     */
    public static int pointsLost(int amount, int casterWisdom, int targetDodge, int current, int total,
                                 RandomGenerator random) {
        if (total <= 0) {
            return 0;
        }
        double attack = 1 + Math.max(0, casterWisdom) / (double) WISDOM_PER_REMOVAL;
        double defence = 1 + Math.max(0, targetDodge);
        int left = current;
        int lost = 0;
        for (int i = 0; i < amount && left > 0; i++) {
            double chance = BASE_LOSS_CHANCE * attack / defence * left / total;
            if (random.nextDouble() < chance) {
                lost++;
                left--;
            }
        }
        return lost;
    }

    /**
     * Dommages d'une poussée arrêtée par un obstacle : pour chaque case qui restait à faire,
     * 8 + (1 à 8) × niveau du lanceur / 50.
     */
    public static int pushDamage(int remainingCells, int casterLevel, RandomGenerator random) {
        int total = 0;
        for (int i = 0; i < remainingCells; i++) {
            total += PUSH_BASE + (1 + random.nextInt(PUSH_BASE)) * Math.max(1, casterLevel) / PUSH_LEVEL_DIVISOR;
        }
        return total;
    }

    /** Le plus que puisse faire une poussée arrêtée tout de suite par un obstacle. */
    static int highestPushDamage(int cells, int casterLevel) {
        return Math.max(0, cells) * (PUSH_BASE + PUSH_BASE * Math.max(1, casterLevel) / PUSH_LEVEL_DIVISOR);
    }
}
