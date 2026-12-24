package fr.emu129.domain.ai.action;

import java.util.List;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.DamageForecast;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Affaiblit un ennemi qui ne l'est pas déjà : retrait de PA ou de PM, malus, poison, désenvoûtement. Chaque sort
 * part une fois par tour au plus, et seulement s'il reste de quoi frapper ensuite.
 */
public final class HinderAction implements AiAction {

    private static final int DISPEL_EFFECT = 132;

    @Override
    public boolean perform(AiTurn turn) {
        for (SpellLevel spell : turn.spells(SpellRole.HINDER)) {
            if (turn.alreadyCast(spell) || !turn.sparesAttack(spell)) {
                continue;
            }
            for (int cell : turn.aims(spell)) {
                if (turn.canCast(spell, cell) && helps(turn, spell, cell) && turn.cast(spell, cell)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Il gêne plus d'ennemis que d'alliés, sans compter ceux qui en souffrent déjà. */
    private static boolean helps(AiTurn turn, SpellLevel spell, int cell) {
        List<Fighter> reached = DamageForecast.reached(turn.fight(), turn.grid(), turn.self(), spell, cell);
        boolean onlyDispels = spell.effects().stream().allMatch(effect -> effect.effectId() == DISPEL_EFFECT
                || SpellCasting.EffectKind.of(effect.effectId()).isEmpty());
        long enemies = reached.stream().filter(target -> target.team() != turn.self().team())
                .filter(target -> !turn.fight().isInvisible(target.id()))
                .filter(target -> onlyDispels ? carriesBonus(turn, target) : !turn.carries(target, spell)).count();
        long allies = reached.stream().filter(target -> target.team() == turn.self().team()).count();
        return enemies > allies;
    }

    /** Un effet posé par son propre camp : ce qu'un désenvoûtement lui ferait perdre. */
    private static boolean carriesBonus(AiTurn turn, Fighter target) {
        return turn.fight().buffs(target.id()).stream()
                .filter(buff -> !Fight.isRidingState(buff))
                .anyMatch(buff -> turn.fight().fighter(buff.casterId())
                        .filter(caster -> caster.team() == target.team()).isPresent());
    }
}
