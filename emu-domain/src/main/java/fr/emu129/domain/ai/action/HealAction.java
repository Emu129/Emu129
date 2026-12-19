package fr.emu129.domain.ai.action;

import java.util.Comparator;
import java.util.List;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.spell.SpellLevel;

/** Soigne l'allié le plus entamé (lui compris) passé sous un seuil de sa vie, depuis là où il est. */
public final class HealAction implements AiAction {

    private final int belowPercent;

    /** @param belowPercent un allié sous cette part de sa vie mérite un soin */
    public HealAction(int belowPercent) {
        this.belowPercent = belowPercent;
    }

    static List<Fighter> hurtAllies(AiTurn turn, int belowPercent) {
        return turn.allies().stream().filter(ally -> AiTurn.lifePercent(ally) < belowPercent)
                .sorted(Comparator.comparingInt(AiTurn::lifePercent).thenComparingLong(Fighter::id)).toList();
    }

    @Override
    public boolean perform(AiTurn turn) {
        List<Fighter> hurt = hurtAllies(turn, belowPercent);
        for (SpellLevel spell : turn.spells(SpellRole.HEAL)) {
            for (Fighter ally : hurt) {
                if (turn.cast(spell, ally.cellId())) {
                    return true;
                }
            }
        }
        return false;
    }
}
