package fr.emu129.application.port.in.game;

import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;

/** Envoie un joueur directement sur une carte, sans passer par les bords (console, sorts, objets…). */
public interface TeleportUseCase {

    /** @param cellId cellule voulue ; sans cellule, ou si elle n'est pas praticable, la plus proche qui l'est */
    TeleportResult teleport(CharacterId characterId, int mapId, OptionalInt cellId);

    /** Vers la carte placée à ces coordonnées du monde ; la plus petite si plusieurs les partagent. */
    TeleportResult teleportToCoordinates(CharacterId characterId, int x, int y);
}
