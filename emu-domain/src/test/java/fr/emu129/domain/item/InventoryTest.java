package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.Stat;
import fr.emu129.domain.character.Stats;
import fr.emu129.domain.world.MapPosition;

class InventoryTest {

    private static final Level LEVEL_10 = new Level(10);
    private static final ItemTemplate RING = new ItemTemplate(100, "Anneau", 9, ItemSuperType.RING, 5, 2, 500,
            List.of(new ItemEffect(118, 1, 10), new ItemEffect(157, 2, 2)));
    private static final ItemTemplate SWORD = new ItemTemplate(200, "Épée", 6, ItemSuperType.WEAPON, 1, 10, 1000,
            List.of(new ItemEffect(100, 3, 7), new ItemEffect(111, 1, 1)));
    private static final ItemTemplate DOFUS = new ItemTemplate(300, "Dofus", 23, ItemSuperType.DOFUS, 1, 1, 0,
            List.of());
    private static final List<ItemEffect> STRONG = List.of(ItemEffect.fixed(118, 10), ItemEffect.fixed(157, 2));

    private static Item item(long id, ItemTemplate template, int quantity, EquipmentSlot slot,
                             List<ItemEffect> effects) {
        return new Item(new ItemId(id), template, quantity, Optional.ofNullable(slot), effects);
    }

    private static final ItemTemplate HAT = new ItemTemplate(400, "Coiffe", 16, ItemSuperType.HAT, 1, 5, 100,
            List.of(new ItemEffect(125, 10, 10)));
    private static final ItemTemplate CROW_HAT = new ItemTemplate(10958, "Casque du Corbeau Noir", 16,
            ItemSuperType.HAT, 1, 0, 2900, List.of());
    private static final ItemTemplate HORNS = new ItemTemplate(9924, "Corno fulgures", 16, ItemSuperType.HAT, 1, 0,
            4825, List.of());
    private static final List<ItemEffect> VITALITY = List.of(ItemEffect.fixed(125, 10));

    @Test
    void aTofuFollowsWhoeverWearsThePheroCape() {
        ItemTemplate cape = new ItemTemplate(10846, "Phéro-Cape", 17, ItemSuperType.CAPE, 61, 10, 9_700, List.of());

        assertThat(new Inventory(List.of(item(1, cape, 1, EquipmentSlot.CAPE, List.of()))).accessories().follower())
                .hasValue(1558);
        assertThat(new Inventory(List.of(item(1, cape, 1, null, List.of()))).accessories().follower()).isEmpty();
    }

    @Test
    void markingAFavoriteOnlyChangesTheMark() {
        List<ItemEffect> marked = List.of(ItemEffect.fixed(125, 10), ItemEffect.fixed(Item.FAVORITE_EFFECT, 1));
        Inventory inventory = new Inventory(List.of(item(1, HAT, 1, EquipmentSlot.HAT, VITALITY),
                item(2, HAT, 2, null, marked), item(3, HAT, 4, null, VITALITY)));

        assertThat(inventory.markFavorite(new ItemId(1), true)).contains(
                List.of(new InventoryChange.EffectsChanged(new ItemId(1), marked)));
        assertThat(inventory.markFavorite(new ItemId(2), true)).contains(List.of());
        assertThat(inventory.markFavorite(new ItemId(2), false)).as("joins the identical stack").contains(
                List.of(new InventoryChange.QuantityChanged(new ItemId(3), 6),
                        new InventoryChange.Deleted(new ItemId(2))));
        assertThat(inventory.markFavorite(new ItemId(9), true)).isEmpty();
    }

    @Test
    void appliesACosmeticToTheItemWornInTheSameSlot() {
        Inventory inventory = new Inventory(List.of(item(1, HAT, 1, EquipmentSlot.HAT, VITALITY),
                item(2, CROW_HAT, 2, null, List.of())));

        Inventory.CosmeticResult result = inventory.applyCosmetic(new ItemId(2));

        List<ItemEffect> withCrow = List.of(ItemEffect.fixed(125, 10), ItemEffect.fixed(Item.APPEARANCE_EFFECT, 10958),
                ItemEffect.fixed(Item.MOOD_EFFECT, 1), ItemEffect.fixed(Item.SKIN_EFFECT, 1));
        assertThat(result).isEqualTo(new Inventory.CosmeticResult.Applied(inventory.find(new ItemId(1)).orElseThrow(),
                List.of(new InventoryChange.QuantityChanged(new ItemId(2), 1),
                        new InventoryChange.EffectsChanged(new ItemId(1), withCrow)), OptionalInt.empty()));
        Inventory after = new Inventory(List.of(item(1, HAT, 1, EquipmentSlot.HAT, withCrow)));
        assertThat(after.accessories().hat()).as("seen with the cosmetic's look").hasValue(10958);
        assertThat(after.equipmentStats()).as("keeps its bonuses").isEqualTo(inventory.equipmentStats());
    }

    /** EMU129-364 : sinon un objet d'apparat lié changerait de main sur l'objet qui en a pris l'apparence. */
    @Test
    void anItemTakesTheAccountLinkOfItsCosmeticAndLosesItWithIt() {
        ItemEffect link = ItemEffect.fixed(ItemEffect.ACCOUNT_BOUND, 0);
        Item bought = item(2, CROW_HAT, 1, null, List.of(link));
        assertThat(bought.canLeaveBag()).isFalse();
        assertThat(bought.isBound()).isTrue();
        assertThat(bought.canJoinAccountBank()).isTrue();
        assertThat(item(3, HAT, 1, null, List.of(ItemEffect.fixed(ItemEffect.BOUND, 0))).canJoinAccountBank())
                .as("bound to one character").isFalse();
        Inventory inventory = new Inventory(List.of(item(1, HAT, 1, EquipmentSlot.HAT, VITALITY), bought));

        Inventory.CosmeticResult.Applied applied =
                (Inventory.CosmeticResult.Applied) inventory.applyCosmetic(new ItemId(2));
        List<ItemEffect> dressed = ((InventoryChange.EffectsChanged) applied.changes().getLast()).effects();
        Item host = item(1, HAT, 1, null, dressed);
        assertThat(host.canLeaveBag()).isFalse();

        Inventory.CosmeticResult.Applied removed =
                new Inventory(List.of(host)).removeCosmetic(new ItemId(1)).orElseThrow();
        assertThat(removed.returnedEffects()).containsExactly(link);
        assertThat(removed.changes()).containsExactly(new InventoryChange.EffectsChanged(new ItemId(1), VITALITY));
    }

    @Test
    void anItemBoughtForOgrinesStaysLinkedWhenItsCosmeticLeaves() {
        ItemEffect link = ItemEffect.fixed(ItemEffect.ACCOUNT_BOUND, 0);
        for (List<ItemEffect> cosmetic : List.of(List.of(link), List.<ItemEffect>of())) {
            Inventory inventory = new Inventory(List.of(item(1, HAT, 1, EquipmentSlot.HAT, List.of(link)),
                    item(2, CROW_HAT, 1, null, cosmetic)));
            Inventory.CosmeticResult.Applied applied =
                    (Inventory.CosmeticResult.Applied) inventory.applyCosmetic(new ItemId(2));
            Item host = item(1, HAT, 1, null, ((InventoryChange.EffectsChanged) applied.changes().getLast()).effects());

            Inventory.CosmeticResult.Applied removed =
                    new Inventory(List.of(host)).removeCosmetic(new ItemId(1)).orElseThrow();

            assertThat(host.isAccountBound()).isTrue();
            assertThat(removed.returnedEffects()).isEqualTo(cosmetic);
            assertThat(removed.changes())
                    .containsExactly(new InventoryChange.EffectsChanged(new ItemId(1), List.of(link)));
        }
    }

    @Test
    void replacingACosmeticReturnsThePreviousOne() {
        List<ItemEffect> withHorns = List.of(ItemEffect.fixed(125, 10), ItemEffect.fixed(Item.APPEARANCE_EFFECT, 9924),
                ItemEffect.fixed(Item.MOOD_EFFECT, 1), ItemEffect.fixed(Item.SKIN_EFFECT, 1));
        Inventory inventory = new Inventory(List.of(item(1, HAT, 1, EquipmentSlot.HAT, withHorns),
                item(2, CROW_HAT, 1, null, List.of())));

        Inventory.CosmeticResult result = inventory.applyCosmetic(new ItemId(2));

        assertThat(result).isInstanceOfSatisfying(Inventory.CosmeticResult.Applied.class, applied -> {
            assertThat(applied.returned()).hasValue(9924);
            assertThat(applied.changes()).containsExactly(new InventoryChange.Deleted(new ItemId(2)),
                    new InventoryChange.EffectsChanged(new ItemId(1), List.of(ItemEffect.fixed(125, 10),
                            ItemEffect.fixed(Item.APPEARANCE_EFFECT, 10958), ItemEffect.fixed(Item.MOOD_EFFECT, 1),
                            ItemEffect.fixed(Item.SKIN_EFFECT, 1))));
        });
    }

    @Test
    void refusesACosmeticWithNothingWornInItsSlot() {
        Inventory inventory = new Inventory(List.of(item(1, HAT, 1, null, VITALITY),
                item(2, CROW_HAT, 1, null, List.of())));

        assertThat(inventory.applyCosmetic(new ItemId(2)))
                .isEqualTo(new Inventory.CosmeticResult.Refused(Inventory.CosmeticResult.Reason.NOTHING_WORN));
        assertThat(inventory.applyCosmetic(new ItemId(9)))
                .isEqualTo(new Inventory.CosmeticResult.Refused(Inventory.CosmeticResult.Reason.UNKNOWN_ITEM));
    }

    @Test
    void aCosmeticAndAnObvijevanDoNotShareAnItem() {
        List<ItemEffect> withObvijevan = List.of(ItemEffect.fixed(125, 10),
                ItemEffect.fixed(LivingItem.TEMPLATE_EFFECT, 9234), ItemEffect.fixed(LivingItem.MOOD_EFFECT, 1),
                ItemEffect.fixed(LivingItem.SKIN_EFFECT, 1), ItemEffect.fixed(LivingItem.ITEM_TYPE_EFFECT, 16),
                ItemEffect.fixed(LivingItem.EXPERIENCE_EFFECT, 0));
        Inventory obvijevan = new Inventory(List.of(item(1, HAT, 1, EquipmentSlot.HAT, withObvijevan),
                item(2, CROW_HAT, 1, null, List.of())));

        assertThat(obvijevan.find(new ItemId(1)).orElseThrow().appearance()).isEmpty();
        assertThat(obvijevan.applyCosmetic(new ItemId(2))).isEqualTo(
                new Inventory.CosmeticResult.Refused(Inventory.CosmeticResult.Reason.LIVING_ITEM_ASSOCIATED));

        Item withCrow = item(1, HAT, 1, EquipmentSlot.HAT, List.of(ItemEffect.fixed(125, 10),
                ItemEffect.fixed(Item.APPEARANCE_EFFECT, 10958), ItemEffect.fixed(Item.MOOD_EFFECT, 1),
                ItemEffect.fixed(Item.SKIN_EFFECT, 1)));
        assertThat(LivingItem.isAssociated(withCrow)).as("a cosmetic is no Obvijevan").isFalse();
        assertThat(new Inventory(List.of(withCrow)).accessories().livingHat()).isEmpty();
    }

    @Test
    void dissociatingACosmeticGivesItsTemplateBack() {
        Inventory inventory = new Inventory(List.of(item(1, HAT, 1, EquipmentSlot.HAT,
                List.of(ItemEffect.fixed(Item.APPEARANCE_EFFECT, 9924), ItemEffect.fixed(125, 10),
                        ItemEffect.fixed(Item.MOOD_EFFECT, 1), ItemEffect.fixed(Item.SKIN_EFFECT, 1)))));

        assertThat(inventory.removeCosmetic(new ItemId(1))).hasValueSatisfying(removed -> {
            assertThat(removed.returned()).hasValue(9924);
            assertThat(removed.changes()).containsExactly(new InventoryChange.EffectsChanged(new ItemId(1), VITALITY));
        });
        assertThat(inventory.removeCosmetic(new ItemId(2))).isEmpty();
        assertThat(new Inventory(List.of(item(1, HORNS, 1, EquipmentSlot.HAT, List.of())))
                .removeCosmetic(new ItemId(1))).isEmpty();
    }

    @Test
    void rollsOnlyCharacteristicEffects() {
        List<ItemEffect> rolled = SWORD.roll(new SplittableRandom(1));

        assertThat(rolled.getFirst()).as("weapon damage keeps its range").isEqualTo(new ItemEffect(100, 3, 7));
        assertThat(rolled.getLast()).isEqualTo(ItemEffect.fixed(111, 1));
        assertThat(RING.perfectRoll()).isEqualTo(STRONG);
    }

    @Test
    void equippingOneCopySplitsTheStack() {
        Inventory inventory = new Inventory(List.of(item(1, RING, 3, null, STRONG)));

        Inventory.MoveResult result = inventory.move(new ItemId(1), Optional.of(EquipmentSlot.LEFT_RING), LEVEL_10);

        assertThat(result).isEqualTo(new Inventory.MoveResult.Moved(List.of(
                new InventoryChange.QuantityChanged(new ItemId(1), 2),
                new InventoryChange.Created(new ItemDraft(RING, 1, Optional.of(EquipmentSlot.LEFT_RING), STRONG)))));
    }

    @Test
    void unequippingMergesIntoAnIdenticalStack() {
        Inventory inventory = new Inventory(List.of(item(1, RING, 2, null, STRONG),
                item(2, RING, 1, EquipmentSlot.RIGHT_RING, STRONG)));

        assertThat(inventory.move(new ItemId(2), Optional.empty(), LEVEL_10)).isEqualTo(
                new Inventory.MoveResult.Moved(List.of(new InventoryChange.QuantityChanged(new ItemId(1), 3),
                        new InventoryChange.Deleted(new ItemId(2)))));
    }

    @Test
    void unequippingEverythingStacksIdenticalCopiesOnce() {
        Inventory inventory = new Inventory(List.of(item(1, RING, 1, EquipmentSlot.LEFT_RING, STRONG),
                item(2, RING, 1, EquipmentSlot.RIGHT_RING, STRONG), item(3, SWORD, 1, EquipmentSlot.WEAPON, List.of()),
                item(4, RING, 2, null, List.of())));

        assertThat(inventory.unequipAll()).containsExactly(
                new InventoryChange.Moved(new ItemId(1), Optional.empty()),
                new InventoryChange.QuantityChanged(new ItemId(1), 2),
                new InventoryChange.Deleted(new ItemId(2)),
                new InventoryChange.Moved(new ItemId(3), Optional.empty()));
        assertThat(new Inventory(List.of(item(4, RING, 2, null, List.of()))).unequipAll()).isEmpty();
    }

    @Test
    void aTwoHandedWeaponAndAShieldAreNeverWornTogether() {
        ItemTemplate shield = new ItemTemplate(90, "Bouclier", 82, ItemSuperType.SHIELD, 1, 1, 0, List.of());
        ItemTemplate bow = new ItemTemplate(91, "Arc", 2, ItemSuperType.WEAPON, 1, 1, 0, List.of()).heldInTwoHands();
        InventoryChange.Moved shieldInBag = new InventoryChange.Moved(new ItemId(1), Optional.empty());

        Inventory shielded = new Inventory(List.of(item(1, shield, 1, EquipmentSlot.SHIELD, List.of()),
                item(2, SWORD, 1, EquipmentSlot.WEAPON, List.of()), item(3, bow, 1, null, List.of())));
        assertThat(shielded.move(new ItemId(3), Optional.of(EquipmentSlot.WEAPON), LEVEL_10)).isEqualTo(
                new Inventory.MoveResult.Moved(List.of(new InventoryChange.Moved(new ItemId(2), Optional.empty()),
                        shieldInBag, new InventoryChange.Moved(new ItemId(3), Optional.of(EquipmentSlot.WEAPON))),
                        shielded.find(new ItemId(1))));

        Inventory archer = new Inventory(List.of(item(1, shield, 1, null, List.of()),
                item(3, bow, 1, EquipmentSlot.WEAPON, List.of())));
        assertThat(archer.move(new ItemId(1), Optional.of(EquipmentSlot.SHIELD), LEVEL_10)).isEqualTo(
                new Inventory.MoveResult.Moved(List.of(new InventoryChange.Moved(new ItemId(3), Optional.empty()),
                        new InventoryChange.Moved(new ItemId(1), Optional.of(EquipmentSlot.SHIELD))),
                        archer.find(new ItemId(3))));

        Inventory fencer = new Inventory(List.of(item(1, shield, 1, null, List.of()),
                item(2, SWORD, 1, EquipmentSlot.WEAPON, List.of())));
        assertThat(fencer.move(new ItemId(1), Optional.of(EquipmentSlot.SHIELD), LEVEL_10)).as("one hand left")
                .isEqualTo(new Inventory.MoveResult.Moved(List.of(
                        new InventoryChange.Moved(new ItemId(1), Optional.of(EquipmentSlot.SHIELD)))));
    }

    @Test
    void theWornItemGoesBackToTheBagFirst() {
        Inventory inventory = new Inventory(List.of(item(1, SWORD, 1, EquipmentSlot.WEAPON, List.of()),
                item(2, SWORD, 1, null, List.of(ItemEffect.fixed(111, 1)))));

        assertThat(inventory.move(new ItemId(2), Optional.of(EquipmentSlot.WEAPON), LEVEL_10)).isEqualTo(
                new Inventory.MoveResult.Moved(List.of(new InventoryChange.Moved(new ItemId(1), Optional.empty()),
                        new InventoryChange.Moved(new ItemId(2), Optional.of(EquipmentSlot.WEAPON)))));
    }

    @Test
    void refusesWrongSlotsLevelsAndDuplicateDofus() {
        Inventory inventory = new Inventory(List.of(item(1, RING, 1, null, STRONG),
                item(2, DOFUS, 1, EquipmentSlot.DOFUS_1, List.of()), item(3, DOFUS, 1, null, List.of())));

        assertThat(inventory.move(new ItemId(1), Optional.of(EquipmentSlot.HAT), LEVEL_10))
                .isEqualTo(new Inventory.MoveResult.Refused(Inventory.MoveResult.Reason.WRONG_SLOT));
        assertThat(inventory.move(new ItemId(1), Optional.of(EquipmentSlot.LEFT_RING), new Level(4)))
                .isEqualTo(new Inventory.MoveResult.Refused(Inventory.MoveResult.Reason.LEVEL_TOO_LOW));
        assertThat(inventory.move(new ItemId(3), Optional.of(EquipmentSlot.DOFUS_2), LEVEL_10))
                .isEqualTo(new Inventory.MoveResult.Refused(Inventory.MoveResult.Reason.ALREADY_EQUIPPED));
        assertThat(inventory.move(new ItemId(9), Optional.empty(), LEVEL_10))
                .isEqualTo(new Inventory.MoveResult.Refused(Inventory.MoveResult.Reason.UNKNOWN_ITEM));
    }

    @Test
    void wornItemsGiveTheirBonusesAndLook() {
        Inventory inventory = new Inventory(List.of(item(1, RING, 1, EquipmentSlot.LEFT_RING, STRONG),
                item(2, SWORD, 1, EquipmentSlot.WEAPON, SWORD.perfectRoll()),
                item(3, RING, 4, null, STRONG)));

        Stats stats = inventory.equipmentStats();
        assertThat(stats.get(Stat.STRENGTH)).isEqualTo(8);
        assertThat(stats.get(Stat.ACTION_POINTS)).isEqualTo(1);
        assertThat(inventory.accessories()).isEqualTo(new Accessories(OptionalInt.of(200), OptionalInt.empty(),
                OptionalInt.empty(), OptionalInt.empty(), OptionalInt.empty()));
        assertThat(inventory.usedPods()).isEqualTo(2 + 10 + 8);

        PlayerCharacter iop = new PlayerCharacter(new CharacterId(1), new AccountId(1), new CharacterName("Iopette"),
                Breed.IOP, Gender.FEMALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 311));
        Characteristics characteristics = Characteristics.of(iop, stats);
        assertThat(characteristics.actionPoints()).isEqualTo(7);
        assertThat(characteristics.maxPods()).isEqualTo(1040);
        assertThat(characteristics.initiative()).isEqualTo(8);
    }

    @Test
    void addingStacksOnIdenticalCopies() {
        Inventory inventory = new Inventory(List.of(item(1, RING, 2, null, STRONG)));

        assertThat(inventory.add(RING, 3, STRONG))
                .containsExactly(new InventoryChange.QuantityChanged(new ItemId(1), 5));
        assertThat(inventory.add(RING, 1, List.of())).containsExactly(
                new InventoryChange.Created(new ItemDraft(RING, 1, Optional.empty(), List.of())));
        assertThat(inventory.remove(new ItemId(1), 5)).contains(List.of(new InventoryChange.Deleted(new ItemId(1))));
    }

    private static final ItemTemplate DEMANDING_HAT = new ItemTemplate(400, "Coiffe exigeante", 16, ItemSuperType.HAT,
            1, 5, 100, List.of(new ItemEffect(118, 10, 10)), ItemConditions.parse("CS>30"));
    private static final ItemTemplate STRONG_HAT = new ItemTemplate(401, "Coiffe de force", 16, ItemSuperType.HAT,
            1, 5, 100, List.of(new ItemEffect(118, 10, 10)));
    private static final Wearer STRENGTH_25 = new Wearer(LEVEL_10, 9, 0, 0, "Archer",
            Stats.of(Map.of(Stat.STRENGTH, 25)));

    @Test
    void conditionsCountTheEquipmentAlreadyWorn() {
        Inventory bare = new Inventory(List.of(item(1, DEMANDING_HAT, 1, null, List.of(ItemEffect.fixed(118, 10)))));
        assertThat(bare.move(new ItemId(1), Optional.of(EquipmentSlot.HAT), STRENGTH_25))
                .isEqualTo(new Inventory.MoveResult.Refused(Inventory.MoveResult.Reason.CONDITIONS_NOT_MET));

        Inventory withRing = new Inventory(List.of(item(1, DEMANDING_HAT, 1, null, List.of(ItemEffect.fixed(118, 10))),
                item(2, RING, 1, EquipmentSlot.LEFT_RING, STRONG)));
        assertThat(withRing.move(new ItemId(1), Optional.of(EquipmentSlot.HAT), STRENGTH_25))
                .isEqualTo(new Inventory.MoveResult.Moved(List.of(
                        new InventoryChange.Moved(new ItemId(1), Optional.of(EquipmentSlot.HAT)))));
    }

    @Test
    void conditionsIgnoreTheItemBeingReplaced() {
        Inventory inventory = new Inventory(List.of(item(1, STRONG_HAT, 1, EquipmentSlot.HAT,
                        List.of(ItemEffect.fixed(118, 10))),
                item(2, DEMANDING_HAT, 1, null, List.of(ItemEffect.fixed(118, 10)))));

        assertThat(inventory.move(new ItemId(2), Optional.of(EquipmentSlot.HAT), STRENGTH_25))
                .isEqualTo(new Inventory.MoveResult.Refused(Inventory.MoveResult.Reason.CONDITIONS_NOT_MET));
    }

    @Test
    void itemsWhoseConditionsNoLongerHoldGoBackToTheBag() {
        Inventory ringRemoved = new Inventory(List.of(item(1, DEMANDING_HAT, 1, EquipmentSlot.HAT,
                        List.of(ItemEffect.fixed(118, 10))),
                item(2, RING, 1, null, STRONG)));
        assertThat(ringRemoved.unequipUnmet(STRENGTH_25))
                .as("the hat's own strength does not count for itself")
                .containsExactly(new InventoryChange.Moved(new ItemId(1), Optional.empty()));

        Inventory ringWorn = new Inventory(List.of(item(1, DEMANDING_HAT, 1, EquipmentSlot.HAT,
                        List.of(ItemEffect.fixed(118, 10))),
                item(2, RING, 1, EquipmentSlot.LEFT_RING, STRONG)));
        assertThat(ringWorn.unequipUnmet(STRENGTH_25)).isEmpty();
    }
}
