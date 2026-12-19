package fr.emu129.domain.ai.behavior;

import java.util.List;

import fr.emu129.domain.ai.action.ApproachAction;
import fr.emu129.domain.ai.action.AttackAction;
import fr.emu129.domain.ai.action.BoostAllyAction;
import fr.emu129.domain.ai.action.FleeAction;
import fr.emu129.domain.ai.action.HealAction;
import fr.emu129.domain.ai.action.SummonAction;

/** Les comportements tout faits, combinaisons d'actions. */
public final class Behaviors {

    /** Un allié sous cette part de sa vie mérite un soin. */
    public static final int HEAL_BELOW_PERCENT = 50;

    private Behaviors() {
    }

    public static Behavior of(BehaviorKind kind) {
        return switch (kind) {
            case MELEE -> new Behavior(kind, List.of(new SummonAction(), new AttackAction(),
                    ApproachAction.toAttackPosition(), ApproachAction.toContact()));
            case RANGED -> new Behavior(kind, List.of(new SummonAction(), new AttackAction(),
                    ApproachAction.toAttackPosition()));
            case SUPPORT -> new Behavior(kind, List.of(new HealAction(HEAL_BELOW_PERCENT),
                    ApproachAction.toHealPosition(HEAL_BELOW_PERCENT), new BoostAllyAction(), new SummonAction(),
                    new AttackAction(), ApproachAction.toAttackPosition()));
            case COWARD -> new Behavior(kind, List.of(new HealAction(HEAL_BELOW_PERCENT), new AttackAction(),
                    new FleeAction()));
            case PASSIVE -> new Behavior(kind, List.of());
        };
    }
}
