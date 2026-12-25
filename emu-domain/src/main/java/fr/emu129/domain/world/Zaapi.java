package fr.emu129.domain.world;

import java.util.Objects;

import fr.emu129.domain.character.MapPosition;

/** Zaapi, le transport d'une cité : sa carte, et la cellule où arrive le voyageur. */
public record Zaapi(MapPosition arrival) {

    public Zaapi {
        Objects.requireNonNull(arrival, "arrival");
    }

    public int mapId() {
        return arrival.mapId();
    }
}
