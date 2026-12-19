package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;

/** Objets des personnages, dans la sauvegarde. */
public interface InventoryRepository {

    /** Les objets dont le modèle n'existe plus dans la base monde sont ignorés. */
    Inventory load(CharacterId owner);

    Item add(CharacterId owner, ItemDraft draft);

    void updateQuantity(ItemId id, int quantity);

    void move(ItemId id, Optional<EquipmentSlot> slot);

    void delete(ItemId id);

    /** Remplace tous les effets d'un objet. */
    void updateEffects(ItemId id, List<ItemEffect> effects);
}
