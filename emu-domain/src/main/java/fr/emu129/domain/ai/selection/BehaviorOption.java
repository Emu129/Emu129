package fr.emu129.domain.ai.selection;

import java.util.Objects;

import fr.emu129.domain.ai.behavior.BehaviorKind;

/** Un comportement possible du monstre, et quand le jouer. */
public record BehaviorOption(Condition when, BehaviorKind behavior) {

    public BehaviorOption {
        Objects.requireNonNull(when, "when");
        Objects.requireNonNull(behavior, "behavior");
    }
}
