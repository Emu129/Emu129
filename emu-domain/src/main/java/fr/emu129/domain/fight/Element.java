package fr.emu129.domain.fight;

import java.util.stream.Stream;

import fr.emu129.domain.monster.Resistances;

/** Élément d'un dégât : il dit quelle caractéristique le renforce et quelle résistance le réduit. */
public enum Element {
    NEUTRAL,
    EARTH,
    FIRE,
    WATER,
    AIR;

    /** Force pour le neutre et la terre, intelligence pour le feu, chance pour l'eau, agilité pour l'air. */
    public int boost(FighterStats stats) {
        return switch (this) {
            case NEUTRAL, EARTH -> stats.strength();
            case FIRE -> stats.intelligence();
            case WATER -> stats.chance();
            case AIR -> stats.agility();
        };
    }

    /** L'élément que ces caractéristiques renforcent le plus ; la terre en cas d'égalité. */
    public static Element bestOf(FighterStats stats) {
        return Stream.of(EARTH, FIRE, WATER, AIR)
                .reduce((best, next) -> next.boost(stats) > best.boost(stats) ? next : best).orElseThrow();
    }

    public int resistancePercent(Resistances resistances) {
        return switch (this) {
            case NEUTRAL -> resistances.neutral();
            case EARTH -> resistances.earth();
            case FIRE -> resistances.fire();
            case WATER -> resistances.water();
            case AIR -> resistances.air();
        };
    }

    public int fixedReduction(FighterStats stats) {
        return switch (this) {
            case NEUTRAL -> stats.neutralReduction();
            case EARTH -> stats.earthReduction();
            case FIRE -> stats.fireReduction();
            case WATER -> stats.waterReduction();
            case AIR -> stats.airReduction();
        };
    }

    /** Neutre et terre : les coups physiques ; feu, eau et air sont magiques. */
    public boolean physical() {
        return this == NEUTRAL || this == EARTH;
    }
}
