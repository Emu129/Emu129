package fr.emu129.domain.item;

import java.util.OptionalInt;

/** Objets portés visibles sur le personnage, par numéro de modèle : le client en tire le dessin. */
public record Accessories(OptionalInt weapon, OptionalInt hat, OptionalInt cape, OptionalInt pet, OptionalInt shield) {

    public static final Accessories NONE = new Accessories(OptionalInt.empty(), OptionalInt.empty(),
            OptionalInt.empty(), OptionalInt.empty(), OptionalInt.empty());
}
