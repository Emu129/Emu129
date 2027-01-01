package fr.emu129.domain.ai.action;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.MovementMap;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.EffectKind;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Invoque au plus près d'un ennemi, tant qu'il a droit à une invocation de plus. Une invocation qui ne bouge pas (un
 * totem) ne se pose pas là où elle barrerait le chemin des siens vers un ennemi : ils s'enfermeraient pour de bon.
 */
public final class SummonAction implements AiAction {

    @Override
    public boolean perform(AiTurn turn) {
        Fighter self = turn.self();
        if (!turn.fight().canSummon(self.id())) {
            return false;
        }
        Set<Integer> occupied = turn.fight().occupiedCells();
        for (SpellLevel spell : turn.spells(SpellRole.SUMMON)) {
            List<Integer> cells = turn.grid().area(new AreaOfEffect('C', turn.reach(spell)), self.cellId(),
                    self.cellId()).stream().sorted(Comparator.comparingInt(cell -> MovementMap.nearest(turn.grid(),
                    cell, turn.enemies()).orElse(0))).toList();
            boolean still = staysStill(spell);
            for (int cell : cells) {
                if (!occupied.contains(cell) && !(still && wallsIn(turn, cell)) && turn.cast(spell, cell)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean staysStill(SpellLevel spell) {
        return spell.effects().stream().map(effect -> EffectKind.of(effect.effectId())).flatMap(Optional::stream)
                .anyMatch(kind -> kind instanceof EffectKind.Summon summon && !summon.playing());
    }

    /** Sur cette case, elle séparerait l'un des siens d'un ennemi qu'il peut rejoindre aujourd'hui. */
    private static boolean wallsIn(AiTurn turn, int cell) {
        Fight fight = turn.fight();
        List<Fighter> movingAllies = turn.allies().stream().filter(ally -> fight.playsTurns(ally.id())).toList();
        // Ceux qui ne bougent jamais barrent le passage pour de bon ; un allié au contact, souvent pour longtemps.
        Set<Integer> still = fight.fighters().stream()
                .filter(other -> other.alive() && !fight.playsTurns(other.id()))
                .map(Fighter::cellId).collect(Collectors.toSet());
        return movingAllies.stream().anyMatch(ally -> {
            Set<Integer> withAllies = new HashSet<>(still);
            movingAllies.stream().filter(other -> other.id() != ally.id())
                    .forEach(other -> withAllies.add(other.cellId()));
            return cutsOff(turn, ally, still, cell) || cutsOff(turn, ally, withAllies, cell);
        });
    }

    private static boolean cutsOff(AiTurn turn, Fighter ally, Set<Integer> walls, int cell) {
        Set<Integer> before = reachable(turn, ally, walls);
        Set<Integer> oneMore = new HashSet<>(walls);
        oneMore.add(cell);
        Set<Integer> after = reachable(turn, ally, oneMore);
        return turn.enemies().stream().map(Fighter::cellId)
                .anyMatch(enemy -> before.contains(enemy) && !after.contains(enemy));
    }

    private static Set<Integer> reachable(AiTurn turn, Fighter from, Set<Integer> walls) {
        return MovementMap.walkingDistances(turn.grid(), List.of(from.cellId()), walls, from.cellId()).keySet();
    }
}
