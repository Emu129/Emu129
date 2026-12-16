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

    private static List<FightRewards.Defeated> twoMonsters(int level, long experience) {
        return List.of(new FightRewards.Defeated(31, level, experience),
                new FightRewards.Defeated(31, level, experience));
    }

    private static Map<Long, FightRewards.Reward> distribute(List<Fighter> winners,
                                                             List<FightRewards.Defeated> defeated, int bonus) {
        return FightRewards.distribute(winners, defeated, Map.of(), 1.0, bonus, new SplittableRandom(1));
    }

    @Test
    void soloExperienceUsesTheLevelsRateCappedAtOnePointThreeAndWisdom() {
        // 200 × min(1,3 ; 1 + 10/10) × 1 × (1 + 10/10) × (1 + 50/100)
        Map<Long, FightRewards.Reward> solo = distribute(List.of(winner(1, 10, 50, 100)), twoMonsters(5, 100), 0);

        assertThat(solo.get(1L).experience()).isEqualTo(780);
    }

    @Test
    void weakerMonstersGiveALowerLevelsRate() {
        // 200 × (1 + 4/40) × 1 × (1 + 40/40)
        Map<Long, FightRewards.Reward> solo = distribute(List.of(winner(1, 40, 0, 100)), twoMonsters(2, 100), 0);

        assertThat(solo.get(1L).experience()).isEqualTo(440);
    }

    @Test
    void experienceIsSharedByLevelAndLowLevelsDoNotCountForTheGroupBonus() {
        // Le niveau 10 ne dépasse pas 30 / 3 : un seul gagnant compte, bonus 1. Rapport 1 + 10/40.
        Map<Long, FightRewards.Reward> duo = distribute(List.of(winner(1, 10, 0, 100), winner(2, 30, 0, 100)),
                twoMonsters(5, 100), 0);

        assertThat(duo.get(1L).experience()).isEqualTo(312); // 200 × 1,25 × (1 + 10/40)
        assertThat(duo.get(2L).experience()).isEqualTo(437); // 200 × 1,25 × (1 + 30/40)
    }

    @Test
    void groupBonusGrowsWithTheNumberOfWinnersThatCount() {
        // Trois niveaux 20 contre deux niveaux 10 : rapport min(1,3 ; 1 + 20/60), bonus 1,3, part 1 + 20/60.
        Map<Long, FightRewards.Reward> trio = distribute(
                List.of(winner(1, 20, 0, 0), winner(2, 20, 0, 0), winner(3, 20, 0, 0)), twoMonsters(10, 300), 0);

        assertThat(trio.values()).allMatch(reward -> reward.experience() == 1352);
    }

    @Test
    void starsAndChallengesAddTheirPercentage() {
        Map<Long, FightRewards.Reward> doubled = distribute(List.of(winner(1, 40, 0, 100)), twoMonsters(2, 100), 100);

        assertThat(doubled.get(1L).experience()).isEqualTo(880);
    }

    @Test
    void kamasFollowProspectionAndItemsNeedTheThreshold() {
        MonsterLoot loot = new MonsterLoot(31, 50, 50, List.of(new MonsterLoot.Drop(287, 100, 0, 0),
                new MonsterLoot.Drop(373, 100, 300, 0)));
        List<FightRewards.Defeated> defeated = twoMonsters(1, 0);

        Map<Long, FightRewards.Reward> rewards = FightRewards.distribute(
                List.of(winner(1, 10, 0, 100), winner(2, 10, 0, 100)), defeated, Map.of(31, loot), 1.0, 0,
                new SplittableRandom(4));

        assertThat(rewards.get(1L).kamas()).isEqualTo(50);
        assertThat(rewards.get(2L).kamas()).isEqualTo(50);
        int dropped = rewards.values().stream().mapToInt(reward -> reward.items().getOrDefault(287, 0)).sum();
        assertThat(dropped).as("always drops at 200 prospection, once per monster").isEqualTo(2);
        assertThat(rewards.values()).allMatch(reward -> !reward.items().containsKey(373));
    }

    @Test
    void starsAndChallengesAlsoRaiseTheProspectionThresholdOfTheTeam() {
        MonsterLoot loot = new MonsterLoot(31, 0, 0, List.of(new MonsterLoot.Drop(373, 100, 300, 0)));
        List<FightRewards.Defeated> defeated = twoMonsters(1, 0);
        List<Fighter> winners = List.of(winner(1, 10, 0, 100), winner(2, 10, 0, 100));

        Map<Long, FightRewards.Reward> plain = FightRewards.distribute(winners, defeated, Map.of(31, loot), 1.0, 0,
                new SplittableRandom(4));
        Map<Long, FightRewards.Reward> boosted = FightRewards.distribute(winners, defeated, Map.of(31, loot), 1.0,
                50, new SplittableRandom(4));

        assertThat(plain.values()).as("200 prospection, under the threshold of 300")
                .allMatch(reward -> reward.items().isEmpty());
        assertThat(boosted.values().stream().mapToInt(reward -> reward.items().getOrDefault(373, 0)).sum())
                .as("200 prospection + 50 % reaches the threshold").isEqualTo(2);
    }
}
