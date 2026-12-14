package fr.emu129.application.port.in.game;

import java.util.List;

import fr.emu129.domain.world.GameMap;

public sealed interface TeleportResult {

    /** Le joueur est sur la nouvelle carte ; son client doit la charger. */
    record Teleported(GameMap map, int cellId) implements TeleportResult {
    }

    /** Aucune carte ne correspond (identifiant ou coordonnées). */
    record MapNotFound(String target) implements TeleportResult {
    }

    /** Plusieurs zones ont une carte à ces coordonnées : il faut en choisir une. */
    record AmbiguousCoordinates(int x, int y, List<String> zones) implements TeleportResult {

        public AmbiguousCoordinates {
            zones = List.copyOf(zones);
        }
    }

    /** La carte existe mais n'a aucune cellule où poser le joueur. */
    record NoWalkableCell(int mapId) implements TeleportResult {
    }

    record NotInGame() implements TeleportResult {
    }
}
