package fr.emu129.domain.ai.selection;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import fr.emu129.domain.ai.behavior.BehaviorKind;
import fr.emu129.domain.ai.core.AiTurn;

/**
 * Le groupe de comportements d'un monstre, par ordre de priorité : il joue le premier dont la condition tient, et
 * le comportement par défaut sinon.
 */
public record BehaviorProfile(List<BehaviorOption> options, BehaviorKind fallback) {

    public BehaviorProfile {
        options = List.copyOf(options);
        Objects.requireNonNull(fallback, "fallback");
    }

    public static BehaviorProfile always(BehaviorKind behavior) {
        return new BehaviorProfile(List.of(), behavior);
    }

    /** Le même groupe, avec cette option prioritaire sur les autres. */
    public BehaviorProfile first(Condition when, BehaviorKind behavior) {
        List<BehaviorOption> prioritized = new ArrayList<>();
        prioritized.add(new BehaviorOption(when, behavior));
        prioritized.addAll(options);
        return new BehaviorProfile(prioritized, fallback);
    }

    public BehaviorKind choose(AiTurn turn) {
        return options.stream().filter(option -> option.when().holds(turn)).map(BehaviorOption::behavior)
                .findFirst().orElse(fallback);
    }
}
