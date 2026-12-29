package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

class PetsTest {

    private static final Instant NOW = Instant.parse("2026-12-24T12:00:00Z");
    private static final int STRENGTH = 118;
    private static final int EARTH_RESISTANCE = 210;
    private static final int VITALITY = 125;

    private static final ItemTemplate GHOST = template(7542, 90, List.of());
    private static final ItemTemplate BWAK = template(2077, 18, List.of(ItemEffect.fixed(800, 10),
            new ItemEffect(STRENGTH, 1, 80), new ItemEffect(EARTH_RESISTANCE, 1, 20)))
            .raisedWith(new PetDiet(80, Optional.of(new PetDiet.MealTimes(Duration.ofHours(11), Duration.ofHours(36))),
                    OptionalInt.of(GHOST.id()), List.of(
                    new PetFood(STRENGTH, PetFood.Kind.ITEM, 287, 1),
                    new PetFood(EARTH_RESISTANCE, PetFood.Kind.ITEM_TYPE, 41, 1))));
    private static final ItemTemplate BOULOUTE = template(8151, 18, List.of(new ItemEffect(VITALITY, 1, 150),
            ItemEffect.fixed(800, 10))).raisedWith(new PetDiet(150, Optional.empty(), OptionalInt.of(GHOST.id()),
            List.of(new PetFood(VITALITY, PetFood.Kind.MONSTER, 101, 50))));
    /** Un familier qui n'a jamais faim et mange des ressources. */
    private static final ItemTemplate OWL = template(13068, 18, List.of(ItemEffect.fixed(111, 1)))
            .raisedWith(new PetDiet(80, Optional.empty(), OptionalInt.empty(), List.of(
                    new PetFood(STRENGTH, PetFood.Kind.ITEM, 287, 1), new PetFood(124, PetFood.Kind.ITEM, 468, 1))));
    private static final ItemTemplate SEEDS = template(287, 34, List.of());
    private static final ItemTemplate FISH = template(1000, 41, List.of());
    private static final ItemTemplate BREAD = template(468, 33, List.of());
    private static final ItemTemplate POWDER = template(Pets.HEALING_POWDER, 48, List.of());

    private Inventory inventory = with(BWAK, BWAK.roll(new SplittableRandom(1)));

    private static ItemTemplate template(int id, int type, List<ItemEffect> effects) {
        return new ItemTemplate(id, "Objet " + id, type, type == 18 ? ItemSuperType.PET : ItemSuperType.OTHER, 1, 1, 1,
                effects);
    }

    private static Inventory with(ItemTemplate pet, List<ItemEffect> effects) {
        return new Inventory(List.of(new Item(new ItemId(1), pet, 1, Optional.of(EquipmentSlot.PET), effects),
                bag(2, SEEDS), bag(3, FISH), bag(4, BREAD), bag(5, POWDER)));
    }

    private static Item bag(int id, ItemTemplate template) {
        return new Item(new ItemId(id), template, 1000, Optional.empty(), List.of());
    }

    private static Optional<ItemTemplate> find(int id) {
        return List.of(GHOST, BWAK, BOULOUTE, SEEDS, BREAD).stream().filter(template -> template.id() == id).findFirst();
    }

    private void apply(Pets.Outcome outcome) {
        List<Item> items = new ArrayList<>(inventory.items());
        for (InventoryChange change : outcome.changes()) {
            switch (change) {
                case InventoryChange.EffectsChanged changed -> items.replaceAll(item -> item.id().equals(changed.itemId())
                        ? new Item(item.id(), item.template(), item.quantity(), item.slot(), changed.effects()) : item);
                case InventoryChange.QuantityChanged changed -> items.replaceAll(item ->
                        item.id().equals(changed.itemId()) ? new Item(item.id(), item.template(), changed.quantity(),
                                item.slot(), item.effects()) : item);
                case InventoryChange.Deleted deleted -> items.removeIf(item -> item.id().equals(deleted.itemId()));
                case InventoryChange.Created created -> items.add(created.draft().withId(new ItemId(99)));
                case InventoryChange.Moved moved -> throw new AssertionError("unexpected " + moved);
            }
        }
        inventory = new Inventory(items);
    }

    @Test
    void anEnhancedPetExceedsItsMaximumByATenth() {
        inventory = with(BOULOUTE, List.of(ItemEffect.fixed(VITALITY, 150)));
        assertThat(Pets.enhance(inventory, BWAK.id())).as("la potion d'une autre espèce").isEmpty();

        apply(new Pets.Outcome(Pets.enhance(inventory, BOULOUTE.id()), List.of()));
        assertThat(Pets.canBeEnhanced(inventory, BOULOUTE.id())).as("une seule dose").isFalse();
        apply(Pets.devour(inventory, Map.of(101, 5_000)));

        assertThat(Pets.worn(inventory).orElseThrow().effects()).contains(ItemEffect.fixed(VITALITY, 165));
    }

    private List<Pets.Reaction> feed(int foodId, Instant when) {
        Pets.Outcome outcome = Pets.feed(inventory, new ItemId(foodId), when, PetsTest::find).orElseThrow();
        apply(outcome);
        return outcome.reactions();
    }

    private int pet(int effectId) {
        return Pets.worn(inventory).orElseThrow().effects().stream().filter(effect -> effect.effectId() == effectId)
                .mapToInt(ItemEffect::min).findFirst().orElse(0);
    }

    private static Instant meal(int number) {
        return NOW.plus(Duration.ofHours(12L * number));
    }

    @Test
    void aPetThatIsNeverHungryEatsWhatDoesItGood() {
        inventory = with(OWL, OWL.effects());

        assertThat(feed(4, NOW)).as("bread, for wisdom").containsExactly(Pets.Reaction.ENJOYED);

        assertThat(pet(124)).as("a point of wisdom weighs three").isEqualTo(26);
        assertThat(inventory.find(new ItemId(4)).orElseThrow().quantity()).isEqualTo(974);
        assertThat(Pets.feed(inventory, new ItemId(4), NOW, PetsTest::find)).as("no room left").isEmpty();
        feed(2, NOW);
        assertThat(pet(STRENGTH)).as("the last two points").isEqualTo(2);
        assertThat(pet(Pets.CORPULENCE_EFFECT)).isZero();
        assertThat(Pets.welcome(inventory, NOW.plus(Duration.ofDays(400)), PetsTest::find).reactions())
                .containsExactly(Pets.Reaction.HAPPY);
    }

    @Test
    void itGivesBackEverythingItAte() {
        inventory = with(OWL, OWL.effects());
        feed(4, NOW);
        feed(2, NOW);

        apply(new Pets.Outcome(Pets.giveBack(inventory, Pets.worn(inventory).orElseThrow(), PetsTest::find), List.of()));

        assertThat(Pets.worn(inventory).orElseThrow().effects()).isEqualTo(OWL.effects());
        assertThat(inventory.find(new ItemId(2)).orElseThrow().quantity()).isEqualTo(1000);
        assertThat(inventory.find(new ItemId(4)).orElseThrow().quantity()).isEqualTo(1000);
        assertThat(Pets.giveBack(inventory, Pets.worn(inventory).orElseThrow(), PetsTest::find)).as("nothing left").isEmpty();
    }

    @Test
    void aPetThatCanBeHungryGivesNothingBack() {
        inventory = with(BWAK, List.of(ItemEffect.fixed(STRENGTH, 12)));

        assertThat(Pets.giveBack(inventory, Pets.worn(inventory).orElseThrow(), PetsTest::find)).isEmpty();
    }

    @Test
    void aNewPetHasNoneOfTheBonusesItEarnsByEating() {
        assertThat(BWAK.roll(new SplittableRandom(1))).containsExactly(ItemEffect.fixed(800, 10));
        assertThat(BWAK.perfectRoll()).contains(ItemEffect.fixed(STRENGTH, 80));
    }

    @Test
    void threeMealsAtTheRightTimeGiveOnePoint() {
        assertThat(feed(2, meal(0))).containsExactly(Pets.Reaction.ENJOYED);
        feed(2, meal(1));
        assertThat(pet(STRENGTH)).isZero();
        feed(2, meal(2));

        assertThat(pet(STRENGTH)).isEqualTo(1);
        assertThat(pet(Pets.LAST_FOOD_EFFECT)).isEqualTo(SEEDS.id());
        assertThat(pet(Pets.LAST_MEAL_EFFECT)).isEqualTo(meal(2).getEpochSecond() / 60);
        assertThat(inventory.find(new ItemId(2)).orElseThrow().quantity()).isEqualTo(997);
    }

    @Test
    void bonusesStopAtTheTotalPowerOfThePet() {
        for (int number = 0; number < 30; number++) {
            feed(3, meal(number));
        }
        assertThat(pet(EARTH_RESISTANCE)).isEqualTo(10);
        for (int number = 30; number < 300; number++) {
            feed(2, meal(number));
        }
        assertThat(pet(STRENGTH)).as("10 % de résistance pèsent 40 des 80 points").isEqualTo(40);
    }

    @Test
    void mealsTooCloseTogetherMakeItFatThenSick() {
        feed(2, NOW);
        assertThat(feed(2, NOW.plusSeconds(3600))).containsExactly(Pets.Reaction.NOT_HUNGRY);
        assertThat(pet(Pets.LIFE_EFFECT)).isEqualTo(10);
        assertThat(feed(2, NOW.plusSeconds(7200))).containsExactly(Pets.Reaction.INDIGESTION);
        assertThat(pet(Pets.LIFE_EFFECT)).isEqualTo(9);
        assertThat(pet(STRENGTH)).as("le repas d'une indigestion ne compte pas").isZero();
        assertThat(feed(2, NOW.plus(Duration.ofHours(14)))).containsExactly(Pets.Reaction.SLIMMED);
        assertThat(pet(Pets.CORPULENCE_EFFECT)).isEqualTo(Pets.Corpulence.NORMAL.ordinal());
    }

    @Test
    void itRefusesFoodItDoesNotLike() {
        assertThat(Pets.feed(inventory, new ItemId(4), NOW, PetsTest::find)).isEmpty();
    }

    @Test
    void aForgottenPetGetsLeanThenLosesLifeOncePerReturn() {
        assertThat(Pets.welcome(inventory, NOW, PetsTest::find).reactions())
                .as("il n'a encore jamais mangé").containsExactly(Pets.Reaction.HAPPY);
        feed(2, NOW);

        Pets.Outcome first = Pets.welcome(inventory, NOW.plus(Duration.ofDays(30)), PetsTest::find);
        apply(first);
        assertThat(first.reactions()).containsExactly(Pets.Reaction.FORGOTTEN);
        assertThat(pet(Pets.CORPULENCE_EFFECT)).isEqualTo(Pets.Corpulence.LEAN.ordinal());
        assertThat(pet(Pets.LIFE_EFFECT)).isEqualTo(10);

        Pets.Outcome second = Pets.welcome(inventory, NOW.plus(Duration.ofDays(60)), PetsTest::find);
        apply(second);
        assertThat(second.reactions()).containsExactly(Pets.Reaction.FORGOTTEN_WHILE_LEAN);
        assertThat(pet(Pets.LIFE_EFFECT)).isEqualTo(9);
        assertThat(feed(2, NOW.plus(Duration.ofDays(60)))).containsExactly(Pets.Reaction.STUFFED_WHILE_LEAN);
        assertThat(pet(Pets.CORPULENCE_EFFECT)).isEqualTo(Pets.Corpulence.NORMAL.ordinal());
    }

    @Test
    void aFatPetForgottenLosesSomePower() {
        for (int number = 0; number < 6; number++) {
            feed(2, meal(number));
        }
        assertThat(pet(STRENGTH)).isEqualTo(2);
        feed(2, meal(5).plusSeconds(60));

        apply(Pets.welcome(inventory, meal(12), PetsTest::find));

        assertThat(pet(STRENGTH)).isEqualTo(1);
    }

    @Test
    void theHealingPowderGivesBackLifeButNeverTooMuch() {
        assertThat(Pets.feed(inventory, new ItemId(5), NOW, PetsTest::find)).isEmpty();
        apply(Pets.loseFight(inventory, PetsTest::find));
        assertThat(pet(Pets.LIFE_EFFECT)).isEqualTo(9);
        feed(5, NOW);
        assertThat(pet(Pets.LIFE_EFFECT)).isEqualTo(10);
    }

    @Test
    void itDiesAfterTenDefeatsAndComesBackWithItsBonuses() {
        for (int number = 0; number < 3; number++) {
            feed(2, meal(number));
        }
        for (int defeat = 1; defeat < 10; defeat++) {
            apply(Pets.loseFight(inventory, PetsTest::find));
        }
        Pets.Outcome last = Pets.loseFight(inventory, PetsTest::find);
        apply(last);

        assertThat(last.reactions()).containsExactly(Pets.Reaction.DIED);
        assertThat(inventory.equippedIn(EquipmentSlot.PET)).isEmpty();
        Item ghost = inventory.find(new ItemId(99)).orElseThrow();
        assertThat(ghost.template()).isEqualTo(GHOST);

        ItemDraft revived = Pets.revived(ghost, PetsTest::find).orElseThrow();
        assertThat(revived.template()).isEqualTo(BWAK);
        assertThat(revived.effects()).contains(ItemEffect.fixed(STRENGTH, 1), ItemEffect.fixed(Pets.LIFE_EFFECT, 1))
                .noneMatch(effect -> effect.effectId() == ItemEffect.GHOST_OF);
        assertThat(Pets.revived(bag(7, BREAD), PetsTest::find)).isEmpty();
    }

    @Test
    void aSoulEaterGrowsWithTheMonstersItsMasterDefeats() {
        inventory = with(BOULOUTE, BOULOUTE.roll(new SplittableRandom(1)));
        assertThat(Pets.devour(inventory, Map.of(98, 8)).changes()).isEmpty();

        apply(Pets.devour(inventory, Map.of(101, 49)));
        assertThat(pet(VITALITY)).isZero();
        apply(Pets.devour(inventory, Map.of(101, 2)));

        assertThat(pet(VITALITY)).isEqualTo(1);
        ItemEffect devoured = Pets.worn(inventory).orElseThrow().effects().stream()
                .filter(effect -> effect.effectId() == Pets.DEVOURED_EFFECT).findFirst().orElseThrow();
        assertThat(Pets.monsterOf(devoured)).isEqualTo(101);
        assertThat(Pets.countOf(devoured)).isEqualTo(51);
        assertThat(Pets.feed(inventory, new ItemId(2), NOW, PetsTest::find)).isEmpty();
    }
}
