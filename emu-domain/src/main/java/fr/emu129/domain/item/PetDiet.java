package fr.emu129.domain.item;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.domain.character.Stat;

/**
 * Ce qu'il faut savoir pour élever un familier : ce qu'il mange, à quel rythme, et jusqu'où montent ses bonus.
 *
 * @param power           total des bonus au maximum, en points de poids (1 pour une force, 4 pour un % de résistance…)
 * @param mealTimes       temps entre deux repas ; vide s'il n'a jamais faim
 * @param ghostTemplateId fantôme qu'il devient en mourant ; vide s'il ne meurt pas
 * @param certificateTemplateId certificat que donne le chanil qui le garde ; vide s'il ne le prend pas
 */
public record PetDiet(int power, Optional<MealTimes> mealTimes, OptionalInt ghostTemplateId,
                      OptionalInt certificateTemplateId, List<PetFood> foods) {

    /**
     * @param min avant ce délai, il n'a pas encore faim
     * @param max après ce délai, son maître l'a oublié
     */
    public record MealTimes(Duration min, Duration max) {
        public MealTimes {
            if (min.isNegative() || min.compareTo(max) >= 0) {
                throw new IllegalArgumentException("Invalid meal times: " + min + ".." + max);
            }
        }
    }

    public PetDiet {
        Objects.requireNonNull(mealTimes, "mealTimes");
        Objects.requireNonNull(ghostTemplateId, "ghostTemplateId");
        Objects.requireNonNull(certificateTemplateId, "certificateTemplateId");
        foods = List.copyOf(foods);
        if (power < 0) {
            throw new IllegalArgumentException("Negative power: " + power);
        }
    }

    /** Un familier que le chanil ne prend pas. */
    public PetDiet(int power, Optional<MealTimes> mealTimes, OptionalInt ghostTemplateId, List<PetFood> foods) {
        this(power, mealTimes, ghostTemplateId, OptionalInt.empty(), foods);
    }

    /** Ce bonus s'obtient-il en le nourrissant ? */
    public boolean raises(int effectId) {
        return foods.stream().anyMatch(food -> food.effectId() == effectId);
    }

    /** Ce que lui apporte cette ressource ; vide s'il n'en veut pas. */
    public Optional<PetFood> mealOf(ItemTemplate food) {
        return foods.stream().filter(candidate -> candidate.isMeal(food)).findFirst();
    }

    /** Ce qu'il gagne d'un coup : 10 pods, 5 points d'initiative, 1 point d'une autre caractéristique. */
    static int gainOf(int effectId) {
        return switch (statOf(effectId)) {
            case PODS -> 10;
            case INITIATIVE -> 5;
            default -> 1;
        };
    }

    /** Poids d'un point de ce bonus dans la puissance du familier. */
    static int weightOf(int effectId) {
        return switch (statOf(effectId)) {
            case DAMAGE, HEALS -> 8;
            case EARTH_RESISTANCE_PERCENT, WATER_RESISTANCE_PERCENT, AIR_RESISTANCE_PERCENT, FIRE_RESISTANCE_PERCENT,
                 NEUTRAL_RESISTANCE_PERCENT -> 4;
            case WISDOM -> 3;
            case DAMAGE_PERCENT -> 2;
            default -> 1;
        };
    }

    private static Stat statOf(int effectId) {
        return StatEffect.fromEffectId(effectId).orElseThrow().stat();
    }
}
