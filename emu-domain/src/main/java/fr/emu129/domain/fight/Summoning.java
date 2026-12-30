package fr.emu129.domain.fight;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.fight.SpellCasting.Event;
import fr.emu129.domain.spell.SpellEffect;

/** Fait entrer des combattants : invocations, double du lanceur, allié relevé. */
final class Summoning {

    private static final int PERCENT = 100;

    private final EffectScene scene;
    private final Fight fight;
    private final FightGrid grid;
    private final List<Event> events;

    Summoning(EffectScene scene) {
        this.scene = Objects.requireNonNull(scene, "scene");
        this.fight = scene.fight();
        this.grid = scene.grid();
        this.events = scene.events();
    }

    /**
     * Invocation du monstre param1 au grade param2 sur la case visée, si elle est libre et que le lanceur peut
     * encore invoquer (les invocations statiques ne comptent pas).
     *
     * @return l'invoqué, s'il est venu
     */
    Optional<Fighter> summon(Fighter caster, SpellEffect effect, int targetCell, boolean playing) {
        if (!grid.walkable(targetCell) || fight.fighterAt(targetCell).isPresent()
                || playing && !fight.canSummon(caster.id())) {
            return Optional.empty();
        }
        long id = fight.nextSummonId();
        Optional<Fighter> called = fight.catalog().summon(effect.param1(), Math.max(1, effect.param2()), id,
                caster.team(), targetCell).map(summoned -> summoned.withVitality(lifeGivenBy(caster, summoned)));
        called.ifPresent(summoned -> {
            fight.addSummon(summoned, caster.id(), playing);
            events.add(new Event.Summoned(caster.id(), summoned, fight.order()));
        });
        return called;
    }

    /** Ce que le niveau du lanceur ajoute à la vie de cette invocation, si elle en tire sa vie. */
    private int lifeGivenBy(Fighter caster, Fighter summoned) {
        int percent = fight.catalog().passivesOf(summoned).stream().flatMap(passive -> passive.effects().stream())
                .filter(effect -> EffectKind.of(effect.effectId()).filter(EffectKind.SummonerLife.class::isInstance)
                        .isPresent()).mapToInt(scene::roll).sum();
        return summoned.maxLife() * percent * caster.level() / PERCENT;
    }

    /** Double : une copie du lanceur, sans sorts, sur la case visée si elle est libre. */
    void summonDouble(Fighter caster, int targetCell) {
        if (!grid.walkable(targetCell) || fight.fighterAt(targetCell).isPresent() || !fight.canSummon(caster.id())) {
            return;
        }
        Fighter copy = new Fighter(fight.nextSummonId(), caster.team(), caster.combatant(), caster.level(),
                targetCell, caster.life(), caster.life(), caster.actionPoints(), caster.movementPoints(),
                caster.initiative(), caster.resistances(), caster.stats(), Map.of(), true, false);
        fight.addSummon(copy, caster.id(), true);
        events.add(new Event.Summoned(caster.id(), copy, fight.order()));
    }

    /**
     * Laisse spirituelle : le dernier allié tombé (hors invocations) se relève sur la case visée, si elle est
     * libre, avec param1 % de sa vie maximale.
     */
    void resurrect(Fighter caster, SpellEffect effect, int targetCell) {
        Optional<Fighter> fallen = fight.lastFallen(caster.team());
        if (fallen.isEmpty() || !grid.walkable(targetCell) || fight.fighterAt(targetCell).isPresent()) {
            return;
        }
        int life = Math.max(1, fallen.get().maxLife() * scene.roll(effect) / PERCENT);
        if (fight.revive(fallen.get().id(), targetCell, life)) {
            events.add(new Event.Revived(caster.id(), fight.fighter(fallen.get().id()).orElseThrow(), fight.order()));
        }
    }
}
