package fr.emu129.domain.calendar;

/**
 * Une mission de Félix Nowel : reprendre une caisse à l'un des gardiens de donjon qui l'ont volée.
 *
 * @param questId   quête qui la suit
 * @param monsterId le voleur
 * @param minLevel  niveau à partir duquel Félix la propose
 * @param maxLevel  niveau au-delà duquel il ne la propose plus
 */
public record GiftMission(int questId, int monsterId, int minLevel, int maxLevel) {

    public GiftMission {
        if (minLevel <= 0 || maxLevel < minLevel) {
            throw new IllegalArgumentException("Invalid levels: " + minLevel + " to " + maxLevel);
        }
    }

    public boolean suits(int level) {
        return level >= minLevel && level <= maxLevel;
    }
}
