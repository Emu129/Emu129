package fr.emu129.domain.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;

class CrushingTest {

    private static final int STRENGTH = 118;
    private static final int ACTION_POINTS = 111;
    private static final ForgeRune FO = new ForgeRune(1519, STRENGTH, 1, 1);
    private static final ForgeRune PA_FO = new ForgeRune(1545, STRENGTH, 3, 3);
    private static final ForgeRune RA_FO = new ForgeRune(1551, STRENGTH, 10, 10);
    private static final ForgeRune GA_PA = new ForgeRune(1557, ACTION_POINTS, 1, 100);

    private final Crushing crushing = new Crushing(List.of(FO, RA_FO, PA_FO, GA_PA), 1);

    private static RandomGenerator always(double share) {
        return new RandomGenerator() {
            @Override
            public long nextLong() {
                return 0;
            }

            @Override
            public int nextInt(int bound) {
                return (int) (share * bound);
            }
        };
    }

    @Test
    void halfOfAnEffectComesBackInTheBiggestRunes() {
        assertThat(crushing.crush(List.of(ItemEffect.fixed(STRENGTH, 50)), always(0.5)))
                .isEqualTo(Map.of(RA_FO.templateId(), 2, PA_FO.templateId(), 1, FO.templateId(), 2));
    }

    @Test
    void aPreciousEffectRarelyComesBack() {
        List<ItemEffect> onePoint = List.of(ItemEffect.fixed(ACTION_POINTS, 1));
        assertThat(crushing.crush(onePoint, always(0.5))).isEmpty();
        assertThat(crushing.crush(onePoint, always(0.03))).isEqualTo(Map.of(GA_PA.templateId(), 1));
    }

    @Test
    void anEffectWithoutARuneGivesNothing() {
        assertThat(crushing.crush(List.of(new ItemEffect(100, 5, 12)), always(0))).isEmpty();
    }

    @Test
    void onlyEquipmentIsCrushed() {
        assertThat(Crushing.accepts(new ItemTemplate(1, "Épée", 6, ItemSuperType.WEAPON, 1, 1, 1, List.of()))).isTrue();
        assertThat(Crushing.accepts(new ItemTemplate(1, "Bois", 38, ItemSuperType.RESOURCE, 1, 1, 1, List.of()))).isFalse();
        assertThat(Crushing.accepts(new ItemTemplate(1, "Dofus", 23, ItemSuperType.DOFUS, 1, 1, 1, List.of()))).isFalse();
    }

    @Test
    void aServerMultipliesTheRunes() {
        Crushing generous = new Crushing(List.of(FO, RA_FO, PA_FO, GA_PA), 3);
        assertThat(generous.crush(List.of(ItemEffect.fixed(STRENGTH, 50)), always(0.5)))
                .isEqualTo(Map.of(RA_FO.templateId(), 7, PA_FO.templateId(), 1, FO.templateId(), 2));
        assertThat(new Crushing(List.of(FO), 0).crush(List.of(ItemEffect.fixed(STRENGTH, 50)), always(0.5))).isEmpty();
        assertThatThrownBy(() -> new Crushing(List.of(FO), -1)).isInstanceOf(IllegalArgumentException.class);
    }
}
