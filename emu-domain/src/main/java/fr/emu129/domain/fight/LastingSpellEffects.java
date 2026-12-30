package fr.emu129.domain.fight;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import fr.emu129.domain.fight.SpellCasting.Event;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellEffect;

/** Pose les effets de sort qui durent : poisons, bonus et malus, retraits de PA ou de PM, armures, états. */
final class LastingSpellEffects {

    private static final int PERCENT = 100;
    private static final int ELEMENTAL_ARMOR = 265;
    /** Force, intelligence, chance et agilité. */
    private static final List<Integer> STOLEN_CHARACTERISTICS = List.of(271, 269, 266, 268);
    /** Les armures de Féca et l'élément dont chacune protège ; le client ne le dit que dans leur description. */
    private static final Map<Integer, Set<Element>> ARMOR_ELEMENTS = Map.of(
            1, Set.of(Element.FIRE),
            6, Set.of(Element.EARTH, Element.NEUTRAL),
            14, Set.of(Element.AIR),
            18, Set.of(Element.WATER));
    /** Poison Paralysant du Sadida et de son Dopeul : les poisons de PA des monstres, eux, sont fixes. */
    private static final Set<Integer> PARALYSING_POISONS = Set.of(200, 2143);

    private final Fight fight;
    private final RandomGenerator random;
    private final List<Event> events;

    LastingSpellEffects(EffectScene scene) {
        this.fight = scene.fight();
        this.random = scene.random();
        this.events = scene.events();
    }

    /** Pose l'effet qui dure de cette sorte ; {@code roll} est la valeur tirée pour lui. */
    void place(Fighter caster, Fighter target, int spellId, SpellEffect effect, EffectKind kind, int roll) {
        addBuff(target, new Buff(caster.id(), spellId, effect, turns(target, effect),
                effectOf(caster, target, spellId, effect, kind, roll)));
    }

    private static Buff.Effect effectOf(Fighter caster, Fighter target, int spellId, SpellEffect effect,
                                        EffectKind kind, int roll) {
        return switch (kind) {
            case EffectKind.HealOnAttack _ ->
                    new Buff.Effect.HealOnAttack(effect.param3() > 0 ? effect.param3() : PERCENT);
            case EffectKind.TriggeredSpell _ ->
                    new Buff.Effect.TriggeredSpell(effect.param1(), Math.max(1, effect.param2()));
            case EffectKind.CasterLifeDamage damage -> new Buff.Effect.CasterLifePoison(damage.element());
            case EffectKind.Modify modify -> new Buff.Effect.Modifier(modify.statistic(), modify.sign() * roll);
            case EffectKind.Armor _ -> armor(spellId, effect, roll, caster, target);
            case EffectKind.Reflect _ ->
                    new Buff.Effect.Reflect(roll * (PERCENT + Math.max(0, caster.stats().wisdom())) / PERCENT);
            case EffectKind.Tame _ -> new Buff.Effect.Taming(roll);
            case EffectKind.CaptureSouls _ -> new Buff.Effect.SoulCapture(roll);
            case EffectKind.AddState _ -> new Buff.Effect.State(effect.param3());
            case EffectKind.Invisibility _ -> new Buff.Effect.Invisible();
            case EffectKind.MarkPrey prey -> new Buff.Effect.Prey(roll, prey.onlyOne());
            case EffectKind.EveryTurnSpell spell -> new Buff.Effect.EveryTurnSpell(effect.param1(),
                    Math.max(1, effect.param2()), spell.atStart());
            case EffectKind.Aura _ -> new Buff.Effect.Aura(effect.param1(), Math.max(1, effect.param2()));
            case EffectKind.StrongFists _ -> new Buff.Effect.StrongFists(roll);
            case EffectKind.ChargeSpell _ -> new Buff.Effect.SpellCharge(roll);
            case EffectKind.Rage _ -> new Buff.Effect.Rage(roll);
            case EffectKind.HealingGift gift -> new Buff.Effect.HealingGift(roll, gift.toHealed());
            case EffectKind.HealingBurn burn -> new Buff.Effect.HealingBurn(roll, burn.element());
            case EffectKind.Shelter _ -> new Buff.Effect.Shelter();
            case EffectKind.DrawCards _ -> new Buff.Effect.CardDraw(roll);
            case EffectKind.FinalDamage _ -> new Buff.Effect.FinalDamage(roll);
            case EffectKind.DamagePerSummon _ -> new Buff.Effect.DamagePerSummon(roll);
            case EffectKind.DamagePerWound _ -> new Buff.Effect.DamagePerWound(roll);
            case EffectKind.ReturnAtTurnEnd _ -> new Buff.Effect.ReturnAtTurnEnd(target.cellId());
            case EffectKind.CheaperWeapon _ -> new Buff.Effect.CheaperWeapon(roll);
            case EffectKind.Untackleable _ -> new Buff.Effect.Untackleable();
            case EffectKind.MultiplyDamage _ -> new Buff.Effect.DamageMultiplier(Math.max(1, roll));
            case EffectKind.WeaponMastery mastery -> mastery.everyWeapon()
                    ? new Buff.Effect.WeaponMastery(Buff.Effect.WeaponMastery.EVERY_WEAPON, roll)
                    : new Buff.Effect.WeaponMastery(effect.param1(), effect.param2());
            case EffectKind.DodgeHits _ -> new Buff.Effect.Dodge(effect.param1(), effect.param2());
            case EffectKind.ReflectSpells _ -> new Buff.Effect.SpellReflection(effect.param2(),
                    effect.param3() > 0 ? effect.param3() : PERCENT);
            case EffectKind.Sacrifice _ -> new Buff.Effect.Sacrifice();
            case EffectKind.Erosion _ -> new Buff.Effect.Erosion(roll);
            case EffectKind.ActionPointPoison _ -> actionPointPoison(caster, spellId, effect);
            case EffectKind.Gamble _ -> new Buff.Effect.Gamble(effect.param3(), effect.param1(), effect.param2());
            case EffectKind.FixedRolls rolls -> new Buff.Effect.FixedRolls(rolls.maximized());
            case EffectKind.Punishment _ -> new Buff.Effect.Punishment(effect.param1(), effect.param2(),
                    effect.param3());
            case EffectKind.Appearance _ ->
                    new Buff.Effect.Appearance(effect.param3() > 0 ? effect.param3() : target.combatant().gfxId(),
                            target.combatant().gfxId());
            default -> throw new IllegalArgumentException("Not a lasting effect: " + kind);
        };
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

    /** Poison Paralysant : des dommages de feu, que l'intelligence et les % de dommages du lanceur augmentent. */
    private static Buff.Effect.ActionPointPoison actionPointPoison(Fighter caster, int spellId, SpellEffect effect) {
        int percent = PARALYSING_POISONS.contains(spellId)
                ? Math.max(0, caster.stats().intelligence()) + Math.max(0, caster.stats().damagePercent()) : 0;
        return new Buff.Effect.ActionPointPoison(Math.max(1, effect.param1()), effect.param2(), percent);
    }

    /** Une perte de vie (ou un soin, sans élément) à chaque début de tour, avec les caractéristiques du lanceur. */
    void poison(Fighter caster, Fighter target, int spellId, SpellEffect effect, Optional<Element> element) {
        addBuff(target, new Buff(caster.id(), spellId, effect, turns(target, effect),
                new Buff.Effect.Poison(element, caster.stats())));
    }

    void addBuff(Fighter target, Buff buff) {
        fight.addBuff(target.id(), buff);
        events.add(new Event.BuffAdded(target.id(), buff));
    }

    /**
     * Tours que durera l'effet sur cette cible : un de plus si c'est son tour, pour ne pas le perdre à la fin de
     * celui-ci ; au moins un (un effet sans durée dure jusqu'à la fin de son prochain tour, ou de celui-ci) ;
     * sans fin pour une durée négative.
     */
    int turns(Fighter target, SpellEffect effect) {
        if (effect.duration() < 0) {
            return Buff.FOREVER;
        }
        return Math.max(1, effect.duration() + (fight.isTurnOf(target.id()) ? 1 : 0));
    }

    /**
     * Retrait (ou vol) de PA ou de PM : un malus sur la cible pour la durée de l'effet, au moins jusqu'à la fin
     * de son prochain tour. Un vol donne au lanceur ce que la cible a perdu.
     */
    void removePoints(Fighter caster, Fighter target, int spellId, SpellEffect effect, boolean actionPoints,
                      boolean dodgeable, int amount, boolean steal) {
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
        addBuff(target, new Buff(caster.id(), spellId, effect, turns(target, effect),
                new Buff.Effect.Modifier(statistic, -lost)));
        if (steal && target.id() != caster.id()) {
            Fighter thief = fight.fighter(caster.id()).orElse(caster);
            addBuff(thief, new Buff(caster.id(), spellId, effect, turns(thief, effect),
                    new Buff.Effect.Modifier(statistic, lost)));
        }
    }

    /** Vole les quatre caractéristiques d'un coup. */
    void stealCharacteristics(Fighter caster, Fighter target, int spellId, SpellEffect effect, int amount) {
        for (int stolen : STOLEN_CHARACTERISTICS) {
            if (EffectKind.of(stolen).orElseThrow() instanceof EffectKind.StealStatistic steal) {
                stealStatistic(caster, target, spellId, effect, steal, amount);
            }
        }
    }

    /** Le lanceur a joué un sort : s'il en a le don et que sa main n'est pas pleine, il tire une carte. */
    void drawCard(Fighter caster) {
        int hand = LifeChanges.total(fight, caster.id(), Buff.Effect.CardDraw.class, Buff.Effect.CardDraw::hand);
        List<Buff> buffs = fight.buffs(caster.id());
        if (buffs.stream().filter(buff -> buff.effect() instanceof Buff.Effect.Card).count() >= hand) {
            return;
        }
        int spellId = buffs.stream().filter(buff -> buff.effect() instanceof Buff.Effect.CardDraw).findFirst()
                .map(Buff::spellId).orElse(0);
        int suit = 1 + random.nextInt(Buff.Effect.Card.SUITS);
        addBuff(caster, new Buff(caster.id(), spellId, new SpellEffect(Buff.Effect.Card.SHOWN + suit, 0, 0, 0, -1, 0,
                "", AreaOfEffect.SINGLE_CELL), Buff.FOREVER, new Buff.Effect.Card(suit)));
        events.add(new Event.CardDrawn(caster.combatant().shownName(), fight.hand(caster.id())));
    }

    /** Vol de caractéristique : un malus sur la cible, le même bonus sur le lanceur. */
    void stealStatistic(Fighter caster, Fighter target, int spellId, SpellEffect effect,
                        EffectKind.StealStatistic steal, int amount) {
        if (amount <= 0 || target.id() == caster.id()) {
            return;
        }
        SpellEffect loss = new SpellEffect(steal.lossEffectId(), amount, 0, 0, effect.duration(), 0, "",
                effect.area());
        addBuff(target, new Buff(caster.id(), spellId, loss, turns(target, effect),
                new Buff.Effect.Modifier(steal.statistic(), -amount)));
        Fighter thief = fight.fighter(caster.id()).orElse(caster);
        SpellEffect gain = new SpellEffect(steal.gainEffectId(), amount, 0, 0, effect.duration(), 0, "",
                effect.area());
        addBuff(thief, new Buff(caster.id(), spellId, gain, turns(thief, effect),
                new Buff.Effect.Modifier(steal.statistic(), amount)));
    }
}
