package fr.emu129.domain.ai.action;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.CastPositions;
import fr.emu129.domain.ai.core.MovementMap;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Dévore au hasard l'un de ceux qu'il peut atteindre ce tour-ci avec un sort qui tue sur le coup : ses ennemis
 * seulement, ou n'importe qui, boss et invocateur compris. Au contact d'un ennemi, il ne cherche pas à
 * s'échapper : il choisit autour de lui.
 */
public final class DevourAction implements AiAction {

    private final boolean sparesAllies;

    private DevourAction(boolean sparesAllies) {
        this.sparesAllies = sparesAllies;
    }

    public static DevourAction anyone() {
        return new DevourAction(false);
    }

    public static DevourAction enemies() {
        return new DevourAction(true);
    }

    @Override
    public boolean perform(AiTurn turn) {
        MovementMap map = turn.movementMap();
        Set<Integer> reachable = turn.inContact() ? Set.of(turn.self().cellId()) : map.cells();
        List<Bite> bites = new ArrayList<>();
        for (Fighter prey : preys(turn)) {
            bite(turn, map, reachable, prey).ifPresent(bites::add);
        }
        if (bites.isEmpty()) {
            return false;
        }
        Bite chosen = turn.pick(bites);
        boolean moved = turn.moveTo(map, chosen.from());
        // Un piège a pu l'arrêter en route : le sort est alors refusé et il choisit à nouveau de là où il est
        return turn.cast(chosen.spell(), chosen.prey().cellId()) || moved;
    }

    private List<Fighter> preys(AiTurn turn) {
        if (sparesAllies) {
            return turn.enemies();
        }
        return Stream.concat(turn.enemies().stream(),
                turn.allies().stream().filter(ally -> ally.id() != turn.selfId())).toList();
    }

    /** Le sort et la case la moins chère en PM pour dévorer cette proie. */
    private static Optional<Bite> bite(AiTurn turn, MovementMap map, Set<Integer> reachable, Fighter prey) {
        for (SpellLevel spell : turn.self().spells().values()) {
            if (spell.effects().stream().noneMatch(SpellRole::kills)) {
                continue;
            }
            Optional<Integer> from = CastPositions.of(turn, List.of(spell), List.of(prey)).stream()
                    .filter(reachable::contains)
                    .min(Comparator.comparingInt((Integer cell) -> map.cost(cell)).thenComparingInt(cell -> cell));
            if (from.isPresent()) {
                return Optional.of(new Bite(spell, prey, from.get()));
            }
        }
        return Optional.empty();
    }

    private record Bite(SpellLevel spell, Fighter prey, int from) {
    }
}
