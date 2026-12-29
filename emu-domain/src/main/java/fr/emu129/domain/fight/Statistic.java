package fr.emu129.domain.fight;

import fr.emu129.domain.monster.Resistances;

/** Ce qu'un bonus ou un malus de sort modifie sur un combattant, le temps qu'il dure. */
public enum Statistic {
    ACTION_POINTS,
    MOVEMENT_POINTS,
    /** Vitalité : vie et vie maximale ensemble. */
    VITALITY,
    RANGE,
    DAMAGE,
    DAMAGE_PERCENT,
    HEALS,
    CRITICAL_HITS,
    STRENGTH,
    INTELLIGENCE,
    CHANCE,
    AGILITY,
    WISDOM,
    PROSPECTION,
    ACTION_POINT_DODGE,
    MOVEMENT_POINT_DODGE,
    NEUTRAL_RESISTANCE_PERCENT,
    EARTH_RESISTANCE_PERCENT,
    FIRE_RESISTANCE_PERCENT,
    WATER_RESISTANCE_PERCENT,
    AIR_RESISTANCE_PERCENT,
    NEUTRAL_REDUCTION,
    EARTH_REDUCTION,
    FIRE_REDUCTION,
    WATER_REDUCTION,
    AIR_REDUCTION,
    /** Invocations en plus : rien ne change sur le combattant, le combat les compte d'après ses effets. */
    SUMMONS,
    /** Échecs critiques en plus : comptés par le combat d'après les effets, comme les invocations. */
    CRITICAL_FAILURES,
    /** Dommages fixes ajoutés aux seuls coups neutres et terre (physiques), comptés d'après les effets. */
    PHYSICAL_DAMAGE,
    /** Réduction fixe des coups neutres et terre (physiques), comptée d'après les effets. */
    PHYSICAL_REDUCTION,
    /** Réduction fixe des coups feu, eau et air (magiques), comptée d'après les effets. */
    MAGIC_REDUCTION,
    /** Pourcentage de dommages ajouté aux pièges posés, compté d'après les effets. */
    TRAP_DAMAGE_PERCENT;

    /** Valeur que le combat compte d'après les effets, sans rien changer sur le combattant. */
    public boolean countedFromBuffs() {
        return this == SUMMONS || this == CRITICAL_FAILURES || this == PHYSICAL_DAMAGE || this == PHYSICAL_REDUCTION
                || this == MAGIC_REDUCTION || this == TRAP_DAMAGE_PERCENT;
    }

    /** Le combattant avec cette valeur changée de {@code amount} (négatif : retirée). */
    public Fighter apply(Fighter fighter, int amount) {
        FighterStats s = fighter.stats();
        Resistances r = fighter.resistances();
        return switch (this) {
            case ACTION_POINTS -> fighter.withPoints(fighter.actionPoints() + amount, fighter.movementPoints());
            case MOVEMENT_POINTS -> fighter.withPoints(fighter.actionPoints(), fighter.movementPoints() + amount);
            case VITALITY -> fighter.withVitality(amount);
            case SUMMONS, CRITICAL_FAILURES, PHYSICAL_DAMAGE, PHYSICAL_REDUCTION, MAGIC_REDUCTION,
                 TRAP_DAMAGE_PERCENT -> fighter;
            case NEUTRAL_RESISTANCE_PERCENT, EARTH_RESISTANCE_PERCENT, FIRE_RESISTANCE_PERCENT,
                 WATER_RESISTANCE_PERCENT, AIR_RESISTANCE_PERCENT, ACTION_POINT_DODGE, MOVEMENT_POINT_DODGE ->
                    fighter.withResistances(resistances(r, amount));
            default -> fighter.withStats(stats(s, amount));
        };
    }

    private Resistances resistances(Resistances r, int n) {
        return new Resistances(
                r.neutral() + (this == NEUTRAL_RESISTANCE_PERCENT ? n : 0),
                r.earth() + (this == EARTH_RESISTANCE_PERCENT ? n : 0),
                r.fire() + (this == FIRE_RESISTANCE_PERCENT ? n : 0),
                r.water() + (this == WATER_RESISTANCE_PERCENT ? n : 0),
                r.air() + (this == AIR_RESISTANCE_PERCENT ? n : 0),
                r.dodgeActionPoints() + (this == ACTION_POINT_DODGE ? n : 0),
                r.dodgeMovementPoints() + (this == MOVEMENT_POINT_DODGE ? n : 0));
    }

    private FighterStats stats(FighterStats s, int n) {
        return new FighterStats(
                s.strength() + (this == STRENGTH ? n : 0),
                s.intelligence() + (this == INTELLIGENCE ? n : 0),
                s.chance() + (this == CHANCE ? n : 0),
                s.agility() + (this == AGILITY ? n : 0),
                s.damage() + (this == DAMAGE ? n : 0),
                s.damagePercent() + (this == DAMAGE_PERCENT ? n : 0),
                s.heals() + (this == HEALS ? n : 0),
                s.criticalHits() + (this == CRITICAL_HITS ? n : 0),
                s.range() + (this == RANGE ? n : 0),
                s.neutralReduction() + (this == NEUTRAL_REDUCTION ? n : 0),
                s.earthReduction() + (this == EARTH_REDUCTION ? n : 0),
                s.fireReduction() + (this == FIRE_REDUCTION ? n : 0),
                s.waterReduction() + (this == WATER_REDUCTION ? n : 0),
                s.airReduction() + (this == AIR_REDUCTION ? n : 0),
                s.wisdom() + (this == WISDOM ? n : 0),
                s.prospection() + (this == PROSPECTION ? n : 0));
    }
}
