package fr.emu129.domain.fight;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.ToIntFunction;
import java.util.random.RandomGenerator;

import fr.emu129.domain.fight.SpellCasting.Event;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.EffectTargets;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/** Applique chaque effet d'un sort, piège ou glyphe à ceux qu'il touche, en le confiant à sa famille. */
final class SpellEffects {

    private static final int PERCENT = 100;
    private static final int DAMAGE_GAINED = 112;

    private final EffectScene scene;
    private final Fight fight;
    private final FightGrid grid;
    private final RandomGenerator random;
    private final List<Event> events;
    private final LifeChanges life;
    private final LastingSpellEffects lasting;
    private final Blows blows;
    private final Displacements displacements;
    private final Summoning summoning;
    private final MarkEffects marks;
    private final Auras auras;

    SpellEffects(EffectScene scene) {
        this.scene = Objects.requireNonNull(scene, "scene");
        this.fight = scene.fight();
        this.grid = scene.grid();
        this.random = scene.random();
        this.events = scene.events();
        this.life = new LifeChanges(fight, events);
        this.lasting = new LastingSpellEffects(scene);
        this.blows = new Blows(scene, life, lasting);
        this.displacements = new Displacements(scene, life);
        this.summoning = new Summoning(scene);
        this.marks = new MarkEffects(scene);
        this.auras = new Auras(scene, this);
    }

    /** Applique un effet lancé sur cette case : aux combattants de sa zone, ou une seule fois s'il ne vise personne. */
    void apply(Fighter caster, int spellId, SpellEffect effect, int targetCell) {
        Optional<EffectKind> found = EffectKind.of(effect.effectId()).map(known -> known.castBy(caster.stats()));
        if (found.isEmpty() || !happens(fight, caster, effect.targets())) {
            return;
        }
        EffectKind kind = found.get();
        if (appliedOnce(caster, spellId, effect, kind, targetCell)) {
            return;
        }
        if (kind instanceof EffectKind.Reveal) {
            marks.revealTraps(caster, effect, targetCell);
        }
        List<Fighter> targets = targets(fight, grid, caster, effect, targetCell);
        if (kind instanceof EffectKind.Mirror) {
            displacements.mirror(targets, targetCell);
            return;
        }
        if (kind instanceof EffectKind.Shuffle) {
            displacements.shuffle(targets);
            return;
        }
        OptionalInt shared = sharedRoll(caster, effect);
        for (Fighter target : inOrder(kind, targets, targetCell, Fighter::cellId)) {
            Fighter current = fight.fighter(target.id()).orElse(target);
            Fighter source = fight.fighter(caster.id()).orElse(caster);
            if (current.dead()) {
                continue;
            }
            switch (kind) {
                case EffectKind.Push _ -> displacements.push(source, current, targetCell, scene.roll(effect));
                case EffectKind.Pull _ -> displacements.pull(source, current, scene.roll(effect));
                case EffectKind.PullToCentre _ -> {
                    if (current.id() != source.id()) {
                        displacements.pull(source.at(targetCell), current, scene.roll(effect));
                    }
                }
                case EffectKind.Swap _ -> displacements.swap(source, current);
                default -> applyTo(source, current, spellId, effect, kind, shared);
            }
        }
    }

    /**
     * Les effets qui ne s'appliquent pas à chaque cible, mais une seule fois : au lanceur, sur la case visée, ou à
     * tout le monde.
     *
     * @return faux si cet effet vise les combattants de sa zone
     */
    private boolean appliedOnce(Fighter caster, int spellId, SpellEffect effect, EffectKind kind, int targetCell) {
        switch (kind) {
            case EffectKind.SelfDamage _ -> blows.hurt(caster, caster, Element.NEUTRAL,
                    scene.roll(caster.id(), effect), false);
            case EffectKind.Summon summon -> summon(caster, effect, targetCell, summon.playing());
            case EffectKind.MoveSummon _ -> fight.standingSummon(caster.id(), effect.param1()).ifPresent(summon -> {
                displacements.teleport(summon, targetCell);
                auras.spread(summon.id());
            });
            case EffectKind.Trap _ -> marks.mark(caster, effect, targetCell, true);
            case EffectKind.Glyph _ -> marks.mark(caster, effect, targetCell, false);
            case EffectKind.DelayedSpell _ -> {
                if (marks.mark(caster, effect, targetCell, false)) {
                    lasting.addBuff(caster, new Buff(caster.id(), spellId, effect, lasting.turns(caster, effect),
                            new Buff.Effect.DelayedSpell(effect.param1(), Math.max(1, effect.param2()), targetCell)));
                }
            }
            case EffectKind.Double _ -> summoning.summonDouble(caster, targetCell);
            case EffectKind.Throw _ -> displacements.throwCarried(caster, targetCell);
            case EffectKind.Resurrect _ -> summoning.resurrect(caster, effect, targetCell);
            case EffectKind.BackToStart _ -> displacements.backToStart();
            case EffectKind.PushTowardTarget _ -> displacements.pushTowardTarget(caster, targetCell);
            case EffectKind.Teleport _ -> displacements.teleport(caster, targetCell);
            case EffectKind.Advance _ -> displacements.advance(caster, targetCell, scene.roll(effect));
            case EffectKind.Exertion _ -> life.loseLife(caster, caster.maxLife() * scene.roll(effect) / PERCENT);
            case EffectKind.StepBack _ -> displacements.stepBack(caster, targetCell, scene.roll(effect));
            // Colère de Iop : le bonus va à celui qui lance le sort, pas à ceux qu'il frappe
            case EffectKind.BoostSpell _ -> lasting.addBuff(caster, new Buff(caster.id(), spellId, effect,
                    lasting.turns(caster, effect), new Buff.Effect.SpellBoost(effect.param1(), effect.param3())));
            case EffectKind.NoEffect _ -> {
                // rien à faire : voir NoEffect
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private OptionalInt sharedRoll(Fighter caster, SpellEffect effect) {
        return effect.targets().sameRoll() ? OptionalInt.of(scene.roll(caster.id(), effect)) : OptionalInt.empty();
    }

    /** @param shared le jet commun à toutes les cibles ; vide, celle-ci a le sien */
    private void applyTo(Fighter caster, Fighter hit, int spellId, SpellEffect effect, EffectKind kind,
                         OptionalInt shared) {
        Fighter target = hit;
        if (kind.hurts() && effect.duration() == 0 && caster.id() != hit.id()) {
            if (displacements.dodges(caster, hit)) {
                return;
            }
            target = redirected(caster, hit, spellId);
        }
        int roll = shared.orElseGet(() -> scene.roll(caster.id(), effect));
        if (kind instanceof EffectKind.Damage || kind instanceof EffectKind.LifeSteal
                || kind instanceof EffectKind.LeechDamage) {
            roll += fight.buffs(caster.id()).stream().map(Buff::effect)
                    .filter(found -> found instanceof Buff.Effect.SpellBoost boost && boost.spellId() == spellId)
                    .mapToInt(found -> ((Buff.Effect.SpellBoost) found).amount()).sum();
            roll += roll * fight.buffs(caster.id()).stream().filter(buff -> buff.spellId() == spellId)
                    .map(Buff::effect).filter(Buff.Effect.SpellCharge.class::isInstance)
                    .mapToInt(found -> ((Buff.Effect.SpellCharge) found).percent()).sum() / PERCENT;
        }
        strike(caster, target, spellId, effect, kind, roll);
    }

    /** Applique l'effet à une cible : tout de suite, ou en posant un effet qui dure. */
    private void strike(Fighter caster, Fighter target, int spellId, SpellEffect effect, EffectKind kind, int roll) {
        boolean durable = effect.duration() != 0;
        switch (kind) {
            case EffectKind.Damage damage when durable ->
                    lasting.poison(caster, target, spellId, effect, Optional.of(damage.element()));
            case EffectKind.LifeSteal steal when durable ->
                    lasting.poison(caster, target, spellId, effect, Optional.of(steal.element()));
            case EffectKind.Heal _ when durable -> lasting.poison(caster, target, spellId, effect, Optional.empty());
            case EffectKind.CasterLifeDamage _ when durable ->
                    lasting.place(caster, target, spellId, effect, kind, roll);
            case EffectKind.Damage damage -> blows.hurt(caster, target, damage.element(), roll, false);
            case EffectKind.LifeSteal steal -> blows.hurt(caster, target, steal.element(), roll, true);
            case EffectKind.LeechDamage leech -> life.heal(caster,
                    blows.hurt(caster, target, leech.element(), roll, false) * effect.param3() / PERCENT);
            case EffectKind.Heal _ -> heal(caster, target, FightFormulas.heal(roll, caster.stats()));
            case EffectKind.FixedHeal _ -> heal(caster, target, roll);
            case EffectKind.FixedSteal _ -> life.heal(caster, life.loseLife(target, roll));
            case EffectKind.MissingLifeDamage damage -> loseBehindArmor(target,
                    Math.max(0, caster.maxLife() - caster.life()) * roll / PERCENT, damage.element());
            case EffectKind.FixedDamage damage -> lose(target, roll, damage.element());
            case EffectKind.EveryElementDamage _ -> {
                for (Element element : Element.values()) {
                    fight.fighter(target.id()).filter(Fighter::alive).ifPresent(hit -> lose(hit, roll, element));
                }
            }
            case EffectKind.PunishmentDamage _ -> loseBehindArmor(target,
                    SpellCasting.punishmentDamage(caster.life(), caster.maxLife(), roll), Element.NEUTRAL);
            case EffectKind.CasterLifeDamage damage ->
                    loseBehindArmor(target, caster.life() * roll / PERCENT, damage.element());
            case EffectKind.GiveLife _ -> giveLife(caster, target, caster.life() * roll / PERCENT);
            case EffectKind.StealKamas _ -> {
                if (target.id() != caster.id() && roll > 0) {
                    events.add(new Event.KamasStolen(caster.id(), target.id(), roll));
                }
            }
            case EffectKind.RemovePoints remove -> lasting.removePoints(caster, target, spellId, effect,
                    remove.actionPoints(), remove.dodgeable(), roll, false);
            case EffectKind.StealPoints steal -> lasting.removePoints(caster, target, spellId, effect,
                    steal.actionPoints(), true, roll, true);
            case EffectKind.StealStatistic steal ->
                    lasting.stealStatistic(caster, target, spellId, effect, steal, roll);
            case EffectKind.AddState _ -> {
                if (!fight.states(target.id()).contains(effect.param3())) {
                    lasting.place(caster, target, spellId, effect, kind, roll);
                }
            }
            case EffectKind.Sacrifice _ -> {
                if (target.id() != caster.id()) {
                    lasting.place(caster, target, spellId, effect, kind, roll);
                }
            }
            case EffectKind.HealOnAttack _, EffectKind.TriggeredSpell _, EffectKind.Modify _, EffectKind.Armor _,
                 EffectKind.Reflect _, EffectKind.Tame _, EffectKind.CaptureSouls _, EffectKind.Invisibility _,
                 EffectKind.MultiplyDamage _, EffectKind.WeaponMastery _, EffectKind.DodgeHits _, EffectKind.MarkPrey _,
                 EffectKind.CheaperWeapon _, EffectKind.Untackleable _, EffectKind.EveryTurnSpell _,
                 EffectKind.StrongFists _, EffectKind.ChargeSpell _, EffectKind.Rage _,
                 EffectKind.HealingGift _, EffectKind.HealingBurn _, EffectKind.Shelter _, EffectKind.ReturnAtTurnEnd _,
                 EffectKind.DrawCards _, EffectKind.FinalDamage _, EffectKind.DamagePerSummon _,
                 EffectKind.DamagePerWound _,
                 EffectKind.ReflectSpells _, EffectKind.Erosion _, EffectKind.ActionPointPoison _,
                 EffectKind.Gamble _, EffectKind.FixedRolls _, EffectKind.Punishment _, EffectKind.Appearance _ ->
                    lasting.place(caster, target, spellId, effect, kind, roll);
            case EffectKind.Aura _ -> {
                lasting.place(caster, target, spellId, effect, kind, roll);
                auras.spread(target.id());
            }
            case EffectKind.SummonerLife _ -> {
                // compté avant qu'il n'entre dans le combat : voir Summoning
            }
            case EffectKind.RemoveState _ -> {
                if (fight.removeState(target.id(), effect.param3())) {
                    events.add(new Event.StateRemoved(target.id(), effect.param3()));
                }
            }
            case EffectKind.Dispel _ -> {
                if (!fight.removeBuffs(target.id()).isEmpty()) {
                    events.add(new Event.BuffsRemoved(target.id()));
                    // Le client oublie tout : lui remontrer ce que rien ne retire
                    fight.buffs(target.id()).stream().filter(buff -> !Fight.isRidingState(buff))
                            .forEach(buff -> events.add(new Event.BuffAdded(target.id(), buff)));
                }
            }
            case EffectKind.DiscardCards _ -> {
                events.add(new Event.HandPlayed(target.combatant().shownName(), fight.hand(target.id())));
                if (fight.discardCards(target.id())) {
                    events.add(new Event.BuffsRefreshed(target.id(), fight.buffs(target.id())));
                }
            }
            case EffectKind.StealCharacteristics _ ->
                    lasting.stealCharacteristics(caster, target, spellId, effect, roll);
            case EffectKind.SkipTurn _ -> {
                fight.skipNextTurn(target.id());
                events.add(new Event.TurnSkipped(target.id()));
            }
            case EffectKind.Reveal _ -> {
                if (target.team() != caster.team() && fight.reveal(target.id())) {
                    events.add(new Event.Revealed(target.id()));
                }
            }
            case EffectKind.Kill _ -> life.kill(target);
            case EffectKind.KillAndSummon _ -> {
                life.kill(target);
                summon(caster, effect, target.cellId(), true);
            }
            case EffectKind.Carry _ -> displacements.carry(caster, target);
            case EffectKind.BestElementDamage _ -> throw new IllegalStateException("An element was chosen: castBy");
            case EffectKind.Push _, EffectKind.Pull _, EffectKind.PullToCentre _, EffectKind.Swap _,
                 EffectKind.Mirror _, EffectKind.Shuffle _ -> {
                // déplacements : avant applyTo
            }
            case EffectKind.SelfDamage _, EffectKind.Summon _, EffectKind.MoveSummon _, EffectKind.Trap _, EffectKind.Glyph _,
                 EffectKind.Double _, EffectKind.Throw _, EffectKind.Resurrect _, EffectKind.BackToStart _,
                 EffectKind.PushTowardTarget _, EffectKind.Teleport _, EffectKind.Advance _,
                 EffectKind.BoostSpell _, EffectKind.StepBack _, EffectKind.Exertion _,
                 EffectKind.DelayedSpell _, EffectKind.NoEffect _ -> {
                // une seule fois, avant la boucle des cibles : voir appliedOnce
            }
        }
    }

    /** Invoque, et donne à l'invoqué ce que font ses sorts passifs. */
    private void summon(Fighter caster, SpellEffect effect, int targetCell, boolean playing) {
        summoning.summon(caster, effect, targetCell, playing).ifPresent(summoned ->
                givePassives(summoned.id(), fight.catalog().passivesOf(summoned)));
    }

    /** Donne à ce combattant ce que font ces sorts passifs, sans qu'il les lance. */
    void givePassives(long fighterId, List<SpellLevel> passives) {
        for (SpellLevel passive : passives) {
            fight.keepPassive(fighterId, passive.spellId());
            for (SpellEffect effect : passive.effects()) {
                fight.fighter(fighterId).filter(Fighter::alive).ifPresent(fighter ->
                        apply(fighter, passive.spellId(), effect, fighter.cellId()));
            }
        }
    }

    /** Un soin, le bonus de dommages qu'il apporte si celui qui le donne en a le don, et ce qu'il coûte à qui brûle. */
    private void heal(Fighter caster, Fighter target, int amount) {
        if (life.heal(target, amount) <= 0) {
            return;
        }
        for (Buff buff : fight.buffs(caster.id())) {
            if (buff.effect() instanceof Buff.Effect.HealingGift gift) {
                Fighter gifted = gift.toHealed() ? target : caster;
                SpellEffect bonus = new SpellEffect(DAMAGE_GAINED, gift.damage(), 0, 0, 1, 0, "",
                        AreaOfEffect.SINGLE_CELL);
                lasting.addBuff(gifted, new Buff(caster.id(), buff.spellId(), bonus, lasting.turns(gifted, bonus),
                        new Buff.Effect.Modifier(Statistic.DAMAGE, gift.damage())));
            }
        }
        for (Buff buff : fight.buffs(target.id())) {
            Optional<Fighter> burning = fight.fighter(target.id()).filter(Fighter::alive);
            if (burning.isPresent() && buff.effect() instanceof Buff.Effect.HealingBurn burn) {
                blows.hurt(fight.fighter(buff.casterId()).orElse(caster), burning.get(), burn.element(), burn.damage(), false);
            }
        }
    }

    /** Des dommages que seules les résistances de la cible réduisent. */
    private void lose(Fighter target, int amount, Element element) {
        life.loseLife(target, FightFormulas.afterResistances(amount, element, target), Optional.of(element));
    }

    /**
     * Des dommages tirés de la vie du lanceur : ses caractéristiques n'y changent rien, mais les résistances puis
     * l'armure de la cible les réduisent. Mot de Prévention protège ainsi du prix de Mot Stimulant.
     */
    private void loseBehindArmor(Fighter target, int amount, Element element) {
        int dealt = FightFormulas.afterResistances(amount, element, target);
        life.loseLife(target, blows.behindArmor(target, element, dealt), Optional.of(element));
    }

    private void giveLife(Fighter caster, Fighter target, int given) {
        if (target.id() != caster.id() && given > 0 && given < caster.life()) {
            life.loseLife(caster, given);
            life.heal(target, given);
        }
    }

    /**
     * Plus on est loin du point visé, plus on subit tard : qui vise un monstre le fait tomber avant lui, qui vise ses
     * propres pieds tombe le premier. Les déplacements gardent l'ordre de la zone.
     */
    private <T> List<T> inOrder(EffectKind kind, List<T> hit, int targetCell, ToIntFunction<T> cellOf) {
        return switch (kind) {
            case EffectKind.Push _, EffectKind.Pull _, EffectKind.PullToCentre _, EffectKind.Swap _ -> hit;
            default -> hit.stream().sorted(Comparator.comparingInt(
                    found -> grid.distance(targetCell, cellOf.applyAsInt(found)))).toList();
        };
    }

    /** Un sort lancé depuis une case (piège, glyphe) plutôt que depuis le lanceur. */
    void applyFrom(Fighter caster, int originCell, int spellId, SpellEffect effect, int targetCell) {
        applyFrom(caster, originCell, spellId, effect, targetCell, false);
    }

    /** @param asGiven le lanceur tel quel (poseur de piège renforcé), sans le relire dans le combat */
    void applyFrom(Fighter caster, int originCell, int spellId, SpellEffect effect, int targetCell, boolean asGiven) {
        Optional<EffectKind> kind = EffectKind.of(effect.effectId()).map(known -> known.castBy(caster.stats()));
        if (kind.isEmpty()) {
            return;
        }
        OptionalInt shared = sharedRoll(caster, effect);
        for (int cell : inOrder(kind.get(), grid.area(effect.area(), originCell, targetCell), targetCell, cell -> cell)) {
            Optional<Fighter> target = fight.fighterAt(cell);
            if (target.isPresent()) {
                Fighter source = asGiven ? caster : fight.fighter(caster.id()).orElse(caster);
                switch (kind.get()) {
                    case EffectKind.Push _ -> displacements.push(source.at(originCell), target.get(), targetCell,
                            scene.roll(effect));
                    case EffectKind.Pull _ -> displacements.pull(source.at(originCell), target.get(),
                            scene.roll(effect));
                    default -> applyTo(source, target.get(), spellId, effect, kind.get(), shared);
                }
            }
        }
    }

    /**
     * Qui encaisse vraiment un sort qui blesse : le lanceur lui-même si la cible renvoie les sorts de ce niveau,
     * celui qui se sacrifie pour elle s'il y en a un.
     */
    private Fighter redirected(Fighter caster, Fighter target, int spellId) {
        int grade = caster.spell(spellId).map(SpellLevel::grade).orElse(1);
        // le renvoi de sort ne renvoie pas les coups d'arme
        boolean reflected = spellId != Weapon.SPELL_ID && fight.buffs(target.id()).stream().map(Buff::effect)
                .anyMatch(found -> found instanceof Buff.Effect.SpellReflection reflection
                        && grade <= reflection.maxGrade() && random.nextInt(PERCENT) < reflection.percent());
        if (reflected) {
            return caster;
        }
        return fight.buffs(target.id()).stream()
                .filter(buff -> buff.effect() instanceof Buff.Effect.Sacrifice)
                .map(buff -> fight.fighter(buff.casterId())).flatMap(Optional::stream)
                .filter(Fighter::alive).filter(protector -> protector.id() != target.id())
                .findFirst().orElse(target);
    }

    /** Vrai si l'effet peut partir : à ce tour de table, d'un lanceur de ce camp, avec ces cartes et ces blessures. */
    private static boolean happens(Fight fight, Fighter caster, EffectTargets allowed) {
        Fighter current = fight.fighter(caster.id()).orElse(caster);
        return allowed.acceptsRound(fight.round()) && allowed.acceptsCasterOf(fight.alignment(caster.id()))
                && allowed.acceptsCards(fight.cards(caster.id())) && allowed.acceptsWounds(current.wounds());
    }

    /**
     * Les combattants que l'effet touche : ceux de sa zone que ses drapeaux de cible acceptent (Guide de Bravoure
     * ne touche que le camp du lanceur), ou le lanceur seul, même hors zone, pour un effet qui ne vise que lui.
     */
    static List<Fighter> targets(Fight fight, FightGrid grid, Fighter caster, SpellEffect effect, int targetCell) {
        EffectTargets allowed = effect.targets();
        if (!happens(fight, caster, allowed)) {
            return List.of();
        }
        if (allowed.onlyCaster()) {
            return List.of(caster);
        }
        if (!allowed.acceptsAim(targetCell == caster.cellId())) {
            return List.of();
        }
        return grid.area(effect.area(), caster.cellId(), targetCell).stream()
                .map(fight::fighterAt).flatMap(Optional::stream)
                .filter(target -> allowed.accepts(target.id() == caster.id(), target.team() == caster.team(),
                        fight.isSummon(target.id())))
                .toList();
    }
}
