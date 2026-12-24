package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.Level;

class EquipmentSetTest {

    private static final Wearer WEARER = Wearer.atLevel(new Level(10));
    private static final ItemEffect STRENGTH = ItemEffect.fixed(118, 10);
    private static final ItemTemplate RING = template(100, ItemSuperType.RING, 5, ItemConditions.NONE);
    private static final ItemTemplate HAT = template(200, ItemSuperType.HAT, 1, ItemConditions.NONE);
    private static final ItemTemplate OTHER_HAT = template(201, ItemSuperType.HAT, 1, ItemConditions.NONE);
    /** Demande la force que donne l'anneau : l'amulette passe pourtant avant lui dans l'ordre des emplacements. */
    private static final ItemTemplate DEMANDING_AMULET = template(300, ItemSuperType.AMULET, 1,
            ItemConditions.parse("CS>5"));

    private static ItemTemplate template(int id, ItemSuperType superType, int level, ItemConditions conditions) {
        return new ItemTemplate(id, "Objet " + id, 1, superType, level, 1, 10, List.of(), conditions);
    }

    private static Item item(long id, ItemTemplate template, int quantity, EquipmentSlot slot,
                             ItemEffect... effects) {
        return new Item(new ItemId(id), template, quantity, Optional.ofNullable(slot), List.of(effects));
    }

    private static Inventory inventory(Item... items) {
        return new Inventory(List.of(items));
    }

    private static EquipmentSet setOf(Item... worn) {
        return EquipmentSet.of(0, 1, "Ensemble", inventory(worn));
    }

    /** L'inventaire du personnage une fois l'ensemble équipé. */
    private static Inventory equip(EquipmentSet set, Inventory inventory) {
        return inventory.after(set.fit(inventory, WEARER));
    }

    @Test
    void keepsOnlyWhatIsWorn() {
        EquipmentSet set = setOf(item(1, HAT, 1, EquipmentSlot.HAT, STRENGTH), item(2, RING, 3, null));

        assertThat(set.pieces()).containsExactly(
                new EquipmentSet.Piece(EquipmentSlot.HAT, new ItemId(1), HAT.id(), List.of(STRENGTH)));
    }

    @Test
    void wearsTheSetAndNothingElse() {
        EquipmentSet set = setOf(item(1, HAT, 1, EquipmentSlot.HAT));
        Inventory inventory = inventory(item(1, HAT, 1, null), item(2, OTHER_HAT, 1, EquipmentSlot.HAT),
                item(3, RING, 1, EquipmentSlot.LEFT_RING));

        assertThat(set.fit(inventory, WEARER)).containsExactly(
                new InventoryChange.Moved(new ItemId(2), Optional.empty()),
                new InventoryChange.Moved(new ItemId(3), Optional.empty()),
                new InventoryChange.Moved(new ItemId(1), Optional.of(EquipmentSlot.HAT)));
    }

    @Test
    void changesNothingWhenTheSetIsAlreadyWorn() {
        Item hat = item(1, HAT, 1, EquipmentSlot.HAT, STRENGTH);

        assertThat(setOf(hat).fit(inventory(hat, item(2, RING, 1, null)), WEARER)).isEmpty();
    }

    @Test
    void takesTwoRingsOutOfTheSameStackWhateverTheirIds() {
        EquipmentSet set = setOf(item(1, RING, 1, EquipmentSlot.LEFT_RING, STRENGTH),
                item(2, RING, 1, EquipmentSlot.RIGHT_RING, STRENGTH));

        Inventory after = equip(set, inventory(item(8, RING, 3, null, STRENGTH)));

        assertThat(after.equippedIn(EquipmentSlot.LEFT_RING)).isPresent();
        assertThat(after.equippedIn(EquipmentSlot.RIGHT_RING)).isPresent();
        assertThat(after.find(new ItemId(8))).get().extracting(Item::quantity).isEqualTo(1);
        assertThat(set.missingFrom(after)).isEmpty();
    }

    @Test
    void prefersTheSameItemThenTheSameEffectsThenTheSameTemplate() {
        ItemEffect weak = ItemEffect.fixed(118, 1);
        EquipmentSet set = setOf(item(5, HAT, 1, EquipmentSlot.HAT, STRENGTH));

        assertThat(worn(equip(set, inventory(item(1, HAT, 1, null, STRENGTH), item(5, HAT, 1, null, weak)))))
                .as("improved since then").isEqualTo(5);
        assertThat(worn(equip(set, inventory(item(1, HAT, 1, null, weak), item(6, HAT, 1, null, STRENGTH)))))
                .isEqualTo(6);
        assertThat(worn(equip(set, inventory(item(1, HAT, 1, null, weak))))).isEqualTo(1);
    }

    private static long worn(Inventory inventory) {
        return inventory.equippedIn(EquipmentSlot.HAT).orElseThrow().id().value();
    }

    @Test
    void wearsAnItemAfterTheOneThatFulfilsItsConditions() {
        Item amulet = item(1, DEMANDING_AMULET, 1, EquipmentSlot.AMULET);
        Item ring = item(2, RING, 1, EquipmentSlot.LEFT_RING, STRENGTH);
        EquipmentSet set = setOf(amulet, ring);

        Inventory after = equip(set, inventory(item(1, DEMANDING_AMULET, 1, null), item(2, RING, 1, null, STRENGTH)));

        assertThat(after.equippedIn(EquipmentSlot.AMULET)).isPresent();
        assertThat(set.missingFrom(after)).isEmpty();
    }

    @Test
    void leavesTheSlotOfAMissingOrForbiddenItemEmpty() {
        Item hat = item(1, HAT, 1, EquipmentSlot.HAT);
        Item amulet = item(2, DEMANDING_AMULET, 1, EquipmentSlot.AMULET);
        EquipmentSet set = setOf(hat, amulet);

        Inventory after = equip(set, inventory(item(2, DEMANDING_AMULET, 1, null),
                item(3, OTHER_HAT, 1, EquipmentSlot.HAT)));

        assertThat(after.items()).noneMatch(Item::isEquipped);
        assertThat(set.missingFrom(after)).extracting(EquipmentSet.Piece::templateId)
                .containsExactlyInAnyOrder(HAT.id(), DEMANDING_AMULET.id());
    }

    @Test
    void namesTravelInAPacketAndFitTheWindow() {
        assertThat(EquipmentSet.isName("Sagesse été")).isTrue();
        assertThat(EquipmentSet.isName("PP")).isFalse();
        assertThat(EquipmentSet.isName("    ")).isFalse();
        assertThat(EquipmentSet.isName("Feu|2")).isFalse();
        assertThat(EquipmentSet.isName("<b>Feu</b>")).isFalse();
        assertThat(EquipmentSet.isName("x".repeat(21))).isFalse();
        assertThat(EquipmentSet.isNumber(24)).isFalse();
        assertThat(EquipmentSet.isIcon(0)).isFalse();
    }
}
