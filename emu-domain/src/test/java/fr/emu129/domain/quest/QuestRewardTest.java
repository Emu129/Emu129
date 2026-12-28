package fr.emu129.domain.quest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

class QuestRewardTest {

    private static final List<QuestReward.Item> ITEMS = List.of(new QuestReward.Item(311, 2));
    private static final QuestReward BY_LEVEL = new QuestReward(100, 50, ITEMS, List.of(370),
            List.of(new QuestReward.ByLevel(20, 1000, 500), new QuestReward.ByLevel(10, 200, 80)));

    @Test
    void aRewardIsNeverNegative() {
        assertThatThrownBy(() -> new QuestReward(-1, 0, List.of(), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new QuestReward(0, -1, List.of(), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new QuestReward.ByLevel(-1, 0, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new QuestReward.ByLevel(0, -1, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new QuestReward.ByLevel(0, 0, -1)).isInstanceOf(IllegalArgumentException.class);
        assertThat(new QuestReward.ByLevel(0, 0, 0).minLevel()).isZero();
    }

    @Test
    void anItemIsGivenAtLeastOnce() {
        assertThat(new QuestReward.Item(311, 1).quantity()).isEqualTo(1);
        assertThatThrownBy(() -> new QuestReward.Item(311, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void belowTheFirstShareThePlayerGetsTheBaseReward() {
        assertThat(BY_LEVEL.at(9)).isEqualTo(BY_LEVEL);
    }

    @Test
    void thePlayerGetsTheHighestShareHisLevelReaches() {
        assertThat(BY_LEVEL.at(10)).isEqualTo(new QuestReward(300, 130, ITEMS, List.of(370)));
        assertThat(BY_LEVEL.at(19)).isEqualTo(new QuestReward(300, 130, ITEMS, List.of(370)));
        assertThat(BY_LEVEL.at(20)).isEqualTo(new QuestReward(1100, 550, ITEMS, List.of(370)));
        assertThat(BY_LEVEL.at(200)).isEqualTo(new QuestReward(1100, 550, ITEMS, List.of(370)));
    }

    @Test
    void aRewardIsEmptyOnlyWhenItGivesNothingAtAll() {
        assertThat(QuestReward.NONE.isEmpty()).isTrue();
        assertThat(new QuestReward(1, 0, List.of(), List.of()).isEmpty()).isFalse();
        assertThat(new QuestReward(0, 1, List.of(), List.of()).isEmpty()).isFalse();
        assertThat(new QuestReward(0, 0, ITEMS, List.of()).isEmpty()).isFalse();
        assertThat(new QuestReward(0, 0, List.of(), List.of(370)).isEmpty()).isFalse();
        assertThat(new QuestReward(0, 0, List.of(), List.of(), List.of(new QuestReward.ByLevel(1, 5, 5))).isEmpty())
                .isFalse();
    }
}
