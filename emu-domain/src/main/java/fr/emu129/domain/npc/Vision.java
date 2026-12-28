package fr.emu129.domain.npc;

import java.util.Objects;

/**
 * Ce qu'une voyante peut voir du monde.
 *
 * @param subjectId  monstre ou village de conquête (sa sous-zone) dont il s'agit
 * @param questionId ce qu'elle en dit
 */
public record Vision(Sight sight, int subjectId, int questionId) {

    public Vision {
        Objects.requireNonNull(sight, "sight");
    }

    /** Ce qui doit être vrai pour qu'elle le voie. */
    public enum Sight {

        /** Le monstre n'est pas vaincu, ou il est déjà revenu. */
        MONSTER_PRESENT,

        /** Le monstre, vaincu, n'est pas encore revenu. */
        MONSTER_ABSENT,

        /** Bonta tient le village. */
        VILLAGE_OF_BONTA,

        /** Brâkmar tient le village. */
        VILLAGE_OF_BRAKMAR,

        /** La salle du prisme est ouverte : il peut être attaqué. */
        PRISM_WITHIN_REACH,

        /** La salle du prisme est fermée. */
        PRISM_OUT_OF_REACH
    }
}
