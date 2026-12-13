package fr.emu129.domain.world;

import java.util.Objects;

/** Un segment de trajet : aller tout droit dans une direction jusqu'à une cellule. */
public record PathStep(Orientation direction, int cellId) {

    public PathStep {
        Objects.requireNonNull(direction, "direction");
    }
}
