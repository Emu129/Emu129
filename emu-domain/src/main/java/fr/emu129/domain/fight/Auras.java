package fr.emu129.domain.fight;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/** Les sorts que des combattants lancent autour d'eux sans qu'on le leur demande, et qui ne se cumulent pas. */
final class Auras {

    private final EffectScene scene;
    private final Fight fight;
    private final SpellEffects effects;

    Auras(EffectScene scene, SpellEffects effects) {
        this.scene = Objects.requireNonNull(scene, "scene");
        this.fight = scene.fight();
        this.effects = Objects.requireNonNull(effects, "effects");
    }

    /** Ce combattant lance ses auras de là où il est. */
    void spread(long carrierId) {
        spellsOf(carrierId).forEach(spell -> cast(carrierId, spell));
    }

    /** Ce combattant vient d'arriver : les auras qui le touchent repartent. */
    void entered(long fighterId) {
        for (Fighter carrier : fight.fighters()) {
            spellsOf(carrier.id()).stream()
                    .filter(spell -> spell.effects().stream().flatMap(effect -> touched(carrier, effect).stream())
                            .anyMatch(target -> target.id() == fighterId))
                    .forEach(spell -> cast(carrier.id(), spell));
        }
    }

    private List<SpellLevel> spellsOf(long carrierId) {
        if (fight.fighter(carrierId).filter(Fighter::alive).isEmpty()) {
            return List.of();
        }
        return fight.buffs(carrierId).stream().map(Buff::effect).filter(Buff.Effect.Aura.class::isInstance)
                .map(Buff.Effect.Aura.class::cast)
                .flatMap(aura -> fight.catalog().spellLevel(aura.spellId(), aura.grade()).stream()).toList();
    }

    /** Ne donne rien à qui a déjà quelque chose de ce sort. */
    private void cast(long carrierId, SpellLevel spell) {
        Fighter carrier = fight.fighter(carrierId).orElseThrow();
        Set<Long> served = fight.fighters().stream().map(Fighter::id).filter(id -> fight.buffs(id).stream()
                .anyMatch(buff -> buff.spellId() == spell.spellId())).collect(Collectors.toSet());
        for (SpellEffect effect : spell.effects()) {
            touched(carrier, effect).stream().filter(target -> !served.contains(target.id()))
                    .forEach(target -> effects.apply(carrier, spell.spellId(), onOneCell(effect), target.cellId()));
        }
    }

    private static SpellEffect onOneCell(SpellEffect effect) {
        return new SpellEffect(effect.effectId(), effect.param1(), effect.param2(), effect.param3(), effect.duration(),
                effect.chance(), effect.dice(), AreaOfEffect.SINGLE_CELL, effect.targets());
    }

    private List<Fighter> touched(Fighter carrier, SpellEffect effect) {
        return SpellEffects.targets(fight, scene.grid(), carrier, effect, carrier.cellId());
    }
}
