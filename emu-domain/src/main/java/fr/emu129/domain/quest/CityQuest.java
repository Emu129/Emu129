package fr.emu129.domain.quest;

import java.util.Objects;

import fr.emu129.domain.alignment.Alignment;

/**
 * Une quête confiée par une cité à ses citoyens.
 *
 * @param level niveau d'alignement que gagne celui qui la termine
 */
public record CityQuest(int questId, Alignment alignment, int level) {

    public CityQuest {
        Objects.requireNonNull(alignment, "alignment");
        if (level <= 0) {
            throw new IllegalArgumentException("Level must be positive: " + level);
        }
    }
}
