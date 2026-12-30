package fr.emu129.domain.fight;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.domain.fight.SpellCasting.Event;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/** Ce qui arrive à un combattant sans qu'on le vise : glyphes et poisons de son tour, pièges où il entre. */
final class TurnEffects {

    private static final int PERCENT = 100;

    private final EffectScene scene;
    private final Fight fight;
    private final RandomGenerator random;
    private final List<Event> events;
    private final LifeChanges life;
    private final SpellEffects effects;
    private final Displacements displacements;
    private final Auras auras;

    TurnEffects(EffectScene scene) {
        this.scene = Objects.requireNonNull(scene, "scene");
        this.fight = scene.fight();
        this.random = scene.random();
        this.events = scene.events();
        this.life = new LifeChanges(fight, events);
        this.effects = new SpellEffects(scene);
        this.auras = new Auras(scene, effects);
        this.displacements = new Displacements(scene, life);
    }

    /**
     * Début du tour de ce combattant : ses poisons le blessent (ou le soignent), avec les caractéristiques de
     * leur lanceur au moment du sort.
     *
     * @return ce qui s'est passé, dans l'ordre
     */
    List<Event> startTurn(long fighterId) {
        Optional<Fighter> standing = fight.fighter(fighterId).filter(Fighter::alive);
        for (Mark glyph : standing.map(found -> fight.glyphsAt(found.cellId())).orElse(List.of())) {
            Fighter caster = fight.fighter(glyph.casterId()).orElse(standing.get());
            int cell = fight.fighter(fighterId).orElseThrow().cellId();
            for (SpellEffect effect : SpellCasting.drawn(glyph.spell().effects(), random)) {
                if (fight.fighter(fighterId).map(Fighter::alive).orElse(false)) {
                    effects.applyFrom(caster, cell, glyph.spell().spellId(), effect, cell);
                }
            }
        }
        castEveryTurn(fighterId, true);
        auras.spread(fighterId);
        for (Buff buff : fight.buffs(fighterId)) {
            Optional<Fighter> carrier = fight.fighter(fighterId).filter(Fighter::alive);
            if (carrier.isEmpty()) {
                break;
            }
            if (buff.effect() instanceof Buff.Effect.TriggeredSpell triggered) {
                castOnStart(carrier.get(), triggered);
                continue;
            }
            if (buff.effect() instanceof Buff.Effect.CasterLifePoison poison) {
                // la vie du lanceur à cet instant : un lanceur tombé n'a plus rien à faire payer
                int casterLife = fight.fighter(buff.casterId()).filter(Fighter::alive).map(Fighter::life).orElse(0);
                int dealt = FightFormulas.afterResistances(casterLife * scene.roll(buff.source()) / PERCENT,
                        poison.element(), carrier.get());
                if (dealt > 0) {
                    life.loseLife(carrier.get(), dealt, Optional.of(poison.element()));
                }
                continue;
            }
            if (buff.effect() instanceof Buff.Effect.Poison poison) {
                int roll = scene.roll(buff.source());
                if (poison.element().isPresent()) {
                    Element element = poison.element().get();
                    int dealt = FightFormulas.afterResistances(FightFormulas.damage(roll, element,
                            poison.casterStats()), element, carrier.get());
                    life.loseLife(carrier.get(), dealt, Optional.of(element));
                } else {
                    life.heal(carrier.get(), FightFormulas.heal(roll, poison.casterStats()));
                }
            }
        }
        return events;
    }

    /** Les sorts que ce combattant lance de lui-même sur sa case, au début ou à la fin de chacun de ses tours. */
    private void castEveryTurn(long fighterId, boolean atStart) {
        for (Buff buff : fight.buffs(fighterId)) {
            if (!(buff.effect() instanceof Buff.Effect.EveryTurnSpell cast) || cast.atStart() != atStart) {
                continue;
            }
            fight.fighter(fighterId).filter(Fighter::alive).ifPresent(caster ->
                    castAt(fighterId, cast.spellId(), cast.grade(), caster.cellId()));
        }
    }

    /** Ce combattant lance ce sort sur cette case, tant qu'il est debout. */
    private void castAt(long fighterId, int spellId, int grade, int cellId) {
        List<SpellEffect> spell = fight.catalog().spellLevel(spellId, grade).map(SpellLevel::effects)
                .orElse(List.of());
        for (SpellEffect effect : SpellCasting.drawn(spell, random)) {
            fight.fighter(fighterId).filter(Fighter::alive).ifPresent(caster ->
                    effects.apply(caster, spellId, effect, cellId));
        }
    }

    /** Fin de tour : les sorts qui attendaient partent, puis le combattant revient d'où il a sauté. */
    private void finishDelayed(long fighterId) {
        for (Buff buff : fight.buffs(fighterId)) {
            if (buff.effect() instanceof Buff.Effect.DelayedSpell delayed) {
                castAt(fighterId, delayed.spellId(), delayed.grade(), delayed.cellId());
            }
        }
        for (Buff buff : fight.buffs(fighterId)) {
            if (buff.effect() instanceof Buff.Effect.ReturnAtTurnEnd back) {
                fight.fighter(fighterId).filter(Fighter::alive).ifPresent(fighter ->
                        displacements.teleport(fighter, back.cellId()));
            }
        }
    }

    /** Mot Lotof : le porteur lance lui-même le sort de l'effet sur sa propre case. */
    private void castOnStart(Fighter carrier, Buff.Effect.TriggeredSpell triggered) {
        Optional<SpellLevel> spell = fight.catalog().spellLevel(triggered.spellId(), triggered.grade());
        if (spell.isEmpty()) {
            return;
        }
        int cell = carrier.cellId();
        for (SpellEffect effect : SpellCasting.drawn(spell.get().effects(), random)) {
            Optional<Fighter> caster = fight.fighter(carrier.id()).filter(Fighter::alive);
            if (caster.isPresent()) {
                effects.applyFrom(caster.get(), cell, triggered.spellId(), effect, cell);
            }
        }
    }

    /**
     * Le combattant vient d'arriver sur sa cellule : s'il entre dans un piège, celui-ci disparaît et lance son
     * sort autour de lui.
     *
     * @return le piège déclenché et ce qu'il a fait ; vide s'il n'y en avait pas
     */
    Optional<SpellCasting.TrapTriggered> enterCell(long fighterId) {
        Optional<Fighter> fighter = fight.fighter(fighterId).filter(Fighter::alive);
        Optional<Mark> trap = fighter.flatMap(found -> fight.trapAt(found.cellId()));
        if (trap.isEmpty()) {
            return Optional.empty();
        }
        Mark mark = trap.get();
        fight.removeMark(mark);
        Fighter caster = fight.fighter(mark.casterId()).orElse(fighter.get());
        for (SpellEffect effect : SpellCasting.drawn(mark.spell().effects(), random)) {
            effects.applyFrom(trapper(caster), mark.cellId(), mark.spell().spellId(), effect, mark.cellId(), true);
        }
        return Optional.of(new SpellCasting.TrapTriggered(fighterId, mark, events));
    }

    /**
     * Le combattant a fini de marcher : les auras où il se trouve repartent.
     *
     * @return ce qui s'est passé, dans l'ordre
     */
    List<Event> enterAuras(long fighterId) {
        auras.entered(fighterId);
        return events;
    }

    /**
     * Le poseur d'un piège tel que le piège frappe : ses dommages de pièges (fixes et en %), ceux de son
     * équipement et de ses effets, s'ajoutent à ses dommages.
     */
    private Fighter trapper(Fighter caster) {
        Fighter current = fight.fighter(caster.id()).orElse(caster);
        Gear gear = fight.gear(current.id());
        int percent = gear.trapDamagePercent() + fight.buffTotal(current.id(), Statistic.TRAP_DAMAGE_PERCENT);
        if (gear.trapDamage() == 0 && percent == 0) {
            return current;
        }
        return current.withStats(current.stats().withMoreDamage(gear.trapDamage(), percent));
    }

    /**
     * Fin du tour de ce combattant, avant que ses effets perdent un tour : il lance ses sorts de fin de tour et ceux
     * qui attendaient, puis chaque poison de PA lui fait perdre de la vie pour les PA dépensés pendant le tour,
     * moins son armure et sa réduction physique.
     *
     * @return ce qui s'est passé, dans l'ordre
     */
    List<Event> endTurn(long fighterId) {
        castEveryTurn(fighterId, false);
        finishDelayed(fighterId);
        int used = fight.actionPointsUsed();
        for (Buff buff : fight.buffs(fighterId)) {
            Optional<Fighter> carrier = fight.fighter(fighterId).filter(Fighter::alive);
            if (carrier.isEmpty() || !(buff.effect() instanceof Buff.Effect.ActionPointPoison poison)) {
                continue;
            }
            int lost = used / poison.actionPoints() * poison.life() * (PERCENT + poison.percent()) / PERCENT;
            int armor = LifeChanges.total(fight, fighterId, Buff.Effect.Armor.class,
                    found -> found.coversEverything() ? found.against(Element.FIRE) : 0);
            int reduced = Math.min(Math.max(0, lost),
                    armor + Math.max(0, fight.bonus(fighterId, Statistic.PHYSICAL_REDUCTION)));
            if (reduced > 0) {
                events.add(new Event.DamageReduced(fighterId, reduced));
            }
            if (lost - reduced > 0) {
                life.loseLife(carrier.get(), lost - reduced);
            }
        }
        return events;
    }
}
