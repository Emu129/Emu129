package fr.emu129.domain.ai;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

import fr.emu129.domain.ai.action.SettleAction;
import fr.emu129.domain.ai.behavior.Behavior;
import fr.emu129.domain.ai.behavior.BehaviorKind;
import fr.emu129.domain.ai.behavior.Behaviors;
import fr.emu129.domain.ai.core.AiStep;
import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.selection.BehaviorProfiles;
import fr.emu129.domain.ai.selection.DefaultBehaviorProfiles;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.challenge.ChallengeDiscipline;

/**
 * Joue le tour d'un monstre d'un coup : il choisit dans son groupe de comportements celui qui convient à la
 * situation, puis le joue.
 */
public final class MonsterAi {

    private static final SettleAction SETTLE = new SettleAction();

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
        return playTurn(fight, grid, monsterId, random, ChallengeDiscipline.NONE);
    }

    /**
     * Le tour d'un combattant qui respecte les challenges du combat.
     *
     * @param discipline ce qu'il s'interdit ce tour-ci
     */
    public Turn playTurn(Fight fight, FightGrid grid, long monsterId, RandomGenerator random,
                         ChallengeDiscipline discipline) {
        AiTurn turn = new AiTurn(fight, grid, monsterId, random, discipline);
        if (turn.over()) {
            return new Turn(BehaviorKind.PASSIVE, List.of());
        }
        BehaviorKind chosen = profiles.profileOf(turn.self()).choose(turn);
        Behaviors.of(chosen).play(turn);
        for (int moves = 0; moves < Behavior.MAX_ACTIONS && SETTLE.perform(turn); moves++) {
            // Il se place, en plusieurs fois s'il le faut
        }
        return new Turn(chosen, turn.steps());
    }

    public record Turn(BehaviorKind behavior, List<AiStep> steps) {
        public Turn {
            Objects.requireNonNull(behavior, "behavior");
            steps = List.copyOf(steps);
        }
    }
}
