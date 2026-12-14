package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;

class FightRewardsTest {

    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));

    private static Fighter winner(long id, int level, int wisdom, int prospection) {
        return new Fighter(id, FightTeam.CHALLENGERS, new Combatant.Monster(LARVA, 1), level, 1, 10, 10, 6, 3, 0,
                Resistances.NONE, new FighterStats(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, wisdom, prospection),
                Map.of(), true, false);
    }

    @Test
    void experienceGrowsWithWisdomAndTheGroupAndIsSharedByLevel() {
        List<FightRewards.Defeated> defeated = List.of(new FightRewards.Defeated(31, 100),
                new FightRewards.Defeated(31, 100));

        Map<Long, FightRewards.Reward> solo = FightRewards.distribute(List.of(winner(1, 10, 50, 100)), defeated,
                Map.of(), 1.0, new SplittableRandom(1));
        Map<Long, FightRewards.Reward> duo = FightRewards.distribute(
                List.of(winner(1, 10, 0, 100), winner(2, 30, 0, 100)), defeated, Map.of(), 1.0,
                new SplittableRandom(1));

        assertThat(solo.get(1L).experience()).isEqualTo(300);
        assertThat(duo.get(1L).experience()).isEqualTo(Math.round(200 * 1.1 * 10 / 40));
        assertThat(duo.get(2L).experience()).isEqualTo(Math.round(200 * 1.1 * 30 / 40));
    }

    @Test
    void kamasFollowProspectionAndItemsNeedTheThreshold() {
        MonsterLoot loot = new MonsterLoot(31, 50, 50, List.of(new MonsterLoot.Drop(287, 100, 0, 0),
                new MonsterLoot.Drop(373, 100, 300, 0)));
        List<FightRewards.Defeated> defeated = List.of(new FightRewards.Defeated(31, 0),
                new FightRewards.Defeated(31, 0));

        Map<Long, FightRewards.Reward> rewards = FightRewards.distribute(
                List.of(winner(1, 10, 0, 100), winner(2, 10, 0, 100)), defeated, Map.of(31, loot), 1.0,
                new SplittableRandom(4));

        assertThat(rewards.get(1L).kamas()).isEqualTo(50);
        assertThat(rewards.get(2L).kamas()).isEqualTo(50);
        int dropped = rewards.values().stream().mapToInt(reward -> reward.items().getOrDefault(287, 0)).sum();
        assertThat(dropped).as("always drops at 200 prospection, once per monster").isEqualTo(2);
        assertThat(rewards.values()).allMatch(reward -> !reward.items().containsKey(373));
    }
}
