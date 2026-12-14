package fr.emu129.application.port.in.game;

import fr.emu129.domain.world.GameMap;

public sealed interface TeleportResult {

    /** Le joueur est sur la nouvelle carte ; son client doit la charger. */
    record Teleported(GameMap map, int cellId) implements TeleportResult {
    }

    /** Aucune carte ne correspond (identifiant ou coordonnées). */
    record MapNotFound(String target) implements TeleportResult {
    }

    /** La carte existe mais n'a aucune cellule où poser le joueur. */
    record NoWalkableCell(int mapId) implements TeleportResult {
    }

    record NotInGame() implements TeleportResult {
    }
}
