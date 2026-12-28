package fr.emu129.domain.ai.selection;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.SpellRole;

/** Les situations dont dépend le choix d'un comportement. */
public final class Conditions {

    private Conditions() {
    }

    public static Condition always() {
        return turn -> true;
    }

    /** Sa vie est sous cette part de son maximum. */
    public static Condition lifeBelow(int percent) {
        return turn -> AiTurn.lifePercent(turn.self()) < percent;
    }

    /** Un allié (lui compris) est sous cette part de sa vie. */
    public static Condition allyLifeBelow(int percent) {
        return turn -> turn.allies().stream().anyMatch(ally -> AiTurn.lifePercent(ally) < percent);
    }

    /** Il a au moins un sort de ce rôle. */
    public static Condition hasSpell(SpellRole role) {
        return turn -> !turn.spells(role).isEmpty();
    }

    /** Il peut frapper un ennemi ce tour-ci, d'où il est ou en marchant. */
    public static Condition canAttack() {
        return AiTurn::canAttackThisTurn;
    }

    /** Un ennemi est à son contact. */
    public static Condition inContact() {
        return AiTurn::inContact;
    }
}
