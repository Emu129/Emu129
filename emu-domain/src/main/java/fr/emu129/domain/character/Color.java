package fr.emu129.domain.character;

import java.util.OptionalInt;

/** Couleur RVB choisie à la création, ou couleur par défaut de la classe. */
public record Color(OptionalInt rgb) {

    public static final Color DEFAULT = new Color(OptionalInt.empty());
    private static final int MAX_RGB = 0xFFFFFF;

    /** Les valeurs hors de 0..0xFFFFFF (dont -1 envoyé par le client) donnent la couleur par défaut. */
    public static Color of(int rgb) {
        return rgb < 0 || rgb > MAX_RGB ? DEFAULT : new Color(OptionalInt.of(rgb));
    }

    public boolean isDefault() {
        return rgb.isEmpty();
    }
}
