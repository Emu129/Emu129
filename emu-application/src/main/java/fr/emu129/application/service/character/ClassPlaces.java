package fr.emu129.application.service.character;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.Breed;
import fr.emu129.domain.world.ClassStatue;
import fr.emu129.domain.world.MapPosition;

/** Où va chaque classe : au pied de sa statue, sauf si le serveur impose le même endroit à toutes. */
public final class ClassPlaces {

    private final Map<Breed, ClassStatue> statues;
    private final Optional<MapPosition> sameStart;
    private final Optional<MapPosition> sameIncarnam;

    /**
     * @param sameStart    départ commun à toutes les classes ; vide : chacune à sa statue d'Incarnam
     * @param sameIncarnam retour à Incarnam commun à toutes les classes ; vide : chacune à sa statue
     */
    public ClassPlaces(Map<Breed, ClassStatue> statues, Optional<MapPosition> sameStart,
                       Optional<MapPosition> sameIncarnam) {
        this.statues = Map.copyOf(statues);
        this.sameStart = Objects.requireNonNull(sameStart, "sameStart");
        this.sameIncarnam = Objects.requireNonNull(sameIncarnam, "sameIncarnam");
        for (Breed breed : Breed.values()) {
            if (!this.statues.containsKey(breed)) {
                throw new IllegalArgumentException("No class statue for " + breed);
            }
        }
    }

    /** Où un personnage commence, et où il revient tant qu'il n'a rien sauvegardé. */
    public MapPosition start(Breed breed) {
        return sameStart.orElseGet(() -> statues.get(breed).incarnam());
    }

    /** Où arrive un personnage qui remonte à Incarnam. */
    public MapPosition incarnam(Breed breed) {
        return sameIncarnam.orElseGet(() -> statues.get(breed).incarnam());
    }

    /** Où arrive celui qui quitte Incarnam. */
    public MapPosition astrub(Breed breed) {
        return statues.get(breed).astrub();
    }
}
