package fr.emu129.domain.character;

import java.util.Objects;

/**
 * Caractéristiques d'un personnage sans équipement ni points investis, calculées comme en 1.29.1.
 * Les bonus d'objets et les points répartis viendront s'ajouter ici.
 */
public record Characteristics(int life, int maxLife, int initiative, int prospection, int actionPoints,
                              int movementPoints, int summons, int maxPods) {

    static final int BASE_LIFE = 50;
    static final int LIFE_PER_LEVEL = 5;
    static final int BASE_ACTION_POINTS = 6;
    static final int ACTION_POINTS_BONUS_LEVEL = 100;
    static final int BASE_MOVEMENT_POINTS = 3;
    static final int BASE_PROSPECTION = 100;
    static final int ENUTROF_PROSPECTION = 120;
    static final int BASE_SUMMONS = 1;
    static final int BASE_PODS = 1000;
    private static final int INITIATIVE_DIVISOR = 4;
    private static final int SACRIER_INITIATIVE_DIVISOR = 8;

    /** Caractéristiques d'un personnage en pleine santé. */
    public static Characteristics of(PlayerCharacter character) {
        Objects.requireNonNull(character, "character");
        int level = character.level().value();
        int maxLife = BASE_LIFE + (level - Level.MIN) * LIFE_PER_LEVEL;
        int initiativeDivisor = character.breed() == Breed.SACRIER ? SACRIER_INITIATIVE_DIVISOR : INITIATIVE_DIVISOR;
        int initiative = (maxLife - BASE_LIFE) / initiativeDivisor;
        int actionPoints = BASE_ACTION_POINTS + (level >= ACTION_POINTS_BONUS_LEVEL ? 1 : 0);
        int prospection = character.breed() == Breed.ENUTROF ? ENUTROF_PROSPECTION : BASE_PROSPECTION;
        return new Characteristics(maxLife, maxLife, initiative, prospection, actionPoints, BASE_MOVEMENT_POINTS,
                BASE_SUMMONS, BASE_PODS);
    }
}
