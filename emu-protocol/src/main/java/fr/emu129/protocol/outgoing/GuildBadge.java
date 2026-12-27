package fr.emu129.protocol.outgoing;

import java.util.Objects;
import java.util.Optional;

/** Le nom et le blason d'une guilde, à côté d'un acteur de la carte. Le client lit les nombres en base 36. */
public record GuildBadge(String name, int background, int backgroundColor, int symbol, int symbolColor) {

    static final int RADIX = 36;

    public GuildBadge {
        Objects.requireNonNull(name, "name");
    }

    /** « nom;fond,couleur,symbole,couleur » ; « ; » sans guilde. */
    static String encode(Optional<GuildBadge> guild) {
        return guild.map(badge -> badge.name() + ';' + badge.emblem(',')).orElse(";");
    }

    String emblem(char separator) {
        return Integer.toString(background, RADIX) + separator + Integer.toString(backgroundColor, RADIX) + separator
                + Integer.toString(symbol, RADIX) + separator + Integer.toString(symbolColor, RADIX);
    }
}
