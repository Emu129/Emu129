package fr.emu129.application.service.item;

import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EtherealWeapon;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;

/** Use les armes éthérées à chaque combat, jusqu'à ce qu'elles se dématérialisent. */
public final class WeaponWear {

    private final Inventories inventories;
    private final PresenceRegistry presence;

    public WeaponWear(Inventories inventories, PresenceRegistry presence) {
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    /** Le joueur a fini un combat, hors défi. */
    public void fightFought(CharacterId owner) {
        Inventory inventory = inventories.of(owner);
        EtherealWeapon.wearOut(inventory).ifPresent(worn -> {
            inventories.apply(owner, inventory, List.of(worn));
            if (worn instanceof InventoryChange.Deleted) {
                presence.find(owner).ifPresent(player ->
                        player.connection().notify(new GameNotification.WeaponVanished()));
            }
        });
    }
}
