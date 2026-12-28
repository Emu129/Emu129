package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

/** Malédictions d'Halouine et masques qui s'usent. */
class InventoryCurseTest {

    private static final ItemEffect VITALITY = ItemEffect.fixed(125, 10);
    private static final ItemTemplate CURSE = new ItemTemplate(8169, "Transformation", 27, ItemSuperType.MUTATION, 1, 0,
            1, List.of(fights(3)));
    private static final ItemTemplate HAT = new ItemTemplate(100, "Coiffe", 16, ItemSuperType.HAT, 1, 1, 1,
            List.of());
    private static final ItemTemplate MASK = new ItemTemplate(13106, "Masque", 16, ItemSuperType.HAT, 1, 0, 1,
            List.of(resistance(30)));

    private static ItemEffect fights(int left) {
        return ItemEffect.fixed(ItemUse.REMAINING_FIGHTS, left);
    }

    private static ItemEffect resistance(int left) {
        return new ItemEffect(Item.COSMETIC_RESISTANCE_EFFECT, left, 30);
    }

    private static Item item(long id, ItemTemplate template, EquipmentSlot slot, ItemEffect... effects) {
        return new Item(new ItemId(id), template, 1, Optional.ofNullable(slot), List.of(effects));
    }

    private static Inventory with(Item... items) {
        return new Inventory(List.of(items));
    }

    @Test
    void aSingleCurseHoldsAtATime() {
        assertThat(Inventory.EMPTY.startTransformation(CURSE)).containsExactly(new InventoryChange.Created(
                new ItemDraft(CURSE, 1, Optional.of(EquipmentSlot.TRANSFORMATION), List.of(fights(3)))));
        assertThat(with(item(1, CURSE, EquipmentSlot.TRANSFORMATION, fights(1))).startTransformation(CURSE)).isEmpty();
    }

    @Test
    void aCurseFadesFightAfterFight() {
        assertThat(with(item(1, CURSE, EquipmentSlot.TRANSFORMATION, fights(3))).spendBoostFight())
                .containsExactly(new InventoryChange.EffectsChanged(new ItemId(1), List.of(fights(2))));
        assertThat(with(item(1, CURSE, EquipmentSlot.TRANSFORMATION, fights(1))).spendBoostFight())
                .containsExactly(new InventoryChange.Deleted(new ItemId(1)));
    }

    @Test
    void aCurseCanBeLiftedButNotTakenOff() {
        Item worn = item(1, CURSE, EquipmentSlot.TRANSFORMATION, fights(3));

        assertThat(worn.isTransformation()).isTrue();
        assertThat(worn.isBoost()).isTrue();
        assertThat(worn.canLeaveBag()).isFalse();
        assertThat(item(1, CURSE, null).isTransformation()).isFalse();
        assertThat(with(worn).unequipAll()).isEmpty();
        assertThat(with(worn).endTransformation()).containsExactly(new InventoryChange.Deleted(new ItemId(1)));
        assertThat(Inventory.EMPTY.endTransformation()).isEmpty();
    }

    @Test
    void theHostKeepsTheWearOfItsMask() {
        Inventory inventory = with(item(1, HAT, EquipmentSlot.HAT, VITALITY), item(2, MASK, null, resistance(12)));

        assertThat(inventory.applyCosmetic(new ItemId(2))).isInstanceOfSatisfying(
                Inventory.CosmeticResult.Applied.class, applied -> assertThat(applied.changes()).last()
                        .isEqualTo(new InventoryChange.EffectsChanged(new ItemId(1), masked(12))));
    }

    @Test
    void aMaskTakenOffKeepsItsWear() {
        Inventory inventory = with(item(1, HAT, EquipmentSlot.HAT, masked(12).toArray(ItemEffect[]::new)));

        assertThat(inventory.removeCosmetic(new ItemId(1))).hasValueSatisfying(applied -> {
            assertThat(applied.returned()).isEqualTo(OptionalInt.of(MASK.id()));
            assertThat(applied.returnedEffects()).containsExactly(resistance(12));
            assertThat(applied.changes()).containsExactly(
                    new InventoryChange.EffectsChanged(new ItemId(1), List.of(VITALITY)));
        });
    }

    @Test
    void onlyAWornMaskWearsOutUntilItFallsApart() {
        assertThat(with(item(1, HAT, EquipmentSlot.HAT, masked(2).toArray(ItemEffect[]::new)),
                item(2, HAT, null, masked(5).toArray(ItemEffect[]::new)), item(3, MASK, null, resistance(30)))
                .wearCosmetics()).containsExactly(new InventoryChange.EffectsChanged(new ItemId(1), masked(1)));
        assertThat(with(item(1, HAT, EquipmentSlot.HAT, masked(1).toArray(ItemEffect[]::new))).wearCosmetics())
                .containsExactly(new InventoryChange.EffectsChanged(new ItemId(1), List.of(VITALITY)));
    }

    @Test
    void anOrdinaryCosmeticNeverWearsOut() {
        assertThat(with(item(1, HAT, EquipmentSlot.HAT, ItemEffect.fixed(Item.APPEARANCE_EFFECT, 10958)))
                .wearCosmetics()).isEmpty();
    }

    private static List<ItemEffect> masked(int left) {
        return List.of(VITALITY, ItemEffect.fixed(Item.APPEARANCE_EFFECT, MASK.id()),
                ItemEffect.fixed(Item.MOOD_EFFECT, 1), ItemEffect.fixed(Item.SKIN_EFFECT, 1), resistance(left));
    }
}
