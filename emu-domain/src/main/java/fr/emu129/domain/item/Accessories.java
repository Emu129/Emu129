package fr.emu129.domain.item;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Objets portés visibles sur le personnage, par numéro de modèle : le client en tire le dessin. Une coiffe ou une
 * cape qui porte un Obvijevan montre le modèle de l'Obvijevan, avec son apparence.
 *
 * @param follower dessin du prisonnier qui marche derrière le personnage ; vide pour personne
 */
public record Accessories(OptionalInt weapon, OptionalInt hat, OptionalInt cape, OptionalInt pet, OptionalInt shield,
                          Optional<LivingLook> livingHat, Optional<LivingLook> livingCape,
                          OptionalInt follower) {

    public static final Accessories NONE = new Accessories(OptionalInt.empty(), OptionalInt.empty(),
            OptionalInt.empty(), OptionalInt.empty(), OptionalInt.empty());

    public Accessories {
        Objects.requireNonNull(livingHat, "livingHat");
        Objects.requireNonNull(livingCape, "livingCape");
        Objects.requireNonNull(follower, "follower");
    }

    /** Sans Obvijevan ni prisonnier. */
    public Accessories(OptionalInt weapon, OptionalInt hat, OptionalInt cape, OptionalInt pet, OptionalInt shield) {
        this(weapon, hat, cape, pet, shield, Optional.empty(), Optional.empty(), OptionalInt.empty());
    }

    /**
     * Apparence d'un Obvijevan associé.
     *
     * @param itemType type de l'objet qui le porte (16 coiffe, 17 cape), dont le client prend le dossier de dessins
     * @param skin     apparence choisie, de 1 à 20
     */
    public record LivingLook(int itemType, int skin) {
    }
}
