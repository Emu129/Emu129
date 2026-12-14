package fr.emu129.application.port.in.game;

import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MovementPath;

/** Résultats des étapes d'un déplacement. */
public sealed interface MovementResult {

    /** Trajet accepté et annoncé à la carte (éventuellement raccourci devant un obstacle). */
    record Started(MovementPath path) implements MovementResult {
    }

    /** Trajet incohérent, joueur hors jeu ou déjà en mouvement : le client doit rester sur place. */
    record Refused(String reason) implements MovementResult {
    }

    /** Le personnage porte plus de pods qu'il ne peut : il ne bouge plus tant qu'il ne s'est pas allégé. */
    record Overloaded(int usedPods, int maxPods) implements MovementResult {
    }

    /** Le personnage est arrivé sur sa cellule. */
    record Arrived(int cellId) implements MovementResult {
    }

    /** La cellule d'arrivée était un téléporteur : le personnage est maintenant sur une autre carte. */
    record ChangedMap(GameMap map, int cellId) implements MovementResult {
    }

    /** Aucun déplacement en cours à terminer. */
    record NothingInProgress() implements MovementResult {
    }
}
