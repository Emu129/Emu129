package fr.emu129.domain.conquest;

import java.util.Optional;

/** Numéro d'un prisme dans la sauvegarde. */
public record PrismId(long value) {

    /** Les acteurs des prismes, entre les groupes que lancent les PNJ et les percepteurs. */
    private static final int FIRST_ACTOR_ID = -150_000;
    private static final int LAST_ACTOR_ID = -200_000;

    public PrismId {
        if (value <= 0 || value >= FIRST_ACTOR_ID - LAST_ACTOR_ID) {
            throw new IllegalArgumentException("Invalid prism id: " + value);
        }
    }

    /** L'acteur qui le représente sur sa carte et en combat. */
    public int actorId() {
        return Math.toIntExact(FIRST_ACTOR_ID - value);
    }

    /** Le prisme que représente cet acteur ; vide si c'est autre chose. */
    public static Optional<PrismId> ofActor(long actorId) {
        return actorId < FIRST_ACTOR_ID && actorId > LAST_ACTOR_ID
                ? Optional.of(new PrismId(FIRST_ACTOR_ID - actorId)) : Optional.empty();
    }
}
