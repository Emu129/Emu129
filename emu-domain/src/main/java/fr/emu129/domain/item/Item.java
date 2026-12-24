package fr.emu129.domain.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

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
    public static final int APPEARANCE_EFFECT = LivingItem.TEMPLATE_EFFECT;
    /** Humeur d'un objet associé, comme un obvijevant (1 : satisfait). */
    public static final int MOOD_EFFECT = LivingItem.MOOD_EFFECT;
    /**
     * Apparence choisie d'un objet associé. Avec elle, le client le traite comme un obvijevant associé : il montre
     * sous l'inventaire le panneau qui propose de le dissocier.
     */
    public static final int SKIN_EFFECT = LivingItem.SKIN_EFFECT;
    private static final Set<Integer> ASSOCIATION_EFFECTS = Set.of(APPEARANCE_EFFECT,
            MOOD_EFFECT, SKIN_EFFECT);

    /** Modèle de l'objet d'apparat appliqué, dont l'objet prend l'apparence. */
    public OptionalInt appearance() {
        if (LivingItem.isAssociated(this)) {
            return OptionalInt.empty();
        }
        return effects.stream().filter(effect -> effect.effectId() == APPEARANCE_EFFECT)
                .mapToInt(ItemEffect::min).findFirst();
    }

    /**
     * Les effets de l'objet associé à l'objet d'apparat de ce modèle (apparence, humeur satisfaite, première
     * apparence), ou sans objet d'apparat.
     */
    public List<ItemEffect> effectsWithAppearance(OptionalInt templateId) {
        List<ItemEffect> result = new ArrayList<>(effects.stream()
                .filter(effect -> !ASSOCIATION_EFFECTS.contains(effect.effectId())).toList());
        templateId.ifPresent(id -> {
            result.add(ItemEffect.fixed(APPEARANCE_EFFECT, id));
            result.add(ItemEffect.fixed(MOOD_EFFECT, 1));
            result.add(ItemEffect.fixed(SKIN_EFFECT, 1));
        });
        return result;
    }

    public boolean isEquipped() {
        return slot.isPresent();
    }

    /** Friandise mangée, dont les bonus comptent encore pour quelques combats. */
    public boolean isBoost() {
        return slot.filter(EquipmentSlot.BOOST::equals).isPresent();
    }

    /** Même modèle, mêmes effets : des exemplaires rangés dans le sac s'empilent. */
    public boolean stacksWith(ItemTemplate otherTemplate, List<ItemEffect> otherEffects) {
        return !isEquipped() && template.id() == otherTemplate.id() && effects.equals(otherEffects);
    }

    public int totalWeight() {
        return template.weight() * quantity;
    }
}
