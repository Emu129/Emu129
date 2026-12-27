package fr.emu129.domain.fight;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.random.RandomGenerator;

import fr.emu129.domain.spell.EffectTargets;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Lance un sort dans un combat : vérifie qu'il peut partir, tire le coup critique ou l'échec critique, puis
 * applique ses effets à tous les combattants debout dans chaque zone, alliés compris, comme en 1.29, sauf pour
 * les effets qui ne visent qu'un camp ou que le lanceur (voir {@link EffectTargets}).
 *
 * <p>Les effets qui durent (poisons, bonus et malus, retraits de PA ou de PM, armures, renvois, états) sont posés
 * sur leur cible et comptés en tours de celle-ci ; voir {@link Buff}. Poussées, attirances, téléportations et
 * échanges de places déplacent les combattants. Les invocations entrent dans l'ordre de jeu après leur
 * lanceur ; les pièges et les glyphes restent au sol (voir {@link Mark}).
 */
public final class SpellCasting {

    private static final int PERCENT = 100;
    private static final int ELEMENTAL_ARMOR = 265;
    /** Les armures de Féca et l'élément dont chacune protège ; le client ne le dit que dans leur description. */
    private static final Map<Integer, Set<Element>> ARMOR_ELEMENTS = Map.of(
            1, Set.of(Element.FIRE),
            6, Set.of(Element.EARTH, Element.NEUTRAL),
            14, Set.of(Element.AIR),
            18, Set.of(Element.WATER));
    /** Poison Paralysant du Sadida et de son Dopeul : les poisons de PA des monstres, eux, sont fixes. */
    private static final Set<Integer> PARALYSING_POISONS = Set.of(200, 2143);
    /** Châtiment Vitalesque : le client y note l'effet « PDV rendus », sa description dit « augmente la vitalité ». */
    private static final int LIFE_GIVEN_BACK = 108;
    private static final int VITALITY_GAINED = 125;

    private SpellCasting() {
    }

    public static Outcome cast(Fight fight, FightGrid grid, long casterId, int spellId, int targetCell,
                               RandomGenerator random) {
        Objects.requireNonNull(fight, "fight");
        Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(random, "random");
        Optional<CastRefusal> refusal = fight.castRefusal(casterId, spellId, targetCell, grid);
        if (refusal.isPresent()) {
            return new Outcome.Refused(refusal.get());
        }
        Fighter caster = fight.fighter(casterId).orElseThrow();
        return castLevel(fight, grid, caster, caster.spell(spellId).orElseThrow(), targetCell, random);
    }

    /**
     * Un coup d'arme (ou à mains nues) : comme un sort, avec le coût, la portée, les taux et les effets de l'arme
     * portée (voir {@link Weapon}), ou du coup de poing {@code bareHands} sans arme. L'échec critique termine le
     * tour.
     *
     * @param bareHands le coup de poing (sort 0), pour un combattant sans arme
     */
    public static Outcome closeCombat(Fight fight, FightGrid grid, long casterId, SpellLevel bareHands,
                                      int targetCell, RandomGenerator random) {
        Objects.requireNonNull(fight, "fight");
        Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(bareHands, "bareHands");
        Objects.requireNonNull(random, "random");
        Optional<Fighter> found = fight.fighter(casterId);
        if (found.isEmpty()) {
            return new Outcome.Refused(CastRefusal.NOT_YOUR_TURN);
        }
        SpellLevel level = closeCombatLevel(fight, found.get(), bareHands);
        Optional<CastRefusal> refusal = fight.closeCombatRefusal(casterId, level, targetCell, grid);
        if (refusal.isPresent()) {
            return new Outcome.Refused(refusal.get());
        }
        return castLevel(fight, grid, found.get(), level, targetCell, random);
    }

    /** Le coup d'arme du combattant : son arme, avec son habileté et ses maîtrises, ou le coup de poing. */
    static SpellLevel closeCombatLevel(Fight fight, Fighter caster, SpellLevel bareHands) {
        if (!(caster.combatant() instanceof Combatant.Player player) || player.weapon().isEmpty()) {
            return bareHands;
        }
        Weapon weapon = player.weapon().get();
        int mastery = fight.buffs(caster.id()).stream().map(Buff::effect)
                .filter(effect -> effect instanceof Buff.Effect.WeaponMastery found
                        && found.weaponTypeId() == weapon.typeId())
                .mapToInt(effect -> ((Buff.Effect.WeaponMastery) effect).percent()).sum();
        return weapon.asSpellLevel(Weapon.ability(player.character().breed(), weapon.typeId()) + mastery);
    }

    private static Outcome castLevel(Fight fight, FightGrid grid, Fighter caster, SpellLevel level, int targetCell,
                                     RandomGenerator random) {
        long casterId = caster.id();
        fight.recordCast(casterId, level, targetCell);
        List<Event> events = new ArrayList<>();
        int failureRate = criticalFailureRate(level.criticalFailureRate(),
                fight.bonus(casterId, Statistic.CRITICAL_FAILURES));
        if (failureRate > 0 && random.nextInt(failureRate) == 0) {
            return new Outcome.Cast(level, targetCell, Kind.CRITICAL_FAILURE, events,
                    level.criticalFailureEndsTurn());
        }
        int criticalRate = FightFormulas.criticalRate(level.criticalHitRate(), caster.stats());
        boolean critical = criticalRate > 0 && random.nextInt(criticalRate) == 0;
        List<SpellEffect> effects = critical && !level.criticalEffects().isEmpty()
                ? level.criticalEffects() : level.effects();
        for (SpellEffect effect : drawn(effects, random)) {
            apply(fight, grid, caster, level.spellId(), effect, targetCell, random, events);
        }
        return new Outcome.Cast(level, targetCell, critical ? Kind.CRITICAL_HIT : Kind.NORMAL, events, false);
    }

    /**
     * Les effets d'un lancer. Ceux qui ont une chance de partir s'excluent : un seul est tiré, selon leurs chances
     * (Bluff frappe à l'eau ou à l'air, un sort de Xélor rend 1 PA 10 % du temps et rien les 90 autres). Seul de son
     * espèce, un tel effet part ou non.
     */
    static List<SpellEffect> drawn(List<SpellEffect> effects, RandomGenerator random) {
        List<SpellEffect> uncertain = effects.stream().filter(effect -> effect.chance() > 0).toList();
        if (uncertain.isEmpty()) {
            return effects;
        }
        int total = uncertain.stream().mapToInt(SpellEffect::chance).sum();
        int left = random.nextInt(uncertain.size() == 1 ? PERCENT : total);
        SpellEffect chosen = null;
        for (SpellEffect effect : uncertain) {
            if (left >= 0 && left < effect.chance()) {
                chosen = effect;
            }
            left -= effect.chance();
        }
        List<SpellEffect> drawn = new ArrayList<>();
        for (SpellEffect effect : effects) {
            // le même objet : deux effets identiques ne partent pas ensemble
            if (effect.chance() <= 0 || effect == chosen) {
                drawn.add(effect);
            }
        }
        return List.copyOf(drawn);
    }

    /** Le n du « 1 chance sur n » d'échec critique : chaque bonus d'échecs critiques le rapproche de 1. */
    static int criticalFailureRate(int baseRate, int bonus) {
        if (baseRate <= 0) {
            return 0;
        }
        return Math.max(1, baseRate - bonus);
    }

    private static void apply(Fight fight, FightGrid grid, Fighter caster, int spellId, SpellEffect effect,
                              int targetCell,
                              RandomGenerator random, List<Event> events) {
        Optional<EffectKind> found = EffectKind.of(effect.effectId());
        if (found.isEmpty()) {
            return;
        }
        EffectKind kind = found.get();
        if (kind instanceof EffectKind.SelfDamage) {
            hurt(fight, caster, caster, Element.NEUTRAL, roll(fight, caster.id(), effect, random), false, random,
                    events);
            return;
        }
        if (kind instanceof EffectKind.Summon summon) {
            summon(fight, grid, caster, effect, targetCell, summon.playing(), events);
            return;
        }
        if (kind instanceof EffectKind.Trap || kind instanceof EffectKind.Glyph) {
            mark(fight, grid, caster, effect, targetCell, kind instanceof EffectKind.Trap, events);
            return;
        }
        if (kind instanceof EffectKind.Double) {
            summonDouble(fight, grid, caster, targetCell, events);
            return;
        }
        if (kind instanceof EffectKind.Throw) {
            throwCarried(fight, grid, caster, targetCell, events);
            return;
        }
        if (kind instanceof EffectKind.NoEffect) {
            return;
        }
        if (kind instanceof EffectKind.Resurrect) {
            resurrect(fight, grid, caster, effect, targetCell, random, events);
            return;
        }
        if (kind instanceof EffectKind.BackToStart) {
            backToStart(fight, events);
            return;
        }
        if (kind instanceof EffectKind.PushTowardTarget) {
            pushTowardTarget(fight, grid, caster, targetCell, random, events);
            return;
        }
        if (kind instanceof EffectKind.Teleport) {
            if (grid.walkable(targetCell) && fight.fighterAt(targetCell).isEmpty()) {
                fight.relocate(caster.id(), targetCell);
                events.add(new Event.Teleported(caster.id(), targetCell));
            }
            return;
        }
        if (kind instanceof EffectKind.BoostSpell) {
            // Colère de Iop : le bonus va à celui qui lance le sort, pas à ceux qu'il frappe
            addBuff(fight, caster, new Buff(caster.id(), spellId, effect, turns(fight, caster, effect),
                    new Buff.Effect.SpellBoost(effect.param1(), effect.param3())), events);
            return;
        }
        if (kind instanceof EffectKind.Reveal) {
            revealTraps(fight, grid, caster, effect, targetCell, events);
        }
        List<Fighter> targets = targets(fight, grid, caster, effect, targetCell);
        for (Fighter target : targets) {
            Fighter current = fight.fighter(target.id()).orElse(target);
            Fighter source = fight.fighter(caster.id()).orElse(caster);
            if (current.dead()) {
                continue;
            }
            switch (kind) {
                case EffectKind.Push push -> push(fight, grid, source, current, targetCell, roll(effect, random),
                        random, events);
                case EffectKind.Pull pull -> pull(fight, grid, source, current, roll(effect, random), events);
                case EffectKind.Swap swap -> swap(fight, source, current, events);
                default -> applyTo(fight, grid, source, current, spellId, effect, kind, random, events);
            }
        }
    }

    /**
     * Les combattants que l'effet touche : ceux de sa zone que ses drapeaux de cible acceptent (Guide de Bravoure
     * ne touche que le camp du lanceur), ou le lanceur seul, même hors zone, pour un effet qui ne vise que lui.
     */
    static List<Fighter> targets(Fight fight, FightGrid grid, Fighter caster, SpellEffect effect, int targetCell) {
        EffectTargets allowed = effect.targets();
        if (allowed.onlyCaster()) {
            return List.of(caster);
        }
        return grid.area(effect.area(), caster.cellId(), targetCell).stream()
                .map(fight::fighterAt).flatMap(Optional::stream)
                .filter(target -> allowed.accepts(target.id() == caster.id(), target.team() == caster.team(),
                        fight.isSummon(target.id())))
                .toList();
    }

    private static void applyTo(Fight fight, FightGrid grid, Fighter caster, Fighter hit, int spellId,
                                SpellEffect effect, EffectKind kind, RandomGenerator random, List<Event> events) {
        boolean lasting = effect.duration() != 0;
        Fighter target = hit;
        if (kind.hurts() && !lasting && caster.id() != hit.id()) {
            if (dodges(fight, grid, caster, hit, random, events)) {
                return;
            }
            target = redirected(fight, caster, hit, spellId, random);
        }
        int roll = roll(fight, caster.id(), effect, random);
        if (kind instanceof EffectKind.Damage || kind instanceof EffectKind.LifeSteal) {
            roll += fight.buffs(caster.id()).stream().map(Buff::effect)
                    .filter(found -> found instanceof Buff.Effect.SpellBoost boost && boost.spellId() == spellId)
                    .mapToInt(found -> ((Buff.Effect.SpellBoost) found).amount()).sum();
        }
        switch (kind) {
            case EffectKind.Damage damage when lasting -> poison(fight, caster, target, spellId, effect,
                    Optional.of(damage.element()), events);
            case EffectKind.LifeSteal steal when lasting -> poison(fight, caster, target, spellId, effect,
                    Optional.of(steal.element()), events);
            case EffectKind.Heal heal when lasting -> poison(fight, caster, target, spellId, effect, Optional.empty(), events);
            case EffectKind.Damage damage -> hurt(fight, caster, target, damage.element(), roll, false, random,
                    events);
            case EffectKind.LifeSteal steal -> hurt(fight, caster, target, steal.element(), roll, true, random,
                    events);
            case EffectKind.Heal heal -> heal(fight, target, FightFormulas.heal(roll, caster.stats()), events);
            case EffectKind.FixedHeal heal -> heal(fight, target, roll, events);
            case EffectKind.FixedSteal steal -> {
                int lost = loseLife(fight, target, roll, events);
                heal(fight, caster, lost, events);
            }
            case EffectKind.MissingLifeDamage damage -> {
                int missing = Math.max(0, caster.maxLife() - caster.life());
                loseLife(fight, target, FightFormulas.afterResistances(missing * roll / PERCENT, damage.element(),
                        target), Optional.of(damage.element()), events);
            }
            case EffectKind.PunishmentDamage punishment -> loseLife(fight, target, FightFormulas.afterResistances(
                    punishmentDamage(caster.life(), caster.maxLife(), roll), Element.NEUTRAL, target),
                    Optional.of(Element.NEUTRAL), events);
            case EffectKind.HealOnAttack heal -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.HealOnAttack(effect.param3() > 0
                    ? effect.param3() : PERCENT)), events);
            case EffectKind.TriggeredSpell triggered -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.TriggeredSpell(effect.param1(),
                    Math.max(1, effect.param2()))), events);
            case EffectKind.StealKamas steal -> {
                if (target.id() != caster.id() && roll > 0) {
                    events.add(new Event.KamasStolen(caster.id(), target.id(), roll));
                }
            }
            case EffectKind.CasterLifeDamage damage when lasting -> addBuff(fight, target, new Buff(caster.id(),
                    spellId, effect, turns(fight, target, effect), new Buff.Effect.CasterLifePoison(damage.element())),
                    events);
            case EffectKind.CasterLifeDamage damage -> {
                int dealt = FightFormulas.afterResistances(caster.life() * roll / PERCENT, damage.element(),
                        target);
                loseLife(fight, target, dealt, Optional.of(damage.element()), events);
            }
            case EffectKind.GiveLife give -> {
                int given = caster.life() * roll / PERCENT;
                if (target.id() != caster.id() && given > 0 && given < caster.life()) {
                    loseLife(fight, caster, given, events);
                    heal(fight, target, given, events);
                }
            }
            case EffectKind.Modify modify -> {
                Buff buff = new Buff(caster.id(), spellId, effect, turns(fight, target, effect),
                        new Buff.Effect.Modifier(modify.statistic(), modify.sign() * roll));
                addBuff(fight, target, buff, events);
            }
            case EffectKind.RemovePoints remove -> removePoints(fight, caster, target, spellId, effect, remove.actionPoints(),
                    remove.dodgeable(), roll, false, random, events);
            case EffectKind.StealPoints steal -> removePoints(fight, caster, target, spellId, effect, steal.actionPoints(),
                    true, roll, true, random, events);
            case EffectKind.Armor armor -> addBuff(fight, target, new Buff(caster.id(), spellId,
                    effect, turns(fight, target, effect), armor(spellId, effect, roll, caster, target)), events);
            case EffectKind.Reflect reflect -> addBuff(fight, target, new Buff(caster.id(), spellId,
                    effect, turns(fight, target, effect), new Buff.Effect.Reflect(
                    roll * (PERCENT + Math.max(0, caster.stats().wisdom())) / PERCENT)), events);
            case EffectKind.Tame tame -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.Taming(roll)), events);
            case EffectKind.CaptureSouls capture -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.SoulCapture(roll)), events);
            case EffectKind.AddState state -> {
                if (!fight.states(target.id()).contains(effect.param3())) {
                    addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                            turns(fight, target, effect), new Buff.Effect.State(effect.param3())), events);
                }
            }
            case EffectKind.RemoveState state -> {
                if (fight.removeState(target.id(), effect.param3())) {
                    events.add(new Event.StateRemoved(target.id(), effect.param3()));
                }
            }
            case EffectKind.Dispel dispel -> {
                if (!fight.removeBuffs(target.id()).isEmpty()) {
                    events.add(new Event.BuffsRemoved(target.id()));
                }
            }
            case EffectKind.SkipTurn skip -> {
                fight.skipNextTurn(target.id());
                events.add(new Event.TurnSkipped(target.id()));
            }
            case EffectKind.Kill kill -> {
                fight.kill(target.id());
                events.add(new Event.Died(target.id()));
                fight.dropSummonsOf(target.id()).forEach(summon -> events.add(new Event.Died(summon)));
            }
            case EffectKind.Invisibility invisibility -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.Invisible()), events);
            case EffectKind.Reveal reveal -> {
                if (target.team() != caster.team() && fight.reveal(target.id())) {
                    events.add(new Event.Revealed(target.id()));
                }
            }
            case EffectKind.MultiplyDamage multiply -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.DamageMultiplier(Math.max(1, roll))), events);
            case EffectKind.WeaponMastery mastery -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.WeaponMastery(effect.param1(), effect.param2())),
                    events);
            case EffectKind.BoostSpell boost -> {
                // le lanceur seul, avant la boucle des cibles
            }
            case EffectKind.DodgeHits dodge -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.Dodge(effect.param1(), effect.param2())), events);
            case EffectKind.ReflectSpells reflect -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.SpellReflection(effect.param2(),
                    effect.param3() > 0 ? effect.param3() : PERCENT)), events);
            case EffectKind.Sacrifice sacrifice -> {
                if (target.id() != caster.id()) {
                    addBuff(fight, target, new Buff(caster.id(), spellId, effect, turns(fight, target, effect),
                            new Buff.Effect.Sacrifice()), events);
                }
            }
            case EffectKind.Erosion erosion -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.Erosion(roll)), events);
            case EffectKind.StealStatistic steal -> stealStatistic(fight, caster, target, spellId, effect, steal, roll,
                    events);
            case EffectKind.ActionPointPoison poison -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), actionPointPoison(caster, spellId, effect)),
                    events);
            case EffectKind.Gamble gamble -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.Gamble(effect.param3(), effect.param1(),
                    effect.param2())), events);
            case EffectKind.FixedRolls rolls -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.FixedRolls(rolls.maximized())), events);
            case EffectKind.Punishment punishment -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.Punishment(effect.param1(), effect.param2(),
                    effect.param3())), events);
            case EffectKind.Appearance appearance -> addBuff(fight, target, new Buff(caster.id(), spellId, effect,
                    turns(fight, target, effect), new Buff.Effect.Appearance(effect.param3() > 0 ? effect.param3()
                    : target.combatant().gfxId(), target.combatant().gfxId())), events);
            case EffectKind.KillAndSummon replace -> {
                int cell = target.cellId();
                fight.kill(target.id());
                events.add(new Event.Died(target.id()));
                fight.dropSummonsOf(target.id()).forEach(summon -> events.add(new Event.Died(summon)));
                summon(fight, grid, caster, effect, cell, true, events);
            }
            case EffectKind.Carry carry -> {
                if (target.id() != caster.id() && !fight.isRooted(target.id()) && fight.carry(caster.id(), target.id())) {
                    events.add(new Event.Carried(caster.id(), target.id()));
                }
            }
            case EffectKind.Double clone -> {
                // le lanceur seul, avant la boucle des cibles
            }
            case EffectKind.Throw thrown -> {
                // sur la case visée, avant la boucle des cibles
            }
            case EffectKind.SelfDamage self -> {
                // appliqué une seule fois, au lanceur, avant la boucle des cibles
            }
            case EffectKind.Teleport teleport -> {
                // le lanceur seul, avant la boucle des cibles
            }
            case EffectKind.NoEffect none -> {
                // rien à faire : voir NoEffect
            }
            case EffectKind.Resurrect resurrect -> {
                // sur la case visée, avant la boucle des cibles
            }
            case EffectKind.BackToStart back -> {
                // tout le monde, avant la boucle des cibles
            }
            case EffectKind.PushTowardTarget push -> {
                // le voisin du lanceur, avant la boucle des cibles
            }
            case EffectKind.Summon summon -> {
                // sur la case visée, avant la boucle des cibles
            }
            case EffectKind.Trap trap -> {
                // sur la case visée, avant la boucle des cibles
            }
            case EffectKind.Glyph glyph -> {
                // sur la case visée, avant la boucle des cibles
            }
            case EffectKind.Push push -> {
                // déplacements : avant applyTo
            }
            case EffectKind.Pull pull -> {
                // déplacements : avant applyTo
            }
            case EffectKind.Swap swap -> {
                // déplacements : avant applyTo
            }
        }
    }

    /**
     * Poussée : la cible recule de {@code cells} cases, en s'éloignant du lanceur si elle est sur la case visée,
     * du centre de la zone sinon. Arrêtée par un obstacle ou un combattant, elle perd de la vie pour chaque case
     * qui lui restait à faire.
     */
    private static void push(Fight fight, FightGrid grid, Fighter caster, Fighter target, int targetCell, int cells,
                             RandomGenerator random, List<Event> events) {
        int origin = target.cellId() == targetCell ? caster.cellId() : targetCell;
        if (origin == target.cellId() || fight.isRooted(target.id())) {
            return;
        }
        int[] step = step(grid, origin, target.cellId());
        int moved = slide(fight, grid, target, step, cells, events);
        int remaining = cells - moved;
        if (remaining > 0) {
            loseLife(fight, fight.fighter(target.id()).orElse(target),
                    FightFormulas.pushDamage(remaining, caster.level(), random), events);
        }
    }

    /** Attirance : la cible avance de {@code cells} cases vers le lanceur, jusqu'au premier obstacle. */
    private static void pull(Fight fight, FightGrid grid, Fighter caster, Fighter target, int cells,
                             List<Event> events) {
        if (caster.id() != target.id() && caster.cellId() != target.cellId() && !fight.isRooted(target.id())) {
            slide(fight, grid, target, step(grid, target.cellId(), caster.cellId()), cells, events);
        }
    }

    /** Le lanceur et la cible échangent leurs places. */
    private static void swap(Fight fight, Fighter caster, Fighter target, List<Event> events) {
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
    private static void pushTowardTarget(Fight fight, FightGrid grid, Fighter caster, int targetCell,
                                         RandomGenerator random, List<Event> events) {
        int distance = grid.distance(caster.cellId(), targetCell) - 1;
        if (distance < 1) {
            return;
        }
        int[] step = step(grid, caster.cellId(), targetCell);
        Optional<Fighter> pushed = grid.cellAt(grid.x(caster.cellId()) + step[0], grid.y(caster.cellId()) + step[1])
                .flatMap(fight::fighterAt);
        if (pushed.isEmpty() || fight.isRooted(pushed.get().id())) {
            return;
        }
        int moved = slide(fight, grid, pushed.get(), step, distance, events);
        if (distance - moved > 0) {
            loseLife(fight, fight.fighter(pushed.get().id()).orElse(pushed.get()),
                    FightFormulas.pushDamage(distance - moved, caster.level(), random), events);
        }
    }

    /**
     * Raulebaque : chacun retourne sur sa cellule du début du combat ; si quelqu'un l'occupe, ils échangent leurs
     * places. Les invocations, qui n'en ont pas, restent où elles sont.
     */
    private static void backToStart(Fight fight, List<Event> events) {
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
     * Laisse spirituelle : le dernier allié tombé (hors invocations) se relève sur la case visée, si elle est
     * libre, avec param1 % de sa vie maximale.
     */
    private static void resurrect(Fight fight, FightGrid grid, Fighter caster, SpellEffect effect, int targetCell,
                                  RandomGenerator random, List<Event> events) {
        Optional<Fighter> fallen = fight.lastFallen(caster.team());
        if (fallen.isEmpty() || !grid.walkable(targetCell) || fight.fighterAt(targetCell).isPresent()) {
            return;
        }
        int life = Math.max(1, fallen.get().maxLife() * roll(effect, random) / PERCENT);
        if (fight.revive(fallen.get().id(), targetCell, life)) {
            events.add(new Event.Revived(caster.id(), fight.fighter(fallen.get().id()).orElseThrow(), fight.order()));
        }
    }

    /**
     * Punition : au plus fort à mi-vie, nul à vie pleine ou presque nulle :
     * {@code (cos(2π(vie/max − ½)) + 1)² / 4 × max × pourcentage / 100}.
     */
    static int punishmentDamage(int life, int maxLife, int percent) {
        if (maxLife <= 0 || percent <= 0) {
            return 0;
        }
        double base = Math.cos(2 * Math.PI * ((double) life / maxLife - 0.5)) + 1;
        return Math.max(0, (int) (base * base / 4 * maxLife * percent / PERCENT));
    }

    /** Fait glisser le combattant case par case dans cette direction ; renvoie le nombre de cases parcourues. */
    private static int slide(Fight fight, FightGrid grid, Fighter fighter, int[] step, int cells,
                             List<Event> events) {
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
    private static int[] step(FightGrid grid, int from, int to) {
        int dx = grid.x(to) - grid.x(from);
        int dy = grid.y(to) - grid.y(from);
        int sx = Math.abs(dx) >= Math.abs(dy) ? Integer.signum(dx) : 0;
        int sy = Math.abs(dy) >= Math.abs(dx) ? Integer.signum(dy) : 0;
        return new int[] {sx, sy};
    }

    /**
     * Invocation du monstre param1 au grade param2 sur la case visée, si elle est libre et que le lanceur peut
     * encore invoquer (les invocations statiques ne comptent pas).
     */
    private static void summon(Fight fight, FightGrid grid, Fighter caster, SpellEffect effect, int targetCell,
                               boolean playing, List<Event> events) {
        if (!grid.walkable(targetCell) || fight.fighterAt(targetCell).isPresent()
                || playing && !fight.canSummon(caster.id())) {
            return;
        }
        long id = fight.nextSummonId();
        fight.catalog().summon(effect.param1(), Math.max(1, effect.param2()), id, caster.team(), targetCell)
                .ifPresent(summoned -> {
                    fight.addSummon(summoned, caster.id(), playing);
                    events.add(new Event.Summoned(caster.id(), summoned, fight.order()));
                });
    }

    /** Repérage, Perception : les pièges adverses qui touchent la zone de l'effet se montrent au camp du lanceur. */
    private static void revealTraps(Fight fight, FightGrid grid, Fighter caster, SpellEffect effect, int targetCell,
                                    List<Event> events) {
        Set<Integer> area = Set.copyOf(grid.area(effect.area(), caster.cellId(), targetCell));
        fight.marks().stream()
                .filter(mark -> mark.trap() && mark.team() != caster.team())
                .filter(mark -> mark.cells().stream().anyMatch(area::contains))
                .forEach(mark -> events.add(new Event.MarkRevealed(mark)));
    }

    /** Piège ou glyphe : le sort param1 au niveau param2, couleur param3, sur la zone de l'effet. */
    private static void mark(Fight fight, FightGrid grid, Fighter caster, SpellEffect effect, int targetCell,
                             boolean trap, List<Event> events) {
        Optional<SpellLevel> spell = fight.catalog().spellLevel(effect.param1(), Math.max(1, effect.param2()));
        if (spell.isEmpty() || !grid.walkable(targetCell)) {
            return;
        }
        int turns = effect.duration() + (fight.isTurnOf(caster.id()) ? 1 : 0);
        Mark mark = new Mark(caster.id(), caster.team(), targetCell,
                Set.copyOf(grid.area(effect.area(), caster.cellId(), targetCell)), effect.area().size(),
                effect.param3(), spell.get(), trap, Math.max(1, turns));
        fight.addMark(mark);
        events.add(new Event.MarkPlaced(mark));
    }

    /**
     * Le combattant vient d'arriver sur sa cellule : s'il entre dans un piège, celui-ci disparaît et lance son
     * sort autour de lui.
     *
     * @return le piège déclenché et ce qu'il a fait ; vide s'il n'y en avait pas
     */
    public static Optional<TrapTriggered> enterCell(Fight fight, FightGrid grid, long fighterId,
                                                    RandomGenerator random) {
        Optional<Fighter> fighter = fight.fighter(fighterId).filter(Fighter::alive);
        Optional<Mark> trap = fighter.flatMap(found -> fight.trapAt(found.cellId()));
        if (trap.isEmpty()) {
            return Optional.empty();
        }
        Mark mark = trap.get();
        fight.removeMark(mark);
        Fighter caster = fight.fighter(mark.casterId()).orElse(fighter.get());
        List<Event> events = new ArrayList<>();
        for (SpellEffect effect : drawn(mark.spell().effects(), random)) {
            applyFrom(fight, grid, trapper(fight, caster), mark.cellId(), mark.spell().spellId(), effect,
                    mark.cellId(), random, events, true);
        }
        return Optional.of(new TrapTriggered(fighterId, mark, events));
    }

    /**
     * Le poseur d'un piège tel que le piège frappe : ses dommages de pièges (fixes et en %) s'ajoutent à ses
     * dommages.
     */
    private static Fighter trapper(Fight fight, Fighter caster) {
        Fighter current = fight.fighter(caster.id()).orElse(caster);
        Gear gear = fight.gear(current.id());
        if (gear.trapDamage() == 0 && gear.trapDamagePercent() == 0) {
            return current;
        }
        FighterStats s = current.stats();
        return current.withStats(new FighterStats(s.strength(), s.intelligence(), s.chance(), s.agility(),
                s.damage() + gear.trapDamage(), s.damagePercent() + gear.trapDamagePercent(), s.heals(),
                s.criticalHits(), s.range(), s.neutralReduction(), s.earthReduction(), s.fireReduction(),
                s.waterReduction(), s.airReduction(), s.wisdom(), s.prospection()));
    }

    /** Un sort lancé depuis une case (piège, glyphe) plutôt que depuis le lanceur. */
    private static void applyFrom(Fight fight, FightGrid grid, Fighter caster, int originCell, int spellId,
                                  SpellEffect effect, int targetCell, RandomGenerator random, List<Event> events) {
        applyFrom(fight, grid, caster, originCell, spellId, effect, targetCell, random, events, false);
    }

    /** @param asGiven le lanceur tel quel (poseur de piège renforcé), sans le relire dans le combat */
    private static void applyFrom(Fight fight, FightGrid grid, Fighter caster, int originCell, int spellId,
                                  SpellEffect effect, int targetCell, RandomGenerator random, List<Event> events,
                                  boolean asGiven) {
        Optional<EffectKind> kind = EffectKind.of(effect.effectId());
        if (kind.isEmpty()) {
            return;
        }
        for (int cell : grid.area(effect.area(), originCell, targetCell)) {
            Optional<Fighter> target = fight.fighterAt(cell);
            if (target.isPresent()) {
                Fighter source = asGiven ? caster : fight.fighter(caster.id()).orElse(caster);
                switch (kind.get()) {
                    case EffectKind.Push push -> push(fight, grid, source.at(originCell), target.get(),
                            targetCell, roll(effect, random), random, events);
                    default -> applyTo(fight, grid, source, target.get(), spellId, effect, kind.get(), random,
                            events);
                }
            }
        }
    }

    /** Esquive au contact : le coup ne porte pas, la cible recule. */
    private static boolean dodges(Fight fight, FightGrid grid, Fighter caster, Fighter target, RandomGenerator random,
                                  List<Event> events) {
        if (!grid.adjacent(caster.cellId(), target.cellId())) {
            return false;
        }
        for (Buff buff : fight.buffs(target.id())) {
            if (buff.effect() instanceof Buff.Effect.Dodge dodge && random.nextInt(PERCENT) < dodge.percent()) {
                slide(fight, grid, target, step(grid, caster.cellId(), target.cellId()), dodge.cells(), events);
                return true;
            }
        }
        return false;
    }

    /**
     * Qui encaisse vraiment un sort qui blesse : le lanceur lui-même si la cible renvoie les sorts de ce niveau,
     * celui qui se sacrifie pour elle s'il y en a un.
     */
    private static Fighter redirected(Fight fight, Fighter caster, Fighter target, int spellId,
                                      RandomGenerator random) {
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

    /** Double : une copie du lanceur, sans sorts, sur la case visée si elle est libre. */
    private static void summonDouble(Fight fight, FightGrid grid, Fighter caster, int targetCell,
                                     List<Event> events) {
        if (!grid.walkable(targetCell) || fight.fighterAt(targetCell).isPresent() || !fight.canSummon(caster.id())) {
            return;
        }
        Fighter copy = new Fighter(fight.nextSummonId(), caster.team(), caster.combatant(), caster.level(),
                targetCell, caster.life(), caster.life(), caster.actionPoints(), caster.movementPoints(),
                caster.initiative(), caster.resistances(), caster.stats(), Map.of(), true, false);
        fight.addSummon(copy, caster.id(), true);
        events.add(new Event.Summoned(caster.id(), copy, fight.order()));
    }

    /** Le lanceur jette celui qu'il porte sur la case visée, si elle est libre. */
    private static void throwCarried(Fight fight, FightGrid grid, Fighter caster, int targetCell,
                                     List<Event> events) {
        Optional<Long> carried = fight.carriedBy(caster.id());
        if (carried.isEmpty() || !grid.walkable(targetCell) || fight.fighterAt(targetCell).isPresent()) {
            return;
        }
        fight.throwCarried(caster.id(), targetCell);
        events.add(new Event.Thrown(caster.id(), carried.get(), targetCell));
    }

    /** Poison Paralysant : des dommages de feu, que l'intelligence et les % de dommages du lanceur augmentent. */
    private static Buff.Effect.ActionPointPoison actionPointPoison(Fighter caster, int spellId, SpellEffect effect) {
        int percent = PARALYSING_POISONS.contains(spellId)
                ? Math.max(0, caster.stats().intelligence()) + Math.max(0, caster.stats().damagePercent()) : 0;
        return new Buff.Effect.ActionPointPoison(Math.max(1, effect.param1()), effect.param2(), percent);
    }

    /**
     * Armure (265) : elle suit les caractéristiques de son lanceur, et celles des Fécas ne protègent que de leur
     * élément. Réduction des dommages (105) : tous les éléments, d'après les caractéristiques de celui qui la porte.
     */
    private static Buff.Effect.Armor armor(int spellId, SpellEffect effect, int value, Fighter caster, Fighter target) {
        if (effect.effectId() == ELEMENTAL_ARMOR) {
            return new Buff.Effect.Armor(value, ARMOR_ELEMENTS.getOrDefault(spellId, Buff.Effect.Armor.EVERY_ELEMENT),
                    caster.stats());
        }
        return new Buff.Effect.Armor(value, Buff.Effect.Armor.EVERY_ELEMENT, target.stats());
    }

    private static void poison(Fight fight, Fighter caster, Fighter target, int spellId, SpellEffect effect,
                               Optional<Element> element, List<Event> events) {
        addBuff(fight, target, new Buff(caster.id(), spellId, effect, turns(fight, target, effect),
                new Buff.Effect.Poison(element, caster.stats())), events);
    }

    private static void addBuff(Fight fight, Fighter target, Buff buff, List<Event> events) {
        fight.addBuff(target.id(), buff);
        events.add(new Event.BuffAdded(target.id(), buff));
    }

    /**
     * Retrait (ou vol) de PA ou de PM : un malus sur la cible pour la durée de l'effet, au moins jusqu'à la fin
     * de son prochain tour. Un vol donne au lanceur ce que la cible a perdu.
     */
    private static void removePoints(Fight fight, Fighter caster, Fighter target, int spellId, SpellEffect effect,
                                     boolean actionPoints, boolean dodgeable, int amount, boolean steal,
                                     RandomGenerator random, List<Event> events) {
        int total = actionPoints ? target.actionPoints() : target.movementPoints();
        boolean playing = fight.isTurnOf(target.id());
        int current = playing ? (actionPoints ? fight.remainingActionPoints() : fight.remainingMovementPoints())
                : total;
        int lost = Math.min(amount, Math.max(0, current));
        if (dodgeable) {
            int dodge = actionPoints ? target.resistances().dodgeActionPoints()
                    : target.resistances().dodgeMovementPoints();
            lost = FightFormulas.pointsLost(amount, caster.stats().wisdom(), dodge, current, total, random);
            if (lost < amount) {
                events.add(new Event.PointsDodged(target.id(), actionPoints, amount - lost));
            }
        }
        if (lost <= 0) {
            return;
        }
        Statistic statistic = actionPoints ? Statistic.ACTION_POINTS : Statistic.MOVEMENT_POINTS;
        addBuff(fight, target, new Buff(caster.id(), spellId, effect, turns(fight, target, effect),
                new Buff.Effect.Modifier(statistic, -lost)), events);
        if (steal && target.id() != caster.id()) {
            Fighter thief = fight.fighter(caster.id()).orElse(caster);
            addBuff(fight, thief, new Buff(caster.id(), spellId, effect,
                    turns(fight, thief, effect), new Buff.Effect.Modifier(statistic, lost)), events);
        }
    }

    /**
     * Tours que durera l'effet sur cette cible : un de plus si c'est son tour, pour ne pas le perdre à la fin de
     * celui-ci ; au moins un (un effet sans durée dure jusqu'à la fin de son prochain tour, ou de celui-ci) ;
     * sans fin pour une durée négative.
     */
    private static int turns(Fight fight, Fighter target, SpellEffect effect) {
        if (effect.duration() < 0) {
            return Buff.FOREVER;
        }
        return Math.max(1, effect.duration() + (fight.isTurnOf(target.id()) ? 1 : 0));
    }

    private static void heal(Fight fight, Fighter target, int amount, List<Event> events) {
        int healed = fight.heal(target.id(), amount);
        if (healed > 0) {
            events.add(new Event.LifeChanged(target.id(), healed));
        }
    }

    /** Vie perdue sans calcul ni élément : poussée, renvoi, don de vie. */
    private static int loseLife(Fight fight, Fighter target, int amount, List<Event> events) {
        return loseLife(fight, target, amount, Optional.empty(), events);
    }

    /** Vie perdue sans calcul : ni caractéristiques, ni armure. */
    private static int loseLife(Fight fight, Fighter target, int amount, Optional<Element> element,
                                List<Event> events) {
        int lost = fight.damage(target.id(), amount);
        events.add(new Event.LifeChanged(target.id(), -lost, element));
        if (lost > 0 && fight.fighter(target.id()).map(Fighter::dead).orElse(false)) {
            events.add(new Event.Died(target.id()));
            fight.dropSummonsOf(target.id()).forEach(summon -> events.add(new Event.Died(summon)));
        }
        return lost;
    }

    private static void hurt(Fight fight, Fighter caster, Fighter target, Element element, int roll,
                             boolean steal, RandomGenerator random, List<Event> events) {
        Fighter current = fight.fighter(target.id()).orElse(target);
        if (current.dead()) {
            return;
        }
        int multiplier = fight.buffs(caster.id()).stream().map(Buff::effect)
                .filter(Buff.Effect.DamageMultiplier.class::isInstance)
                .mapToInt(found -> ((Buff.Effect.DamageMultiplier) found).factor()).reduce(1, (a, b) -> a * b);
        int boosted = FightFormulas.damage(roll, element, caster.stats())
                + (element.physical() ? fight.bonus(caster.id(), Statistic.PHYSICAL_DAMAGE) : 0);
        int dealt = FightFormulas.afterResistances(Math.max(0, boosted) * multiplier, element, current);
        dealt = Math.max(0, dealt - fight.bonus(current.id(), element.physical()
                ? Statistic.PHYSICAL_REDUCTION : Statistic.MAGIC_REDUCTION));
        dealt = againstPlayer(fight, caster, current, element, dealt);
        for (Buff buff : fight.buffs(current.id())) {
            if (buff.effect() instanceof Buff.Effect.Gamble gamble && dealt > 0) {
                if (random.nextInt(PERCENT) < gamble.percent()) {
                    dealt *= Math.max(1, gamble.damageFactor());
                } else {
                    heal(fight, current, dealt * Math.max(0, gamble.healFactor()), events);
                    return;
                }
            }
        }
        int armor = total(fight, current.id(), Buff.Effect.Armor.class, found -> found.against(element));
        if (armor > 0 && dealt > 0) {
            int reduced = Math.min(armor, dealt);
            dealt -= reduced;
            events.add(new Event.DamageReduced(current.id(), reduced));
        }
        int lost = loseLife(fight, current, dealt, Optional.of(element), events);
        punish(fight, current.id(), lost, events);
        int healOnAttack = total(fight, current.id(), Buff.Effect.HealOnAttack.class, Buff.Effect.HealOnAttack::percent);
        if (healOnAttack > 0 && lost > 0 && caster.id() != current.id()) {
            heal(fight, caster, lost * healOnAttack / PERCENT, events);
        }
        int erosion = total(fight, current.id(), Buff.Effect.Erosion.class, Buff.Effect.Erosion::percent);
        if (erosion > 0 && lost > 0) {
            fight.erode(current.id(), lost * Math.min(PERCENT, erosion) / PERCENT);
        }
        if (steal && lost / 2 > 0) {
            heal(fight, caster, lost / 2, events);
        }
        int reflect = total(fight, current.id(), Buff.Effect.Reflect.class, Buff.Effect.Reflect::amount)
                + fight.gear(current.id()).damageReflection();
        if (reflect > 0 && lost > 0 && caster.id() != current.id()) {
            loseLife(fight, fight.fighter(caster.id()).orElse(caster), Math.min(reflect, lost), events);
        }
    }

    /**
     * Entre joueurs (défi, agression), les résistances de l'équipement aux coups des joueurs s'ajoutent : un
     * pourcentage puis une réduction fixe, pour un coup venu d'un joueur (ou de son invocation).
     */
    private static int againstPlayer(Fight fight, Fighter caster, Fighter target, Element element, int dealt) {
        if (fight.type() == FightType.PVM || dealt <= 0 || !fromPlayer(fight, caster)) {
            return dealt;
        }
        Gear gear = fight.gear(target.id());
        int percent = Math.min(PERCENT, gear.pvpPercent().of(element));
        return Math.max(0, dealt * (PERCENT - percent) / PERCENT - gear.pvpReduction().of(element));
    }

    private static boolean fromPlayer(Fight fight, Fighter caster) {
        long owner = fight.summonerOf(caster.id()).orElse(caster.id());
        return fight.fighter(owner).map(Fighter::isPlayer).orElse(false);
    }

    /**
     * Châtiment : les dommages reçus deviennent un bonus de la caractéristique choisie, jusqu'au maximum de
     * l'effet en tout tant que le châtiment dure.
     */
    private static void punish(Fight fight, long targetId, int lost, List<Event> events) {
        Optional<Fighter> target = fight.fighter(targetId).filter(Fighter::alive);
        if (lost <= 0 || target.isEmpty()) {
            return;
        }
        for (Buff buff : fight.buffs(targetId)) {
            if (!(buff.effect() instanceof Buff.Effect.Punishment punishment)) {
                continue;
            }
            int bonusId = punishment.statEffectId() == LIFE_GIVEN_BACK ? VITALITY_GAINED : punishment.statEffectId();
            if (!(EffectKind.modifier(bonusId) instanceof EffectKind.Modify modify)) {
                continue;
            }
            int gained = fight.buffs(targetId).stream()
                    .filter(found -> found.spellId() == buff.spellId() && found.casterId() == targetId
                            && found.effectId() == bonusId)
                    .map(Buff::effect).filter(Buff.Effect.Modifier.class::isInstance)
                    .mapToInt(found -> Math.abs(((Buff.Effect.Modifier) found).amount())).sum();
            int gain = Math.min(lost, punishment.max() - gained);
            if (gain <= 0) {
                continue;
            }
            SpellEffect bonus = new SpellEffect(bonusId, gain, 0, 0, punishment.turns(), 0, "",
                    buff.source().area());
            addBuff(fight, target.get(), new Buff(targetId, buff.spellId(), bonus,
                    turns(fight, target.get(), bonus), new Buff.Effect.Modifier(modify.statistic(),
                    modify.sign() * gain)), events);
        }
    }

    /** Vol de caractéristique : un malus sur la cible, le même bonus sur le lanceur. */
    private static void stealStatistic(Fight fight, Fighter caster, Fighter target, int spellId, SpellEffect effect,
                                       EffectKind.StealStatistic steal, int amount, List<Event> events) {
        if (amount <= 0 || target.id() == caster.id()) {
            return;
        }
        SpellEffect loss = new SpellEffect(steal.lossEffectId(), amount, 0, 0, effect.duration(), 0, "",
                effect.area());
        addBuff(fight, target, new Buff(caster.id(), spellId, loss, turns(fight, target, effect),
                new Buff.Effect.Modifier(steal.statistic(), -amount)), events);
        Fighter thief = fight.fighter(caster.id()).orElse(caster);
        SpellEffect gain = new SpellEffect(steal.gainEffectId(), amount, 0, 0, effect.duration(), 0, "",
                effect.area());
        addBuff(fight, thief, new Buff(caster.id(), spellId, gain, turns(fight, thief, effect),
                new Buff.Effect.Modifier(steal.statistic(), amount)), events);
    }

    private static <T extends Buff.Effect> int total(Fight fight, long fighterId, Class<T> type,
                                                     ToIntFunction<T> amount) {
        return fight.buffs(fighterId).stream().map(Buff::effect).filter(type::isInstance).map(type::cast)
                .mapToInt(amount).sum();
    }

    /**
     * Début du tour de ce combattant : ses poisons le blessent (ou le soignent), avec les caractéristiques de
     * leur lanceur au moment du sort.
     *
     * @return ce qui s'est passé, dans l'ordre
     */
    public static List<Event> startTurn(Fight fight, FightGrid grid, long fighterId, RandomGenerator random) {
        List<Event> events = new ArrayList<>();
        Optional<Fighter> standing = fight.fighter(fighterId).filter(Fighter::alive);
        for (Mark glyph : standing.map(found -> fight.glyphsAt(found.cellId())).orElse(List.of())) {
            Fighter caster = fight.fighter(glyph.casterId()).orElse(standing.get());
            int cell = fight.fighter(fighterId).orElseThrow().cellId();
            for (SpellEffect effect : drawn(glyph.spell().effects(), random)) {
                if (fight.fighter(fighterId).map(Fighter::alive).orElse(false)) {
                    applyFrom(fight, grid, caster, cell, glyph.spell().spellId(), effect, cell, random, events);
                }
            }
        }
        for (Buff buff : fight.buffs(fighterId)) {
            Optional<Fighter> carrier = fight.fighter(fighterId).filter(Fighter::alive);
            if (carrier.isEmpty()) {
                break;
            }
            if (buff.effect() instanceof Buff.Effect.TriggeredSpell triggered) {
                castOnStart(fight, grid, carrier.get(), triggered, random, events);
                continue;
            }
            if (buff.effect() instanceof Buff.Effect.CasterLifePoison poison) {
                // la vie du lanceur à cet instant : un lanceur tombé n'a plus rien à faire payer
                int casterLife = fight.fighter(buff.casterId()).filter(Fighter::alive).map(Fighter::life).orElse(0);
                int dealt = FightFormulas.afterResistances(casterLife * roll(buff.source(), random) / PERCENT,
                        poison.element(), carrier.get());
                if (dealt > 0) {
                    loseLife(fight, carrier.get(), dealt, Optional.of(poison.element()), events);
                }
                continue;
            }
            if (buff.effect() instanceof Buff.Effect.Poison poison) {
                int roll = roll(buff.source(), random);
                if (poison.element().isPresent()) {
                    Element element = poison.element().get();
                    int dealt = FightFormulas.afterResistances(FightFormulas.damage(roll, element,
                            poison.casterStats()), element, carrier.get());
                    loseLife(fight, carrier.get(), dealt, Optional.of(element), events);
                } else {
                    heal(fight, carrier.get(), FightFormulas.heal(roll, poison.casterStats()), events);
                }
            }
        }
        return events;
    }

    /** Mot Lotof : le porteur lance lui-même le sort de l'effet sur sa propre case. */
    private static void castOnStart(Fight fight, FightGrid grid, Fighter carrier, Buff.Effect.TriggeredSpell triggered,
                                    RandomGenerator random, List<Event> events) {
        Optional<SpellLevel> spell = fight.catalog().spellLevel(triggered.spellId(), triggered.grade());
        if (spell.isEmpty()) {
            return;
        }
        int cell = carrier.cellId();
        for (SpellEffect effect : drawn(spell.get().effects(), random)) {
            Optional<Fighter> caster = fight.fighter(carrier.id()).filter(Fighter::alive);
            if (caster.isPresent()) {
                applyFrom(fight, grid, caster.get(), cell, triggered.spellId(), effect, cell, random, events);
            }
        }
    }

    /**
     * Fin du tour de ce combattant, avant que ses effets perdent un tour : chaque poison de PA lui fait perdre de
     * la vie pour les PA dépensés pendant le tour, moins son armure et sa réduction physique.
     *
     * @return ce qui s'est passé, dans l'ordre
     */
    public static List<Event> endTurn(Fight fight, long fighterId) {
        List<Event> events = new ArrayList<>();
        int used = fight.actionPointsUsed();
        for (Buff buff : fight.buffs(fighterId)) {
            Optional<Fighter> carrier = fight.fighter(fighterId).filter(Fighter::alive);
            if (carrier.isEmpty() || !(buff.effect() instanceof Buff.Effect.ActionPointPoison poison)) {
                continue;
            }
            int lost = used / poison.actionPoints() * poison.life() * (PERCENT + poison.percent()) / PERCENT;
            int armor = total(fight, fighterId, Buff.Effect.Armor.class,
                    found -> found.coversEverything() ? found.against(Element.FIRE) : 0);
            int reduced = Math.min(Math.max(0, lost),
                    armor + Math.max(0, fight.bonus(fighterId, Statistic.PHYSICAL_REDUCTION)));
            if (reduced > 0) {
                events.add(new Event.DamageReduced(fighterId, reduced));
            }
            if (lost - reduced > 0) {
                loseLife(fight, carrier.get(), lost - reduced, events);
            }
        }
        return events;
    }

    /** Jet de ce lanceur : toujours au maximum sous Brokle, toujours au minimum sous Poisse. */
    private static int roll(Fight fight, long casterId, SpellEffect effect, RandomGenerator random) {
        Optional<Buff.Effect.FixedRolls> fixed = fight.buffs(casterId).stream().map(Buff::effect)
                .filter(Buff.Effect.FixedRolls.class::isInstance).map(Buff.Effect.FixedRolls.class::cast)
                .reduce((first, last) -> last);
        if (fixed.isPresent()) {
            return fixed.get().maximized() ? effect.max() : effect.min();
        }
        return roll(effect, random);
    }

    /** Jet entre le minimum et le maximum de l'effet ; le minimum seul quand il n'y a pas de maximum. */
    static int roll(SpellEffect effect, RandomGenerator random) {
        int min = effect.min();
        int max = effect.max();
        return max > min ? min + random.nextInt(max - min + 1) : min;
    }

    public enum Kind {
        NORMAL,
        CRITICAL_HIT,
        CRITICAL_FAILURE
    }

    /** Ce que le lancer a fait. */
    public sealed interface Outcome {

        record Refused(CastRefusal reason) implements Outcome {
            public Refused {
                Objects.requireNonNull(reason, "reason");
            }
        }

        /** @param endsTurn un échec critique de ce sort termine le tour du lanceur */
        record Cast(SpellLevel level, int targetCell, Kind kind, List<Event> events, boolean endsTurn)
                implements Outcome {
            public Cast {
                Objects.requireNonNull(level, "level");
                Objects.requireNonNull(kind, "kind");
                events = List.copyOf(events);
            }
        }
    }

    /**
     * Un piège déclenché.
     *
     * @param fighterId celui qui est entré dedans
     */
    public record TrapTriggered(long fighterId, Mark mark, List<Event> events) {
        public TrapTriggered {
            Objects.requireNonNull(mark, "mark");
            events = List.copyOf(events);
        }
    }

    /** Un changement à montrer aux joueurs, dans l'ordre où il s'est produit. */
    public sealed interface Event {

        /**
         * @param delta   vie gagnée (positive) ou perdue (négative)
         * @param element celui des dommages ; aucun pour un soin, une poussée ou un renvoi
         */
        record LifeChanged(long fighterId, int delta, Optional<Element> element) implements Event {

            public LifeChanged {
                Objects.requireNonNull(element, "element");
            }

            public LifeChanged(long fighterId, int delta) {
                this(fighterId, delta, Optional.empty());
            }
        }

        record Died(long fighterId) implements Event {
        }

        /** Un effet qui dure est posé : bonus, malus, poison, armure, renvoi ou état. */
        record BuffAdded(long fighterId, Buff buff) implements Event {
            public BuffAdded {
                Objects.requireNonNull(buff, "buff");
            }
        }

        /** La cible a esquivé une partie d'un retrait de PA (ou de PM). */
        record PointsDodged(long fighterId, boolean actionPoints, int amount) implements Event {
        }

        /** Une armure a réduit le coup. */
        record DamageReduced(long fighterId, int amount) implements Event {
        }

        record StateRemoved(long fighterId, int stateId) implements Event {
        }

        /** Désenvoûtement : tous ses effets qui duraient sont partis. */
        record BuffsRemoved(long fighterId) implements Event {
        }

        /** Il passera son prochain tour. */
        record TurnSkipped(long fighterId) implements Event {
        }

        /** Poussé ou attiré jusqu'à cette case, en glissant. */
        record Slid(long fighterId, int cellId) implements Event {
        }

        /** Téléporté sur cette case (téléportation, échange de places). */
        record Teleported(long fighterId, int cellId) implements Event {
        }

        /** Un monstre invoqué entre dans le combat ; l'ordre de jeu change. */
        record Summoned(long summonerId, Fighter summon, List<Long> order) implements Event {
            public Summoned {
                Objects.requireNonNull(summon, "summon");
                order = List.copyOf(order);
            }
        }

        /** Plus invisible. */
        record Revealed(long fighterId) implements Event {
        }

        /** Le lanceur soulève la cible : elle se déplace avec lui. */
        record Carried(long carrierId, long carriedId) implements Event {
        }

        /** Le lanceur jette celui qu'il portait sur cette case. */
        record Thrown(long carrierId, long carriedId, int cellId) implements Event {
        }

        /** Laisse spirituelle : un allié tombé revient dans le combat ; l'ordre de jeu est rappelé. */
        record Revived(long casterId, Fighter fighter, List<Long> order) implements Event {
            public Revived {
                Objects.requireNonNull(fighter, "fighter");
                order = List.copyOf(order);
            }
        }

        /** Vol de kamas : le voleur prend jusqu'à {@code amount} kamas à sa cible (voir le service de combat). */
        record KamasStolen(long thiefId, long victimId, int amount) implements Event {
        }

        /** Un piège ou un glyphe est posé. */
        record MarkPlaced(Mark mark) implements Event {
            public MarkPlaced {
                Objects.requireNonNull(mark, "mark");
            }
        }

        /** Un piège adverse est découvert : le camp d'en face le voit désormais aussi. */
        record MarkRevealed(Mark mark) implements Event {
            public MarkRevealed {
                Objects.requireNonNull(mark, "mark");
            }
        }
    }

    /** Les effets que le combat sait appliquer, par numéro d'effet du client. */
    public sealed interface EffectKind {

        /** Dégâts ; poison s'ils durent. */
        record Damage(Element element) implements EffectKind {
        }

        /** Dégâts dont le lanceur récupère la moitié en vie. */
        record LifeSteal(Element element) implements EffectKind {
        }

        /** Soins, augmentés par l'intelligence ; soins à chaque tour s'ils durent. */
        record Heal() implements EffectKind {
        }

        /** Soins fixes. */
        record FixedHeal() implements EffectKind {
        }

        /** Vie volée, fixe. */
        record FixedSteal() implements EffectKind {
        }

        /** Dégâts : un pourcentage de la vie du lanceur. */
        record CasterLifeDamage(Element element) implements EffectKind {
        }

        /** Le lanceur donne un pourcentage de sa vie à la cible. */
        record GiveLife() implements EffectKind {
        }

        /** Dégâts au lanceur lui-même. */
        record SelfDamage() implements EffectKind {
        }

        /** Bonus (sign 1) ou malus (sign -1) d'une valeur, pour la durée de l'effet. */
        record Modify(Statistic statistic, int sign) implements EffectKind {
        }

        record RemovePoints(boolean actionPoints, boolean dodgeable) implements EffectKind {
        }

        record StealPoints(boolean actionPoints) implements EffectKind {
        }

        record Armor() implements EffectKind {
        }

        record Reflect() implements EffectKind {
        }

        /** État donné par le troisième paramètre de l'effet. */
        record AddState() implements EffectKind {
        }

        record RemoveState() implements EffectKind {
        }

        record Dispel() implements EffectKind {
        }

        record SkipTurn() implements EffectKind {
        }

        record Kill() implements EffectKind {
        }

        /** Recul de la cible, de param1 cases. */
        record Push() implements EffectKind {
        }

        /** La cible est attirée vers le lanceur, de param1 cases. */
        record Pull() implements EffectKind {
        }

        /** Le lanceur saute sur la case visée, si elle est libre. */
        record Teleport() implements EffectKind {
        }

        /** Le lanceur et la cible échangent leurs places. */
        record Swap() implements EffectKind {
        }

        /** Invoque le monstre param1 au grade param2 ; une invocation statique ne joue pas. */
        record Summon(boolean playing) implements EffectKind {
        }

        /** Pose un piège : le sort param1 au niveau param2. */
        record Trap() implements EffectKind {
        }

        /** Pose un glyphe : le sort param1 au niveau param2. */
        record Glyph() implements EffectKind {
        }

        record Invisibility() implements EffectKind {
        }

        /** Les ennemis de la zone redeviennent visibles. */
        record Reveal() implements EffectKind {
        }

        /** Copie du lanceur sur la case visée. */
        record Double() implements EffectKind {
        }

        /** Soulever la cible (Pandawa). */
        record Carry() implements EffectKind {
        }

        /** Jeter celui qu'on porte sur la case visée. */
        record Throw() implements EffectKind {
        }

        /** Renvoie les sorts de niveau param2 au plus. */
        record ReflectSpells() implements EffectKind {
        }

        /** Dommages multipliés par param1. */
        record MultiplyDamage() implements EffectKind {
        }

        /** Le sort param1 fait param3 dommages de plus. */
        /** Maîtrise d'arme (165) : les coups du type d'arme param1 font param2 % de dégâts en plus. */
        record WeaponMastery() implements EffectKind {
        }

        record BoostSpell() implements EffectKind {
        }

        /** Esquive param1 % des coups au contact en reculant de param2 cases. */
        record DodgeHits() implements EffectKind {
        }

        /** Tue la cible et invoque le monstre param1 (grade param2) à sa place. */
        record KillAndSummon() implements EffectKind {
        }

        record Sacrifice() implements EffectKind {
        }

        record Erosion() implements EffectKind {
        }

        /** Vol d'une caractéristique : la cible la perd, le lanceur la gagne, pour la durée de l'effet. */
        record StealStatistic(Statistic statistic, int lossEffectId, int gainEffectId) implements EffectKind {
        }

        /** Chaque param1 PA dépensés par la cible lui font perdre param2 PDV. */
        record ActionPointPoison() implements EffectKind {
        }

        /** Chance d'Ecaflip : param3 % de chances de dommages × param1, sinon soins × param2. */
        record Gamble() implements EffectKind {
        }

        /** Les jets de la cible tombent toujours au maximum (Brokle) ou au minimum (Poisse). */
        record FixedRolls(boolean maximized) implements EffectKind {
        }

        /** Châtiment : dommages reçus changés en bonus de la caractéristique param1, au plus param2, param3 tours. */
        record Punishment() implements EffectKind {
        }

        /** Dommages : param % de la vie qui manque au lanceur, dans cet élément. */
        record MissingLifeDamage(Element element) implements EffectKind {
        }

        /** Punition : des dommages neutres qui dépendent de la vie du lanceur (voir punishmentDamage). */
        record PunishmentDamage() implements EffectKind {
        }

        /** Soin sylvestre : qui frappe la cible est soigné d'une part (param3 %) des dommages faits. */
        record HealOnAttack() implements EffectKind {
        }

        /** Mot Lotof : au début de son tour, la cible lance le sort param1 au niveau param2 sur sa case. */
        record TriggeredSpell() implements EffectKind {
        }

        /** Laisse spirituelle : relève le dernier allié tombé sur la case visée. */
        record Resurrect() implements EffectKind {
        }

        /** Raulebaque : tout le monde retourne sur sa cellule de début de combat. */
        record BackToStart() implements EffectKind {
        }

        /** Peur : pousse le voisin du lanceur jusqu'à la case visée. */
        record PushTowardTarget() implements EffectKind {
        }

        /** Vol de kamas (Arnaque). */
        record StealKamas() implements EffectKind {
        }

        /**
         * Effets connus du client qui ne font rien en combat ici, volontairement : 666 (« pas d'effet
         * supplémentaire »), 333 (couleur, purement visuelle), 201 (objet posé au sol, Grokokoko : pas d'objets au
         * sol en combat), 770 à 775 (confusion) et 284 à 290
         * (modificateurs de sorts), qui ne servent qu'à des sorts inachevés du client (« [wait_mod] », Folie).
         */
        record NoEffect() implements EffectKind {
        }

        /** Apprivoisement de monture : aide à capturer une dragodinde sauvage, et la sienne apprend mieux. */
        record Tame() implements EffectKind {
        }

        /** Capture d'âmes : aide sa pierre à retenir les âmes du groupe vaincu. */
        record CaptureSouls() implements EffectKind {
        }

        /** Change l'apparence de la cible pour l'apparence param3. */
        record Appearance() implements EffectKind {
        }

        /** Les effets qui font perdre de la vie à leur cible tout de suite. */
        default boolean hurts() {
            return this instanceof Damage || this instanceof LifeSteal || this instanceof FixedSteal
                    || this instanceof CasterLifeDamage || this instanceof MissingLifeDamage
                    || this instanceof PunishmentDamage;
        }

        static Optional<EffectKind> of(int effectId) {
            return Optional.ofNullable(switch (effectId) {
                case 91 -> new LifeSteal(Element.WATER);
                case 92 -> new LifeSteal(Element.EARTH);
                case 93 -> new LifeSteal(Element.AIR);
                case 94 -> new LifeSteal(Element.FIRE);
                case 95 -> new LifeSteal(Element.NEUTRAL);
                case 96 -> new Damage(Element.WATER);
                case 97 -> new Damage(Element.EARTH);
                case 98 -> new Damage(Element.AIR);
                case 99 -> new Damage(Element.FIRE);
                case 100 -> new Damage(Element.NEUTRAL);
                case 81, 108 -> new Heal();
                case 143 -> new FixedHeal();
                case 82 -> new FixedSteal();
                case 85 -> new CasterLifeDamage(Element.WATER);
                case 86 -> new CasterLifeDamage(Element.EARTH);
                case 87 -> new CasterLifeDamage(Element.AIR);
                case 88 -> new CasterLifeDamage(Element.FIRE);
                case 89 -> new CasterLifeDamage(Element.NEUTRAL);
                case 90 -> new GiveLife();
                case 109 -> new SelfDamage();
                case 101 -> new RemovePoints(true, true);
                case 127 -> new RemovePoints(false, true);
                case 168 -> new RemovePoints(true, false);
                case 169 -> new RemovePoints(false, false);
                case 84 -> new StealPoints(true);
                case 77 -> new StealPoints(false);
                case 105, 265 -> new Armor();
                case 107, 220 -> new Reflect();
                case 950 -> new AddState();
                case 951 -> new RemoveState();
                case 132 -> new Dispel();
                case 140 -> new SkipTurn();
                case 141 -> new Kill();
                case 5 -> new Push();
                case 6 -> new Pull();
                case 4 -> new Teleport();
                case 8 -> new Swap();
                case 181 -> new Summon(true);
                case 185 -> new Summon(false);
                case 400 -> new Trap();
                case 401, 402 -> new Glyph();
                case 150 -> new Invisibility();
                case 202 -> new Reveal();
                case 180 -> new Double();
                case 50 -> new Carry();
                case 51 -> new Throw();
                case 106 -> new ReflectSpells();
                case 114 -> new MultiplyDamage();
                case 293 -> new BoostSpell();
                case 165 -> new WeaponMastery();
                case 9 -> new DodgeHits();
                case 405 -> new KillAndSummon();
                case 765 -> new Sacrifice();
                case 776 -> new Erosion();
                case 266 -> new StealStatistic(Statistic.CHANCE, 152, 123);
                case 267 -> new StealStatistic(Statistic.VITALITY, 153, 110);
                case 268 -> new StealStatistic(Statistic.AGILITY, 154, 119);
                case 269 -> new StealStatistic(Statistic.INTELLIGENCE, 155, 126);
                case 270 -> new StealStatistic(Statistic.WISDOM, 156, 124);
                case 271 -> new StealStatistic(Statistic.STRENGTH, 157, 118);
                case 320 -> new StealStatistic(Statistic.RANGE, 116, 117);
                case 131 -> new ActionPointPoison();
                case 79 -> new Gamble();
                case 781 -> new FixedRolls(false);
                case 782 -> new FixedRolls(true);
                case 788 -> new Punishment();
                case 149 -> new Appearance();
                default -> lastEffect(effectId);
            });
        }

        private static EffectKind lastEffect(int effectId) {
            return switch (effectId) {
                case 276 -> new MissingLifeDamage(Element.EARTH);
                case 279 -> new MissingLifeDamage(Element.NEUTRAL);
                case 671 -> new CasterLifeDamage(Element.NEUTRAL);
                case 672 -> new PunishmentDamage();
                case 786 -> new HealOnAttack();
                case 787 -> new TriggeredSpell();
                case 780 -> new Resurrect();
                case 784 -> new BackToStart();
                case 783 -> new PushTowardTarget();
                case 130 -> new StealKamas();
                case 750 -> new CaptureSouls();
                case 751 -> new Tame();
                case 666, 333, 201, 770, 771, 772, 773, 774, 775, 284, 285, 286, 287, 288, 289, 290 ->
                        new NoEffect();
                default -> modifier(effectId);
            };
        }

        private static EffectKind modifier(int effectId) {
            return switch (effectId) {
                case 111, 120 -> new Modify(Statistic.ACTION_POINTS, 1);
                case 78, 128 -> new Modify(Statistic.MOVEMENT_POINTS, 1);
                case 110, 125 -> new Modify(Statistic.VITALITY, 1);
                case 153 -> new Modify(Statistic.VITALITY, -1);
                case 117 -> new Modify(Statistic.RANGE, 1);
                case 116 -> new Modify(Statistic.RANGE, -1);
                case 112, 121 -> new Modify(Statistic.DAMAGE, 1);
                case 144, 145 -> new Modify(Statistic.DAMAGE, -1);
                case 138 -> new Modify(Statistic.DAMAGE_PERCENT, 1);
                case 186 -> new Modify(Statistic.DAMAGE_PERCENT, -1);
                case 178 -> new Modify(Statistic.HEALS, 1);
                case 179 -> new Modify(Statistic.HEALS, -1);
                case 115 -> new Modify(Statistic.CRITICAL_HITS, 1);
                case 171 -> new Modify(Statistic.CRITICAL_HITS, -1);
                case 118 -> new Modify(Statistic.STRENGTH, 1);
                case 157 -> new Modify(Statistic.STRENGTH, -1);
                case 126 -> new Modify(Statistic.INTELLIGENCE, 1);
                case 155 -> new Modify(Statistic.INTELLIGENCE, -1);
                case 123 -> new Modify(Statistic.CHANCE, 1);
                case 152 -> new Modify(Statistic.CHANCE, -1);
                case 119 -> new Modify(Statistic.AGILITY, 1);
                case 154 -> new Modify(Statistic.AGILITY, -1);
                case 124 -> new Modify(Statistic.WISDOM, 1);
                case 156 -> new Modify(Statistic.WISDOM, -1);
                case 176 -> new Modify(Statistic.PROSPECTION, 1);
                case 177 -> new Modify(Statistic.PROSPECTION, -1);
                case 160 -> new Modify(Statistic.ACTION_POINT_DODGE, 1);
                case 162 -> new Modify(Statistic.ACTION_POINT_DODGE, -1);
                case 161 -> new Modify(Statistic.MOVEMENT_POINT_DODGE, 1);
                case 163 -> new Modify(Statistic.MOVEMENT_POINT_DODGE, -1);
                case 210 -> new Modify(Statistic.EARTH_RESISTANCE_PERCENT, 1);
                case 211 -> new Modify(Statistic.WATER_RESISTANCE_PERCENT, 1);
                case 212 -> new Modify(Statistic.AIR_RESISTANCE_PERCENT, 1);
                case 213 -> new Modify(Statistic.FIRE_RESISTANCE_PERCENT, 1);
                case 214 -> new Modify(Statistic.NEUTRAL_RESISTANCE_PERCENT, 1);
                case 215 -> new Modify(Statistic.EARTH_RESISTANCE_PERCENT, -1);
                case 216 -> new Modify(Statistic.WATER_RESISTANCE_PERCENT, -1);
                case 217 -> new Modify(Statistic.AIR_RESISTANCE_PERCENT, -1);
                case 218 -> new Modify(Statistic.FIRE_RESISTANCE_PERCENT, -1);
                case 219 -> new Modify(Statistic.NEUTRAL_RESISTANCE_PERCENT, -1);
                case 240 -> new Modify(Statistic.EARTH_REDUCTION, 1);
                case 241 -> new Modify(Statistic.WATER_REDUCTION, 1);
                case 242 -> new Modify(Statistic.AIR_REDUCTION, 1);
                case 243 -> new Modify(Statistic.FIRE_REDUCTION, 1);
                case 244 -> new Modify(Statistic.NEUTRAL_REDUCTION, 1);
                case 245 -> new Modify(Statistic.EARTH_REDUCTION, -1);
                case 246 -> new Modify(Statistic.WATER_REDUCTION, -1);
                case 247 -> new Modify(Statistic.AIR_REDUCTION, -1);
                case 248 -> new Modify(Statistic.FIRE_REDUCTION, -1);
                case 249 -> new Modify(Statistic.NEUTRAL_REDUCTION, -1);
                case 182 -> new Modify(Statistic.SUMMONS, 1);
                case 122 -> new Modify(Statistic.CRITICAL_FAILURES, 1);
                case 136 -> new Modify(Statistic.RANGE, 1);
                case 135 -> new Modify(Statistic.RANGE, -1);
                case 142 -> new Modify(Statistic.PHYSICAL_DAMAGE, 1);
                case 183 -> new Modify(Statistic.MAGIC_REDUCTION, 1);
                case 172 -> new Modify(Statistic.MAGIC_REDUCTION, -1);
                case 184 -> new Modify(Statistic.PHYSICAL_REDUCTION, 1);
                case 606 -> new Modify(Statistic.WISDOM, 1);
                case 607 -> new Modify(Statistic.STRENGTH, 1);
                case 608 -> new Modify(Statistic.CHANCE, 1);
                case 609 -> new Modify(Statistic.AGILITY, 1);
                case 610 -> new Modify(Statistic.VITALITY, 1);
                case 611 -> new Modify(Statistic.INTELLIGENCE, 1);
                default -> null;
            };
        }
    }
}
