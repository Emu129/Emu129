package fr.emu129.domain.calendar;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Un événement qui revient chaque année : son contenu paraît quand il commence et disparaît quand il finit. */
public enum WorldEvent {
    HALLOWEEN("Halouine"),
    CHRISTMAS("Nowel"),
    GROZILLA("Grozilla et Grasmera"),
    VALENTINE("Sain Ballotin");

    private final String title;

    WorldEvent(String title) {
        this.title = title;
    }

    /** Son nom en jeu. */
    public String title() {
        return title;
    }

    /** L'événement qui porte ce nom, en jeu ou dans les réglages. */
    public static Optional<WorldEvent> named(String name) {
        String wanted = name.toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(event -> event.name().equals(wanted) || event.title.toUpperCase(Locale.ROOT).equals(wanted))
                .findFirst();
    }
}
