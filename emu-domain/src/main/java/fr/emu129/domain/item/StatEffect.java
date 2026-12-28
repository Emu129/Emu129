package fr.emu129.domain.item;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import fr.emu129.domain.character.Stat;
import fr.emu129.domain.character.Stats;

/** Effets d'objet du client 1.29.1 qui ajoutent ou retirent une caractéristique. */
public enum StatEffect {
    ADD_LIFE(110, Stat.LIFE, 1),
    ADD_ACTION_POINTS(111, Stat.ACTION_POINTS, 1),
    ADD_DAMAGE(112, Stat.DAMAGE, 1),
    ADD_CRITICAL_HITS(115, Stat.CRITICAL_HITS, 1),
    REMOVE_RANGE(116, Stat.RANGE, -1),
    ADD_RANGE(117, Stat.RANGE, 1),
    ADD_STRENGTH(118, Stat.STRENGTH, 1),
    ADD_AGILITY(119, Stat.AGILITY, 1),
    /** « +# dommages », que le client affiche comme 112. */
    ADD_DAMAGE_ALIAS(121, Stat.DAMAGE, 1),
    ADD_CRITICAL_FAILURES(122, Stat.CRITICAL_FAILURES, 1),
    ADD_CHANCE(123, Stat.CHANCE, 1),
    ADD_WISDOM(124, Stat.WISDOM, 1),
    ADD_VITALITY(125, Stat.VITALITY, 1),
    ADD_INTELLIGENCE(126, Stat.INTELLIGENCE, 1),
    ADD_MOVEMENT_POINTS(128, Stat.MOVEMENT_POINTS, 1),
    ADD_DAMAGE_PERCENT(138, Stat.DAMAGE_PERCENT, 1),
    ADD_PHYSICAL_DAMAGE(142, Stat.PHYSICAL_DAMAGE, 1),
    REMOVE_DAMAGE(145, Stat.DAMAGE, -1),
    REMOVE_CHANCE(152, Stat.CHANCE, -1),
    REMOVE_VITALITY(153, Stat.VITALITY, -1),
    REMOVE_AGILITY(154, Stat.AGILITY, -1),
    REMOVE_INTELLIGENCE(155, Stat.INTELLIGENCE, -1),
    REMOVE_WISDOM(156, Stat.WISDOM, -1),
    REMOVE_STRENGTH(157, Stat.STRENGTH, -1),
    ADD_PODS(158, Stat.PODS, 1),
    REMOVE_PODS(159, Stat.PODS, -1),
    ADD_ACTION_POINT_DODGE(160, Stat.ACTION_POINT_DODGE, 1),
    ADD_MOVEMENT_POINT_DODGE(161, Stat.MOVEMENT_POINT_DODGE, 1),
    REMOVE_ACTION_POINT_DODGE(162, Stat.ACTION_POINT_DODGE, -1),
    REMOVE_MOVEMENT_POINT_DODGE(163, Stat.MOVEMENT_POINT_DODGE, -1),
    REMOVE_ACTION_POINTS(168, Stat.ACTION_POINTS, -1),
    REMOVE_MOVEMENT_POINTS(169, Stat.MOVEMENT_POINTS, -1),
    REMOVE_CRITICAL_HITS(171, Stat.CRITICAL_HITS, -1),
    ADD_INITIATIVE(174, Stat.INITIATIVE, 1),
    REMOVE_INITIATIVE(175, Stat.INITIATIVE, -1),
    ADD_PROSPECTION(176, Stat.PROSPECTION, 1),
    REMOVE_PROSPECTION(177, Stat.PROSPECTION, -1),
    ADD_HEALS(178, Stat.HEALS, 1),
    REMOVE_HEALS(179, Stat.HEALS, -1),
    ADD_SUMMONS(182, Stat.SUMMONS, 1),
    ADD_MAGIC_REDUCTION(183, Stat.MAGIC_REDUCTION, 1),
    ADD_PHYSICAL_REDUCTION(184, Stat.PHYSICAL_REDUCTION, 1),
    REMOVE_DAMAGE_PERCENT(186, Stat.DAMAGE_PERCENT, -1),
    ADD_EARTH_RESISTANCE_PERCENT(210, Stat.EARTH_RESISTANCE_PERCENT, 1),
    ADD_WATER_RESISTANCE_PERCENT(211, Stat.WATER_RESISTANCE_PERCENT, 1),
    ADD_AIR_RESISTANCE_PERCENT(212, Stat.AIR_RESISTANCE_PERCENT, 1),
    ADD_FIRE_RESISTANCE_PERCENT(213, Stat.FIRE_RESISTANCE_PERCENT, 1),
    ADD_NEUTRAL_RESISTANCE_PERCENT(214, Stat.NEUTRAL_RESISTANCE_PERCENT, 1),
    REMOVE_EARTH_RESISTANCE_PERCENT(215, Stat.EARTH_RESISTANCE_PERCENT, -1),
    REMOVE_WATER_RESISTANCE_PERCENT(216, Stat.WATER_RESISTANCE_PERCENT, -1),
    REMOVE_AIR_RESISTANCE_PERCENT(217, Stat.AIR_RESISTANCE_PERCENT, -1),
    REMOVE_FIRE_RESISTANCE_PERCENT(218, Stat.FIRE_RESISTANCE_PERCENT, -1),
    REMOVE_NEUTRAL_RESISTANCE_PERCENT(219, Stat.NEUTRAL_RESISTANCE_PERCENT, -1),
    ADD_DAMAGE_REFLECTION(220, Stat.DAMAGE_REFLECTION, 1),
    ADD_TRAP_DAMAGE(225, Stat.TRAP_DAMAGE, 1),
    ADD_TRAP_DAMAGE_PERCENT(226, Stat.TRAP_DAMAGE_PERCENT, 1),
    ADD_EARTH_RESISTANCE(240, Stat.EARTH_RESISTANCE, 1),
    ADD_WATER_RESISTANCE(241, Stat.WATER_RESISTANCE, 1),
    ADD_AIR_RESISTANCE(242, Stat.AIR_RESISTANCE, 1),
    ADD_FIRE_RESISTANCE(243, Stat.FIRE_RESISTANCE, 1),
    ADD_NEUTRAL_RESISTANCE(244, Stat.NEUTRAL_RESISTANCE, 1),
    REMOVE_EARTH_RESISTANCE(245, Stat.EARTH_RESISTANCE, -1),
    REMOVE_WATER_RESISTANCE(246, Stat.WATER_RESISTANCE, -1),
    REMOVE_AIR_RESISTANCE(247, Stat.AIR_RESISTANCE, -1),
    REMOVE_FIRE_RESISTANCE(248, Stat.FIRE_RESISTANCE, -1),
    REMOVE_NEUTRAL_RESISTANCE(249, Stat.NEUTRAL_RESISTANCE, -1),
    ADD_EARTH_PVP_RESISTANCE_PERCENT(250, Stat.EARTH_PVP_RESISTANCE_PERCENT, 1),
    ADD_WATER_PVP_RESISTANCE_PERCENT(251, Stat.WATER_PVP_RESISTANCE_PERCENT, 1),
    ADD_AIR_PVP_RESISTANCE_PERCENT(252, Stat.AIR_PVP_RESISTANCE_PERCENT, 1),
    ADD_FIRE_PVP_RESISTANCE_PERCENT(253, Stat.FIRE_PVP_RESISTANCE_PERCENT, 1),
    ADD_NEUTRAL_PVP_RESISTANCE_PERCENT(254, Stat.NEUTRAL_PVP_RESISTANCE_PERCENT, 1),
    REMOVE_EARTH_PVP_RESISTANCE_PERCENT(255, Stat.EARTH_PVP_RESISTANCE_PERCENT, -1),
    REMOVE_WATER_PVP_RESISTANCE_PERCENT(256, Stat.WATER_PVP_RESISTANCE_PERCENT, -1),
    REMOVE_AIR_PVP_RESISTANCE_PERCENT(257, Stat.AIR_PVP_RESISTANCE_PERCENT, -1),
    REMOVE_FIRE_PVP_RESISTANCE_PERCENT(258, Stat.FIRE_PVP_RESISTANCE_PERCENT, -1),
    REMOVE_NEUTRAL_PVP_RESISTANCE_PERCENT(259, Stat.NEUTRAL_PVP_RESISTANCE_PERCENT, -1),
    ADD_EARTH_PVP_RESISTANCE(260, Stat.EARTH_PVP_RESISTANCE, 1),
    ADD_WATER_PVP_RESISTANCE(261, Stat.WATER_PVP_RESISTANCE, 1),
    ADD_AIR_PVP_RESISTANCE(262, Stat.AIR_PVP_RESISTANCE, 1),
    ADD_FIRE_PVP_RESISTANCE(263, Stat.FIRE_PVP_RESISTANCE, 1),
    ADD_NEUTRAL_PVP_RESISTANCE(264, Stat.NEUTRAL_PVP_RESISTANCE, 1),
    /** « Augmente les dommages finaux de #% » (Don Ocre). */
    ADD_FINAL_DAMAGE_PERCENT(2008, Stat.FINAL_DAMAGE_PERCENT, 1);

    private static final Map<Integer, StatEffect> BY_ID = Arrays.stream(values())
            .collect(Collectors.toUnmodifiableMap(StatEffect::effectId, Function.identity()));

    private final int effectId;
    private final Stat stat;
    private final int sign;

    StatEffect(int effectId, Stat stat, int sign) {
        this.effectId = effectId;
        this.stat = stat;
        this.sign = sign;
    }

    public int effectId() {
        return effectId;
    }

    public Stat stat() {
        return stat;
    }

    /** Vrai si l'effet ajoute à sa caractéristique (faux pour un malus). */
    public boolean isBonus() {
        return sign > 0;
    }

    /** L'effet contraire : le malus d'un bonus, le bonus d'un malus, s'il existe. */
    public Optional<StatEffect> opposite() {
        return Arrays.stream(values()).filter(other -> other.stat == stat && other.sign == -sign).findFirst();
    }

    /** Ce que l'effet apporte à sa caractéristique pour une valeur tirée. */
    public int contribution(int value) {
        return sign * value;
    }

    public static Optional<StatEffect> fromEffectId(int effectId) {
        return Optional.ofNullable(BY_ID.get(effectId));
    }

    /** Somme des effets de caractéristique d'une liste d'effets. */
    public static Stats sum(Collection<ItemEffect> effects) {
        EnumMap<Stat, Integer> sum = new EnumMap<>(Stat.class);
        for (ItemEffect effect : effects) {
            fromEffectId(effect.effectId())
                    .ifPresent(stat -> sum.merge(stat.stat(), stat.contribution(effect.min()), Integer::sum));
        }
        return Stats.of(sum);
    }
}
