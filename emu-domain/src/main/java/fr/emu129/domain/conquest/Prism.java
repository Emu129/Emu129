package fr.emu129.domain.conquest;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.HonourGrades;
import fr.emu129.domain.character.MapPosition;

/**
 * Un prisme : la zone où il se tient est à son camp. Celui d'un village n'appartient à personne tant qu'aucune cité ne
 * l'a pris.
 *
 * @param honour   honneur gagné en résistant aux attaques, qui fait son niveau
 * @param placedAt le jour où son camp a pris la zone
 */
public record Prism(PrismId id, int subAreaId, Alignment alignment, MapPosition position, int honour,
                    Instant placedAt) {

    /** On ne peut pas attaquer un prisme pendant sa première heure. */
    public static final Duration PROTECTION = Duration.ofHours(1);
    public static final int MAX_LEVEL = 5;

    private static final int NEUTRAL_MONSTER = 1097;
    private static final int BONTA_MONSTER = 1111;
    private static final int BRAKMAR_MONSTER = 1112;

    public Prism {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(alignment, "alignment");
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(placedAt, "placedAt");
        if (alignment == Alignment.MERCENARY) {
            throw new IllegalArgumentException("Mercenaries own no prism");
        }
        if (honour < 0 || honour > HonourGrades.MAX_HONOUR) {
            throw new IllegalArgumentException("Honour out of range: " + honour);
        }
    }

    /** De 1 à 5 : comme le grade d'un joueur, avec le même honneur. */
    public int level() {
        return Math.min(MAX_LEVEL, HonourGrades.gradeOf(honour));
    }

    /** Le monstre du client qui a son apparence, son nom et ses résistances. */
    public int monsterId() {
        return monsterOf(alignment);
    }

    public static int monsterOf(Alignment alignment) {
        return switch (alignment) {
            case BONTA -> BONTA_MONSTER;
            case BRAKMAR -> BRAKMAR_MONSTER;
            case NEUTRAL, MERCENARY -> NEUTRAL_MONSTER;
        };
    }

    public boolean isProtectedAt(Instant now) {
        return now.isBefore(placedAt.plus(PROTECTION));
    }

    public Prism gainingHonour(int points) {
        return new Prism(id, subAreaId, alignment, position,
                (int) Math.clamp((long) honour + points, 0, HonourGrades.MAX_HONOUR), placedAt);
    }

    /** Passe à un autre camp, où il repart de zéro. */
    public Prism takenBy(Alignment conqueror, Instant now) {
        return new Prism(id, subAreaId, conqueror, position, 0, now);
    }
}
