package fr.emu129.domain.fight.challenge;

import java.util.Arrays;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Les challenges de combat que le serveur sait suivre, avec leur numéro dans le client ({@code fightChallenge}
 * du lang) et leur bonus. Un challenge réussi ajoute son bonus en pour cent à l'expérience et à la prospection
 * de l'équipe : une base, plus un peu par monstre du groupe.
 *
 * <p>Jardinier, Fossoyeur, Casino Royal et Araknophile demandent de lancer un sort précis dès qu'il est
 * disponible : ils ne sont tirés que si un joueur de l'équipe le connaît.
 */
public enum ChallengeType {

    ZOMBIE(1, 40, 2, Family.MOVEMENT),
    STATUE(2, 35, 2, Family.MOVEMENT),
    DESIGNATED_VOLUNTEER(3, 20, 4, Family.TARGET, Requirement.SEVERAL_ENEMIES),
    REPRIEVE(4, 10, 5, Family.TARGET, Requirement.SEVERAL_ENEMIES),
    THRIFTY(5, 150, 10, Family.ACTION),
    VERSATILE(6, 75, 5, Family.ACTION),
    GARDENER(7, 15, 1, 367),
    NOMAD(8, 25, 2, Family.MOVEMENT),
    BARBARIAN(9, 60, 3, Family.ACTION),
    CRUEL(10, 35, 10, Family.TARGET, Requirement.SEVERAL_ENEMIES),
    MYSTIC(11, 60, 5, Family.ACTION),
    GRAVEDIGGER(12, 10, 0, 373),
    CASINO_ROYAL(14, 15, 1, 101),
    ARACHNOPHILE(15, 15, 1, 370),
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
    SURVIVOR(33, 15, 2, Family.SURVIVAL, Requirement.SEVERAL_ALLIES),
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
    CONTAMINATION(47, 90, 8, Family.SURVIVAL, Requirement.SEVERAL_ALLIES),
    MULES_FIRST(48, 95, 5, Family.KILLER, Requirement.MULE),
    PROTECT_YOUR_MULES(49, 65, 3, Family.SURVIVAL, Requirement.SEVERAL_ALLIES),
    DEVELOPERS_CHEAT(50, 1, 0, Family.NONE),
    /** Deux personnages au plus, en moins de vingt tours : seulement contre un gardien, pour un succès. */
    DUO(113, 0, 0, Family.NONE, Requirement.TRIAL),
    TRIO(114, 0, 0, Family.NONE, Requirement.TRIAL);

    private final int id;
    private final int baseBonus;
    private final int bonusPerMonster;
    private final Family family;
    private final OptionalInt requiredSpell;
    private final Requirement[] requirements;

    ChallengeType(int id, int baseBonus, int bonusPerMonster, Family family, Requirement... requirements) {
        this(id, baseBonus, bonusPerMonster, family, OptionalInt.empty(), requirements);
    }

    /** Un challenge qui demande de lancer ce sort dès qu'il est disponible. */
    ChallengeType(int id, int baseBonus, int bonusPerMonster, int requiredSpell) {
        this(id, baseBonus, bonusPerMonster, Family.ACTION, OptionalInt.of(requiredSpell));
    }

    ChallengeType(int id, int baseBonus, int bonusPerMonster, Family family, OptionalInt requiredSpell,
                  Requirement... requirements) {
        this.id = id;
        this.baseBonus = baseBonus;
        this.bonusPerMonster = bonusPerMonster;
        this.family = family;
        this.requiredSpell = requiredSpell;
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

    /**
     * Les deux challenges peuvent être réussis dans le même combat : ni la même famille, ni deux règles qui se
     * contredisent.
     */
    public boolean compatibleWith(ChallengeType other) {
        return (family == Family.NONE || family != other.family)
                && !contradicts(this, other) && !contradicts(other, this);
    }

    private static boolean contradicts(ChallengeType one, ChallengeType other) {
        return switch (one) {
            // Finir ses PA à chaque tour demande de relancer les mêmes sorts.
            case PETULANT -> other == THRIFTY;
            // Achever les monstres deux par deux n'en laisse pas toujours un à chaque allié.
            case TWO_FOR_ONE -> other == SHARING || other == EACH_HIS_OWN_MONSTER;
            default -> false;
        };
    }

    /** Le sort à lancer dès qu'il est disponible, pour les challenges qui en demandent un. */
    public OptionalInt requiredSpell() {
        return requiredSpell;
    }

    /** Le challenge a un sens dans ce combat. */
    public boolean fits(Teams teams) {
        if (requiredSpell.isPresent() && !teams.knownSpells().contains(requiredSpell.getAsInt())) {
            return false;
        }
        int allies = teams.allies();
        int enemies = teams.enemies();
        for (Requirement requirement : requirements) {
            boolean met = switch (requirement) {
                case SEVERAL_ENEMIES -> enemies > 1;
                case SEVERAL_ALLIES -> allies > 1;
                case BOTH_SEXES -> allies > 1 && teams.bothSexes();
                case EVEN_ENEMIES -> enemies > 1 && enemies % 2 == 0;
                case ENOUGH_ENEMIES -> enemies >= allies;
                case MULE -> allies > 1 && teams.mule();
                case TRIAL -> false;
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

    /**
     * Les équipes d'un combat, vues par le tirage des challenges.
     *
     * @param allies      nombre de personnages joueurs
     * @param enemies     nombre de monstres du groupe
     * @param bothSexes   il y a des hommes et des femmes parmi les joueurs
     * @param mule        un joueur est nettement en dessous du niveau des autres
     * @param knownSpells sorts connus d'au moins un joueur
     */
    public record Teams(int allies, int enemies, boolean bothSexes, boolean mule, Set<Integer> knownSpells) {

        public Teams {
            knownSpells = Set.copyOf(knownSpells);
        }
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
        /** Quels alliés doivent rester debout, ou tomber. */
        SURVIVAL,
        /** Les soins. */
        HEAL
    }

    enum Requirement {
        SEVERAL_ENEMIES,
        SEVERAL_ALLIES,
        BOTH_SEXES,
        EVEN_ENEMIES,
        /** Au moins autant de monstres que de joueurs, pour que chacun puisse en achever un. */
        ENOUGH_ENEMIES,
        /** Un joueur nettement moins haut niveau que les autres. */
        MULE,
        /** Jamais tiré : proposé seulement pour un succès. */
        TRIAL
    }
}
