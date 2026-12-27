package fr.emu129.domain.guild;

import java.util.Optional;

/** Le blason : un fond et un symbole du client, chacun avec sa couleur RGB. Deux guildes n'ont jamais le même. */
public record GuildEmblem(int background, int backgroundColor, int symbol, int symbolColor) {

    /** Fonds et symboles que propose le client. */
    public static final int BACKGROUNDS = 17;
    public static final int SYMBOLS = 104;
    private static final int WHITE = 0xFFFFFF;

    public GuildEmblem {
        if (!isValid(background, backgroundColor, symbol, symbolColor)) {
            throw new IllegalArgumentException("Invalid guild emblem");
        }
    }

    public static Optional<GuildEmblem> parse(int background, int backgroundColor, int symbol, int symbolColor) {
        return isValid(background, backgroundColor, symbol, symbolColor)
                ? Optional.of(new GuildEmblem(background, backgroundColor, symbol, symbolColor)) : Optional.empty();
    }

    private static boolean isValid(int background, int backgroundColor, int symbol, int symbolColor) {
        return background >= 1 && background <= BACKGROUNDS && symbol >= 1 && symbol <= SYMBOLS
                && isColor(backgroundColor) && isColor(symbolColor);
    }

    private static boolean isColor(int rgb) {
        return rgb >= 0 && rgb <= WHITE;
    }
}
