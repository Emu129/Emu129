package fr.emu129.domain.character;

import java.util.Objects;


/** Expérience accumulée et points à répartir (caractéristiques, sorts). */
public record Progress(long experience, int characteristicPoints, int spellPoints) {

    /** Points de caractéristiques gagnés à chaque niveau. */
    public static final int CHARACTERISTIC_POINTS_PER_LEVEL = 5;
    /** Points de sorts gagnés à chaque niveau. */
    public static final int SPELL_POINTS_PER_LEVEL = 1;

    public Progress {
        if (experience < 0 || characteristicPoints < 0 || spellPoints < 0) {
            throw new IllegalArgumentException("Negative progress: " + experience + "/" + characteristicPoints
                    + "/" + spellPoints);
        }
    }

    /** Progression d'un personnage qui arrive directement à ce niveau, sans avoir rien dépensé. */
    public static Progress startingAt(Level level, ExperienceTable experienceTable) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(experienceTable, "experienceTable");
        int gainedLevels = level.value() - Level.MIN;
        return new Progress(experienceTable.floorOf(level), gainedLevels * CHARACTERISTIC_POINTS_PER_LEVEL,
                gainedLevels * SPELL_POINTS_PER_LEVEL);
    }

    /** Gagne les points de plusieurs niveaux ; l'expérience passe au moins à experienceFloor. */
    public Progress gainingLevels(int levels, long experienceFloor) {
        if (levels < 0) {
            throw new IllegalArgumentException("Negative levels: " + levels);
        }
        return new Progress(Math.max(experience, experienceFloor),
                characteristicPoints + levels * CHARACTERISTIC_POINTS_PER_LEVEL,
                spellPoints + levels * SPELL_POINTS_PER_LEVEL);
    }

    public Progress spendingCharacteristicPoints(int points) {
        return new Progress(experience, characteristicPoints - points, spellPoints);
    }

    /** De l'expérience en plus (un gain négatif est ignoré). */
    public Progress gainingExperience(long gained) {
        return new Progress(experience + Math.max(0, gained), characteristicPoints, spellPoints);
    }

    /** Points donnés (ou retirés, si négatifs) par un maître du jeu ; un total ne descend pas sous zéro. */
    public Progress gainingPoints(int characteristic, int spell) {
        return new Progress(experience, (int) Math.clamp((long) characteristicPoints + characteristic, 0,
                Integer.MAX_VALUE), (int) Math.clamp((long) spellPoints + spell, 0, Integer.MAX_VALUE));
    }

    /** Rend tous les points de caractéristiques gagnés jusqu'à ce niveau (remise à zéro des caractéristiques). */
    public Progress resettingCharacteristicPoints(Level level) {
        return new Progress(experience, (level.value() - Level.MIN) * CHARACTERISTIC_POINTS_PER_LEVEL, spellPoints);
    }

    /** Rend tous les points de sorts gagnés jusqu'à ce niveau (remise à zéro des sorts). */
    public Progress resettingSpellPoints(Level level) {
        return new Progress(experience, characteristicPoints, (level.value() - Level.MIN) * SPELL_POINTS_PER_LEVEL);
    }

    public Progress spendingSpellPoints(int points) {
        return new Progress(experience, characteristicPoints, spellPoints - points);
    }
}
