package fr.emu129.domain.item;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KennelTest {

    private static final Instant NOW = Instant.parse("2026-12-24T12:00:00Z");
    private static final int STRENGTH = 118;
    private static final ItemTemplate CERTIFICATE = new ItemTemplate(2098, "Certificat", 77, ItemSuperType.OTHER, 1, 1,
            1, List.of());
    private static final ItemTemplate BWAK = new ItemTemplate(2077, "Bwak de Terre", 18, ItemSuperType.PET, 1, 1, 1,
            List.of()).raisedWith(new PetDiet(80, Optional.empty(), OptionalInt.empty(),
            OptionalInt.of(CERTIFICATE.id()), List.of()));

    private static Optional<ItemTemplate> find(int id) {
        return List.of(CERTIFICATE, BWAK).stream().filter(template -> template.id() == id).findFirst();
    }

    private static Item item(ItemTemplate template, List<ItemEffect> effects) {
        return new Item(new ItemId(1), template, 1, Optional.empty(), effects);
    }

    private static int minutes(Instant instant) {
        return Math.toIntExact(instant.getEpochSecond() / 60);
    }

    @Test
    void aPetComesBackAsItLeftWithoutHavingBeenHungry() {
        Item pet = item(BWAK, List.of(ItemEffect.fixed(STRENGTH, 42), ItemEffect.fixed(Pets.LIFE_EFFECT, 7),
                ItemEffect.fixed(Pets.LAST_MEAL_EFFECT, minutes(NOW.minus(Duration.ofHours(5))))));

        Kennel.Offer deposit = Kennel.offerFor(pet, NOW, KennelTest::find).orElseThrow();
        assertThat(deposit.price()).as("cinq heures à dix kamas, et le forfait").isEqualTo(130);
        assertThat(deposit.given().template()).isEqualTo(CERTIFICATE);
        assertThat(deposit.given().effects()).contains(ItemEffect.fixed(STRENGTH, 42));

        Instant later = NOW.plus(Duration.ofDays(30));
        Kennel.Offer withdrawal = Kennel.offerFor(item(CERTIFICATE, deposit.given().effects()), later,
                KennelTest::find).orElseThrow();
        assertThat(withdrawal.price()).as("trente jours à dix kamas l'heure, et un kama").isEqualTo(7_201);
        assertThat(withdrawal.given().template()).isEqualTo(BWAK);
        assertThat(withdrawal.given().effects()).containsExactly(ItemEffect.fixed(STRENGTH, 42),
                ItemEffect.fixed(Pets.LIFE_EFFECT, 7),
                ItemEffect.fixed(Pets.LAST_MEAL_EFFECT, minutes(later.minus(Duration.ofHours(5)))));
    }

    @Test
    void theKeeperWantsNothingElse() {
        ItemTemplate bread = new ItemTemplate(468, "Pain", 33, ItemSuperType.OTHER, 1, 1, 1, List.of());

        assertThat(Kennel.offerFor(item(bread, List.of()), NOW, KennelTest::find)).isEmpty();
        assertThat(Kennel.offerFor(item(CERTIFICATE, List.of()), NOW, KennelTest::find)).as("certificat vierge")
                .isEmpty();
    }
}
