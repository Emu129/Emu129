package fr.emu129.domain.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Un objet possédé : un ou plusieurs exemplaires identiques, dans le sac ou porté.
 *
 * @param slot emplacement où il est porté ; vide s'il est dans le sac
 */
public record Item(ItemId id, ItemTemplate template, int quantity, Optional<EquipmentSlot> slot,
                   List<ItemEffect> effects) {

    public Item {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(slot, "slot");
        effects = List.copyOf(effects);
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive: " + quantity);
        }
        if (slot.isPresent() && quantity != 1) {
            throw new IllegalArgumentException("An equipped item is unique: " + quantity);
        }
    }

    /**
     * Effet du client 1.29.1 qui donne à un objet l'apparence d'un autre modèle (troisième paramètre) : celle
     * de l'objet d'apparat qu'on lui a appliqué.
     */
    public static final int APPEARANCE_EFFECT = 970;

    /** Modèle de l'objet d'apparat appliqué, dont l'objet prend l'apparence. */
    public OptionalInt appearance() {
        return effects.stream().filter(effect -> effect.effectId() == APPEARANCE_EFFECT)
                .mapToInt(ItemEffect::min).findFirst();
    }

    /** Les effets de l'objet avec l'apparence de ce modèle, ou sans apparence empruntée. */
    public List<ItemEffect> effectsWithAppearance(OptionalInt templateId) {
        List<ItemEffect> result = new ArrayList<>(effects.stream()
                .filter(effect -> effect.effectId() != APPEARANCE_EFFECT).toList());
        templateId.ifPresent(id -> result.add(ItemEffect.fixed(APPEARANCE_EFFECT, id)));
        return result;
    }

    public boolean isEquipped() {
        return slot.isPresent();
    }

    /** Même modèle, mêmes effets : des exemplaires rangés dans le sac s'empilent. */
    public boolean stacksWith(ItemTemplate otherTemplate, List<ItemEffect> otherEffects) {
        return !isEquipped() && template.id() == otherTemplate.id() && effects.equals(otherEffects);
    }

    public int totalWeight() {
        return template.weight() * quantity;
    }
}
