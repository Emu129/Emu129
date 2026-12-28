package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Random;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

class EtherealWeaponRepairTest {

    private static final int LIQUID_METAL = 2529;
    private static final int PRECIOUS_LIQUID_METAL = 2541;
    private static final int WOOD_SHAVINGS = 2539;
    private static final int SWORD_TYPE = 6;
    private static final int STAFF_TYPE = 4;
    private static final int BOW_TYPE = 2;
    private static final ItemEffect STRENGTH = ItemEffect.fixed(118, 7);

    private static Item weapon(int typeId, ItemEffect... effects) {
        ItemTemplate template = new ItemTemplate(44, "Arme", typeId, ItemSuperType.WEAPON, 1, 1, 1, List.of());
        return new Item(new ItemId(1), template, 1, Optional.empty(), List.of(effects));
    }

    /** Rend toujours la borne basse, ou la haute. */
    private static RandomGenerator rolling(boolean highest) {
        return new Random() {
            private static final long serialVersionUID = 1L;

            @Override
            public int nextInt(int origin, int bound) {
                return highest ? bound - 1 : origin;
            }
        };
    }

    @Test
    void theSixRepairPotionsAreKnown() {
        assertThat(List.of(2529, 2538, 2541, 2539, 2540, 2543)).allMatch(EtherealWeapon::isRepairPotion);
        assertThat(EtherealWeapon.isRepairPotion(2530)).isFalse();
    }

    @Test
    void eachWorkshopSkillRepairsItsOwnKindOfWeapon() {
        assertThat(EtherealWeapon.typeRepairedBy(142)).hasValue(5);
        assertThat(EtherealWeapon.typeRepairedBy(145)).hasValue(SWORD_TYPE);
        assertThat(EtherealWeapon.typeRepairedBy(147)).hasValue(STAFF_TYPE);
        assertThat(EtherealWeapon.typeRepairedBy(149)).hasValue(BOW_TYPE);
        assertThat(EtherealWeapon.typeRepairedBy(150)).isEqualTo(OptionalInt.empty());
    }

    @Test
    void liquidMetalRepairsBladesAndWoodShavingsCarvedWeapons() {
        Item sword = weapon(SWORD_TYPE, new ItemEffect(812, 3, 10));
        Item staff = weapon(STAFF_TYPE, new ItemEffect(812, 3, 10));
        Item dagger = weapon(5, new ItemEffect(812, 3, 10));

        assertThat(EtherealWeapon.canRepair(sword, LIQUID_METAL)).isTrue();
        assertThat(EtherealWeapon.canRepair(dagger, LIQUID_METAL)).isTrue();
        assertThat(EtherealWeapon.canRepair(sword, WOOD_SHAVINGS)).isFalse();
        assertThat(EtherealWeapon.canRepair(staff, WOOD_SHAVINGS)).isTrue();
        assertThat(EtherealWeapon.canRepair(staff, LIQUID_METAL)).isFalse();
        assertThat(EtherealWeapon.canRepair(sword, 311)).isFalse();
    }

    @Test
    void aWeaponAsGoodAsNewOrThatNeverWearsOutIsNotRepaired() {
        assertThat(EtherealWeapon.canRepair(weapon(SWORD_TYPE, new ItemEffect(812, 10, 10)), LIQUID_METAL)).isFalse();
        assertThat(EtherealWeapon.canRepair(weapon(SWORD_TYPE, new ItemEffect(812, 9, 10)), LIQUID_METAL)).isTrue();
        assertThat(EtherealWeapon.canRepair(weapon(SWORD_TYPE, STRENGTH), LIQUID_METAL)).isFalse();
    }

    @Test
    void aPotionGivesBackResistanceWithinItsRangeAndKeepsTheOtherEffects() {
        Item sword = weapon(SWORD_TYPE, STRENGTH, new ItemEffect(812, 3, 20));

        assertThat(EtherealWeapon.repaired(sword, LIQUID_METAL, rolling(false)))
                .containsExactly(STRENGTH, new ItemEffect(812, 4, 20));
        assertThat(EtherealWeapon.repaired(sword, LIQUID_METAL, rolling(true)))
                .containsExactly(STRENGTH, new ItemEffect(812, 6, 20));
        assertThat(EtherealWeapon.repaired(sword, PRECIOUS_LIQUID_METAL, rolling(false)))
                .containsExactly(STRENGTH, new ItemEffect(812, 10, 20));
        assertThat(EtherealWeapon.repaired(sword, PRECIOUS_LIQUID_METAL, rolling(true)))
                .containsExactly(STRENGTH, new ItemEffect(812, 15, 20));
    }

    @Test
    void aRepairNeverGoesBeyondTheMaximum() {
        Item sword = weapon(SWORD_TYPE, new ItemEffect(812, 8, 10));

        assertThat(EtherealWeapon.repaired(sword, PRECIOUS_LIQUID_METAL, rolling(true)))
                .containsExactly(new ItemEffect(812, 10, 10));
    }
}
