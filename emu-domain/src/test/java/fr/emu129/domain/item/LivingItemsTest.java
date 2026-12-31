package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

class LivingItemsTest {

    private static final Instant NOW = Instant.parse("2026-12-19T10:00:00Z");
    /** Effets du modèle Chapeau Obvijevan dans la base d'iCore : 973 vaut 10 (la famille, pas le type). */
    private static final ItemTemplate HAT_OBVIJEVAN = new ItemTemplate(9234, "Chapeau Obvijevan", 113,
            ItemSuperType.LIVING_ITEM, 1, 1, 1, List.of(ItemEffect.fixed(971, 1), ItemEffect.fixed(972, 1),
            ItemEffect.fixed(973, 10), ItemEffect.fixed(974, 1)));
    private static final ItemTemplate CAPE_OBVIJEVAN = new ItemTemplate(9233, "Cape Obvijevan", 113,
            ItemSuperType.LIVING_ITEM, 1, 1, 1, List.of(ItemEffect.fixed(971, 1), ItemEffect.fixed(972, 1),
            ItemEffect.fixed(973, 11), ItemEffect.fixed(974, 1)));
    private static final ItemTemplate BOUFTOU_HAT = new ItemTemplate(8243, "Coiffe du Bouftou", 16, ItemSuperType.HAT,
            1, 5, 300, List.of(new ItemEffect(125, 1, 30)));
    private static final ItemTemplate GELOHAT = new ItemTemplate(2447, "Gelocoiffe", 16, ItemSuperType.HAT, 60, 5,
            3000, List.of());
    private static final ItemTemplate CAPE = new ItemTemplate(6000, "Cape", 17, ItemSuperType.CAPE, 1, 5, 300,
            List.of());
    private static final List<ItemEffect> HAT_EFFECTS = List.of(ItemEffect.fixed(125, 20));

    private static Item item(long id, ItemTemplate template, int quantity, EquipmentSlot slot,
                             List<ItemEffect> effects) {
        return new Item(new ItemId(id), template, quantity, Optional.ofNullable(slot), effects);
    }

    private static Item obvijevan(long id, int quantity) {
        return item(id, HAT_OBVIJEVAN, quantity, null, HAT_OBVIJEVAN.effects());
    }

    /** Coiffe portée qui porte un Obvijevan dans cet état. */
    private static Item associatedHat(LivingItem state) {
        return item(2, BOUFTOU_HAT, 1, EquipmentSlot.HAT, state.associatedTo(HAT_EFFECTS));
    }

    private static LivingItem state(int experience, LivingItem.Mood mood, Instant lastMeal) {
        return new LivingItem(9234, 16, 1, experience, mood, Optional.ofNullable(lastMeal));
    }

    private static List<InventoryChange> changes(LivingItems.Result result) {
        assertThat(result).isInstanceOf(LivingItems.Result.Changed.class);
        return ((LivingItems.Result.Changed) result).changes();
    }

    private static Inventory applied(Inventory inventory, List<InventoryChange> changes) {
        List<Item> items = new java.util.ArrayList<>(inventory.items());
        long nextId = 100;
        for (InventoryChange change : changes) {
            switch (change) {
                case InventoryChange.Created created -> items.add(created.draft().withId(new ItemId(nextId++)));
                case InventoryChange.QuantityChanged changed -> items.replaceAll(item -> item.id().equals(
                        changed.itemId()) ? new Item(item.id(), item.template(), changed.quantity(), item.slot(),
                        item.effects()) : item);
                case InventoryChange.EffectsChanged changed -> items.replaceAll(item -> item.id().equals(
                        changed.itemId()) ? new Item(item.id(), item.template(), item.quantity(), item.slot(),
                        changed.effects()) : item);
                case InventoryChange.Moved moved -> items.replaceAll(item -> item.id().equals(moved.itemId())
                        ? new Item(item.id(), item.template(), item.quantity(), moved.slot(), item.effects()) : item);
                case InventoryChange.Deleted deleted -> items.removeIf(item -> item.id().equals(deleted.itemId()));
            }
        }
        return new Inventory(items);
    }

    @Test
    void obvijevanTemplatesGiveTheItemTypeTheClientExpects() {
        assertThat(HAT_OBVIJEVAN.effects()).contains(ItemEffect.fixed(973, 16)).doesNotContain(
                ItemEffect.fixed(973, 10));
        assertThat(CAPE_OBVIJEVAN.effects()).contains(ItemEffect.fixed(973, 17));
        assertThat(LivingItem.of(obvijevan(1, 1))).contains(new LivingItem(9234, 16, 1, 1,
                LivingItem.Mood.SATISFIED, Optional.empty()));
    }

    @Test
    void associatesAnObvijevanWithTheWornHat() {
        Inventory inventory = new Inventory(List.of(obvijevan(1, 2), item(2, BOUFTOU_HAT, 1, EquipmentSlot.HAT,
                HAT_EFFECTS)));

        List<InventoryChange> changes = changes(LivingItems.associate(inventory, new ItemId(1), EquipmentSlot.HAT));

        assertThat(changes).containsExactly(
                new InventoryChange.QuantityChanged(new ItemId(1), 1),
                new InventoryChange.EffectsChanged(new ItemId(2), List.of(ItemEffect.fixed(125, 20),
                        ItemEffect.fixed(970, 9234), ItemEffect.fixed(971, 1), ItemEffect.fixed(972, 1),
                        ItemEffect.fixed(973, 16), ItemEffect.fixed(974, 1))));
        Inventory after = applied(inventory, changes);
        assertThat(after.equipmentStats()).isEqualTo(inventory.equipmentStats());
        assertThat(after.accessories().hat()).isEqualTo(OptionalInt.of(9234));
        assertThat(after.accessories().livingHat()).contains(new Accessories.LivingLook(16, 1));
    }

    /** EMU129-364 : un Obvijevan payé en ogrines ne change pas de compte sur le chapeau auquel il est associé. */
    @Test
    void anObvijevanLendsItsAccountLink() {
        ItemEffect link = ItemEffect.fixed(ItemEffect.ACCOUNT_BOUND, 0);
        List<ItemEffect> bought = new java.util.ArrayList<>(state(0, LivingItem.Mood.SATISFIED, null).effects());
        bought.add(link);
        Inventory inventory = new Inventory(List.of(new Item(new ItemId(1), obvijevan(1, 1).template(), 1,
                Optional.empty(), bought), item(2, BOUFTOU_HAT, 1, EquipmentSlot.HAT, HAT_EFFECTS)));

        assertThat(changes(LivingItems.changeSkin(inventory, new ItemId(1), 1, NOW)))
                .as("kept on its own").containsExactly(new InventoryChange.EffectsChanged(new ItemId(1), bought));

        Inventory associated = applied(inventory,
                changes(LivingItems.associate(inventory, new ItemId(1), EquipmentSlot.HAT)));
        assertThat(associated.find(new ItemId(2)).orElseThrow().isAccountBound()).isTrue();

        Inventory apart = applied(associated, changes(LivingItems.dissociate(associated, new ItemId(2), NOW,
                id -> Optional.of(obvijevan(1, 1).template()))));
        assertThat(apart.find(new ItemId(2)).orElseThrow().effects()).isEqualTo(HAT_EFFECTS);
        assertThat(apart.items()).filteredOn(Item::isAccountBound).singleElement()
                .matches(LivingItem::isLivingItem);
    }

    @Test
    void anObvijevanNeedsAWornItemOfTheTypeItLikes() {
        Inventory empty = new Inventory(List.of(obvijevan(1, 1)));
        Inventory wearingACape = new Inventory(List.of(item(1, CAPE_OBVIJEVAN, 1, null, CAPE_OBVIJEVAN.effects()),
                item(2, BOUFTOU_HAT, 1, EquipmentSlot.HAT, HAT_EFFECTS)));
        Inventory notExchangeable = new Inventory(List.of(obvijevan(1, 1), item(2, BOUFTOU_HAT, 1, EquipmentSlot.HAT,
                List.of(ItemEffect.fixed(983, 1)))));
        Inventory alreadyAlive = new Inventory(List.of(obvijevan(1, 1),
                associatedHat(state(0, LivingItem.Mood.SATISFIED, null))));

        assertThat(LivingItems.associate(empty, new ItemId(1), EquipmentSlot.HAT))
                .isEqualTo(new LivingItems.Result.Refused(LivingItems.Reason.NO_EQUIPPED_HOST));
        assertThat(LivingItems.associate(wearingACape, new ItemId(1), EquipmentSlot.HAT))
                .isEqualTo(new LivingItems.Result.Refused(LivingItems.Reason.NO_EQUIPPED_HOST));
        assertThat(LivingItems.associate(notExchangeable, new ItemId(1), EquipmentSlot.HAT))
                .isEqualTo(new LivingItems.Result.Refused(LivingItems.Reason.HOST_NOT_EXCHANGEABLE));
        assertThat(LivingItems.associate(alreadyAlive, new ItemId(1), EquipmentSlot.HAT))
                .isEqualTo(new LivingItems.Result.Refused(LivingItems.Reason.ALREADY_ASSOCIATED));
    }

    @Test
    void feedingGivesHalfTheFoodLevelAsExperience() {
        Inventory inventory = new Inventory(List.of(associatedHat(state(0, LivingItem.Mood.SATISFIED, null)),
                item(3, GELOHAT, 2, null, List.of())));

        List<InventoryChange> changes = changes(LivingItems.feed(inventory, new ItemId(2), new ItemId(3), NOW));

        assertThat(changes.getFirst()).isEqualTo(new InventoryChange.QuantityChanged(new ItemId(3), 1));
        LivingItem fed = LivingItem.of(applied(inventory, changes).find(new ItemId(2)).orElseThrow()).orElseThrow();
        assertThat(fed.experience()).isEqualTo(30);
        assertThat(fed.level()).isEqualTo(3);
        assertThat(fed.mood()).isEqualTo(LivingItem.Mood.SATISFIED);
        assertThat(fed.lastMeal()).contains(NOW);
        assertThat(applied(inventory, changes).find(new ItemId(2)).orElseThrow().effects())
                .contains(ItemEffect.fixed(808, (int) (NOW.getEpochSecond() / 60)), ItemEffect.fixed(125, 20));
    }

    @Test
    void aSecondMealWithinTwelveHoursMakesItFatThenItRefusesFood() {
        Instant lastMeal = NOW.minus(Duration.ofHours(3));
        Inventory satisfied = new Inventory(List.of(associatedHat(state(10, LivingItem.Mood.SATISFIED, lastMeal)),
                item(3, BOUFTOU_HAT, 1, null, List.of())));
        Inventory fat = new Inventory(List.of(associatedHat(state(10, LivingItem.Mood.FAT, lastMeal)),
                item(3, BOUFTOU_HAT, 1, null, List.of())));

        List<InventoryChange> changes = changes(LivingItems.feed(satisfied, new ItemId(2), new ItemId(3), NOW));

        assertThat(changes.getFirst()).as("the food is eaten").isEqualTo(new InventoryChange.Deleted(new ItemId(3)));
        assertThat(LivingItem.of(applied(satisfied, changes).find(new ItemId(2)).orElseThrow()).orElseThrow().mood())
                .isEqualTo(LivingItem.Mood.FAT);
        assertThat(LivingItems.feed(fat, new ItemId(2), new ItemId(3), NOW))
                .isEqualTo(new LivingItems.Result.Refused(LivingItems.Reason.NOT_HUNGRY));
        assertThat(LivingItems.feed(fat, new ItemId(2), new ItemId(3), lastMeal.plus(Duration.ofHours(12))))
                .isInstanceOf(LivingItems.Result.Changed.class);
    }

    @Test
    void onlyEatsUnwornLifelessItemsOfItsType() {
        Inventory inventory = new Inventory(List.of(associatedHat(state(0, LivingItem.Mood.SATISFIED, null)),
                item(3, CAPE, 1, null, List.of()), obvijevan(4, 1),
                item(5, BOUFTOU_HAT, 1, null, List.of(ItemEffect.fixed(983, 1)))));

        for (long food : new long[] {2, 3, 4, 5, 99}) {
            assertThat(LivingItems.feed(inventory, new ItemId(2), new ItemId(food), NOW)).as("food %d", food)
                    .isEqualTo(new LivingItems.Result.Refused(LivingItems.Reason.WRONG_FOOD));
        }
    }

    @Test
    void theRadiantDofusteuseShowsItsSixLooksAndNeverEats() {
        LivingItem dofusteuse = new LivingItem(LivingItem.RADIANT_DOFUSTEUSE, 17, 1, 60, LivingItem.Mood.SATISFIED,
                Optional.empty());

        assertThat(dofusteuse.withSkin(6)).isPresent();
        assertThat(dofusteuse.withSkin(7)).isEmpty();
        assertThat(dofusteuse.acceptsMealAt(NOW)).isFalse();
    }

    @Test
    void moodFollowsTheLastMeal() {
        LivingItem fat = state(0, LivingItem.Mood.FAT, NOW);

        assertThat(fat.moodAt(NOW.plus(Duration.ofHours(11)))).isEqualTo(LivingItem.Mood.FAT);
        assertThat(fat.moodAt(NOW.plus(Duration.ofHours(12)))).isEqualTo(LivingItem.Mood.SATISFIED);
        assertThat(fat.moodAt(NOW.plus(Duration.ofDays(3)))).isEqualTo(LivingItem.Mood.LEAN);
        assertThat(state(0, LivingItem.Mood.SATISFIED, null).moodAt(NOW.plus(Duration.ofDays(30))))
                .as("never fed").isEqualTo(LivingItem.Mood.SATISFIED);

        Inventory inventory = new Inventory(List.of(associatedHat(state(0, LivingItem.Mood.SATISFIED, NOW))));
        assertThat(LivingItems.refreshMoods(inventory, NOW.plus(Duration.ofDays(1)))).isEmpty();
        assertThat(LivingItems.refreshMoods(inventory, NOW.plus(Duration.ofDays(4)))).singleElement()
                .satisfies(changed -> assertThat(changed.effects()).contains(ItemEffect.fixed(971, 0)));
    }

    @Test
    void choosesASkinUnlockedByItsLevel() {
        Inventory inventory = new Inventory(List.of(associatedHat(state(21, LivingItem.Mood.SATISFIED, null))));

        List<InventoryChange> changes = changes(LivingItems.changeSkin(inventory, new ItemId(2), 3, NOW));

        Inventory after = applied(inventory, changes);
        assertThat(after.accessories().livingHat()).contains(new Accessories.LivingLook(16, 3));
        assertThat(LivingItems.changeSkin(inventory, new ItemId(2), 4, NOW))
                .isEqualTo(new LivingItems.Result.Refused(LivingItems.Reason.SKIN_LOCKED));
        assertThat(LivingItems.changeSkin(inventory, new ItemId(2), 0, NOW))
                .isEqualTo(new LivingItems.Result.Refused(LivingItems.Reason.SKIN_LOCKED));
    }

    @Test
    void dissociationGivesBackTheObvijevanWithItsProgress() {
        Instant lastMeal = NOW.minus(Duration.ofHours(1));
        LivingItem grown = new LivingItem(9234, 16, 5, 75, LivingItem.Mood.FAT, Optional.of(lastMeal));
        Inventory inventory = new Inventory(List.of(associatedHat(grown)));

        List<InventoryChange> changes = changes(LivingItems.dissociate(inventory, new ItemId(2), NOW,
                id -> id == 9234 ? Optional.of(HAT_OBVIJEVAN) : Optional.empty()));

        assertThat(changes).containsExactly(
                new InventoryChange.EffectsChanged(new ItemId(2), HAT_EFFECTS),
                new InventoryChange.Created(new ItemDraft(HAT_OBVIJEVAN, 1, Optional.empty(), grown.effects())));
        Inventory after = applied(inventory, changes);
        assertThat(after.accessories().hat()).isEqualTo(OptionalInt.of(8243));
        assertThat(after.accessories().livingHat()).isEmpty();
        assertThat(LivingItem.of(after.find(new ItemId(100)).orElseThrow())).contains(grown);
        assertThat(LivingItems.dissociate(after, new ItemId(2), NOW, id -> Optional.of(HAT_OBVIJEVAN)))
                .isEqualTo(new LivingItems.Result.Refused(LivingItems.Reason.NOT_ASSOCIATED));
    }

    @Test
    void levelsFollowTheClientSteps() {
        assertThat(state(0, LivingItem.Mood.SATISFIED, null).level()).isEqualTo(1);
        assertThat(state(9, LivingItem.Mood.SATISFIED, null).level()).isEqualTo(1);
        assertThat(state(10, LivingItem.Mood.SATISFIED, null).level()).isEqualTo(2);
        assertThat(state(361, LivingItem.Mood.SATISFIED, null).level()).isEqualTo(20);
        assertThat(state(360, LivingItem.Mood.SATISFIED, null).fedAt(NOW, 200).experience())
                .isEqualTo(LivingItem.MAX_EXPERIENCE);
    }
}
