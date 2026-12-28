package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.SpellSlot;

/** Une arme qui transforme son porteur grandit avec les combats qu'il gagne. */
class IncarnationTest {

    private static final int WEAPON = 9548;
    /** Dégâts d'air, vitalité et agilité, comme le Tourmenteur de Nuage. */
    private static final ItemTemplate TEMPLATE = new ItemTemplate(WEAPON, "Tourmenteur de Nuage", 114,
            ItemSuperType.WEAPON, 30, 10, 1,
            List.of(new ItemEffect(98, 5, 20), new ItemEffect(125, 1, 50), new ItemEffect(119, 1, 25)));
    private static final Incarnation CLOUD = new Incarnation(WEAPON, 1701, List.of(1288, 1289), experience());

    private static ExperienceTable experience() {
        Map<Integer, Long> floors = new HashMap<>();
        for (int level = 1; level <= Incarnation.MAX_LEVEL; level++) {
            floors.put(level, 100L * (level - 1));
        }
        return ExperienceTable.of(floors);
    }

    private static Item weapon(List<ItemEffect> effects) {
        return new Item(new ItemId(1), TEMPLATE, 1, Optional.of(EquipmentSlot.WEAPON), effects);
    }

    @Test
    void aNewWeaponWakesUpAtLevelOneWhateverItsRoll() {
        Item bought = weapon(List.of(new ItemEffect(98, 5, 20), ItemEffect.fixed(125, 42), ItemEffect.fixed(119, 9)));

        Item awake = weapon(CLOUD.gaining(bought, 0));

        assertThat(Incarnation.isAwake(bought)).isFalse();
        assertThat(Incarnation.isAwake(awake)).isTrue();
        assertThat(awake.effects()).containsExactly(new ItemEffect(98, 5, 20), ItemEffect.fixed(125, 1),
                ItemEffect.fixed(119, 1), ItemEffect.fixed(Incarnation.LEVEL_EFFECT, 1),
                ItemEffect.fixed(ItemEffect.INCARNATION_EXPERIENCE, 0));
        assertThat(CLOUD.spellbookOf(awake).slots())
                .containsExactly(new SpellSlot(1288, 1, 1), new SpellSlot(1289, 1, 2));
    }

    @Test
    void itsBonusesAndItsSpellsGrowWithItsLevel() {
        Item level9 = weapon(CLOUD.gaining(weapon(List.of()), 899));
        Item level10 = weapon(CLOUD.gaining(level9, 1));

        assertThat(CLOUD.levelOf(level9)).isEqualTo(9);
        assertThat(CLOUD.spellbookOf(level9).slots()).extracting(SpellSlot::level).containsOnly(1);
        assertThat(CLOUD.levelOf(level10)).isEqualTo(10);
        assertThat(level10.effects()).contains(ItemEffect.fixed(125, 10), ItemEffect.fixed(119, 5));
        assertThat(CLOUD.spellbookOf(level10).slots()).extracting(SpellSlot::level).containsOnly(2);
    }

    @Test
    void itStopsAtLevelFifty() {
        Item full = weapon(CLOUD.gaining(weapon(List.of()), 1_000_000));

        assertThat(Incarnation.experienceOf(full)).isEqualTo(4_900);
        assertThat(CLOUD.levelOf(full)).isEqualTo(50);
        assertThat(full.effects()).contains(ItemEffect.fixed(125, 50), ItemEffect.fixed(119, 25));
        assertThat(CLOUD.spellbookOf(full).slots()).extracting(SpellSlot::level).containsOnly(6);
        assertThat(CLOUD.gaining(full, 500)).isEqualTo(full.effects());
    }

    @Test
    void itKeepsWhatWasAddedToIt() {
        Item favorite = weapon(List.of(ItemEffect.fixed(Item.FAVORITE_EFFECT, 1)));

        assertThat(CLOUD.gaining(favorite, 0)).contains(ItemEffect.fixed(Item.FAVORITE_EFFECT, 1));
    }
}
