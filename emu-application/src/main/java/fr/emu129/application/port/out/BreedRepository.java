package fr.emu129.application.port.out;

import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.BreedProgression;

/** Progression des classes, lue dans la base monde. */
public interface BreedRepository {

    /** Sorts de la classe et prix de ses caractéristiques ; rien de connu si la base monde ne les a pas. */
    BreedProgression progressionOf(Breed breed);
}
