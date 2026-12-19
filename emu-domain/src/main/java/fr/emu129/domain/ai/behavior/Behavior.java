package fr.emu129.domain.ai.behavior;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.ai.action.AiAction;
import fr.emu129.domain.ai.core.AiTurn;

/**
 * Un comportement : des actions par ordre de priorité. À chaque pas, il fait la première qui sert, puis repart du
 * début (un déplacement peut rendre une frappe possible) ; il s'arrête quand plus aucune ne sert.
 */
public record Behavior(BehaviorKind kind, List<AiAction> actions) {

    /** Garde-fou : jamais plus d'actions que cela dans un tour. */
    public static final int MAX_ACTIONS = 12;

    public Behavior {
        Objects.requireNonNull(kind, "kind");
        actions = List.copyOf(actions);
    }

    public void play(AiTurn turn) {
        for (int done = 0; done < MAX_ACTIONS && !turn.over(); done++) {
            if (actions.stream().noneMatch(action -> !turn.over() && action.perform(turn))) {
                return;
            }
        }
    }
}
