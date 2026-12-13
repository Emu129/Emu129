package fr.emu129.domain.world;

import java.util.Objects;

import fr.emu129.domain.character.MapPosition;

/** Cellule qui envoie ailleurs le joueur qui s'y arrête : bord de carte, porte, escalier… */
public record Teleporter(MapPosition location, MapPosition destination) {

    public Teleporter {
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(destination, "destination");
    }
}
