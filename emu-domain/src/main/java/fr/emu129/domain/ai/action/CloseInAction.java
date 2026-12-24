package fr.emu129.domain.ai.action;

import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.MovementMap;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellLevel;

/** Trop loin pour frapper ce tour-ci, même en marchant : il bondit vers un ennemi, ou l'attire à lui. */
public final class CloseInAction implements AiAction {

    @Override
    public boolean perform(AiTurn turn) {
        if (turn.inContact() || turn.enemies().isEmpty() || turn.canAttackThisTurn()) {
            return false;
        }
        for (SpellLevel spell : turn.spells(SpellRole.MOVE)) {
            if (!turn.alreadyCast(spell) && (leaps(spell) ? leap(turn, spell) : pull(turn, spell))) {
                return true;
            }
        }
        return false;
    }

    private static boolean leaps(SpellLevel spell) {
        return spell.effects().stream().anyMatch(effect -> SpellCasting.EffectKind.of(effect.effectId())
                .filter(SpellCasting.EffectKind.Teleport.class::isInstance).isPresent());
    }

    private static boolean leap(AiTurn turn, SpellLevel spell) {
        List<Fighter> enemies = turn.enemies();
        int self = turn.self().cellId();
        int current = distance(turn, self, enemies);
        OptionalInt landing = turn.grid().area(new AreaOfEffect('C', turn.reach(spell)), self, self).stream()
                .filter(cell -> distance(turn, cell, enemies) < current)
                .filter(cell -> turn.canCast(spell, cell) && !turn.fight().occupiedCells().contains(cell))
                .sorted(Comparator.comparingInt(cell -> distance(turn, cell, enemies)))
                .mapToInt(Integer::intValue).findFirst();
        return landing.isPresent() && turn.cast(spell, landing.getAsInt());
    }

    private static boolean pull(AiTurn turn, SpellLevel spell) {
        return turn.enemies().stream().anyMatch(enemy -> turn.cast(spell, enemy.cellId()));
    }

    private static int distance(AiTurn turn, int cell, List<Fighter> enemies) {
        return MovementMap.nearest(turn.grid(), cell, enemies).orElse(0);
    }
}
