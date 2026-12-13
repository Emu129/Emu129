package fr.emu129.application.port.in.game;

import java.util.List;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.PathStep;

/**
 * Déplacement hors combat, en deux temps comme dans le client : le trajet est annoncé (GA001),
 * le client anime le personnage, puis confirme l'arrivée (GKK) ou s'arrête en chemin (GKE).
 */
public interface MoveUseCase {

    MovementResult startMovement(CharacterId characterId, List<PathStep> requestedPath);

    MovementResult finishMovement(CharacterId characterId);

    /** Le joueur a interrompu son déplacement ; il reste sur la cellule atteinte, si elle est sur le trajet. */
    MovementResult interruptMovement(CharacterId characterId, int reachedCellId);
}
