package fr.emu129.domain.character;

import java.util.Objects;

public record Colors(Color primary, Color secondary, Color tertiary) {

    public static final Colors DEFAULT = new Colors(Color.DEFAULT, Color.DEFAULT, Color.DEFAULT);

    private static final Colors PINK = new Colors(Color.of(0xFF6FB5), Color.of(0xFFB3D9), Color.of(0xE0408F));

    public Colors {
        Objects.requireNonNull(primary, "primary");
        Objects.requireNonNull(secondary, "secondary");
        Objects.requireNonNull(tertiary, "tertiary");
    }

    /** Celles qu'on lui voit : les siennes, ou du rose le temps de la rosissure. */
    public Colors seen(boolean blushing) {
        return blushing ? PINK : this;
    }
}
