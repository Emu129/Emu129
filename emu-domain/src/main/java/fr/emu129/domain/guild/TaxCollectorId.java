package fr.emu129.domain.guild;

import java.util.Optional;

/** Numéro d'un percepteur dans la sauvegarde. */
public record TaxCollectorId(long value) {

    /** Les acteurs des percepteurs sont loin de ceux des PNJ, des monstres et de leurs invocations. */
    private static final int FIRST_ACTOR_ID = -200_000;

    public TaxCollectorId {
        if (value <= 0) {
            throw new IllegalArgumentException("Invalid tax collector id: " + value);
        }
    }

    /** L'acteur qui le représente sur sa carte et en combat. */
    public int actorId() {
        return Math.toIntExact(FIRST_ACTOR_ID - value);
    }

    /** Le percepteur que représente cet acteur ; vide si c'est autre chose. */
    public static Optional<TaxCollectorId> ofActor(long actorId) {
        return actorId < FIRST_ACTOR_ID ? Optional.of(new TaxCollectorId(FIRST_ACTOR_ID - actorId))
                : Optional.empty();
    }
}
