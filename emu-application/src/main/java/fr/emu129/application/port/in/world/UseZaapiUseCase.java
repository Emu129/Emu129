package fr.emu129.application.port.in.world;

import java.util.List;
import java.util.Optional;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.domain.character.CharacterId;

/** Voyager d'un zaapi à l'autre dans Bonta ou dans Brâkmar, contre quelques kamas. */
public interface UseZaapiUseCase {

    /** @return vide si la carte du joueur n'a pas de zaapi */
    Optional<ZaapiMenu> open(CharacterId characterId);

    /** @return vide si la destination n'est pas un autre zaapi de la cité, ou s'il manque des kamas */
    Optional<TeleportResult.Teleported> travel(CharacterId characterId, int destinationMapId);

    /** @param cost prix du trajet, le même pour toutes les destinations */
    record ZaapiMenu(int currentMapId, List<Integer> destinationMapIds, int cost) {

        public ZaapiMenu {
            destinationMapIds = List.copyOf(destinationMapIds);
        }
    }
}
