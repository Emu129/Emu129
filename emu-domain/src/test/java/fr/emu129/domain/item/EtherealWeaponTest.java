package fr.emu129.domain.item;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EtherealWeaponTest {

    private static final ItemEffect STRENGTH = ItemEffect.fixed(118, 7);

    private static Inventory wearing(ItemEffect... effects) {
        ItemTemplate sword = new ItemTemplate(44, "Epée", 6, ItemSuperType.WEAPON, 1, 1, 1, List.of());
        return new Inventory(List.of(new Item(new ItemId(1), sword, 1, Optional.of(EquipmentSlot.WEAPON),
                List.of(effects))));
    }

    @Test
    void anEtherealWeaponWearsOutUntilItVanishes() {
        assertThat(EtherealWeapon.wearOut(wearing(new ItemEffect(812, 10, 10), STRENGTH)))
                .contains(new InventoryChange.EffectsChanged(new ItemId(1),
                        List.of(new ItemEffect(812, 9, 10), STRENGTH)));
        assertThat(EtherealWeapon.wearOut(wearing(new ItemEffect(812, 1, 10))))
                .contains(new InventoryChange.Deleted(new ItemId(1)));
    }

    @Test
    void otherWeaponsNeverWearOut() {
        assertThat(EtherealWeapon.wearOut(wearing(STRENGTH))).isEmpty();
        assertThat(EtherealWeapon.wearOut(new Inventory(List.of()))).isEmpty();
    }
}
