package fr.emu129.protocol.outgoing;

import java.util.Objects;

/**
 * Ce que le client affiche d'un personnage. Couleurs en RVB, -1 pour la couleur par défaut.
 */
public record CharacterSummary(
        long id,
        String name,
        int level,
        int skin,
        int breedId,
        int genderId,
        int primaryColor,
        int secondaryColor,
        int tertiaryColor,
        ItemView.Accessories accessories) {

    public CharacterSummary {
        Objects.requireNonNull(accessories, "accessories");
    }

    /** Les couleurs sont envoyées en hexadécimal, ou -1. */
    static String color(int rgb) {
        return rgb < 0 ? "-1" : Integer.toHexString(rgb);
    }

    String colors(String separator) {
        return color(primaryColor) + separator + color(secondaryColor) + separator + color(tertiaryColor);
    }
}
