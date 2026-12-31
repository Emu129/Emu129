package fr.emu129.domain.calendar;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Un événement qui revient chaque année : son contenu paraît quand il commence et disparaît quand il finit. */
public enum WorldEvent {
    HALLOWEEN(2, "Halouine"),
    CHRISTMAS(1, "Nowel"),
    GROZILLA(3, "Grozilla et Grasmera"),
    VALENTINE(4, "Sain Ballotin");

    private final int number;
    private final String title;

    WorldEvent(int number, String title) {
        this.number = number;
        this.title = title;
    }

    /** Le numéro qui le désigne dans la console : il ne change jamais. */
    public int number() {
        return number;
    }

    /** Son nom en jeu. */
    public String title() {
        return title;
    }

    /** L'événement qui porte ce nom, en jeu ou dans les réglages, ou ce numéro. */
    public static Optional<WorldEvent> named(String name) {
        String wanted = name.toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(event -> event.name().equals(wanted) || event.title.toUpperCase(Locale.ROOT).equals(wanted)
                        || String.valueOf(event.number).equals(wanted))
                .findFirst();
    }
}
