package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.Characteristic;

class ItemUseTest {

    private static ItemTemplate template(int typeId, ItemSuperType superType, ItemEffect... effects) {
        return new ItemTemplate(1000, "Objet", typeId, superType, 1, 1, 10, List.of(effects));
    }

    @Test
    void breadRestoresLifeWhileEating() {
        ItemUse use = ItemUse.of(template(33, ItemSuperType.CONSUMABLE), List.of(ItemEffect.fixed(110, 12)), List.of());

        assertThat(use.actions()).containsExactly(new UseAction.RestoreLife(12, 12));
        assertThat(use.emote()).isEqualTo(OptionalInt.of(ItemUse.EAT_EMOTE));
    }

    @Test
    void beerIsDrunk() {
        assertThat(ItemUse.of(template(37, ItemSuperType.CONSUMABLE), List.of(ItemEffect.fixed(110, 1)), List.of())
                .emote()).isEqualTo(OptionalInt.of(ItemUse.DRINK_EMOTE));
    }

    @Test
    void scrollsAndFoodGiveLastingCharacteristics() {
        ItemUse scroll = ItemUse.of(template(76, ItemSuperType.CONSUMABLE), List.of(ItemEffect.fixed(607, 2)),
                List.of());
        ItemUse fish = ItemUse.of(template(49, ItemSuperType.CONSUMABLE),
                List.of(ItemEffect.fixed(110, 30), ItemEffect.fixed(124, 1)), List.of());

        assertThat(scroll.actions()).containsExactly(new UseAction.GainCharacteristic(Characteristic.STRENGTH, 2, 2));
        assertThat(fish.actions()).containsExactly(new UseAction.RestoreLife(30, 30),
                new UseAction.GainCharacteristic(Characteristic.WISDOM, 1, 1));
        assertThat(fish.emote()).isEmpty();
    }

    @Test
    void candiesAndMountCertificatesGiveNoLastingCharacteristic() {
        assertThat(ItemUse.of(template(42, ItemSuperType.CONSUMABLE), List.of(ItemEffect.fixed(118, 20)), List.of())
                .isEmpty()).isTrue();
        assertThat(ItemUse.of(template(97, ItemSuperType.CONSUMABLE), List.of(ItemEffect.fixed(125, 50)), List.of())
                .isEmpty()).isTrue();
    }

    @Test
    void recallExperiencePointsAndKamasComeFromEffects() {
        ItemUse use = ItemUse.of(template(12, ItemSuperType.CONSUMABLE), List.of(ItemEffect.fixed(600, 0),
                new ItemEffect(605, 100, 200), ItemEffect.fixed(612, 1), ItemEffect.fixed(613, 1),
                ItemEffect.fixed(194, 1000), new ItemEffect(139, 101, 200)), List.of());

        assertThat(use.actions()).containsExactly(new UseAction.ReturnToSavePoint(),
                new UseAction.GainExperience(100, 200), new UseAction.GainCharacteristicPoints(1, 1),
                new UseAction.GainSpellPoints(1, 1), new UseAction.GainKamas(1000, 1000),
                new UseAction.RestoreEnergy(101, 200));
    }

    @Test
    void recordedActionsFollowEffects() {
        ItemUse firework = ItemUse.of(template(74, ItemSuperType.CONSUMABLE), List.of(),
                List.of(new UseAction.LaunchFirework(2900, 1)));

        assertThat(firework.actions()).containsExactly(new UseAction.LaunchFirework(2900, 1));
        assertThat(firework.emote()).isEmpty();
    }

    @Test
    void equipmentIsNeverUsed() {
        assertThat(ItemUse.of(template(16, ItemSuperType.HAT), List.of(ItemEffect.fixed(110, 10)), List.of()).isEmpty())
                .isTrue();
    }
}
