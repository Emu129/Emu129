package fr.emu129.domain.fight.challenge;

import java.util.Arrays;
import java.util.Optional;

/**
 * Les challenges de combat que le serveur sait suivre, avec leur numéro dans le client ({@code fightChallenge}
 * du lang) et leur bonus. Un challenge réussi ajoute son bonus en pour cent à l'expérience et à la prospection
 * de l'équipe : une base, plus un peu par monstre du groupe.
 *
 * <p>Laissés de côté tant que le combat ne les permet pas : Jardinier, Fossoyeur, Casino Royal, Araknophile
 * (sorts de classe précis), Barbare et Mystique (pas encore d'attaque à l'arme), Contamination, Les mules
 * d'abord et Le cheat des devs.
 */
public enum ChallengeType {

    ZOMBIE(1, 40, 2, Family.MOVEMENT),
    STATUE(2, 35, 2, Family.MOVEMENT),
    DESIGNATED_VOLUNTEER(3, 20, 4, Family.TARGET, Requirement.SEVERAL_ENEMIES),
    REPRIEVE(4, 10, 5, Family.TARGET, Requirement.SEVERAL_ENEMIES),
    THRIFTY(5, 150, 10, Family.ACTION),
    VERSATILE(6, 75, 5, Family.ACTION),
    NOMAD(8, 25, 2, Family.MOVEMENT),
    CRUEL(10, 35, 10, Family.TARGET, Requirement.SEVERAL_ENEMIES),
    UNTOUCHABLE(17, 40, 5, Family.NONE),
    INCURABLE(18, 25, 5, Family.HEAL),
    CLEAN_HANDS(19, 105, 5, Family.ACTION),
    ELEMENTAL(20, 55, 5, Family.ACTION),
    MOVE_ALONG(21, 20, 5, Family.NONE),
    RUNNING_TIME(22, 20, 5, Family.NONE),
    OUT_OF_SIGHT(23, 20, 5, Family.NONE),
    STUBBORN(24, 70, 5, Family.ACTION),
    ORDERED(25, 10, 10, Family.TARGET, Requirement.SEVERAL_ENEMIES),
    NO_MEN_KILLING(28, 35, 2, Family.KILLER, Requirement.BOTH_SEXES),
    NO_WOMEN_KILLING(29, 35, 2, Family.KILLER, Requirement.BOTH_SEXES),
    LITTLE_ONES_FIRST(30, 40, 2, Family.KILLER, Requirement.SEVERAL_ALLIES),
    FOCUS(31, 20, 5, Family.TARGET, Requirement.SEVERAL_ENEMIES),
    ELITIST(32, 40, 2, Family.TARGET, Requirement.SEVERAL_ENEMIES),
    SURVIVOR(33, 15, 2, Family.NONE, Requirement.SEVERAL_ALLIES),
    UNPREDICTABLE(34, 40, 5, Family.TARGET, Requirement.SEVERAL_ENEMIES),
    HITMAN(35, 10, 10, Family.TARGET, Requirement.SEVERAL_ENEMIES),
    BOLD(36, 30, 3, Family.MOVEMENT),
    STICKY(37, 30, 3, Family.MOVEMENT, Requirement.SEVERAL_ALLIES),
    BLITZKRIEG(38, 70, 5, Family.TARGET),
    HERMIT(39, 30, 3, Family.MOVEMENT, Requirement.SEVERAL_ALLIES),
    FAINTHEARTED(40, 20, 5, Family.MOVEMENT),
    PETULANT(41, 15, 3, Family.NONE),
    TWO_FOR_ONE(42, 50, 3, Family.NONE, Requirement.EVEN_ENEMIES),
    SELF_DENIAL(43, 25, 5, Family.HEAL),
    SHARING(44, 30, 3, Family.KILLER, Requirement.SEVERAL_ALLIES, Requirement.ENOUGH_ENEMIES),
    DUEL(45, 35, 5, Family.KILLER, Requirement.SEVERAL_ALLIES),
    EACH_HIS_OWN_MONSTER(46, 65, 10, Family.KILLER, Requirement.SEVERAL_ALLIES, Requirement.ENOUGH_ENEMIES),
    PROTECT_YOUR_MULES(49, 65, 3, Family.NONE, Requirement.SEVERAL_ALLIES);

    private final int id;
    private final int baseBonus;
    private final int bonusPerMonster;
    private final Family family;
    private final Requirement[] requirements;

    ChallengeType(int id, int baseBonus, int bonusPerMonster, Family family, Requirement... requirements) {
        this.id = id;
        this.baseBonus = baseBonus;
        this.bonusPerMonster = bonusPerMonster;
        this.family = family;
        this.requirements = requirements;
    }

    /** Numéro du challenge dans le client. */
    public int id() {
        return id;
    }

    /** Bonus en pour cent (expérience et prospection) contre un groupe de tant de monstres. */
    public int bonus(int monsters) {
        return baseBonus + bonusPerMonster * Math.max(0, monsters);
    }

    /** Deux challenges d'une même famille ne sont jamais tirés ensemble : ils se gêneraient ou se contrediraient. */
    public Family family() {
        return family;
    }

    /** Le challenge a un sens dans ce combat. */
    public boolean fits(int allies, int enemies, boolean bothSexes) {
        for (Requirement requirement : requirements) {
            boolean met = switch (requirement) {
                case SEVERAL_ENEMIES -> enemies > 1;
                case SEVERAL_ALLIES -> allies > 1;
                case BOTH_SEXES -> allies > 1 && bothSexes;
                case EVEN_ENEMIES -> enemies > 1 && enemies % 2 == 0;
                case ENOUGH_ENEMIES -> enemies >= allies;
            };
            if (!met) {
                return false;
            }
        }
        return true;
    }

    /** Les challenges qui désignent une cible au début du combat. */
    public boolean designatesTarget() {
        return this == DESIGNATED_VOLUNTEER || this == REPRIEVE || this == CRUEL || this == ORDERED
                || this == ELITIST || this == HITMAN;
    }

    public static Optional<ChallengeType> fromId(int id) {
        return Arrays.stream(values()).filter(type -> type.id == id).findFirst();
    }

    public enum Family {
        /** Sans conflit avec les autres. */
        NONE,
        /** Où et combien se déplacer. */
        MOVEMENT,
        /** Qui attaquer ou achever, et dans quel ordre. */
        TARGET,
        /** Quels sorts lancer. */
        ACTION,
        /** Qui achève les monstres. */
        KILLER,
        /** Les soins. */
        HEAL
    }

    enum Requirement {
        SEVERAL_ENEMIES,
        SEVERAL_ALLIES,
        BOTH_SEXES,
        EVEN_ENEMIES,
        /** Au moins autant de monstres que de joueurs, pour que chacun puisse en achever un. */
        ENOUGH_ENEMIES
    }
}
