package fr.emu129.application.port.out;

import java.util.Map;

import fr.emu129.domain.character.Breed;
import fr.emu129.domain.world.ClassStatue;

/** Statues de classe de la base monde. */
public interface ClassStatueRepository {

    Map<Breed, ClassStatue> findAll();
}
