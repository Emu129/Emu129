package fr.emu129.domain.bot;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * Combien de bots vivent en même temps.
 *
 * @param mode           un nombre fixe, ou en proportion des vrais joueurs
 * @param count          le nombre voulu, en mode fixe
 * @param percent        bots pour cent vrais joueurs, en mode proportionnel
 * @param cap            jamais plus que ce nombre, quel que soit le mode
 * @param hourlyPercents part de ce nombre selon l'heure, de minuit à 23 h
 */
public record BotPopulation(Mode mode, int count, int percent, int cap, List<Integer> hourlyPercents) {

    /** Au-delà, le serveur n'a pas été éprouvé. */
    public static final int MAX_BOTS = 300;
    public static final int MAX_PERCENT = 2_000;
    public static final int HOURS = 24;
    private static final int WHOLE = 100;

    /** Un nombre fixe, ou en proportion des vrais joueurs. */
    public enum Mode {
        FIXED,
        RATIO
    }

    public BotPopulation {
        Objects.requireNonNull(mode, "mode");
        hourlyPercents = List.copyOf(hourlyPercents);
    }

    /** Le même nombre à toute heure. */
    public static List<Integer> allDay() {
        return IntStream.range(0, HOURS).mapToObj(hour -> WHOLE).toList();
    }

    /** Le nombre de bots à cette heure, pour tant de vrais joueurs. */
    public int target(int realPlayers, int hour) {
        long wanted = mode == Mode.FIXED ? count : Math.ceilDiv((long) realPlayers * percent, WHOLE);
        return (int) Math.round(Math.min(wanted, cap) * hourlyPercents.get(hour) / (double) WHOLE);
    }

    boolean hasValidNumbers() {
        return count >= 0 && percent >= 0 && percent <= MAX_PERCENT && cap >= 0 && cap <= MAX_BOTS;
    }

    boolean hasValidHours() {
        return hourlyPercents.size() == HOURS
                && hourlyPercents.stream().allMatch(share -> share >= 0 && share <= WHOLE);
    }
}
