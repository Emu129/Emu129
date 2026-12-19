package fr.emu129.domain.ai.core;

import java.util.Objects;

import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.world.MovementPath;

/** Ce que le monstre a fait, déjà appliqué au combat : les joueurs le voient dans cet ordre. */
public sealed interface AiStep {

    record Move(MovementPath path, int cost) implements AiStep {
        public Move {
            Objects.requireNonNull(path, "path");
        }
    }

    record Cast(int spellId, SpellCasting.Outcome.Cast outcome) implements AiStep {
        public Cast {
            Objects.requireNonNull(outcome, "outcome");
        }
    }

    /** Il est entré dans un piège en se déplaçant. */
    record Trap(SpellCasting.TrapTriggered triggered) implements AiStep {
        public Trap {
            Objects.requireNonNull(triggered, "triggered");
        }
    }

    /** Il n'a pas échappé au tacle des ennemis à son contact : plus de PM ce tour-ci. */
    record Tackled(int lostMovementPoints) implements AiStep {
    }
}
