package fr.emu129.domain.ai.selection;

import fr.emu129.domain.ai.core.AiTurn;

/** Une situation de combat, vue au début du tour du monstre. */
@FunctionalInterface
public interface Condition {

    boolean holds(AiTurn turn);

    default Condition and(Condition other) {
        return turn -> holds(turn) && other.holds(turn);
    }

    default Condition negate() {
        return turn -> !holds(turn);
    }
}
