package fr.emu129.domain.alignment;

import java.util.Objects;

/**
 * Ce que les conditions des objets et des dialogues regardent de l'alignement d'un personnage.
 *
 * @param daysSinceChange jours depuis qu'il a rejoint ou quitté un camp
 * @param minority        cité qui compte le moins de citoyens
 */
public record AllegianceView(Allegiance allegiance, long daysSinceChange, Alignment minority) {

    /** Qui n'a jamais changé de camp. */
    public static final long NEVER_CHANGED = Integer.MAX_VALUE;

    public AllegianceView {
        Objects.requireNonNull(allegiance, "allegiance");
        Objects.requireNonNull(minority, "minority");
    }

    /** Sans l'ancienneté ni la cité minoritaire, qui n'intéressent que les dialogues. */
    public static AllegianceView of(Allegiance allegiance) {
        return new AllegianceView(allegiance, NEVER_CHANGED, Alignment.NEUTRAL);
    }

    /** Niveau de ce don du client, 0 s'il ne l'a pas. */
    public int featLevel(int featId) {
        Specialization specialization = Specialization.of(allegiance.specialization());
        for (Feat feat : Feat.values()) {
            if (feat.id() == featId) {
                return specialization.featLevel(feat);
            }
        }
        return 0;
    }
}
