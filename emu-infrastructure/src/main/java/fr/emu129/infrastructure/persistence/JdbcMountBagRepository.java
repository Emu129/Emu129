package fr.emu129.infrastructure.persistence;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MountBagRepository;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.mount.MountId;

/** Objets portés par les dragodindes, dans la sauvegarde. */
public final class JdbcMountBagRepository implements MountBagRepository {

    private final StoredItems items;

    public JdbcMountBagRepository(JdbcClient jdbc, ItemTemplateRepository templates) {
        this.items = new StoredItems(jdbc, templates, "mount_items", "mount_item_effects", "mount_id");
    }

    @Override
    public Inventory load(MountId mount) {
        return items.load(mount.value());
    }

    @Override
    public Item add(MountId mount, ItemDraft draft) {
        return items.add(mount.value(), draft);
    }

    @Override
    public void updateQuantity(ItemId id, int quantity) {
        items.updateQuantity(id, quantity);
    }

    @Override
    public void delete(ItemId id) {
        items.delete(id);
    }
}
