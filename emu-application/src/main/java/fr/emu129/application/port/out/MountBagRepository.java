package fr.emu129.application.port.out;

import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.mount.MountId;

/**
 * Objets portés par les dragodindes, dans la sauvegarde. Ils ont leurs propres identifiants, distincts de ceux des
 * sacs et des coffres.
 */
public interface MountBagRepository {

    /** Vide si elle ne porte rien ; les objets au modèle disparu sont ignorés. */
    Inventory load(MountId mount);

    Item add(MountId mount, ItemDraft draft);

    void updateQuantity(ItemId id, int quantity);

    void delete(ItemId id);
}
