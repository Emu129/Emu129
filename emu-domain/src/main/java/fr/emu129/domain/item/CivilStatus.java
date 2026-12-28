package fr.emu129.domain.item;

import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Ce qu'un personnage est, et où il est, dans la vie du monde, que regardent certaines conditions d'objets.
 *
 * @param jobLevels    niveau de chacun de ses métiers (PJ)
 * @param currentJobId métier dont il porte l'outil (Pj)
 * @param married      marié à un autre personnage (PR)
 * @param staff        maître du jeu (PX)
 * @param subAreaId    sous-zone où il se trouve (PB)
 * @param mountEquipped une monture est équipée, chevauchée ou non (Pq)
 */
public record CivilStatus(Map<Integer, Integer> jobLevels, OptionalInt currentJobId, boolean married, boolean staff,
                          OptionalInt subAreaId, boolean mountEquipped) {

    /** Un joueur sans métier ni conjoint. */
    public static final CivilStatus NONE = new CivilStatus(Map.of(), OptionalInt.empty(), false, false);

    /** Sans monture équipée. */
    public CivilStatus(Map<Integer, Integer> jobLevels, OptionalInt currentJobId, boolean married, boolean staff,
                       OptionalInt subAreaId) {
        this(jobLevels, currentJobId, married, staff, subAreaId, false);
    }

    /** On ne sait pas où il est. */
    public CivilStatus(Map<Integer, Integer> jobLevels, OptionalInt currentJobId, boolean married, boolean staff) {
        this(jobLevels, currentJobId, married, staff, OptionalInt.empty());
    }

    public CivilStatus {
        Objects.requireNonNull(subAreaId, "subAreaId");
        jobLevels = Map.copyOf(jobLevels);
        if (currentJobId.isPresent() && !jobLevels.containsKey(currentJobId.getAsInt())) {
            throw new IllegalArgumentException("The current job is not learned: " + currentJobId.getAsInt());
        }
    }

    /** Niveau de ce métier, 0 s'il ne l'a pas appris. */
    public int jobLevel(int jobId) {
        return jobLevels.getOrDefault(jobId, 0);
    }

    /** Niveau de ce métier s'il l'exerce en ce moment, 0 sinon. */
    public int currentJobLevel(int jobId) {
        return currentJobId.equals(OptionalInt.of(jobId)) ? jobLevel(jobId) : 0;
    }
}
