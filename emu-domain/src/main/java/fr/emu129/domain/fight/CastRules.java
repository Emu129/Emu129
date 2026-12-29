package fr.emu129.domain.fight;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.spell.SpellLevel;

/** Ce qui permet ou non à un combattant de lancer un sort : son tour, ses PA, ses états, la portée et les limites. */
final class CastRules {

    private final Fight fight;
    private final CastHistory casts;

    CastRules(Fight fight, CastHistory casts) {
        this.fight = Objects.requireNonNull(fight, "fight");
        this.casts = Objects.requireNonNull(casts, "casts");
    }

    /** @return vide s'il peut lancer ce sort depuis cette case */
    Optional<CastRefusal> spellRefusal(long casterId, int spellId, int fromCell, int targetCell, FightGrid grid) {
        Fighter caster = fight.fighter(casterId).orElse(null);
        if (caster == null || !fight.isTurnOf(casterId)) {
            return Optional.of(CastRefusal.NOT_YOUR_TURN);
        }
        if (fight.moving()) {
            return Optional.of(CastRefusal.BUSY);
        }
        Optional<SpellLevel> known = caster.spell(spellId);
        if (known.isEmpty()) {
            return Optional.of(CastRefusal.UNKNOWN_SPELL);
        }
        return levelRefusal(caster, known.get(), fromCell, targetCell, grid);
    }

    /** @return vide s'il peut frapper cette case */
    Optional<CastRefusal> closeCombatRefusal(long casterId, SpellLevel weapon, int targetCell, FightGrid grid) {
        Fighter caster = fight.fighter(casterId).orElse(null);
        if (caster == null || !fight.isTurnOf(casterId)) {
            return Optional.of(CastRefusal.NOT_YOUR_TURN);
        }
        if (fight.moving()) {
            return Optional.of(CastRefusal.BUSY);
        }
        return levelRefusal(caster, weapon, caster.cellId(), targetCell, grid);
    }

    private Optional<CastRefusal> levelRefusal(Fighter caster, SpellLevel level, int fromCell, int targetCell,
                                               FightGrid grid) {
        long casterId = caster.id();
        Set<Integer> states = fight.states(casterId);
        if (!states.containsAll(level.requiredStates()) || level.forbiddenStates().stream().anyMatch(states::contains)) {
            return Optional.of(CastRefusal.STATE);
        }
        if (level.actionPoints() > fight.remainingActionPoints()) {
            return Optional.of(CastRefusal.NOT_ENOUGH_ACTION_POINTS);
        }
        if (!grid.walkable(targetCell)) {
            return Optional.of(CastRefusal.INVALID_CELL);
        }
        if (preyStanding(casterId, level)) {
            return Optional.of(CastRefusal.COOLDOWN);
        }
        return rangeRefusal(caster, fromCell, level, targetCell, grid)
                .or(() -> casts.refusal(casterId, level, fight.fighterAt(targetCell)));
    }

    /** La proie qu'il a marquée avec ce sort est encore debout. */
    private boolean preyStanding(long casterId, SpellLevel level) {
        return fight.fighters().stream().filter(Fighter::alive).flatMap(fighter -> fight.buffs(fighter.id()).stream())
                .anyMatch(buff -> buff.effect() instanceof Buff.Effect.Prey prey && prey.onlyOne()
                        && buff.casterId() == casterId
                        && buff.spellId() == level.spellId());
    }

    private Optional<CastRefusal> rangeRefusal(Fighter caster, int fromCell, SpellLevel level, int targetCell,
                                               FightGrid grid) {
        SpellLevel.CastRange range = level.range();
        int max = Math.max(range.min(), range.max() + (range.boostable() ? caster.stats().range() : 0));
        int distance = grid.distance(fromCell, targetCell);
        if (distance < range.min() || distance > max) {
            return Optional.of(CastRefusal.OUT_OF_RANGE);
        }
        if (range.lineOnly() && !grid.inLine(fromCell, targetCell)) {
            return Optional.of(CastRefusal.NOT_IN_LINE);
        }
        if (range.freeCell() && fight.fighterAt(targetCell).isPresent()) {
            return Optional.of(CastRefusal.CELL_NOT_FREE);
        }
        if (range.lineOfSight() && !grid.lineOfSight(fromCell, targetCell, sightBlockers(caster, fromCell))) {
            return Optional.of(CastRefusal.NO_LINE_OF_SIGHT);
        }
        return Optional.empty();
    }

    /** Les combattants qui coupent la vue ; le lanceur n'en fait plus partie s'il lance d'ailleurs. */
    private Set<Integer> sightBlockers(Fighter caster, int fromCell) {
        Set<Integer> occupied = fight.occupiedCells();
        if (fromCell != caster.cellId()) {
            occupied.remove(caster.cellId());
        }
        return occupied;
    }

    /** Il avait ce sort à sa disposition pendant ce tour et ne l'a pas lancé. */
    boolean couldHaveCast(long casterId, int spellId) {
        Fighter caster = fight.fighter(casterId).orElse(null);
        if (caster == null || !fight.isTurnOf(casterId)) {
            return false;
        }
        Optional<SpellLevel> known = caster.spell(spellId);
        if (known.isEmpty() || !casts.unused(casterId, spellId)) {
            return false;
        }
        SpellLevel level = known.get();
        Set<Integer> states = fight.states(casterId);
        return states.containsAll(level.requiredStates())
                && level.forbiddenStates().stream().noneMatch(states::contains)
                && level.actionPoints() <= fight.remainingActionPoints() + fight.actionPointsUsed()
                && (!summonsPlayingCreature(level) || fight.canSummon(casterId));
    }

    private static boolean summonsPlayingCreature(SpellLevel level) {
        return level.effects().stream().map(effect -> EffectKind.of(effect.effectId()))
                .flatMap(Optional::stream)
                .anyMatch(kind -> kind instanceof EffectKind.Summon summon && summon.playing());
    }
}
