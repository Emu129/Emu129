package fr.emu129.domain.spell;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Ce que valent les cartes tirées par un combattant : la meilleure combinaison de leurs couleurs. */
public enum CardCombination {
    NOTHING,
    PAIR,
    TWO_PAIRS,
    THREE_OF_A_KIND,
    FOUR_OF_A_KIND;

    /** @param suits la couleur de chaque carte */
    public static CardCombination of(List<Integer> suits) {
        List<Long> counts = List.copyOf(suits.stream()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting())).values());
        long best = counts.stream().mapToLong(Long::longValue).max().orElse(0);
        if (best >= 4) {
            return FOUR_OF_A_KIND;
        }
        if (best == 3) {
            return THREE_OF_A_KIND;
        }
        return switch ((int) counts.stream().filter(count -> count == 2).count()) {
            case 0 -> NOTHING;
            case 1 -> PAIR;
            default -> TWO_PAIRS;
        };
    }
}
