package fr.emu129.domain.item;

import java.util.Objects;
import java.util.Optional;

/** Une modification de l'inventaire, à sauvegarder puis à montrer au joueur, dans l'ordre. */
public sealed interface InventoryChange {

    /** Un nouvel objet apparaît. */
    record Created(ItemDraft draft) implements InventoryChange {
        public Created {
            Objects.requireNonNull(draft, "draft");
        }
    }

    /** Le nombre d'exemplaires d'un objet change. */
    record QuantityChanged(ItemId itemId, int quantity) implements InventoryChange {
        public QuantityChanged {
            Objects.requireNonNull(itemId, "itemId");
        }
    }

    /** Un objet est porté ailleurs, ou rangé dans le sac (emplacement vide). */
    record Moved(ItemId itemId, Optional<EquipmentSlot> slot) implements InventoryChange {
        public Moved {
            Objects.requireNonNull(itemId, "itemId");
            Objects.requireNonNull(slot, "slot");
        }
    }

    /** Un objet disparaît. */
    record Deleted(ItemId itemId) implements InventoryChange {
        public Deleted {
            Objects.requireNonNull(itemId, "itemId");
        }
    }
}
