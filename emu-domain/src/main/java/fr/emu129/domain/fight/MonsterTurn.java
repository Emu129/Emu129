package fr.emu129.domain.fight;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.random.RandomGenerator;

import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;

/**
 * Le tour d'un monstre, joué d'un coup : il soigne un allié bien entamé s'il le peut, frappe l'ennemi le plus
 * proche avec ses sorts les plus chers d'abord, et s'en rapproche avec ses PM quand il ne peut plus rien
 * lancer, avant de réessayer.
 */
public final class MonsterTurn {

    /** Un allié sous cette part de sa vie mérite un soin. */
    private static final int HEAL_BELOW_PERCENT = 50;
    private static final int PERCENT = 100;
    private static final int SUMMON_EFFECT = 181;
    /** Garde-fou : jamais plus d'actions que cela dans un tour. */
    private static final int MAX_ACTIONS = 12;
    private static final List<Orientation> COMBAT_DIRECTIONS = List.of(Orientation.SOUTH_EAST,
            Orientation.SOUTH_WEST, Orientation.NORTH_WEST, Orientation.NORTH_EAST);

    private MonsterTurn() {
    }

    /** @return ses actions, dans l'ordre ; elles sont déjà appliquées au combat */
    public static List<Action> play(Fight fight, FightGrid grid, long monsterId, RandomGenerator random) {
        Objects.requireNonNull(fight, "fight");
        Objects.requireNonNull(grid, "grid");
        List<Action> actions = new ArrayList<>();
        boolean movedSinceLastTry = true;
        while (actions.size() < MAX_ACTIONS && fight.isTurnOf(monsterId) && fight.winner().isEmpty()) {
            Optional<Action.Cast> cast = tryCast(fight, grid, monsterId, random);
            if (cast.isPresent()) {
                actions.add(cast.get());
                if (cast.get().outcome().endsTurn()) {
                    break;
                }
                continue;
            }
            if (!movedSinceLastTry) {
                break;
            }
            Optional<Action.Move> move = approach(fight, grid, monsterId);
            move.ifPresent(actions::add);
            if (move.isPresent()) {
                SpellCasting.enterCell(fight, grid, monsterId, random)
                        .ifPresent(triggered -> actions.add(new Action.Trap(triggered)));
            }
            movedSinceLastTry = move.isPresent();
            if (move.isEmpty()) {
                break;
            }
        }
        return actions;
    }

    private static Optional<Action.Cast> tryCast(Fight fight, FightGrid grid, long monsterId,
                                                 RandomGenerator random) {
        Fighter monster = fight.fighter(monsterId).orElseThrow();
        List<SpellLevel> spells = monster.spells().values().stream()
                .sorted(Comparator.comparingInt(SpellLevel::actionPoints).reversed()
                        .thenComparingInt(SpellLevel::spellId))
                .toList();
        List<Fighter> hurtAllies = fight.fighters().stream()
                .filter(ally -> ally.alive() && ally.team() == monster.team()
                        && ally.life() * PERCENT < ally.maxLife() * HEAL_BELOW_PERCENT)
                .toList();
        List<Fighter> enemies = fight.fighters().stream()
                .filter(enemy -> enemy.alive() && enemy.team() != monster.team() && !fight.isInvisible(enemy.id()))
                .sorted(Comparator.comparingInt(enemy -> grid.distance(monster.cellId(), enemy.cellId())))
                .toList();
        for (SpellLevel spell : spells) {
            List<Fighter> targets = heals(spell) ? hurtAllies : hurts(spell) ? enemies : List.of();
            if (summons(spell) && fight.canSummon(monsterId)) {
                Optional<Action.Cast> summoned = summonNear(fight, grid, monster, spell, random);
                if (summoned.isPresent()) {
                    return summoned;
                }
            }
            for (Fighter target : targets) {
                if (fight.castRefusal(monsterId, spell.spellId(), target.cellId(), grid).isEmpty()) {
                    SpellCasting.Outcome outcome = SpellCasting.cast(fight, grid, monsterId, spell.spellId(),
                            target.cellId(), random);
                    if (outcome instanceof SpellCasting.Outcome.Cast done) {
                        return Optional.of(new Action.Cast(spell.spellId(), done));
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static boolean summons(SpellLevel spell) {
        return spell.effects().stream().anyMatch(effect -> effect.effectId() == SUMMON_EFFECT);
    }

    /** Invoque sur une case libre à côté de lui. */
    private static Optional<Action.Cast> summonNear(Fight fight, FightGrid grid, Fighter monster, SpellLevel spell,
                                                    RandomGenerator random) {
        Set<Integer> occupied = fight.occupiedCells();
        for (int cell : grid.area(new AreaOfEffect('C', 1), monster.cellId(), monster.cellId())) {
            if (!occupied.contains(cell)
                    && fight.castRefusal(monster.id(), spell.spellId(), cell, grid).isEmpty()
                    && SpellCasting.cast(fight, grid, monster.id(), spell.spellId(), cell, random)
                    instanceof SpellCasting.Outcome.Cast done) {
                return Optional.of(new Action.Cast(spell.spellId(), done));
            }
        }
        return Optional.empty();
    }

    private static boolean hurts(SpellLevel spell) {
        return spell.effects().stream().anyMatch(effect -> effect.duration() == 0
                && SpellCasting.EffectKind.of(effect.effectId()).filter(SpellCasting.EffectKind::hurts).isPresent());
    }

    private static boolean heals(SpellLevel spell) {
        return !hurts(spell) && spell.effects().stream().map(SpellEffect::effectId)
                .anyMatch(id -> SpellCasting.EffectKind.of(id)
                        .filter(kind -> kind instanceof SpellCasting.EffectKind.Heal
                                || kind instanceof SpellCasting.EffectKind.FixedHeal).isPresent());
    }

    /** Vers la cellule libre atteignable la plus proche d'un ennemi ; rien s'il est déjà au plus près. */
    private static Optional<Action.Move> approach(Fight fight, FightGrid grid, long monsterId) {
        Fighter monster = fight.fighter(monsterId).orElseThrow();
        int movementPoints = fight.remainingMovementPoints();
        List<Fighter> enemies = fight.fighters().stream()
                .filter(enemy -> enemy.alive() && enemy.team() != monster.team() && !fight.isInvisible(enemy.id()))
                .toList();
        if (movementPoints <= 0 || enemies.isEmpty() || touchesEnemy(grid, monster.cellId(), enemies)) {
            return Optional.empty();
        }
        Set<Integer> occupied = fight.occupiedCells();
        Map<Integer, Integer> cameFrom = new HashMap<>();
        Map<Integer, Integer> steps = new HashMap<>();
        Deque<Integer> queue = new ArrayDeque<>();
        steps.put(monster.cellId(), 0);
        queue.add(monster.cellId());
        int best = monster.cellId();
        while (!queue.isEmpty()) {
            int cell = queue.poll();
            if (closer(grid, enemies, cell, best, steps)) {
                best = cell;
            }
            if (steps.get(cell) == movementPoints || cell != monster.cellId() && touchesEnemy(grid, cell, enemies)) {
                continue;
            }
            for (int next : neighbours(grid, cell)) {
                if (!steps.containsKey(next) && !occupied.contains(next)) {
                    steps.put(next, steps.get(cell) + 1);
                    cameFrom.put(next, cell);
                    queue.add(next);
                }
            }
        }
        if (best == monster.cellId()) {
            return Optional.empty();
        }
        List<Integer> cells = new ArrayList<>();
        for (int cell = best; cell != monster.cellId(); cell = cameFrom.get(cell)) {
            cells.addFirst(cell);
        }
        MovementPath path = fight.stopAtTrap(toPath(grid, monster.cellId(), cells), grid.layout());
        OptionalInt cost = fight.move(monsterId, path, grid.layout());
        if (cost.isEmpty()) {
            return Optional.empty();
        }
        fight.finishMove(monsterId);
        return Optional.of(new Action.Move(path, cost.getAsInt()));
    }

    private static boolean closer(FightGrid grid, List<Fighter> enemies, int cell, int best,
                                  Map<Integer, Integer> steps) {
        int distance = nearest(grid, enemies, cell);
        int bestDistance = nearest(grid, enemies, best);
        return distance < bestDistance || distance == bestDistance && steps.get(cell) < steps.get(best);
    }

    private static int nearest(FightGrid grid, List<Fighter> enemies, int cell) {
        return enemies.stream().mapToInt(enemy -> grid.distance(cell, enemy.cellId())).min().orElse(0);
    }

    private static boolean touchesEnemy(FightGrid grid, int cell, List<Fighter> enemies) {
        return enemies.stream().anyMatch(enemy -> grid.adjacent(cell, enemy.cellId()));
    }

    private static List<Integer> neighbours(FightGrid grid, int cell) {
        int x = grid.x(cell);
        int y = grid.y(cell);
        List<Integer> found = new ArrayList<>();
        for (int[] offset : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            grid.cellAt(x + offset[0], y + offset[1]).filter(grid::walkable).ifPresent(found::add);
        }
        return found;
    }

    /** Un segment par changement de direction. */
    private static MovementPath toPath(FightGrid grid, int start, List<Integer> cells) {
        List<PathStep> steps = new ArrayList<>();
        int previous = start;
        for (int cell : cells) {
            int from = previous;
            Orientation direction = COMBAT_DIRECTIONS.stream()
                    .filter(candidate -> candidate.neighbourOf(from, grid.layout().width()) == cell)
                    .findFirst().orElseThrow();
            if (!steps.isEmpty() && steps.getLast().direction() == direction) {
                steps.set(steps.size() - 1, new PathStep(direction, cell));
            } else {
                steps.add(new PathStep(direction, cell));
            }
            previous = cell;
        }
        return new MovementPath(start, steps);
    }

    /** Ce que le monstre a fait. */
    public sealed interface Action {

        record Move(MovementPath path, int cost) implements Action {
            public Move {
                Objects.requireNonNull(path, "path");
            }
        }

        record Cast(int spellId, SpellCasting.Outcome.Cast outcome) implements Action {
            public Cast {
                Objects.requireNonNull(outcome, "outcome");
            }
        }

        /** Il est entré dans un piège en se déplaçant. */
        record Trap(SpellCasting.TrapTriggered triggered) implements Action {
            public Trap {
                Objects.requireNonNull(triggered, "triggered");
            }
        }
    }
}
