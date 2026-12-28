package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Stat;
import fr.emu129.domain.character.Stats;

class ItemSetTest {

    private static final ItemSet SET = new ItemSet(1, "Panoplie d'essai", List.of(501, 502, 503), Map.of(
            2, List.of(ItemEffect.fixed(118, 10)),
            3, List.of(ItemEffect.fixed(118, 20), ItemEffect.fixed(125, 30))));
    private static final ItemTemplate HAT = new ItemTemplate(501, "Coiffe", 16, ItemSuperType.HAT, 1, 5, 100,
            List.of(new ItemEffect(125, 5, 5))).inSet(SET);
    private static final ItemTemplate CAPE = new ItemTemplate(502, "Cape", 17, ItemSuperType.CAPE, 1, 5, 100,
            List.of()).inSet(SET);
    private static final ItemTemplate RING = new ItemTemplate(503, "Anneau", 9, ItemSuperType.RING, 1, 1, 100,
            List.of()).inSet(SET);
    private static final ItemTemplate DEMANDING_AMULET = new ItemTemplate(600, "Amulette exigeante", 1,
            ItemSuperType.AMULET, 1, 1, 100, List.of(), ItemConditions.parse("CS>30"));
    private static final Wearer STRENGTH_25 = new Wearer(new Level(10), 9, 0, 0, "Archer",
            Stats.of(Map.of(Stat.STRENGTH, 25)));

    private static Item item(long id, ItemTemplate template, EquipmentSlot slot) {
        return new Item(new ItemId(id), template, 1, Optional.ofNullable(slot), template.perfectRoll());
    }

    @Test
    void bonusDependsOnTheNumberOfItemsWorn() {
        assertThat(SET.bonusFor(1)).isEmpty();
        assertThat(SET.bonusFor(4)).isEmpty();

        Inventory one = new Inventory(List.of(item(1, HAT, EquipmentSlot.HAT), item(2, CAPE, null)));
        assertThat(one.equipmentStats()).isEqualTo(Stats.of(Map.of(Stat.VITALITY, 5)));
        assertThat(one.wornItemSets()).containsExactly(new WornItemSet(SET, List.of(501)));

        Inventory two = new Inventory(List.of(item(1, HAT, EquipmentSlot.HAT), item(2, CAPE, EquipmentSlot.CAPE)));
        assertThat(two.equipmentStats()).isEqualTo(Stats.of(Map.of(Stat.VITALITY, 5, Stat.STRENGTH, 10)));

        Inventory three = new Inventory(List.of(item(1, HAT, EquipmentSlot.HAT), item(2, CAPE, EquipmentSlot.CAPE),
                item(3, RING, EquipmentSlot.RIGHT_RING)));
        assertThat(three.equipmentStats()).isEqualTo(Stats.of(Map.of(Stat.VITALITY, 35, Stat.STRENGTH, 20)));
        assertThat(three.wornItemSets()).singleElement().satisfies(worn -> {
            assertThat(worn.templateIds()).containsExactly(501, 502, 503);
            assertThat(worn.bonus()).containsExactly(ItemEffect.fixed(118, 20), ItemEffect.fixed(125, 30));
        });
    }

    @Test
    void anItemOfASetIsWornOnlyOnce() {
        Inventory inventory = new Inventory(List.of(item(1, RING, EquipmentSlot.LEFT_RING), item(2, RING, null)));

        assertThat(inventory.move(new ItemId(2), Optional.of(EquipmentSlot.RIGHT_RING), new Level(10)))
                .isEqualTo(new Inventory.MoveResult.Refused(Inventory.MoveResult.Reason.ALREADY_EQUIPPED));
    }

    @Test
    void conditionsCountTheSetBonus() {
        Inventory withSet = new Inventory(List.of(item(1, HAT, EquipmentSlot.HAT), item(2, CAPE, EquipmentSlot.CAPE),
                item(3, DEMANDING_AMULET, null)));
        assertThat(withSet.move(new ItemId(3), Optional.of(EquipmentSlot.AMULET), STRENGTH_25))
                .isInstanceOf(Inventory.MoveResult.Moved.class);

        Inventory capeInBag = new Inventory(List.of(item(1, HAT, EquipmentSlot.HAT), item(2, CAPE, null),
                item(3, DEMANDING_AMULET, null)));
        assertThat(capeInBag.move(new ItemId(3), Optional.of(EquipmentSlot.AMULET), STRENGTH_25))
                .isEqualTo(new Inventory.MoveResult.Refused(Inventory.MoveResult.Reason.CONDITIONS_NOT_MET));
    }
}
