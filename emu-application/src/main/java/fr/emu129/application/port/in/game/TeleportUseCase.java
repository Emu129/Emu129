package fr.emu129.application.port.in.game;

import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;

/** Envoie un joueur directement sur une carte, sans passer par les bords (console, sorts, objets…). */
public interface TeleportUseCase {

    /** @param cellId cellule voulue ; sans cellule, ou si elle n'est pas praticable, la plus proche qui l'est */
    TeleportResult teleport(CharacterId characterId, int mapId, OptionalInt cellId);

    /**
     * Vers la carte placée à ces coordonnées du monde. Plusieurs zones peuvent avoir les mêmes (Incarnam et
     * Amakna ont chacune un 0,0) : on cherche dans {@code zone} si elle est donnée, sinon dans la super-zone
     * où se trouve le joueur, et on répond {@link TeleportResult.AmbiguousCoordinates} s'il reste plusieurs
     * zones possibles. Dans une même zone, les sous-zones visibles passent avant les autres, puis la plus
     * petite carte.
     *
     * @param zone nom ou morceau de nom d'une sous-zone, zone ou super-zone, sans tenir compte des accents
     */
    TeleportResult teleportToCoordinates(CharacterId characterId, int x, int y, Optional<String> zone);

    /**
     * Vers la carte placée à ces coordonnées, sans quitter la super-zone du joueur (double clic sur la carte du
     * monde) : depuis Incarnam, des coordonnées qui n'existent pas à Incarnam donnent
     * {@link TeleportResult.MapNotFound} au lieu d'envoyer le joueur sur le continent.
     */
    TeleportResult teleportToCoordinatesInCurrentSuperArea(CharacterId characterId, int x, int y);
}
