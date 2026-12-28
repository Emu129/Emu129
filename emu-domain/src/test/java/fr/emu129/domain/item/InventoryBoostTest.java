package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.Stat;

/** Friandises, bénédictions de PNJ et comptes du sac. */
class InventoryBoostTest {

    private static final ItemTemplate CANDY = new ItemTemplate(7799, "Friandise", 89, ItemSuperType.RESOURCE, 1, 1, 1,
            List.of());
    private static final ItemTemplate BLESSING = new ItemTemplate(9000, "Clairvoyance", 90,
            ItemSuperType.ROLEPLAY_BUFF, 1, 0, 0, List.of());
    private static final ItemTemplate WEARINESS = new ItemTemplate(11552, "Fatigue", 30, ItemSuperType.CURSE, 1, 0, 0,
            List.of());
    private static final ItemTemplate WHEAT = new ItemTemplate(289, "Blé", 34, ItemSuperType.RESOURCE, 1, 2, 1,
            List.of());
    private static final ItemTemplate SWORD = new ItemTemplate(200, "Épée", 6, ItemSuperType.WEAPON, 1, 10, 1000,
            List.of());
    private static final ItemEffect STRENGTH = ItemEffect.fixed(118, 20);

    private static Item item(long id, ItemTemplate template, int quantity, EquipmentSlot slot, ItemEffect... effects) {
        return new Item(new ItemId(id), template, quantity, Optional.ofNullable(slot), List.of(effects));
    }

    private static ItemEffect fights(int left) {
        return ItemEffect.fixed(ItemUse.REMAINING_FIGHTS, left);
    }

    @Test
    void aFirstCandyTakesTheBoostSlot() {
        List<ItemEffect> effects = List.of(STRENGTH, fights(10));

        assertThat(Inventory.EMPTY.startBoost(CANDY, effects)).containsExactly(new InventoryChange.Created(
                new ItemDraft(CANDY, 1, Optional.of(EquipmentSlot.BOOST), effects)));
    }

    @Test
    void aNewCandyReplacesTheOneInProgress() {
        Inventory inventory = new Inventory(List.of(item(1, CANDY, 1, EquipmentSlot.BOOST, STRENGTH, fights(3))));
        List<ItemEffect> effects = List.of(fights(10));

        assertThat(inventory.startBoost(CANDY, effects)).containsExactly(new InventoryChange.Deleted(new ItemId(1)),
                new InventoryChange.Created(new ItemDraft(CANDY, 1, Optional.of(EquipmentSlot.BOOST), effects)));
    }

    @Test
    void eachFightTakesOneFightFromTheCandyAndKeepsItsOtherEffects() {
        Inventory inventory = new Inventory(List.of(item(1, CANDY, 1, EquipmentSlot.BOOST, STRENGTH, fights(3))));

        assertThat(inventory.spendBoostFight()).containsExactly(
                new InventoryChange.EffectsChanged(new ItemId(1), List.of(STRENGTH, fights(2))));
    }

    @Test
    void theCandyVanishesAfterItsLastFight() {
        assertThat(new Inventory(List.of(item(1, CANDY, 1, EquipmentSlot.BOOST, STRENGTH, fights(2))))
                .spendBoostFight()).containsExactly(
                        new InventoryChange.EffectsChanged(new ItemId(1), List.of(STRENGTH, fights(1))));
        assertThat(new Inventory(List.of(item(1, CANDY, 1, EquipmentSlot.BOOST, STRENGTH, fights(1))))
                .spendBoostFight()).containsExactly(new InventoryChange.Deleted(new ItemId(1)));
        assertThat(new Inventory(List.of(item(1, CANDY, 1, EquipmentSlot.BOOST, STRENGTH))).spendBoostFight())
                .containsExactly(new InventoryChange.Deleted(new ItemId(1)));
    }

    @Test
    void withoutCandyAFightChangesNothing() {
        assertThat(new Inventory(List.of(item(1, CANDY, 1, null, fights(3)))).spendBoostFight()).isEmpty();
    }

    @Test
    void theBlessingsOfNpcsEndWithTheFirstFight() {
        Inventory inventory = new Inventory(List.of(item(1, WHEAT, 5, null), item(2, BLESSING, 1, null),
                item(3, CANDY, 1, EquipmentSlot.BOOST, fights(3))));

        assertThat(inventory.dropBlessings()).containsExactly(new InventoryChange.Deleted(new ItemId(2)));
    }

    @Test
    void aCurseWeighsFromTheBagUntilTheNextFight() {
        Item weariness = item(1, WEARINESS, 2, null, ItemEffect.fixed(157, 200), fights(1));
        Inventory inventory = new Inventory(List.of(weariness, item(2, SWORD, 1, EquipmentSlot.WEAPON, STRENGTH),
                item(3, SWORD, 1, null, STRENGTH)));

        assertThat(inventory.equipmentStats().get(Stat.STRENGTH)).isEqualTo(20 - 200);
        assertThat(weariness.canLeaveBag()).isFalse();
        assertThat(inventory.dropBlessings()).containsExactly(new InventoryChange.Deleted(new ItemId(1)));
    }

    @Test
    void onlyTheBagCountsAsCarriedButEverythingWeighs() {
        Inventory inventory = new Inventory(List.of(item(1, WHEAT, 5, null), item(2, WHEAT, 3, null, STRENGTH),
                item(3, SWORD, 1, EquipmentSlot.WEAPON), item(4, SWORD, 2, null)));

        assertThat(inventory.carried(289)).isEqualTo(8);
        assertThat(inventory.carried(200)).isEqualTo(2);
        assertThat(inventory.carried(999)).isZero();
        assertThat(inventory.usedPods()).isEqualTo(8 * 2 + 3 * 10);
        assertThat(inventory.wornTemplateIds()).containsExactly(200);
    }

    @Test
    void aCreatedItemGetsAProvisionalIdentifierThatNoOtherItemHas() {
        Inventory once = Inventory.EMPTY.after(Inventory.EMPTY.startBoost(CANDY, List.of(fights(2))));
        Inventory twice = once.after(List.of(new InventoryChange.Created(
                new ItemDraft(WHEAT, 4, Optional.empty(), List.of()))));

        assertThat(once.items()).extracting(Item::id).containsExactly(new ItemId(Long.MAX_VALUE));
        assertThat(twice.items()).extracting(Item::id)
                .containsExactly(new ItemId(Long.MAX_VALUE), new ItemId(Long.MAX_VALUE - 1));
        assertThat(twice.carried(289)).isEqualTo(4);
    }

    @Test
    void appliedChangesGiveTheInventoryThatWillBeSaved() {
        Inventory inventory = new Inventory(List.of(item(1, WHEAT, 5, null), item(2, SWORD, 1, null),
                item(3, CANDY, 1, EquipmentSlot.BOOST, fights(3))));

        Inventory after = inventory.after(List.of(new InventoryChange.QuantityChanged(new ItemId(1), 2),
                new InventoryChange.Moved(new ItemId(2), Optional.of(EquipmentSlot.WEAPON)),
                new InventoryChange.EffectsChanged(new ItemId(2), List.of(STRENGTH)),
                new InventoryChange.Deleted(new ItemId(3))));

        assertThat(after.items()).containsExactly(item(1, WHEAT, 2, null),
                item(2, SWORD, 1, EquipmentSlot.WEAPON, STRENGTH));
    }
}
