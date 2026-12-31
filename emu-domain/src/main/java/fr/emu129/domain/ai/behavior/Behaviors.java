package fr.emu129.domain.ai.behavior;

import java.util.List;

import fr.emu129.domain.ai.action.ApproachAction;
import fr.emu129.domain.ai.action.AttackAction;
import fr.emu129.domain.ai.action.BoostAction;
import fr.emu129.domain.ai.action.CloseInAction;
import fr.emu129.domain.ai.action.CountdownAction;
import fr.emu129.domain.ai.action.DevourAction;
import fr.emu129.domain.ai.action.FleeAction;
import fr.emu129.domain.ai.action.HealAction;
import fr.emu129.domain.ai.action.HinderAction;
import fr.emu129.domain.ai.action.KeepDistanceAction;
import fr.emu129.domain.ai.action.SummonAction;
import fr.emu129.domain.ai.core.AiTurn;

/** Les comportements tout faits, combinaisons d'actions. */
public final class Behaviors {

    /** Un allié sous cette part de sa vie mérite un soin. */
    public static final int HEAL_BELOW_PERCENT = 50;

    /** Celui dont c'est le rôle n'attend pas que ce soit grave. */
    public static final int CARE_BELOW_PERCENT = 80;

    private Behaviors() {
    }

    public static Behavior of(BehaviorKind kind) {
        return switch (kind) {
            case MELEE -> new Behavior(kind, List.of(new SummonAction(), new BoostAction(), new HinderAction(),
                    new AttackAction(), new CloseInAction(), ApproachAction.toAttackPosition(),
                    ApproachAction.toContact()));
            case RANGED -> new Behavior(kind, List.of(new SummonAction(), new BoostAction(), new HinderAction(),
                    new AttackAction(), ApproachAction.toAttackPosition(), new KeepDistanceAction()));
            case SUPPORT -> new Behavior(kind, List.of(new HealAction(HEAL_BELOW_PERCENT),
                    ApproachAction.toHealPosition(HEAL_BELOW_PERCENT), new BoostAction(), new SummonAction(),
                    new HinderAction(), new AttackAction(), ApproachAction.toAttackPosition()));
            case HEALER -> new Behavior(kind, List.of(new HealAction(CARE_BELOW_PERCENT),
                    ApproachAction.toHealPosition(CARE_BELOW_PERCENT), new BoostAction(), new HinderAction(),
                    new AttackAction(), new SummonAction(), ApproachAction.toAttackPosition().unless(AiTurn::hasAttacked),
                    new KeepDistanceAction()));
            case GUARDIAN -> new Behavior(kind, List.of(new BoostAction(), new CloseInAction(),
                    ApproachAction.toContact(), new AttackAction(), new HinderAction(), new SummonAction()));
            case SUMMONER -> new Behavior(kind, List.of(new SummonAction(), new BoostAction(),
                    new KeepDistanceAction()));
            case HIT_AND_RUN -> new Behavior(kind, List.of(new HealAction(HEAL_BELOW_PERCENT), new SummonAction(),
                    new BoostAction(), new HinderAction(), new AttackAction(),
                    new CloseInAction().unless(AiTurn::hasAttacked),
                    ApproachAction.toAttackPosition().unless(AiTurn::hasAttacked),
                    new FleeAction().when(turn -> turn.hasAttacked() || turn.inContact())));
            case COWARD -> new Behavior(kind, List.of(new HealAction(HEAL_BELOW_PERCENT), new AttackAction(),
                    new FleeAction()));
            case TIME_BOMB -> new Behavior(kind, List.of(new CountdownAction()));
            case DEVOURER -> new Behavior(kind, List.of(DevourAction.anyone(), ApproachAction.toContact()));
            case PREDATOR -> new Behavior(kind, List.of(DevourAction.enemies(), new CloseInAction(),
                    ApproachAction.toContact()));
            case PASSIVE -> new Behavior(kind, List.of());
        };
    }
}
