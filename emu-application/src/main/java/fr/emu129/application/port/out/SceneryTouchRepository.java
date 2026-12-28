package fr.emu129.application.port.out;

import java.util.Optional;

import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.SceneryTouch;

/** Objets du décor de la base monde qui n'ont pas de menu : il suffit d'aller les toucher. */
public interface SceneryTouchRepository {

    Optional<SceneryTouch> findAt(MapPosition position);
}
