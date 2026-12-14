package fr.emu129.domain.item;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Modèle d'objet, tel que décrit par le client 1.29.1 (même identifiant, qui donne le dessin et le texte).
 *
 * @param typeId    type précis (épée, coiffe, ressource…), qui appartient à la famille superType
 * @param level     niveau requis pour le porter
 * @param weight    pods d'un exemplaire
 * @param price     prix d'un exemplaire chez un PNJ marchand, en kamas
 * @param effects    fourchettes des effets, dans l'ordre du client
 * @param conditions conditions de caractéristiques, de classe… pour le porter ou l'utiliser
 */
public record ItemTemplate(int id, String name, int typeId, ItemSuperType superType, int level, int weight,
                           int price, List<ItemEffect> effects, ItemConditions conditions) {

    /** Un PNJ rachète un objet dix fois moins cher qu'il ne le vend. */
    public static final int RESALE_DIVISOR = 10;

    public ItemTemplate {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(superType, "superType");
        Objects.requireNonNull(conditions, "conditions");
        effects = List.copyOf(effects);
        if (id <= 0 || level < 0 || weight < 0 || price < 0) {
            throw new IllegalArgumentException("Invalid item template " + id);
        }
    }

    /** Modèle sans autre condition que son niveau. */
    public ItemTemplate(int id, String name, int typeId, ItemSuperType superType, int level, int weight, int price,
                        List<ItemEffect> effects) {
        this(id, name, typeId, superType, level, weight, price, effects, ItemConditions.NONE);
    }

    /** Ce qu'un PNJ marchand rend pour des exemplaires : le dixième de leur prix, arrondi en dessous. */
    public long resalePrice(int quantity) {
        return (long) price * quantity / RESALE_DIVISOR;
    }

    /** Effets d'un nouvel exemplaire, tirés au hasard dans les fourchettes. */
    public List<ItemEffect> roll(RandomGenerator random) {
        return effects.stream().map(effect -> effect.roll(random)).toList();
    }

    /** Effets d'un exemplaire au jet parfait. */
    public List<ItemEffect> perfectRoll() {
        return effects.stream().map(ItemEffect::perfect).toList();
    }
}
