package fr.emu129.domain.character;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import fr.emu129.domain.item.Stat;
import fr.emu129.domain.item.Stats;

/**
 * Caractéristiques d'un personnage, calculées comme en 1.29.1 : la base (niveau, classe, points investis) plus
 * ce que donne l'équipement.
 *
 * @param life        vie actuelle : la vie maximale moins ce qui lui manque, jamais moins de 1
 * @param maxLife     vie maximale, équipement compris
 * @param initiative  initiative totale
 * @param prospection prospection totale
 * @param maxPods     pods transportables
 * @param base        valeurs de base (PA, PM, invocations, points investis…)
 * @param equipment   bonus de l'équipement porté
 */
public record Characteristics(int life, int maxLife, int initiative, int prospection, int maxPods, Stats base,
                              Stats equipment) {

    static final int BASE_LIFE = 50;
    static final int LIFE_PER_LEVEL = 5;
    static final int BASE_ACTION_POINTS = 6;
    static final int ACTION_POINTS_BONUS_LEVEL = 100;
    static final int BASE_MOVEMENT_POINTS = 3;
    static final int BASE_PROSPECTION = 100;
    static final int ENUTROF_PROSPECTION = 120;
    static final int BASE_SUMMONS = 1;
    static final int BASE_PODS = 1000;
    private static final int PODS_PER_STRENGTH = 5;
    private static final int CHANCE_PER_PROSPECTION = 10;
    private static final int INITIATIVE_DIVISOR = 4;
    private static final int SACRIER_INITIATIVE_DIVISOR = 8;

    public Characteristics {
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(equipment, "equipment");
    }

    /** Sans équipement. */
    public static Characteristics of(PlayerCharacter character) {
        return of(character, Stats.NONE);
    }

    public static Characteristics of(PlayerCharacter character, Stats equipment) {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(equipment, "equipment");
        int level = character.level().value();
        Map<Stat, Integer> base = new EnumMap<>(Stat.class);
        base.put(Stat.ACTION_POINTS, BASE_ACTION_POINTS + (level >= ACTION_POINTS_BONUS_LEVEL ? 1 : 0));
        base.put(Stat.MOVEMENT_POINTS, BASE_MOVEMENT_POINTS);
        base.put(Stat.SUMMONS, BASE_SUMMONS);
        Stats baseStats = Stats.of(base).plus(character.baseCharacteristics().toStats());
        Stats total = baseStats.plus(equipment);

        int levelLife = BASE_LIFE + (level - Level.MIN) * LIFE_PER_LEVEL;
        int maxLife = levelLife + total.get(Stat.VITALITY) + total.get(Stat.LIFE);
        int initiativeDivisor = character.breed() == Breed.SACRIER ? SACRIER_INITIATIVE_DIVISOR : INITIATIVE_DIVISOR;
        int initiative = (maxLife - BASE_LIFE) / initiativeDivisor + total.get(Stat.INITIATIVE)
                + total.get(Stat.STRENGTH) + total.get(Stat.CHANCE) + total.get(Stat.AGILITY)
                + total.get(Stat.INTELLIGENCE);
        int prospection = (character.breed() == Breed.ENUTROF ? ENUTROF_PROSPECTION : BASE_PROSPECTION)
                + total.get(Stat.PROSPECTION) + total.get(Stat.CHANCE) / CHANCE_PER_PROSPECTION;
        int maxPods = BASE_PODS + total.get(Stat.STRENGTH) * PODS_PER_STRENGTH + total.get(Stat.PODS);
        int life = Math.max(1, maxLife - character.lifeLost());
        return new Characteristics(life, maxLife, Math.max(0, initiative), Math.max(0, prospection),
                Math.max(0, maxPods), baseStats, equipment);
    }

    public int total(Stat stat) {
        return base.get(stat) + equipment.get(stat);
    }

    public int actionPoints() {
        return total(Stat.ACTION_POINTS);
    }

    public int movementPoints() {
        return total(Stat.MOVEMENT_POINTS);
    }

    public int summons() {
        return total(Stat.SUMMONS);
    }
}
