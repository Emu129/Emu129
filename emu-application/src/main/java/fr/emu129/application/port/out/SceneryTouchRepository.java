package fr.emu129.application.port.out;

import java.util.Optional;

import fr.emu129.domain.scene.SceneryTouch;
import fr.emu129.domain.world.MapPosition;

/** Objets du décor de la base monde qui n'ont pas de menu : il suffit d'aller les toucher. */
public interface SceneryTouchRepository {

    Optional<SceneryTouch> findAt(MapPosition position);
}
