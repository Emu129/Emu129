package fr.emu129.domain.item;

import java.util.List;
import java.util.Objects;

/** Des exemplaires identiques posés sur une cellule d'une carte, que le premier venu peut ramasser. */
public record GroundItem(int cellId, ItemTemplate template, int quantity, List<ItemEffect> effects) {

    public GroundItem {
        Objects.requireNonNull(template, "template");
        effects = List.copyOf(effects);
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive: " + quantity);
        }
    }

    public int weight() {
        return template.weight() * quantity;
    }
}
