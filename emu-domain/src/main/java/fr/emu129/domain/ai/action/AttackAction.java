package fr.emu129.domain.ai.action;

import java.util.List;
import java.util.Map;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.DamageForecast;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Frappe depuis là où il est, avec le sort et la cible qui rapportent le plus : les dommages attendus de tout ce
 * qu'il pourra lancer avec ses PA, plus encore sur un ennemi affaibli ou qu'il achève, moins ce que prendraient
 * ses alliés.
 */
public final class AttackAction implements AiAction {

    /** Achever un ennemi vaut autant que lui faire perdre cette part de sa vie maximale, en plus des dommages. */
    private static final double KILL_BONUS = 0.5;

    @Override
    public boolean perform(AiTurn turn) {
        Shot best = null;
        for (SpellLevel spell : turn.spells(SpellRole.ATTACK)) {
            for (int cell : turn.aims(spell)) {
                if (turn.canCast(spell, cell)) {
                    Shot shot = new Shot(spell, cell, value(turn, spell, cell) * casts(turn, spell));
                    if (shot.value() > 0 && (best == null || shot.value() > best.value())) {
                        best = shot;
                    }
                }
            }
        }
        return best != null && turn.cast(best.spell(), best.cell());
    }

    private static double value(AiTurn turn, SpellLevel spell, int cell) {
        Map<Long, Integer> losses = DamageForecast.of(turn.fight(), turn.grid(), turn.self(), spell, cell);
        double value = 0;
        for (Map.Entry<Long, Integer> loss : losses.entrySet()) {
            Fighter hit = turn.fight().fighter(loss.getKey()).orElseThrow();
            if (hit.team() == turn.self().team()) {
                value -= Math.min(loss.getValue(), hit.life());
            } else if (!turn.fight().isInvisible(hit.id())) {
                value += worth(hit, loss.getValue());
            }
        }
        return value;
    }

    private static double worth(Fighter enemy, int damage) {
        // Au moins 1 : un ennemi qui résiste à tout reste une cible, faute de mieux.
        double dealt = Math.max(1, Math.min(damage, enemy.life()));
        double left = (enemy.life() - dealt) / enemy.maxLife();
        double kill = damage >= enemy.life() ? enemy.maxLife() * KILL_BONUS : 0;
        return dealt * (2 - left) + kill;
    }

    /** Combien de fois il pourrait le lancer sur la même cible avec les PA qui restent. */
    private static int casts(AiTurn turn, SpellLevel spell) {
        SpellLevel.CastLimits limits = spell.limits();
        int casts = limits.cooldown() > 0 ? 1 : turn.actionPoints() / Math.max(1, spell.actionPoints());
        for (int limit : List.of(limits.perTurn(), limits.perTarget())) {
            casts = limit > 0 ? Math.min(casts, limit) : casts;
        }
        return Math.max(1, casts);
    }

    private record Shot(SpellLevel spell, int cell, double value) {
    }
}
