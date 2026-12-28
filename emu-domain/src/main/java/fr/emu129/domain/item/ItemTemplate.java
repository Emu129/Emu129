package fr.emu129.domain.item;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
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
 * @param itemSet    panoplie dont l'objet fait partie
 * @param diet       comment élever ce familier ; vide pour tout autre objet
 * @param twoHanded  arme qui se tient à deux mains, donc sans bouclier
 */
public record ItemTemplate(int id, String name, int typeId, ItemSuperType superType, int level, int weight,
                           int price, List<ItemEffect> effects, ItemConditions conditions,
                           Optional<ItemSet> itemSet, Optional<PetDiet> diet, boolean twoHanded) {

    /** Un PNJ rachète un objet dix fois moins cher qu'il ne le vend. */
    public static final int RESALE_DIVISOR = 10;

    public ItemTemplate {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(superType, "superType");
        Objects.requireNonNull(conditions, "conditions");
        Objects.requireNonNull(itemSet, "itemSet");
        Objects.requireNonNull(diet, "diet");
        effects = typeId == LivingItem.LIVING_ITEM_TYPE
                ? List.copyOf(LivingItem.fixTemplateEffects(id, effects)) : List.copyOf(effects);
        if (id <= 0 || level < 0 || weight < 0 || price < 0) {
            throw new IllegalArgumentException("Invalid item template " + id);
        }
    }

    /** Modèle qui ne prend pas les deux mains. */
    public ItemTemplate(int id, String name, int typeId, ItemSuperType superType, int level, int weight, int price,
                        List<ItemEffect> effects, ItemConditions conditions, Optional<ItemSet> itemSet,
                        Optional<PetDiet> diet) {
        this(id, name, typeId, superType, level, weight, price, effects, conditions, itemSet, diet, false);
    }

    /** Modèle qui n'est pas un familier à élever. */
    public ItemTemplate(int id, String name, int typeId, ItemSuperType superType, int level, int weight, int price,
                        List<ItemEffect> effects, ItemConditions conditions, Optional<ItemSet> itemSet) {
        this(id, name, typeId, superType, level, weight, price, effects, conditions, itemSet, Optional.empty());
    }

    /** Modèle hors panoplie. */
    public ItemTemplate(int id, String name, int typeId, ItemSuperType superType, int level, int weight, int price,
                        List<ItemEffect> effects, ItemConditions conditions) {
        this(id, name, typeId, superType, level, weight, price, effects, conditions, Optional.empty());
    }

    /** Modèle hors panoplie, sans autre condition que son niveau. */
    public ItemTemplate(int id, String name, int typeId, ItemSuperType superType, int level, int weight, int price,
                        List<ItemEffect> effects) {
        this(id, name, typeId, superType, level, weight, price, effects, ItemConditions.NONE);
    }

    /** Le même modèle, membre de cette panoplie. */
    public ItemTemplate inSet(ItemSet set) {
        return new ItemTemplate(id, name, typeId, superType, level, weight, price, effects, conditions,
                Optional.of(set), diet, twoHanded);
    }

    /** Le même modèle, familier qui s'élève ainsi. */
    public ItemTemplate raisedWith(PetDiet petDiet) {
        return new ItemTemplate(id, name, typeId, superType, level, weight, price, effects, conditions, itemSet,
                Optional.of(petDiet), twoHanded);
    }

    /** Le même modèle, arme qui se tient à deux mains. */
    public ItemTemplate heldInTwoHands() {
        return new ItemTemplate(id, name, typeId, superType, level, weight, price, effects, conditions, itemSet, diet,
                true);
    }

    /** Ce qu'un PNJ marchand rend pour des exemplaires : le dixième de leur prix, arrondi en dessous. */
    public long resalePrice(int quantity) {
        return (long) price * quantity / RESALE_DIVISOR;
    }

    /**
     * Effets d'un nouvel exemplaire, tirés au hasard dans les fourchettes. Un familier arrive sans les bonus qu'il
     * gagnera en mangeant : leur fourchette dit jusqu'où ils montent.
     */
    public List<ItemEffect> roll(RandomGenerator random) {
        return effects.stream()
                .filter(effect -> effect.isFixed() || diet.isEmpty() || !diet.get().raises(effect.effectId()))
                .map(effect -> effect.roll(random)).toList();
    }

    /** Effets d'un exemplaire au jet parfait. */
    public List<ItemEffect> perfectRoll() {
        return effects.stream().map(ItemEffect::perfect).toList();
    }
}
