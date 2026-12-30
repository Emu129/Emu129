package fr.emu129.domain.scene;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.MapPosition;

/** Suit les pas des joueurs sur une carte d'un module. */
@FunctionalInterface
public interface StepWatcher {

    /**
     * Un joueur a fini un déplacement.
     *
     * @param cells les cellules traversées, dans l'ordre, celle où il s'arrête comprise
     * @return où l'envoyer aussitôt ; vide pour le laisser là
     */
    Optional<MapPosition> walked(CharacterId player, List<Integer> cells);
}
