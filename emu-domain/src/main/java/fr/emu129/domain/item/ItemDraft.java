package fr.emu129.domain.item;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Un objet pas encore enregistré : il recevra son identifiant à la sauvegarde. */
public record ItemDraft(ItemTemplate template, int quantity, Optional<EquipmentSlot> slot, List<ItemEffect> effects) {

    public ItemDraft {
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(slot, "slot");
        effects = List.copyOf(effects);
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive: " + quantity);
        }
    }

    public Item withId(ItemId id) {
        return new Item(id, template, quantity, slot, effects);
    }
}
