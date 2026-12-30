package fr.emu129.temporis.parchomancy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import fr.emu129.domain.fight.Buff;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.Mark;
import fr.emu129.domain.fight.MonsterScript;
import fr.emu129.domain.fight.SpellCasting.Event;
import fr.emu129.domain.fight.Statistic;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Symmetron, l'épreuve de l'étage 7 (règles relevées dans la vidéo, EMU129-387). Rien ne le blesse. À la fin de chaque tour, il
 * envoie le joueur au point opposé par rapport à lui : cette cellule doit être verte. La première erreur est pardonnée, les
 * suivantes tuent. Une dalle verte s'ajoute à chaque tour, et ses barrières, en croix puis en diagonale, barrent le passage.
 * Dix tours, et il cède.
 */
final class Symmetron implements MonsterScript {

    static final int MONSTER = 20476;
    private static final int GRADE = 1;
    private static final int ROUNDS = 10;
    private static final int STEPS = 10;
    /** Les tours de la croix ; ensuite, une diagonale qui change de sens. */
    private static final int CROSS_ROUNDS = 3;
    /** Rang du vert dans la palette de zones du client (ZONE_COLOR), qui n'attend pas une couleur. */
    private static final int GREEN = 5;
    private static final int GIVES_MOVEMENT = 128;
    private static final int TAKES_ACTION = 168;
    private static final int STATE = 950;
    private static final SpellLevel HARMLESS = new SpellLevel(0, 1, 0, 0,
            new SpellLevel.CastRange(0, 0, false, false, false, false), 0, 0, false, SpellLevel.CastLimits.NONE, List.of(),
            List.of(), Set.of(), Set.of());

    /** Une barrière et la direction qu'elle suit, en pas sur la grille du combat. */
    enum Barrier {
        ACROSS(20477, 1, -1), UPRIGHT(20478, 1, 1), FALLING(20479, 1, 0), RISING(20480, 0, 1);

        private final int monster;
        private final int x;
        private final int y;

        Barrier(int monster, int x, int y) {
            this.monster = monster;
            this.x = x;
            this.y = y;
        }

        static List<Barrier> at(int round) {
            return round <= CROSS_ROUNDS ? List.of(ACROSS, UPRIGHT) : List.of(round % 2 == 0 ? FALLING : RISING);
        }
    }

    @Override
    public List<Event> play(Fight fight, FightGrid grid, long monsterId, RandomGenerator random) {
        Fighter self = fight.fighter(monsterId).orElseThrow();
        List<Event> events = new ArrayList<>();
        int round = fight.round();
        if (round == 1) {
            players(fight, self).forEach(player -> calm(fight, self, player, events));
        } else {
            players(fight, self).forEach(player -> mirror(fight, grid, self, player, round - 1, events));
            if (round > ROUNDS || players(fight, self).isEmpty()) {
                dismiss(fight, self, events);
                if (round > ROUNDS && !players(fight, self).isEmpty()) {
                    fight.kill(self.id());
                    events.add(new Event.Died(self.id()));
                }
                return events;
            }
        }
        if (round == 1 || !Barrier.at(round).equals(Barrier.at(round - 1))) {
            dismiss(fight, self, events);
            raise(fight, grid, self, Barrier.at(round), events);
        }
        players(fight, self).forEach(player -> light(fight, grid, self, player, random).ifPresent(cell -> {
            Mark green = new Mark(self.id(), self.team(), cell, Set.of(cell), 0, GREEN, HARMLESS, false, ROUNDS + 1);
            fight.addMark(green);
            events.add(new Event.MarkPlaced(green));
        }));
        return events;
    }

    private static List<Fighter> players(Fight fight, Fighter self) {
        return fight.fighters().stream().filter(fighter -> fighter.team() != self.team() && fighter.alive()).toList();
    }

    /** Le joueur ne se bat plus, il marche : aucun PA, dix PM, et rien ne le retient au passage. */
    private static void calm(Fight fight, Fighter self, Fighter player, List<Event> events) {
        give(fight, self, player, TAKES_ACTION, player.actionPoints(),
                new Buff.Effect.Modifier(Statistic.ACTION_POINTS, -player.actionPoints()), events);
        give(fight, self, player, GIVES_MOVEMENT, STEPS - player.movementPoints(),
                new Buff.Effect.Modifier(Statistic.MOVEMENT_POINTS, STEPS - player.movementPoints()), events);
        give(fight, self, player, STATE, 0, new Buff.Effect.Untackleable(), events);
    }

    private static void give(Fight fight, Fighter self, Fighter player, int effectId, int amount, Buff.Effect effect,
                             List<Event> events) {
        Buff buff = new Buff(self.id(), 0, new SpellEffect(effectId, amount, 0, 0, Buff.FOREVER, 0, "",
                AreaOfEffect.SINGLE_CELL), Buff.FOREVER, effect);
        fight.addBuff(player.id(), buff);
        if (effectId != STATE) {
            events.add(new Event.BuffAdded(player.id(), buff));
        }
    }

    private static void mirror(Fight fight, FightGrid grid, Fighter self, Fighter player, int round, List<Event> events) {
        int opposite = opposite(self, player.cellId());
        boolean green = !fight.glyphsAt(opposite).isEmpty();
        if (isFree(fight, grid, opposite)) {
            fight.relocate(player.id(), opposite);
            events.add(new Event.Teleported(player.id(), opposite));
        }
        if (!green && round > 1) {
            fight.kill(player.id());
            events.add(new Event.Died(player.id()));
        }
    }

    private static void dismiss(Fight fight, Fighter self, List<Event> events) {
        fight.dropSummonsOf(self.id()).forEach(barrier -> events.add(new Event.Withdrawn(barrier)));
    }

    /** Dresse ces barrières de part et d'autre de lui, sauf là où se tient quelqu'un. */
    private static void raise(Fight fight, FightGrid grid, Fighter self, List<Barrier> barriers, List<Event> events) {
        for (Barrier barrier : barriers) {
            for (int cell : line(grid, self.cellId(), barrier)) {
                if (isFree(fight, grid, cell)) {
                    fight.catalog().summon(barrier.monster, GRADE, fight.nextSummonId(), self.team(), cell).ifPresent(post -> {
                        fight.addSummon(post, self.id(), false);
                        events.add(new Event.Summoned(self.id(), post, standing(fight)));
                    });
                }
            }
        }
    }

    /** L'ordre de jeu, sans les barrières déjà tombées. */
    private static List<Long> standing(Fight fight) {
        return fight.order().stream().filter(id -> fight.fighter(id).filter(Fighter::alive).isPresent()).toList();
    }

    static List<Integer> line(FightGrid grid, int center, Barrier barrier) {
        return Stream.of(1, -1).flatMap(side -> IntStream.iterate(1, step -> step + 1)
                .mapToObj(step -> grid.cellAt(grid.x(center) + side * step * barrier.x,
                        grid.y(center) + side * step * barrier.y))
                .takeWhile(Optional::isPresent).map(Optional::get)).filter(grid::walkable).toList();
    }

    /**
     * La dalle verte de ce tour : son opposée est à portée du joueur, barrières comprises. La première est l'opposée de la
     * cellule où il se tient.
     */
    private static Optional<Integer> light(Fight fight, FightGrid grid, Fighter self, Fighter player,
                                           RandomGenerator random) {
        if (fight.round() == 1 && isFree(fight, grid, opposite(self, player.cellId()))) {
            return Optional.of(opposite(self, player.cellId()));
        }
        List<Integer> goals = within(grid, player.cellId(), cell -> isFree(fight, grid, cell)).stream()
                .filter(cell -> isFree(fight, grid, opposite(self, cell)) && !behindBars(grid, self.cellId(), cell))
                .filter(cell -> fight.glyphsAt(opposite(self, cell)).isEmpty()).sorted().toList();
        return goals.isEmpty() ? Optional.empty()
                : Optional.of(opposite(self, goals.get(random.nextInt(goals.size()))));
    }

    /** Le dessin de la barrière horizontale cache la rangée qui la borde : on ne pourrait ni la voir ni la cliquer. */
    static boolean behindBars(FightGrid grid, int center, int cell) {
        return Math.abs(grid.x(cell) + grid.y(cell) - grid.x(center) - grid.y(center)) == 1;
    }

    /** Les cellules qu'il peut atteindre avec tous ses PM. */
    static Collection<Integer> within(FightGrid grid, int start, IntPredicate free) {
        Map<Integer, Integer> steps = new HashMap<>(Map.of(start, 0));
        Deque<Integer> next = new ArrayDeque<>(List.of(start));
        while (!next.isEmpty()) {
            int cell = next.poll();
            if (steps.get(cell) == STEPS) {
                continue;
            }
            Stream.of(grid.cellAt(grid.x(cell) + 1, grid.y(cell)), grid.cellAt(grid.x(cell) - 1, grid.y(cell)),
                    grid.cellAt(grid.x(cell), grid.y(cell) + 1), grid.cellAt(grid.x(cell), grid.y(cell) - 1))
                    .flatMap(Optional::stream).filter(beside -> !steps.containsKey(beside) && free.test(beside))
                    .forEach(beside -> {
                        steps.put(beside, steps.get(cell) + 1);
                        next.add(beside);
                    });
        }
        steps.remove(start);
        return steps.keySet();
    }

    /** Les numéros de cellules avancent d'autant à chaque pas dans une direction : l'opposée se calcule sans la grille. */
    private static int opposite(Fighter self, int cell) {
        return 2 * self.cellId() - cell;
    }

    private static boolean isFree(Fight fight, FightGrid grid, int cell) {
        return cell > 0 && grid.walkable(cell) && fight.fighterAt(cell).isEmpty();
    }
}
