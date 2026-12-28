package fr.emu129.domain.fight;

import java.util.Objects;

/**
 * Ce que l'équipement d'un joueur apporte en combat en plus de ses caractéristiques : des bonus que le combat compte
 * à part (comme les mêmes bonus venus d'un sort), le renvoi de dommages, les dommages de pièges et les résistances
 * aux coups des autres joueurs.
 *
 * @param physicalDamage    dommages fixes ajoutés aux coups neutres et terre (effet 142)
 * @param physicalReduction réduction fixe des coups neutres et terre (effet 184)
 * @param magicReduction    réduction fixe des coups feu, eau et air (effet 183)
 * @param criticalFailures  échecs critiques en plus (effet 122)
 * @param summons           invocations en plus (effet 182)
 * @param damageReflection  dommages renvoyés à chaque coup reçu (effet 220)
 * @param trapDamage        dommages fixes ajoutés aux pièges posés (effet 225)
 * @param trapDamagePercent pourcentage de dommages ajouté aux pièges posés (effet 226)
 * @param finalDamagePercent pourcentage ajouté à tous les dommages, après les autres bonus (effet 2008)
 * @param pvpPercent        résistances en % aux coups des joueurs, entre joueurs (effets 250 à 259)
 * @param pvpReduction      réductions fixes aux coups des joueurs, entre joueurs (effets 260 à 264)
 */
public record Gear(int physicalDamage, int physicalReduction, int magicReduction, int criticalFailures, int summons,
                   int damageReflection, int trapDamage, int trapDamagePercent,
                   int finalDamagePercent, Elemental pvpPercent, Elemental pvpReduction) {

    public static final Gear NONE = new Gear(0, 0, 0, 0, 0, 0, 0, 0, 0, Elemental.NONE, Elemental.NONE);

    public Gear {
        Objects.requireNonNull(pvpPercent, "pvpPercent");
        Objects.requireNonNull(pvpReduction, "pvpReduction");
    }

    public Gear(int physicalDamage, int physicalReduction, int magicReduction, int criticalFailures, int summons,
                int damageReflection, int trapDamage, int trapDamagePercent, Elemental pvpPercent,
                Elemental pvpReduction) {
        this(physicalDamage, physicalReduction, magicReduction, criticalFailures, summons, damageReflection,
                trapDamage, trapDamagePercent, 0, pvpPercent, pvpReduction);
    }

    /** Ce que l'équipement ajoute à une valeur que le combat compte d'après les effets ; 0 pour les autres. */
    public int bonus(Statistic statistic) {
        return switch (statistic) {
            case PHYSICAL_DAMAGE -> physicalDamage;
            case PHYSICAL_REDUCTION -> physicalReduction;
            case MAGIC_REDUCTION -> magicReduction;
            case CRITICAL_FAILURES -> criticalFailures;
            case SUMMONS -> summons;
            default -> 0;
        };
    }

    /** Une valeur par élément. */
    public record Elemental(int neutral, int earth, int fire, int water, int air) {

        public static final Elemental NONE = new Elemental(0, 0, 0, 0, 0);

        public int of(Element element) {
            return switch (element) {
                case NEUTRAL -> neutral;
                case EARTH -> earth;
                case FIRE -> fire;
                case WATER -> water;
                case AIR -> air;
            };
        }
    }
}
