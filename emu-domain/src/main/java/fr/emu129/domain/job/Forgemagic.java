package fr.emu129.domain.job;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.StatEffect;

/**
 * Les règles de la forgemagie.
 *
 * <p>Runes : chaque point d'effet a un poids (celui de la plus petite rune de l'effet). La chance de réussite est
 * celle d'iCore : elle baisse avec le poids de l'objet et de la rune, et beaucoup pour un effet que l'objet n'a pas
 * d'origine (exotique, x0,25) ou déjà à son maximum (x0,15). Une réussite est critique (l'effet est ajouté, rien
 * n'est perdu) dans la première moitié des chances, neutre sinon (l'effet est ajouté, d'autres effets perdent le
 * poids de la rune). Un échec fait perdre le poids de la rune aux autres effets.
 *
 * <p>Puits (reliquat) : le poids perdu par les effets s'accumule sur l'objet. Quand le puits vaut au moins le poids
 * de la rune, c'est lui qui paie à la place des effets : la réussite est critique, l'échec ne coûte rien.
 *
 * <p>Potions : les dégâts neutres d'une arme deviennent élémentaires, avec une chance qui monte avec le niveau de
 * métier et baisse avec le niveau de l'arme et de la potion.
 */
public final class Forgemagic {

    /** Issue d'une rune. */
    public enum Outcome {
        CRITICAL_SUCCESS,
        NEUTRAL_SUCCESS,
        FAILURE
    }

    /**
     * @param effects   les effets de l'objet après la rune, puits compris
     * @param lostPower vrai si des effets ont baissé
     */
    public record Result(Outcome outcome, List<ItemEffect> effects, boolean lostPower) {
        public Result {
            Objects.requireNonNull(outcome, "outcome");
            effects = List.copyOf(effects);
        }

        public boolean succeeded() {
            return outcome != Outcome.FAILURE;
        }
    }

    /** Un objet sans caractéristiques garde un peu de poids, pour que la formule ait un sens. */
    private static final double MIN_WEIGHT = 1;
    private static final double OVERFLOW_BASE = 1.3;
    private static final double EXOTIC_COEFFICIENT = 0.25;
    private static final double OVERMAX_COEFFICIENT = 0.15;

    private final Map<Integer, Double> unitWeights = new HashMap<>();
    private final double rate;

    /**
     * @param runes toutes les runes : la plus petite de chaque effet donne le poids d'un point
     * @param rate  multiplicateur des chances de réussite des runes (1 : celles d'iCore)
     */
    public Forgemagic(List<ForgeRune> runes, double rate) {
        if (rate <= 0) {
            throw new IllegalArgumentException("Forgemagic rate must be positive: " + rate);
        }
        this.rate = rate;
        Map<Integer, ForgeRune> smallest = new HashMap<>();
        for (ForgeRune rune : runes) {
            smallest.merge(rune.effectId(), rune, (a, b) -> a.amount() <= b.amount() ? a : b);
        }
        smallest.forEach((effectId, rune) -> unitWeights.put(effectId, rune.unitWeight()));
    }

    /** Poids d'un point de cet effet de bonus ; 0 pour un effet qu'aucune rune n'apporte. */
    public double unitWeight(int effectId) {
        return unitWeights.getOrDefault(effectId, 0.0);
    }

    /** Le puits (reliquat) de l'objet, en points de poids. */
    public static int wellOf(List<ItemEffect> effects) {
        return effects.stream().filter(effect -> effect.effectId() == ItemEffect.FORGE_WELL).mapToInt(ItemEffect::min).sum();
    }

    /** Chance de réussite de la rune sur un objet de ce modèle portant ces effets, en pourcentage (1 à 100). */
    public int chance(ItemTemplate template, List<ItemEffect> effects, ForgeRune rune) {
        double baseWeight = Math.max(MIN_WEIGHT, weightOf(template.effects(), true));
        double currentWeight = Math.max(MIN_WEIGHT, weightOf(effects, false));
        int current = statValue(effects, rune.effectId(), false);
        int baseMax = statValue(template.effects(), rune.effectId(), true);
        double coefficient = 1;
        if (baseMax <= 0) {
            coefficient = EXOTIC_COEFFICIENT;
        } else if (current >= baseMax) {
            coefficient = OVERMAX_COEFFICIENT;
        }
        double statWeight = Math.max(0, current) * unitWeight(rune.effectId());
        double overflow = baseWeight * OVERFLOW_BASE - currentWeight;
        double chance = (baseWeight + overflow) * coefficient * rate
                / Math.max(1, Math.sqrt(currentWeight + statWeight) + rune.weight());
        return (int) Math.clamp(chance, 1, 100);
    }

    /** Passe la rune sur l'objet : tirage, effet ajouté ou non, pertes et puits. */
    public Result applyRune(ItemTemplate template, List<ItemEffect> effects, ForgeRune rune, RandomGenerator random) {
        int chance = chance(template, effects, rune);
        int roll = random.nextInt(100);
        double well = wellOf(effects);
        List<ItemEffect> result = new ArrayList<>(effects.stream().filter(effect -> !effect.isHidden()).toList());
        boolean success = roll < chance;
        if (success) {
            add(result, rune.effectId(), rune.amount());
        }
        Outcome outcome;
        boolean lostPower = false;
        if (well >= rune.weight()) {
            well -= rune.weight();
            outcome = success ? Outcome.CRITICAL_SUCCESS : Outcome.FAILURE;
        } else if (success && roll < (chance + 1) / 2) {
            outcome = Outcome.CRITICAL_SUCCESS;
        } else {
            double lost = lose(result, rune.weight(), rune.effectId(), !success, random);
            lostPower = lost > 0;
            well += success ? Math.max(0, lost - rune.weight()) : lost;
            outcome = success ? Outcome.NEUTRAL_SUCCESS : Outcome.FAILURE;
        }
        int keptWell = (int) Math.floor(well);
        if (keptWell > 0) {
            result.add(ItemEffect.fixed(ItemEffect.FORGE_WELL, keptWell));
        }
        return new Result(outcome, result, lostPower);
    }

    /**
     * Chance de réussite d'une potion, en pourcentage : niveau de métier x 100 / (difficulté de la potion + niveau
     * de l'arme), jamais moins de niveau / 20 ni plus de 100 - niveau / 20.
     */
    public static int potionChance(int jobLevel, int itemLevel, ForgePotion potion) {
        int chance = jobLevel * 100 / (potion.difficulty() + itemLevel);
        return Math.clamp(chance, jobLevel / 20, 100 - jobLevel / 20);
    }

    /**
     * Les effets de l'arme une fois ses dégâts neutres changés par la potion ; vide si elle n'en a pas. En 1.29, une
     * potion ne change pas les vols de vie.
     */
    public static Optional<List<ItemEffect>> withPotion(List<ItemEffect> effects, ForgePotion potion) {
        return replaced(effects, Map.of(ForgePotion.NEUTRAL_DAMAGE_EFFECT_ID, potion.effectId()),
                potion.keptDamagePercent());
    }

    /**
     * Comme {@link #withPotion}, mais le vol de vie neutre change aussi d'élément (commande des maîtres du jeu) ;
     * vide si l'arme n'a ni dégâts ni vol de vie neutres.
     */
    public static Optional<List<ItemEffect>> withElement(List<ItemEffect> effects, ForgePotion potion) {
        return replaced(effects, Map.of(ForgePotion.NEUTRAL_DAMAGE_EFFECT_ID, potion.effectId(),
                ForgePotion.NEUTRAL_LIFE_STEAL_EFFECT_ID, potion.lifeStealEffectId()), potion.keptDamagePercent());
    }

    /** Remplace des effets par d'autres, en gardant ce pourcentage de leur valeur ; vide si l'objet n'en a aucun. */
    private static Optional<List<ItemEffect>> replaced(List<ItemEffect> effects, Map<Integer, Integer> replacements,
                                                       int kept) {
        if (effects.stream().noneMatch(effect -> replacements.containsKey(effect.effectId()))) {
            return Optional.empty();
        }
        return Optional.of(effects.stream().map(effect -> {
            Integer replacement = replacements.get(effect.effectId());
            if (replacement == null) {
                return effect;
            }
            int min = Math.max(1, effect.min() * kept / 100);
            return new ItemEffect(replacement, min, Math.max(min, effect.max() * kept / 100));
        }).toList());
    }

    /**
     * Les effets de l'objet après l'ajout sûr de points à un bonus (commande des maîtres du jeu) : le malus contraire
     * baisse d'abord, sinon le bonus monte ou apparaît, sans limite ni perte, puits gardé.
     */
    public static List<ItemEffect> withBonus(List<ItemEffect> effects, int effectId, int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Bonus amount must be positive: " + amount);
        }
        List<ItemEffect> result = new ArrayList<>(effects);
        add(result, effectId, amount);
        return result;
    }

    /** Poids des bonus des effets : leur valeur tirée, ou le haut de leur fourchette (modèle). */
    private double weightOf(List<ItemEffect> effects, boolean upper) {
        double weight = 0;
        for (ItemEffect effect : effects) {
            if (StatEffect.fromEffectId(effect.effectId()).filter(StatEffect::isBonus).isPresent()) {
                weight += (upper ? effect.max() : effect.min()) * unitWeight(effect.effectId());
            }
        }
        return weight;
    }

    /** Valeur de la caractéristique de cet effet : ses bonus moins ses malus. */
    private static int statValue(List<ItemEffect> effects, int effectId, boolean upper) {
        Optional<StatEffect> stat = StatEffect.fromEffectId(effectId);
        if (stat.isEmpty()) {
            return 0;
        }
        int value = 0;
        for (ItemEffect effect : effects) {
            Optional<StatEffect> other = StatEffect.fromEffectId(effect.effectId());
            if (other.isPresent() && other.get().stat() == stat.get().stat()) {
                value += other.get().contribution(upper ? effect.max() : effect.min());
            }
        }
        return value;
    }

    /** Ajoute des points à un bonus : le malus contraire baisse d'abord, sinon le bonus monte ou apparaît. */
    private static void add(List<ItemEffect> effects, int effectId, int amount) {
        Optional<Integer> opposite = StatEffect.fromEffectId(effectId).flatMap(StatEffect::opposite)
                .map(StatEffect::effectId);
        int remaining = amount;
        for (int index = 0; index < effects.size() && opposite.isPresent() && remaining > 0; index++) {
            ItemEffect effect = effects.get(index);
            if (effect.effectId() == opposite.get()) {
                int reduced = Math.min(effect.min(), remaining);
                remaining -= reduced;
                if (effect.min() == reduced) {
                    effects.remove(index--);
                } else {
                    effects.set(index, ItemEffect.fixed(effect.effectId(), effect.min() - reduced));
                }
            }
        }
        if (remaining == 0) {
            return;
        }
        for (int index = 0; index < effects.size(); index++) {
            ItemEffect effect = effects.get(index);
            if (effect.effectId() == effectId) {
                effects.set(index, ItemEffect.fixed(effectId, effect.min() + remaining));
                return;
            }
        }
        effects.add(ItemEffect.fixed(effectId, remaining));
    }

    /**
     * Fait perdre au moins ce poids aux bonus de l'objet, pris au hasard, sauf à celui de la rune (sauf en cas
     * d'échec, s'il est le seul).
     *
     * @return le poids effectivement perdu
     */
    private double lose(List<ItemEffect> effects, double needed, int runeEffectId, boolean failed,
                        RandomGenerator random) {
        List<Integer> candidates = losable(effects, runeEffectId, false);
        if (candidates.isEmpty() && failed) {
            candidates = losable(effects, runeEffectId, true);
        }
        double lost = 0;
        while (lost < needed && !candidates.isEmpty()) {
            int effectId = candidates.get(random.nextInt(candidates.size()));
            int index = indexOf(effects, effectId);
            ItemEffect effect = effects.get(index);
            double unit = unitWeight(effectId);
            int points = (int) Math.min(effect.min(), Math.ceil((needed - lost) / unit));
            lost += points * unit;
            if (points == effect.min()) {
                effects.remove(index);
                candidates = new ArrayList<>(candidates);
                candidates.remove(Integer.valueOf(effectId));
            } else {
                effects.set(index, ItemEffect.fixed(effectId, effect.min() - points));
            }
        }
        return lost;
    }

    private List<Integer> losable(List<ItemEffect> effects, int runeEffectId, boolean includingRune) {
        return effects.stream()
                .filter(effect -> includingRune || effect.effectId() != runeEffectId)
                .filter(effect -> effect.isFixed() && effect.min() > 0 && unitWeight(effect.effectId()) > 0)
                .filter(effect -> StatEffect.fromEffectId(effect.effectId()).filter(StatEffect::isBonus).isPresent())
                .map(ItemEffect::effectId)
                .distinct()
                .toList();
    }

    private static int indexOf(List<ItemEffect> effects, int effectId) {
        for (int index = 0; index < effects.size(); index++) {
            if (effects.get(index).effectId() == effectId) {
                return index;
            }
        }
        throw new IllegalStateException("No effect " + effectId);
    }
}
