package fr.emu129.domain.world;

import java.util.Objects;

import fr.emu129.domain.character.MapPosition;

/** Zaap : sa carte, et la cellule où arrive le voyageur. */
public record Zaap(MapPosition arrival) {

    public Zaap {
        Objects.requireNonNull(arrival, "arrival");
    }

    public int mapId() {
        return arrival.mapId();
    }
}
