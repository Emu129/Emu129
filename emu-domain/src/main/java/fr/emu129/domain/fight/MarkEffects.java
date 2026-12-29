package fr.emu129.domain.fight;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.fight.SpellCasting.Event;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/** Pose les pièges et les glyphes, et découvre ceux de l'adversaire. */
final class MarkEffects {

    private final Fight fight;
    private final FightGrid grid;
    private final List<Event> events;

    MarkEffects(EffectScene scene) {
        this.fight = scene.fight();
        this.grid = scene.grid();
        this.events = scene.events();
    }

    /**
     * Piège ou glyphe : le sort param1 au niveau param2, couleur param3, sur la zone de l'effet.
     *
     * @return faux si rien n'a pu être posé
     */
    boolean mark(Fighter caster, SpellEffect effect, int targetCell, boolean trap) {
        Optional<SpellLevel> spell = fight.catalog().spellLevel(effect.param1(), Math.max(1, effect.param2()));
        if (spell.isEmpty() || !grid.walkable(targetCell)) {
            return false;
        }
        int turns = effect.duration() + (fight.isTurnOf(caster.id()) ? 1 : 0);
        Mark mark = new Mark(caster.id(), caster.team(), targetCell,
                Set.copyOf(grid.area(effect.area(), caster.cellId(), targetCell)), effect.area().size(),
                effect.param3(), spell.get(), trap, Math.max(1, turns));
        fight.addMark(mark);
        events.add(new Event.MarkPlaced(mark));
        return true;
    }

    /** Repérage, Perception : les pièges adverses qui touchent la zone de l'effet se montrent au camp du lanceur. */
    void revealTraps(Fighter caster, SpellEffect effect, int targetCell) {
        Set<Integer> area = Set.copyOf(grid.area(effect.area(), caster.cellId(), targetCell));
        fight.marks().stream()
                .filter(mark -> mark.trap() && mark.team() != caster.team())
                .filter(mark -> mark.cells().stream().anyMatch(area::contains))
                .forEach(mark -> events.add(new Event.MarkRevealed(mark)));
    }
}
