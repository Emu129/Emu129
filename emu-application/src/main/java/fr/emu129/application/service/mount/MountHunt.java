package fr.emu129.application.service.mount;

import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import fr.emu129.domain.character.CharacterId;

/** La capture d'une dragodinde sauvage à la fin d'un combat gagné. */
@FunctionalInterface
public interface MountHunt {

    /** Personne ne capture rien. */
    MountHunt NONE = (hunter, taming, monsters, random) -> Optional.empty();

    /**
     * @param hunter   un vainqueur qui apprivoise encore à la fin du combat
     * @param taming   ce que son sort ajoute à ses chances, en pour cent
     * @param monsters espèces vaincues
     * @return modèle du certificat qu'il gagne ; vide sans filet, sans dragodinde sauvage ou sans réussite
     */
    Optional<Integer> tryCapture(CharacterId hunter, int taming, Set<Integer> monsters, RandomGenerator random);
}
