package fr.emu129.domain.item;

import java.util.Objects;

/**
 * Ce que mange un familier et le bonus que cela lui donne.
 *
 * @param effectId effet du client qui monte (118 force, 124 sagesse…)
 * @param foodId   modèle d'objet, type d'objet ou monstre, selon kind
 * @param quantity monstres à vaincre pour gagner un cran ; 1 pour une ressource, qui compte pour un repas
 */
public record PetFood(int effectId, Kind kind, int foodId, int quantity) {

    public enum Kind {
        /** Une ressource précise. */
        ITEM,
        /** Toutes les ressources d'un type : poissons, viandes, fleurs… */
        ITEM_TYPE,
        /** Un monstre vaincu, pour les dévoreurs d'âmes. */
        MONSTER
    }

    public PetFood {
        Objects.requireNonNull(kind, "kind");
        if (quantity <= 0 || foodId <= 0 || StatEffect.fromEffectId(effectId).isEmpty()) {
            throw new IllegalArgumentException("Invalid pet food " + foodId + " x" + quantity + " for " + effectId);
        }
    }

    boolean isMeal(ItemTemplate food) {
        return switch (kind) {
            case ITEM -> food.id() == foodId;
            case ITEM_TYPE -> food.typeId() == foodId;
            case MONSTER -> false;
        };
    }
}
