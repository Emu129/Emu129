package fr.emu129.domain.world;

import java.util.Objects;
import java.util.Optional;

/**
 * Statue de phénix, qui rend la vie aux fantômes.
 *
 * @param arrival où arrive une âme libérée envoyée ici ; vide si personne n'y est envoyé (prison, donjon…)
 */
public record PhoenixStatue(MapPosition position, Optional<MapPosition> arrival) {

    public PhoenixStatue {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(arrival, "arrival");
    }
}
