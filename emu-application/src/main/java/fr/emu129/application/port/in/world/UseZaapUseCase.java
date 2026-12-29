package fr.emu129.application.port.in.world;

import java.util.List;
import java.util.Optional;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.domain.character.CharacterId;

/** Voyager de zaap en zaap, parmi ceux que le personnage a découverts, contre des kamas. */
public interface UseZaapUseCase {

    ZaapMenu open(CharacterId characterId);

    /** La même liste sans être devant un zaap, pour qui en a le droit. */
    ZaapMenu openAnywhere(CharacterId characterId);

    /** @return vide si le joueur ne peut pas ouvrir la liste d'ici, s'il ne connaît pas la destination ou ne peut la payer */
    Optional<TeleportResult.Teleported> travel(CharacterId characterId, int destinationMapId);

    /**
     * Se sauvegarder au zaap de la carte : après une défaite, on reviendra là.
     *
     * @return la carte du zaap, vide s'il n'y a pas de zaap ici
     */
    Optional<Integer> save(CharacterId characterId);

    sealed interface ZaapMenu {
    }

    /** @param savedMapId carte où le personnage est sauvegardé, que le client marque dans la liste */
    record Opened(int savedMapId, List<Destination> destinations) implements ZaapMenu {

        public Opened {
            destinations = List.copyOf(destinations);
        }
    }

    record NoZaapHere() implements ZaapMenu {
    }

    /** @param reason ce qu'on répond au joueur */
    record Refused(String reason) implements ZaapMenu {
    }

    record Destination(int mapId, int cost) {
    }

}
