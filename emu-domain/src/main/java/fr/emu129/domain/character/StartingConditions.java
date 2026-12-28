package fr.emu129.domain.character;

import java.util.Objects;

import fr.emu129.domain.world.MapPosition;

/** Ce que reçoit un personnage à sa création. */
public record StartingConditions(MapPosition position, Level level, Kamas kamas) {

    public StartingConditions {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(kamas, "kamas");
    }
}
