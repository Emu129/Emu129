package fr.emu129.domain.fight;

import static fr.emu129.domain.fight.FightRates.CLASSIC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.monster.DropCondition;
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
        return FightRewards.distribute(winners, defeated, Map.of(), CLASSIC, bonus, new SplittableRandom(1));
    }

    @Test
    void aBalancedSoloFightGivesTheBaseExperienceTimesWisdom() {
        // Niveau 1 contre une Larve Bleue Immature niveau 2 (100 XP) : combat équilibré, toute l'XP de base.
        Map<Long, FightRewards.Reward> newcomer = distribute(List.of(winner(1, 1, 0, 100)),
                List.of(new FightRewards.Defeated(975, 2, 100)), 0);
        // Niveau 10 contre deux niveaux 5 : 200 × (1 + 50/100).
        Map<Long, FightRewards.Reward> wise = distribute(List.of(winner(1, 10, 50, 100)), twoMonsters(5, 100), 0);

        assertThat(newcomer.get(1L).experience()).isEqualTo(100);
        assertThat(wise.get(1L).experience()).isEqualTo(300);
    }

    @Test
    void theZoneRaisesOrLowersTheExperienceOfEachWinner() {
        List<Fighter> winners = List.of(winner(1, 10, 0, 100), winner(2, 10, 0, 100));

        Map<Long, FightRewards.Reward> rewards = FightRewards.distribute(winners, List.of(), twoMonsters(10, 1000),
                Map.of(), CLASSIC, 0, (winner, drop) -> true, winner -> winner.id() == 1 ? 10 : -10, new SplittableRandom(1));

        long plain = distribute(winners, twoMonsters(10, 1000), 0).get(1L).experience();
        assertThat(rewards.get(1L).experience()).isEqualTo(plain * 110 / 100);
        assertThat(rewards.get(2L).experience()).isEqualTo(plain * 90 / 100);
    }

    @Test
    void muchStrongerPlayersEarnLess() {
        // Niveau 40 contre deux niveaux 2 : 200 × 4/40 = 20, dont la part min(40 ; 2,5 × 2) / 40 = 2,5, arrondie à 3.
        Map<Long, FightRewards.Reward> solo = distribute(List.of(winner(1, 40, 0, 100)), twoMonsters(2, 100), 0);

        assertThat(solo.get(1L).experience()).isEqualTo(3);
    }

    @Test
    void experienceIsRoundedUpOnlyOnceAtTheEnd() {
        // Niveaux 17 et 9 contre deux niveaux 1 : 100 × 1,1 × 2/26 × 2/26 = 0,65 (EMU129-445).
        List<Fighter> winners = List.of(winner(1, 17, 0, 100), winner(2, 9, 0, 100));

        assertThat(distribute(winners, twoMonsters(1, 50), 0).values())
                .allMatch(reward -> reward.experience() == 1);
        assertThat(distribute(winners, twoMonsters(1, 50), 100).values()).as("0.65 doubled by the bonus is 1.3")
                .allMatch(reward -> reward.experience() == 2);
        assertThat(distribute(winners, twoMonsters(1, 0), 100).values()).as("monsters worth nothing")
                .allMatch(reward -> reward.experience() == 0);
    }

    @Test
    void muchStrongerMonstersAreCappedAtTenLevelsAbove() {
        // Niveau 1 contre deux niveaux 20 : 2000 × (1 + 10) / 40.
        Map<Long, FightRewards.Reward> solo = distribute(List.of(winner(1, 1, 0, 100)), twoMonsters(20, 1000), 0);

        assertThat(solo.get(1L).experience()).isEqualTo(550);
    }

    @Test
    void experienceIsSharedByLevelAndOnlyWinnersAboveAThirdCountForTheGroup() {
        // 10 atteint 30 / 3 : deux gagnants comptent, coefficient 1,1 : 220 partagés 10/40 et 30/40.
        Map<Long, FightRewards.Reward> duo = distribute(List.of(winner(1, 10, 0, 100), winner(2, 30, 0, 100)),
                twoMonsters(20, 100), 0);
        // 5 n'atteint pas 30 / 3 : coefficient 1 : 200 partagés 5/35 et 30/35, arrondis au supérieur.
        Map<Long, FightRewards.Reward> withALowLevel = distribute(
                List.of(winner(1, 5, 0, 100), winner(2, 30, 0, 100)), twoMonsters(20, 100), 0);

        assertThat(duo.get(1L).experience()).isEqualTo(55);
        assertThat(duo.get(2L).experience()).isEqualTo(165);
        assertThat(withALowLevel.get(1L).experience()).isEqualTo(29);
        assertThat(withALowLevel.get(2L).experience()).isEqualTo(172);
    }

    @Test
    void groupCoefficientGrowsWithTheNumberOfWinners() {
        // Trois niveaux 20 contre deux niveaux 30 : 600 × 1,5 = 900, un tiers chacun.
        Map<Long, FightRewards.Reward> trio = distribute(
                List.of(winner(1, 20, 0, 0), winner(2, 20, 0, 0), winner(3, 20, 0, 0)), twoMonsters(30, 300), 0);

        assertThat(trio.values()).allMatch(reward -> reward.experience() == 300);
    }

    @Test
    void starsAndChallengesAddTheirPercentage() {
        Map<Long, FightRewards.Reward> doubled = distribute(List.of(winner(1, 10, 0, 100)), twoMonsters(5, 100), 100);

        assertThat(doubled.get(1L).experience()).isEqualTo(400);
    }

    @Test
    void kamasFollowProspectionAndItemsNeedTheThreshold() {
        MonsterLoot loot = new MonsterLoot(31, 50, 50, List.of(new MonsterLoot.Drop(287, 100, 0, 0),
                new MonsterLoot.Drop(373, 100, 300, 0)));
        List<FightRewards.Defeated> defeated = twoMonsters(1, 0);

        Map<Long, FightRewards.Reward> rewards = FightRewards.distribute(
                List.of(winner(1, 10, 0, 100), winner(2, 10, 0, 100)), defeated, Map.of(31, loot), CLASSIC, 0,
                new SplittableRandom(4));

        assertThat(rewards.get(1L).kamas()).isEqualTo(50);
        assertThat(rewards.get(2L).kamas()).isEqualTo(50);
        int dropped = rewards.values().stream().mapToInt(reward -> reward.items().getOrDefault(287, 0)).sum();
        assertThat(dropped).as("always drops at 200 prospection, once per monster").isEqualTo(2);
        assertThat(rewards.values()).allMatch(reward -> !reward.items().containsKey(373));
    }

    /** Deux serveurs, le même combat et les mêmes dés. */
    @Test
    void theRatesOfTheServerMultiplyEachGainOnItsOwn() {
        MonsterLoot loot = new MonsterLoot(31, 50, 50, List.of(new MonsterLoot.Drop(287, 40, 100, 0)));
        List<Fighter> winners = List.of(winner(1, 10, 0, 100));
        // Tous les tirages tombent au milieu : 40 % de chance ne suffit pas, 80 % suffit.
        RandomGenerator half = () -> Long.MIN_VALUE;

        FightRewards.Reward classic = FightRewards.distribute(winners, twoMonsters(5, 100), Map.of(31, loot), CLASSIC, 0,
                half).get(1L);
        FightRewards.Reward generous = FightRewards.distribute(winners, twoMonsters(5, 100), Map.of(31, loot),
                new FightRates(3, 1.5, 2), 0, half).get(1L);
        FightRewards.Reward nothing = FightRewards.distribute(winners, twoMonsters(5, 100), Map.of(31, loot),
                new FightRates(0, 0, 0), 0, half).get(1L);

        assertThat(classic).isEqualTo(new FightRewards.Reward(200, 100, Map.of()));
        assertThat(generous).isEqualTo(new FightRewards.Reward(600, 150, Map.of(287, 2)));
        assertThat(nothing).isEqualTo(FightRewards.Reward.NONE);
    }

    @Test
    void aRateNeverLowersTheProspectionAnItemNeeds() {
        MonsterLoot loot = new MonsterLoot(31, 0, 0, List.of(new MonsterLoot.Drop(373, 100, 300, 0)));

        assertThat(FightRewards.distribute(List.of(winner(1, 10, 0, 299)), twoMonsters(5, 0), Map.of(31, loot),
                new FightRates(1, 1, 100), 0, new SplittableRandom(4)).get(1L).items()).isEmpty();
    }

    @Test
    void aRateIsNeverNegative() {
        assertThatThrownBy(() -> new FightRates(-0.1, 1, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FightRates(1, -0.1, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FightRates(1, 1, -0.1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void meatAndQuestItemsGoToEveryEntitledWinnerAndToNobodyElse() {
        MonsterLoot loot = new MonsterLoot(31, 0, 0, List.of(
                new MonsterLoot.Drop(1898, 100, 0, 1, new DropCondition.HunterLevel(1), Set.of()),
                new MonsterLoot.Drop(1016, 100, 0, 1, new DropCondition.FirstCopy(), Set.of())));
        List<Fighter> winners = List.of(winner(1, 10, 0, 100), winner(2, 10, 0, 100), winner(3, 10, 0, 100));

        Map<Long, FightRewards.Reward> rewards = FightRewards.distribute(winners, List.of(), twoMonsters(1, 0),
                Map.of(31, loot), CLASSIC, 0, (winner, drop) -> winner.id() != 3, winner -> 0,
                new SplittableRandom(4));

        assertThat(rewards.get(1L).items()).isEqualTo(Map.of(1898, 2, 1016, 1));
        assertThat(rewards.get(2L).items()).isEqualTo(Map.of(1898, 2, 1016, 1));
        assertThat(rewards.get(3L).items()).isEmpty();
    }

    @Test
    void starsAndChallengesAlsoRaiseTheProspectionThresholdOfTheTeam() {
        MonsterLoot loot = new MonsterLoot(31, 0, 0, List.of(new MonsterLoot.Drop(373, 100, 300, 0)));
        List<FightRewards.Defeated> defeated = twoMonsters(1, 0);
        List<Fighter> winners = List.of(winner(1, 10, 0, 100), winner(2, 10, 0, 100));

        Map<Long, FightRewards.Reward> plain = FightRewards.distribute(winners, defeated, Map.of(31, loot), CLASSIC, 0,
                new SplittableRandom(4));
        Map<Long, FightRewards.Reward> boosted = FightRewards.distribute(winners, defeated, Map.of(31, loot), CLASSIC,
                50, new SplittableRandom(4));

        assertThat(plain.values()).as("200 prospection, under the threshold of 300")
                .allMatch(reward -> reward.items().isEmpty());
        assertThat(boosted.values().stream().mapToInt(reward -> reward.items().getOrDefault(373, 0)).sum())
                .as("200 prospection + 50 % reaches the threshold").isEqualTo(2);
    }

    @Test
    void theMountTakesItsShareOfTheExperienceOfItsRider() {
        FightRewards.Reward reward = new FightRewards.Reward(100, 45, Map.of(287, 2)).sharedWithMount(70);

        assertThat(reward).isEqualTo(new FightRewards.Reward(70, 30, 45, Map.of(287, 2)));
        assertThat(reward.withoutExperience()).as("a locked rider still trains its mount")
                .isEqualTo(new FightRewards.Reward(0, 30, 45, Map.of(287, 2)));
    }

    @Test
    void aSlowerPaceOnlyChangesTheExperience() {
        FightRewards.Reward reward = new FightRewards.Reward(150, 45, Map.of(287, 2));

        assertThat(reward.learning(50)).isEqualTo(new FightRewards.Reward(75, 45, Map.of(287, 2)));
        assertThat(reward.learning(200).experience()).isEqualTo(300);
        assertThat(reward.learning(100)).isSameAs(reward);
    }
}
