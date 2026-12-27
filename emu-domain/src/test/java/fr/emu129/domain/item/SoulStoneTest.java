package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.item.SoulStone.Soul;

class SoulStoneTest {

    private static final int BAKER = 153;
    private static final int SMITH = 119;
    private static final int KRALAMOURE = 423;

    private static ItemTemplate stone(int type, List<ItemEffect> effects) {
        return new ItemTemplate(7010, "Pierre d'âme", type, ItemSuperType.OTHER, 1, 1, 1, effects);
    }

    private static Item full(int id, int quantity, Soul... souls) {
        return new Item(new ItemId(id), stone(SoulStone.FULL_TYPE, List.of()), quantity, Optional.empty(),
                SoulStone.effectsOf(List.of(souls)));
    }

    @Test
    void anEmptyStoneHoldsWhatItsPowerAllows() {
        SoulStone stone = SoulStone.of(stone(SoulStone.EMPTY_TYPE,
                List.of(new ItemEffect(SoulStone.CAPTURE_EFFECT, 25, 75)))).orElseThrow();

        assertThat(stone).isEqualTo(new SoulStone(25, 50));
        assertThat(stone.holds(List.of(new Soul(BAKER, 50), new Soul(SMITH, 12)))).isTrue();
        assertThat(stone.holds(List.of(new Soul(BAKER, 51), new Soul(SMITH, 12)))).as("one is too strong").isFalse();
        assertThat(stone.holds(List.of())).isFalse();
        assertThat(SoulStone.of(stone(SoulStone.FULL_TYPE, List.of()))).isEmpty();
    }

    @Test
    void aFullStoneRemembersItsSouls() {
        List<Soul> souls = List.of(new Soul(BAKER, 30), new Soul(BAKER, 32), new Soul(SMITH, 40));

        assertThat(SoulStone.soulsIn(SoulStone.effectsOf(souls))).isEqualTo(souls);
        assertThat(SoulStone.filledWith(souls)).isEqualTo(7010);
        assertThat(SoulStone.filledWith(List.of(new Soul(KRALAMOURE, 200)))).isEqualTo(9720);
    }

    @Test
    void theFewestStonesAreHandedOver() {
        Inventory bag = new Inventory(List.of(full(1, 2, new Soul(BAKER, 30)),
                full(2, 1, new Soul(BAKER, 30), new Soul(BAKER, 30), new Soul(SMITH, 40)),
                full(3, 1, new Soul(KRALAMOURE, 200))));

        assertThat(bag.souls()).isEqualTo(Map.of(BAKER, 4, SMITH, 1, KRALAMOURE, 1));
        assertThat(bag.stonesFor(Map.of(BAKER, 3, SMITH, 1)))
                .isEqualTo(Map.of(new ItemId(2), 1, new ItemId(1), 1));
        assertThat(bag.stonesFor(Map.of(118, 1))).isEmpty();
    }
}
