package fr.emu129.domain.character;

import java.util.Objects;

public record Colors(Color primary, Color secondary, Color tertiary) {

    public static final Colors DEFAULT = new Colors(Color.DEFAULT, Color.DEFAULT, Color.DEFAULT);

    public Colors {
        Objects.requireNonNull(primary, "primary");
        Objects.requireNonNull(secondary, "secondary");
        Objects.requireNonNull(tertiary, "tertiary");
    }
}
