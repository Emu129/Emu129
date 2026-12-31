package fr.emu129.domain.bot;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.Level;

/**
 * Ce que l'administrateur règle pour les bots de ce serveur. Coupés tant que personne ne les demande.
 *
 * @param zones         les régions où ils vivent, et le poids de chacune
 * @param activities    ce qu'ils y font, et le poids de chaque occupation
 * @param countedOnline comptés, ou non, dans le nombre de joueurs en ligne
 * @param habits        leur conduite avec les joueurs et dans leur économie
 * @param watch         ce qu'on relève de leurs actions pour trouver des bugs
 * @param growth        où ils débutent et à quelle vitesse ils progressent
 */
public record BotSettings(boolean enabled, BotPopulation population, Map<BotZone, Integer> zones,
                          Map<BotActivity, Integer> activities, int minLevel, int maxLevel, Set<Breed> breeds,
                          boolean countedOnline, BotHabits habits, BotWatch watch, BotGrowth growth) {

    public static final int MAX_WEIGHT = 100;

    /** Ceux d'un serveur que personne n'a réglé. */
    public static final BotSettings DEFAULT = new BotSettings(false,
            new BotPopulation(BotPopulation.Mode.FIXED, 20, 200, 40, BotPopulation.allDay()),
            Map.of(BotZone.INCARNAM, 20, BotZone.ASTRUB, 40, BotZone.TAINELA, 20, BotZone.AMAKNA, 10, BotZone.BONTA, 10,
                    BotZone.BRAKMAR, 10),
            Map.of(BotActivity.STROLL, 20, BotActivity.CHAT, 10, BotActivity.FIGHT, 40, BotActivity.JOB, 20,
                    BotActivity.MERCHANT, 10), 1, 60, EnumSet.allOf(Breed.class), false, BotHabits.DEFAULT);

    /** Pourquoi des réglages ne peuvent pas être gardés. */
    public enum Problem {
        INVALID_POPULATION,
        INVALID_HOURS,
        INVALID_WEIGHT,
        INVALID_LEVELS,
        INVALID_HELP,
        INVALID_TRADE,
        INVALID_FREQUENCY,
        INVALID_PHRASE,
        INVALID_WATCH,
        INVALID_GROWTH,
        NO_ZONE,
        NO_ACTIVITY,
        NO_BREED
    }

    /** Un poids nul revient à ne pas choisir. */
    public BotSettings {
        Objects.requireNonNull(population, "population");
        Objects.requireNonNull(habits, "habits");
        Objects.requireNonNull(watch, "watch");
        Objects.requireNonNull(growth, "growth");
        zones = chosen(BotZone.class, zones);
        activities = chosen(BotActivity.class, activities);
        breeds = breeds.isEmpty() ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(breeds));
    }

    private static <E extends Enum<E>> Map<E, Integer> chosen(Class<E> type, Map<E, Integer> weights) {
        EnumMap<E, Integer> chosen = new EnumMap<>(type);
        weights.forEach((key, weight) -> {
            if (weight != 0) {
                chosen.put(key, weight);
            }
        });
        return Collections.unmodifiableMap(chosen);
    }

    public BotSettings(boolean enabled, BotPopulation population, Map<BotZone, Integer> zones,
                       Map<BotActivity, Integer> activities, int minLevel, int maxLevel, Set<Breed> breeds,
                       boolean countedOnline, BotHabits habits) {
        this(enabled, population, zones, activities, minLevel, maxLevel, breeds, countedOnline, habits, BotWatch.DEFAULT,
                BotGrowth.DEFAULT);
    }

    public BotSettings watched(BotWatch wanted) {
        return new BotSettings(enabled, population, zones, activities, minLevel, maxLevel, breeds, countedOnline, habits,
                wanted, growth);
    }

    public BotSettings growing(BotGrowth wanted) {
        return new BotSettings(enabled, population, zones, activities, minLevel, maxLevel, breeds, countedOnline, habits,
                watch, wanted);
    }

    public BotSettings switched(boolean on) {
        return new BotSettings(on, population, zones, activities, minLevel, maxLevel, breeds, countedOnline,
                habits, watch, growth);
    }

    /** Où peut aller un bot de ce niveau : à défaut d'une région faite pour lui, celles qui s'en éloignent le moins. */
    public Map<BotZone, Integer> zonesFor(BotActivity activity, int level) {
        boolean toFight = activity == BotActivity.FIGHT;
        int closest = zones.keySet().stream().mapToInt(zone -> zone.distanceFrom(level, toFight)).min().orElse(0);
        return chosen(BotZone.class, zones.entrySet().stream()
                .filter(zone -> zone.getKey().distanceFrom(level, toFight) == closest)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
    }

    /** Tout ce qui empêche de les garder. Coupés, ils peuvent rester incomplets. */
    public Set<Problem> problems() {
        Set<Problem> problems = new LinkedHashSet<>();
        if (!population.hasValidNumbers()) {
            problems.add(Problem.INVALID_POPULATION);
        }
        if (!population.hasValidHours()) {
            problems.add(Problem.INVALID_HOURS);
        }
        if (!validWeights(zones) || !validWeights(activities)) {
            problems.add(Problem.INVALID_WEIGHT);
        }
        if (minLevel < Level.MIN || maxLevel > Level.MAX || minLevel > maxLevel) {
            problems.add(Problem.INVALID_LEVELS);
        }
        if (!habits.hasValidHelp()) {
            problems.add(Problem.INVALID_HELP);
        }
        if (!habits.hasValidTrade()) {
            problems.add(Problem.INVALID_TRADE);
        }
        if (!habits.talk().hasValidFrequency()) {
            problems.add(Problem.INVALID_FREQUENCY);
        }
        if (!habits.talk().hasValidPhrases()) {
            problems.add(Problem.INVALID_PHRASE);
        }
        if (!watch.isValid()) {
            problems.add(Problem.INVALID_WATCH);
        }
        if (!growth.isValid()) {
            problems.add(Problem.INVALID_GROWTH);
        }
        if (enabled && zones.isEmpty()) {
            problems.add(Problem.NO_ZONE);
        }
        if (enabled && activities.isEmpty()) {
            problems.add(Problem.NO_ACTIVITY);
        }
        if (enabled && breeds.isEmpty()) {
            problems.add(Problem.NO_BREED);
        }
        return problems;
    }

    private static boolean validWeights(Map<?, Integer> weights) {
        return weights.values().stream().allMatch(weight -> weight > 0 && weight <= MAX_WEIGHT);
    }
}
