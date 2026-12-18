package fr.emu129.domain.world;

import java.util.Objects;
import java.util.OptionalInt;

/**
 * Allure d'un personnage posée par un maître du jeu, le temps de sa connexion : un autre dessin (celui d'un
 * monstre ou d'un PNJ, par son numéro de gfx) et une taille en pourcentage.
 *
 * @param morph dessin à la place de celui de la classe ; vide pour garder le sien
 * @param scale taille, 100 pour la normale
 */
public record Appearance(OptionalInt morph, int scale) {

    public static final int NORMAL_SCALE = 100;
    public static final int MIN_SCALE = 10;
    public static final int MAX_SCALE = 500;
    public static final Appearance NORMAL = new Appearance(OptionalInt.empty(), NORMAL_SCALE);

    public Appearance {
        Objects.requireNonNull(morph, "morph");
        if (scale < MIN_SCALE || scale > MAX_SCALE) {
            throw new IllegalArgumentException("Scale out of range: " + scale);
        }
        if (morph.isPresent() && morph.getAsInt() <= 0) {
            throw new IllegalArgumentException("Invalid morph: " + morph.getAsInt());
        }
    }

    public Appearance morphedInto(int gfxId) {
        return new Appearance(OptionalInt.of(gfxId), scale);
    }

    public Appearance scaledTo(int percent) {
        return new Appearance(morph, percent);
    }
}
