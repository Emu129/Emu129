package fr.emu129.domain.fight;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import fr.emu129.domain.fight.SpellCasting.Event;

/** Les effets qui déplacent des combattants : poussées, attirances, téléportations, échanges, porter et jeter. */
final class Displacements {

    private static final int PERCENT = 100;

    private final Fight fight;
    private final FightGrid grid;
    private final RandomGenerator random;
    private final List<Event> events;
    private final LifeChanges life;

    Displacements(EffectScene scene, LifeChanges life) {
        this.fight = scene.fight();
        this.grid = scene.grid();
        this.random = scene.random();
        this.events = scene.events();
        this.life = Objects.requireNonNull(life, "life");
    }

    /** Le lanceur saute sur la case visée, si elle est libre. */
    void teleport(Fighter caster, int targetCell) {
        if (grid.walkable(targetCell) && fight.fighterAt(targetCell).isEmpty()) {
            fight.relocate(caster.id(), targetCell);
            events.add(new Event.Teleported(caster.id(), targetCell));
        }
    }

    /** Le lanceur soulève la cible, si rien ne la retient. */
    void carry(Fighter caster, Fighter target) {
        if (target.id() != caster.id() && !fight.isRooted(target.id()) && fight.carry(caster.id(), target.id())) {
            events.add(new Event.Carried(caster.id(), target.id()));
        }
    }

    /**
     * Poussée : la cible recule de {@code cells} cases, en s'éloignant du lanceur si elle est sur la case visée,
     * du centre de la zone sinon. Arrêtée par un obstacle ou un combattant, elle perd de la vie pour chaque case
     * qui lui restait à faire.
     */
    void push(Fighter caster, Fighter target, int targetCell, int cells) {
        int origin = target.cellId() == targetCell ? caster.cellId() : targetCell;
        if (origin == target.cellId() || fight.isRooted(target.id())) {
            return;
        }
        int[] step = step(origin, target.cellId());
        int moved = slide(target, step, cells);
        int remaining = cells - moved;
        if (remaining > 0) {
            life.loseLife(fight.fighter(target.id()).orElse(target),
                    FightFormulas.pushDamage(remaining, caster.level(), random));
        }
    }

    /** Attirance : la cible avance de {@code cells} cases vers le lanceur, ou vers le centre d'un piège, sans le dépasser. */
    void pull(Fighter caster, Fighter target, int cells) {
        if (caster.id() != target.id() && caster.cellId() != target.cellId() && !fight.isRooted(target.id())) {
            int steps = Math.max(Math.abs(grid.x(caster.cellId()) - grid.x(target.cellId())),
                    Math.abs(grid.y(caster.cellId()) - grid.y(target.cellId())));
            slide(target, step(target.cellId(), caster.cellId()), Math.min(cells, steps));
        }
    }

    /** Le lanceur avance de {@code cells} cases vers la case visée, sans la dépasser, jusqu'au premier obstacle. */
    void advance(Fighter caster, int targetCell, int cells) {
        if (caster.cellId() != targetCell && !fight.isRooted(caster.id())) {
            slide(caster, step(caster.cellId(), targetCell), Math.min(cells, grid.distance(caster.cellId(), targetCell)));
        }
    }

    /** Le lanceur recule de {@code cells} cases, dos à la case visée, jusqu'au premier obstacle. */
    void stepBack(Fighter caster, int targetCell, int cells) {
        if (caster.cellId() != targetCell && !fight.isRooted(caster.id())) {
            slide(caster, step(targetCell, caster.cellId()), cells);
        }
    }

    /** Le lanceur et la cible échangent leurs places. */
    void swap(Fighter caster, Fighter target) {
        if (caster.id() == target.id() || fight.isRooted(target.id())) {
            return;
        }
        int casterCell = caster.cellId();
        fight.relocate(caster.id(), target.cellId());
        fight.relocate(target.id(), casterCell);
        events.add(new Event.Teleported(caster.id(), target.cellId()));
        events.add(new Event.Teleported(target.id(), casterCell));
    }

    /**
     * Peur : le combattant collé au lanceur, du côté de la case visée, est poussé jusqu'à elle ; arrêté plus tôt
     * par un obstacle, il perd de la vie comme pour une poussée.
     */
    void pushTowardTarget(Fighter caster, int targetCell) {
        int distance = grid.distance(caster.cellId(), targetCell) - 1;
        if (distance < 1) {
            return;
        }
        int[] step = step(caster.cellId(), targetCell);
        Optional<Fighter> pushed = grid.cellAt(grid.x(caster.cellId()) + step[0], grid.y(caster.cellId()) + step[1])
                .flatMap(fight::fighterAt);
        if (pushed.isEmpty() || fight.isRooted(pushed.get().id())) {
            return;
        }
        int moved = slide(pushed.get(), step, distance);
        if (distance - moved > 0) {
            life.loseLife(fight.fighter(pushed.get().id()).orElse(pushed.get()),
                    FightFormulas.pushDamage(distance - moved, caster.level(), random));
        }
    }

    /**
     * Raulebaque : chacun retourne sur sa cellule du début du combat ; si quelqu'un l'occupe, ils échangent leurs
     * places. Les invocations, qui n'en ont pas, restent où elles sont.
     */
    void backToStart() {
        fight.startCells().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            Optional<Fighter> fighter = fight.fighter(entry.getKey()).filter(Fighter::alive);
            int start = entry.getValue();
            if (fighter.isEmpty() || fighter.get().cellId() == start) {
                return;
            }
            int left = fighter.get().cellId();
            Optional<Fighter> occupant = fight.fighterAt(start);
            fight.relocate(fighter.get().id(), start);
            events.add(new Event.Teleported(fighter.get().id(), start));
            occupant.ifPresent(other -> {
                fight.relocate(other.id(), left);
                events.add(new Event.Teleported(other.id(), left));
            });
        });
    }

    /**
     * Chacun passe de l'autre côté du centre, à la même distance, si cette case existe. Deux combattants face à face
     * échangent leurs places.
     */
    void mirror(List<Fighter> targets, int centre) {
        Set<Long> moved = new HashSet<>();
        for (Fighter target : targets) {
            int from = target.cellId();
            Optional<Integer> to = grid.cellAt(2 * grid.x(centre) - grid.x(from), 2 * grid.y(centre) - grid.y(from))
                    .filter(grid::walkable);
            if (from == centre || to.isEmpty() || moved.contains(target.id()) || fight.isRooted(target.id())) {
                continue;
            }
            Optional<Fighter> facing = fight.fighterAt(to.get());
            if (facing.map(other -> fight.isRooted(other.id())).orElse(false)) {
                continue;
            }
            fight.relocate(target.id(), to.get());
            events.add(new Event.Teleported(target.id(), to.get()));
            moved.add(target.id());
            facing.ifPresent(other -> {
                fight.relocate(other.id(), from);
                events.add(new Event.Teleported(other.id(), from));
                moved.add(other.id());
            });
        }
    }

    /** Chacun prend la place d'un autre, au hasard ; ceux qui ne peuvent pas bouger gardent la leur. */
    void shuffle(List<Fighter> targets) {
        List<Fighter> moving = targets.stream().filter(target -> !fight.isRooted(target.id())).toList();
        List<Integer> cells = new ArrayList<>(moving.stream().map(Fighter::cellId).toList());
        for (int last = cells.size() - 1; last > 0; last--) {
            Collections.swap(cells, last, random.nextInt(last));
        }
        for (int index = 0; index < cells.size() && cells.size() > 1; index++) {
            fight.relocate(moving.get(index).id(), cells.get(index));
            events.add(new Event.Teleported(moving.get(index).id(), cells.get(index)));
        }
    }

    /** Le lanceur jette celui qu'il porte sur la case visée, si elle est libre. */
    void throwCarried(Fighter caster, int targetCell) {
        Optional<Long> carried = fight.carriedBy(caster.id());
        if (carried.isEmpty() || !grid.walkable(targetCell) || fight.fighterAt(targetCell).isPresent()) {
            return;
        }
        fight.throwCarried(caster.id(), targetCell);
        events.add(new Event.Thrown(caster.id(), carried.get(), targetCell));
    }

    /** Esquive au contact : le coup ne porte pas, la cible recule. */
    boolean dodges(Fighter caster, Fighter target) {
        if (!grid.adjacent(caster.cellId(), target.cellId())) {
            return false;
        }
        for (Buff buff : fight.buffs(target.id())) {
            if (buff.effect() instanceof Buff.Effect.Dodge dodge && random.nextInt(PERCENT) < dodge.percent()) {
                slide(target, step(caster.cellId(), target.cellId()), dodge.cells());
                return true;
            }
        }
        return false;
    }

    /** Fait glisser le combattant case par case dans cette direction ; renvoie le nombre de cases parcourues. */
    private int slide(Fighter fighter, int[] step, int cells) {
        int cell = fighter.cellId();
        int moved = 0;
        while (moved < cells) {
            Optional<Integer> next = grid.cellAt(grid.x(cell) + step[0], grid.y(cell) + step[1]);
            if (next.isEmpty() || !grid.walkable(next.get()) || fight.fighterAt(next.get()).isPresent()) {
                break;
            }
            cell = next.get();
            moved++;
        }
        if (moved > 0) {
            fight.relocate(fighter.id(), cell);
            events.add(new Event.Slid(fighter.id(), cell));
        }
        return moved;
    }

    /** Un pas de {@code from} vers {@code to} : sur l'axe le plus long, en diagonale s'ils sont égaux. */
    private int[] step(int from, int to) {
        int dx = grid.x(to) - grid.x(from);
        int dy = grid.y(to) - grid.y(from);
        int sx = Math.abs(dx) >= Math.abs(dy) ? Integer.signum(dx) : 0;
        int sy = Math.abs(dy) >= Math.abs(dx) ? Integer.signum(dy) : 0;
        return new int[] {sx, sy};
    }
}
