package fr.emu129.domain.ai;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

import fr.emu129.domain.ai.behavior.BehaviorKind;
import fr.emu129.domain.ai.behavior.Behaviors;
import fr.emu129.domain.ai.core.AiStep;
import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.selection.BehaviorProfiles;
import fr.emu129.domain.ai.selection.DefaultBehaviorProfiles;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;

/**
 * Joue le tour d'un monstre d'un coup : il choisit dans son groupe de comportements celui qui convient à la
 * situation, puis le joue.
 */
public final class MonsterAi {

    private final BehaviorProfiles profiles;

    public MonsterAi() {
        this(new DefaultBehaviorProfiles());
    }

    public MonsterAi(BehaviorProfiles profiles) {
        this.profiles = Objects.requireNonNull(profiles, "profiles");
    }

    /** @return ses actions, dans l'ordre ; elles sont déjà appliquées au combat */
    public List<AiStep> play(Fight fight, FightGrid grid, long monsterId, RandomGenerator random) {
        return playTurn(fight, grid, monsterId, random).steps();
    }

    /** Le tour joué, avec le comportement choisi. */
    public Turn playTurn(Fight fight, FightGrid grid, long monsterId, RandomGenerator random) {
        AiTurn turn = new AiTurn(fight, grid, monsterId, random);
        if (turn.over()) {
            return new Turn(BehaviorKind.PASSIVE, List.of());
        }
        BehaviorKind chosen = profiles.profileOf(turn.self()).choose(turn);
        Behaviors.of(chosen).play(turn);
        return new Turn(chosen, turn.steps());
    }

    public record Turn(BehaviorKind behavior, List<AiStep> steps) {
        public Turn {
            Objects.requireNonNull(behavior, "behavior");
            steps = List.copyOf(steps);
        }
    }
}
