package fr.emu129.domain.ai.action;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.CastPositions;
import fr.emu129.domain.ai.core.MovementMap;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.Fighter;

/**
 * Se rapproche d'un but par le vrai chemin de la carte : il contourne un allié ou un obstacle au lieu de rester
 * derrière, et avance même quand le but est trop loin pour ce tour-ci. Déjà au contact d'un ennemi à attaquer, il ne
 * bouge pas (il faudrait d'abord échapper au tacle).
 */
public final class ApproachAction implements AiAction {

    /** Où il veut aller. */
    public enum Goal {
        /** Une case d'où frapper un ennemi tout de suite. */
        ATTACK_POSITION,
        /** Une case d'où soigner un allié blessé tout de suite. */
        HEAL_POSITION,
        /** Le contact d'un ennemi, pour frapper au corps à corps ou le bloquer. */
        CONTACT
    }

    private static final int UNREACHABLE = Integer.MAX_VALUE;

    private final Goal goal;
    private final int healBelowPercent;

    private ApproachAction(Goal goal, int healBelowPercent) {
        this.goal = goal;
        this.healBelowPercent = healBelowPercent;
    }

    public static ApproachAction toAttackPosition() {
        return new ApproachAction(Goal.ATTACK_POSITION, 0);
    }

    /** @param belowPercent un allié sous cette part de sa vie mérite un soin */
    public static ApproachAction toHealPosition(int belowPercent) {
        return new ApproachAction(Goal.HEAL_POSITION, belowPercent);
    }

    public static ApproachAction toContact() {
        return new ApproachAction(Goal.CONTACT, 0);
    }

    public Goal goal() {
        return goal;
    }

    @Override
    public boolean perform(AiTurn turn) {
        if (turn.movementPoints() <= 0 || turn.holdsPrey() || turn.enemies().isEmpty()) {
            return false;
        }
        MovementMap map = turn.movementMap();
        int self = turn.self().cellId();
        Set<Integer> goals = goals(turn);
        if (goals.contains(self)) {
            return false;
        }
        Optional<Integer> destination = goals.isEmpty() ? Optional.empty() : closestToGoals(turn, map, goals);
        if (destination.isEmpty() && goal == Goal.CONTACT) {
            destination = closestAsTheCrowFlies(turn, map);
        }
        if (destination.isEmpty() || destination.get() == self) {
            return false;
        }
        // Retenu par un ennemi qu'un challenge lui interdit d'attaquer, il doit d'abord lui échapper.
        return !turn.escapeContact() || turn.moveTo(map, destination.get());
    }

    private Set<Integer> goals(AiTurn turn) {
        return switch (goal) {
            case ATTACK_POSITION -> CastPositions.of(turn, turn.spells(SpellRole.ATTACK), turn.prey());
            case HEAL_POSITION -> CastPositions.of(turn, turn.spells(SpellRole.HEAL),
                    HealAction.hurtAllies(turn, healBelowPercent).stream()
                            .filter(ally -> ally.id() != turn.selfId()).toList());
            case CONTACT -> contactCells(turn);
        };
    }

    private static Set<Integer> contactCells(AiTurn turn) {
        Set<Integer> occupied = turn.fight().occupiedCells();
        int self = turn.self().cellId();
        Set<Integer> cells = new HashSet<>();
        for (Fighter enemy : turn.prey()) {
            for (int cell : MovementMap.neighbours(turn.grid(), enemy.cellId())) {
                if (cell == self || !occupied.contains(cell)) {
                    cells.add(cell);
                }
            }
        }
        return cells;
    }

    /** La case atteignable la plus proche d'un but en marchant ; à égalité, la moins chère en PM. */
    private static Optional<Integer> closestToGoals(AiTurn turn, MovementMap map, Set<Integer> goals) {
        Map<Integer, Integer> distances = MovementMap.walkingDistances(turn.grid(), goals,
                turn.fight().occupiedCells(), turn.self().cellId());
        return map.cells().stream()
                .filter(distances::containsKey)
                .min(Comparator.comparingInt((Integer cell) -> distances.get(cell)).thenComparingInt(map::cost));
    }

    /** Faute de chemin (ennemis encerclés), au plus près à vol d'oiseau, comme avant. */
    private static Optional<Integer> closestAsTheCrowFlies(AiTurn turn, MovementMap map) {
        List<Fighter> enemies = turn.prey();
        return map.cells().stream().min(Comparator.comparingInt((Integer cell) -> MovementMap.nearest(turn.grid(),
                cell, enemies).orElse(UNREACHABLE)).thenComparingInt(map::cost));
    }
}
