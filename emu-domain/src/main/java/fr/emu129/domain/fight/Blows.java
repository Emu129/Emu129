package fr.emu129.domain.fight;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.domain.fight.SpellCasting.Event;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellEffect;

/** Un coup porté : dommages calculés, armures, renvois, châtiments et vie volée. */
final class Blows {

    private static final int PERCENT = 100;
    /** Châtiment Vitalesque : le client y note l'effet « PDV rendus », sa description dit « augmente la vitalité ». */
    private static final int LIFE_GIVEN_BACK = 108;
    private static final int VITALITY_GAINED = 125;
    private static final int DAMAGE_GAINED = 112;

    private final Fight fight;
    private final FightGrid grid;
    private final RandomGenerator random;
    private final List<Event> events;
    private final LifeChanges life;
    private final LastingSpellEffects lasting;

    Blows(EffectScene scene, LifeChanges life, LastingSpellEffects lasting) {
        this.fight = scene.fight();
        this.grid = scene.grid();
        this.random = scene.random();
        this.events = scene.events();
        this.life = Objects.requireNonNull(life, "life");
        this.lasting = Objects.requireNonNull(lasting, "lasting");
    }

    private int finalDamage(Fighter caster, int boosted) {
        return Math.max(0, boosted) * (PERCENT + fight.gear(caster.id()).finalDamagePercent()
                + LifeChanges.total(fight, caster.id(), Buff.Effect.FinalDamage.class, Buff.Effect.FinalDamage::percent))
                / PERCENT;
    }

    /** Ses caractéristiques au moment du coup : ses invocations et ses blessures peuvent le rendre plus fort. */
    private FighterStats strengthOf(Fighter caster) {
        int perSummon = LifeChanges.total(fight, caster.id(), Buff.Effect.DamagePerSummon.class,
                Buff.Effect.DamagePerSummon::damage);
        int perWound = LifeChanges.total(fight, caster.id(), Buff.Effect.DamagePerWound.class,
                Buff.Effect.DamagePerWound::percent);
        if (perSummon == 0 && perWound == 0) {
            return caster.stats();
        }
        int wounds = fight.fighter(caster.id()).orElse(caster).wounds();
        return caster.stats().withMoreDamage(perSummon * fight.livingSummons(caster.id()), perWound * wounds);
    }

    /**
     * @param roll  jet de l'effet, avant les caractéristiques du lanceur
     * @param steal le lanceur récupère la moitié de la vie perdue
     * @return la vie perdue par la cible
     */
    int hurt(Fighter caster, Fighter target, Element element, int roll, boolean steal) {
        Fighter current = fight.fighter(target.id()).orElse(target);
        if (current.dead()) {
            return 0;
        }
        int multiplier = fight.buffs(caster.id()).stream().map(Buff::effect)
                .filter(Buff.Effect.DamageMultiplier.class::isInstance)
                .mapToInt(found -> ((Buff.Effect.DamageMultiplier) found).factor()).reduce(1, (a, b) -> a * b);
        int boosted = FightFormulas.damage(roll, element, strengthOf(caster))
                + (element.physical() ? fight.bonus(caster.id(), Statistic.PHYSICAL_DAMAGE) : 0);
        int dealt = FightFormulas.afterResistances(finalDamage(caster, boosted) * multiplier, element, current);
        dealt = Math.max(0, dealt - fight.bonus(current.id(), element.physical()
                ? Statistic.PHYSICAL_REDUCTION : Statistic.MAGIC_REDUCTION));
        dealt = againstPlayer(caster, current, element, dealt);
        dealt = dealt * (PERCENT + LifeChanges.total(fight, current.id(), Buff.Effect.Prey.class,
                Buff.Effect.Prey::percent)) / PERCENT;
        for (Buff buff : fight.buffs(current.id())) {
            if (buff.effect() instanceof Buff.Effect.Gamble gamble && dealt > 0) {
                if (random.nextInt(PERCENT) < gamble.percent()) {
                    dealt *= Math.max(1, gamble.damageFactor());
                } else {
                    life.heal(current, dealt * Math.max(0, gamble.healFactor()));
                    return 0;
                }
            }
        }
        dealt = behindArmor(current, element, dealt);
        int lost = life.loseLife(current, dealt, Optional.of(element));
        punish(current.id(), lost);
        int healOnAttack = LifeChanges.total(fight, current.id(), Buff.Effect.HealOnAttack.class,
                Buff.Effect.HealOnAttack::percent);
        if (healOnAttack > 0 && lost > 0 && caster.id() != current.id()) {
            life.heal(caster, lost * healOnAttack / PERCENT);
        }
        int erosion = LifeChanges.total(fight, current.id(), Buff.Effect.Erosion.class, Buff.Effect.Erosion::percent);
        if (erosion > 0 && lost > 0) {
            fight.erode(current.id(), lost * Math.min(PERCENT, erosion) / PERCENT);
        }
        if (steal && lost / 2 > 0) {
            life.heal(caster, lost / 2);
        }
        int reflect = LifeChanges.total(fight, current.id(), Buff.Effect.Reflect.class, Buff.Effect.Reflect::amount)
                + fight.gear(current.id()).damageReflection();
        if (reflect > 0 && lost > 0 && caster.id() != current.id()) {
            life.loseLife(fight.fighter(caster.id()).orElse(caster), Math.min(reflect, lost));
        }
        if (lost > 0) {
            enrage(caster, current);
        }
        return lost;
    }

    /** Ce qui reste de ces dommages une fois l'armure passée (Mot de Prévention, armures Féca…). */
    int behindArmor(Fighter target, Element element, int dealt) {
        int armor = LifeChanges.total(fight, target.id(), Buff.Effect.Armor.class, found -> found.against(element));
        if (armor <= 0 || dealt <= 0) {
            return dealt;
        }
        int reduced = Math.min(armor, dealt);
        events.add(new Event.DamageReduced(target.id(), reduced));
        return dealt - reduced;
    }

    /** Rage : un coup donné à un ennemi au contact pendant son tour augmente les dommages des suivants. */
    private void enrage(Fighter caster, Fighter target) {
        if (caster.team() == target.team() || !fight.isTurnOf(caster.id())
                || !grid.adjacent(caster.cellId(), target.cellId())) {
            return;
        }
        for (Buff buff : fight.buffs(caster.id())) {
            if (buff.effect() instanceof Buff.Effect.Rage rage) {
                SpellEffect gain = new SpellEffect(DAMAGE_GAINED, rage.damage(), 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL);
                lasting.addBuff(caster, new Buff(caster.id(), buff.spellId(), gain, lasting.turns(caster, gain),
                        new Buff.Effect.Modifier(Statistic.DAMAGE, rage.damage())));
            }
        }
    }

    /**
     * Entre joueurs (défi, agression), les résistances de l'équipement aux coups des joueurs s'ajoutent : un
     * pourcentage puis une réduction fixe, pour un coup venu d'un joueur (ou de son invocation).
     */
    private int againstPlayer(Fighter caster, Fighter target, Element element, int dealt) {
        if (fight.type() == FightType.PVM || dealt <= 0 || !fromPlayer(caster)) {
            return dealt;
        }
        Gear gear = fight.gear(target.id());
        int percent = Math.min(PERCENT, gear.pvpPercent().of(element));
        return Math.max(0, dealt * (PERCENT - percent) / PERCENT - gear.pvpReduction().of(element));
    }

    private boolean fromPlayer(Fighter caster) {
        long owner = fight.summonerOf(caster.id()).orElse(caster.id());
        return fight.fighter(owner).map(Fighter::isPlayer).orElse(false);
    }

    /**
     * Châtiment : les dommages reçus deviennent un bonus de la caractéristique choisie, jusqu'au maximum de
     * l'effet en tout tant que le châtiment dure.
     */
    private void punish(long targetId, int lost) {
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
            lasting.addBuff(target.get(), new Buff(targetId, buff.spellId(), bonus,
                    lasting.turns(target.get(), bonus), new Buff.Effect.Modifier(modify.statistic(), modify.sign() * gain)));
        }
    }
}
