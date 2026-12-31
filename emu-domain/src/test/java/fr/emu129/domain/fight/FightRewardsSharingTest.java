package fr.emu129.domain.fight;

import static fr.emu129.domain.fight.FightRates.CLASSIC;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.guild.GuildExperienceShare;
import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;

/** Le partage du butin, tirage par tirage : les dés sont écrits d'avance pour tomber juste sur les seuils. */
class FightRewardsSharingTest {

    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final int WHEAT = 289;

    /** Des dés dont chaque tirage est écrit d'avance. */
    private static final class Dice implements RandomGenerator {
        private final Deque<Double> doubles = new ArrayDeque<>();
        private final Deque<Long> numbers = new ArrayDeque<>();

        Dice rolls(double... values) {
            for (double value : values) {
                doubles.add(value);
            }
            return this;
        }

        Dice picks(long... values) {
            for (long value : values) {
                numbers.add(value);
            }
            return this;
        }

        @Override
        public long nextLong() {
            return numbers.remove();
        }

        @Override
        public double nextDouble() {
            return doubles.remove();
        }

        @Override
        public int nextInt(int bound) {
            return Math.toIntExact(numbers.remove());
        }

        @Override
        public long nextLong(long bound) {
            return numbers.remove();
        }
    }

    private static Fighter winner(long id, int level, int wisdom, int prospection) {
        return new Fighter(id, FightTeam.CHALLENGERS, new Combatant.Monster(LARVA, 1), level, 1, 10, 10, 6, 3, 0,
                Resistances.NONE, new FighterStats(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, wisdom, prospection),
                Map.of(), true, false);
    }

    private static List<FightRewards.Defeated> larva(int level, long experience) {
        return List.of(new FightRewards.Defeated(31, level, experience));
    }

    private static Map<Long, FightRewards.Reward> distribute(List<Fighter> winners, MonsterLoot loot, Dice dice) {
        return FightRewards.distribute(winners, larva(1, 0), Map.of(31, loot), CLASSIC, 0, dice);
    }

    private static long soloExperience(int level, int monsterLevel) {
        return FightRewards.distribute(List.of(winner(1, level, 0, 100)), larva(monsterLevel, 1000), Map.of(), CLASSIC, 0,
                new Dice()).get(1L).experience();
    }

    @Test
    void noWinnerNoReward() {
        assertThat(FightRewards.distribute(List.of(), larva(1, 100), Map.of(), CLASSIC, 0, new Dice())).isEmpty();
    }

    @Test
    void kamasAreDrawnBetweenTheBoundsOfEachMonster() {
        List<Fighter> solo = List.of(winner(1, 10, 0, 100));

        assertThat(distribute(solo, new MonsterLoot(31, 10, 20, List.of()), new Dice().picks(4)).get(1L).kamas())
                .isEqualTo(14);
        assertThat(distribute(solo, new MonsterLoot(31, 10, 10, List.of()), new Dice()).get(1L).kamas())
                .as("no draw when both bounds are equal").isEqualTo(10);
        assertThat(distribute(solo, new MonsterLoot(31, 10, 5, List.of()), new Dice()).get(1L).kamas()).isEqualTo(10);
    }

    @Test
    void kamasAreSharedByProspectionAndTheLastWinnerTakesTheRest() {
        MonsterLoot purse = new MonsterLoot(31, 100, 100, List.of());

        Map<Long, FightRewards.Reward> uneven = distribute(List.of(winner(1, 10, 0, 100), winner(2, 10, 0, 300)),
                purse, new Dice());
        Map<Long, FightRewards.Reward> thirds = distribute(
                List.of(winner(1, 10, 0, 100), winner(2, 10, 0, 100), winner(3, 10, 0, 100)), purse, new Dice());
        Map<Long, FightRewards.Reward> blind = distribute(
                List.of(winner(1, 10, 0, 0), winner(2, 10, 0, -50), winner(3, 10, 0, 0)), purse, new Dice());

        assertThat(uneven.get(1L).kamas()).isEqualTo(25);
        assertThat(uneven.get(2L).kamas()).isEqualTo(75);
        assertThat(thirds.values()).extracting(FightRewards.Reward::kamas).containsExactly(33L, 33L, 34L);
        assertThat(blind.values()).as("without prospection, equal shares")
                .extracting(FightRewards.Reward::kamas).containsExactly(33L, 33L, 34L);
    }

    @Test
    void anItemDropsWhenTheDieFallsStrictlyUnderItsChance() {
        // 0,5 % à 100 de prospection : la chance vaut 0,5 × 100 / 100.
        MonsterLoot loot = new MonsterLoot(31, 0, 0, List.of(new MonsterLoot.Drop(WHEAT, 0.5, 100, 0)));
        List<Fighter> solo = List.of(winner(1, 10, 0, 100));

        assertThat(distribute(solo, loot, new Dice().rolls(0.0049).picks(0)).get(1L).items())
                .isEqualTo(Map.of(WHEAT, 1));
        assertThat(distribute(solo, loot, new Dice().rolls(0.005)).get(1L).items()).isEmpty();
        assertThat(distribute(List.of(winner(1, 10, 0, 99)), loot, new Dice()).get(1L).items())
                .as("one point under the threshold, no draw at all").isEmpty();
    }

    @Test
    void theChanceGrowsWithTheProspectionOfTheTeam() {
        MonsterLoot loot = new MonsterLoot(31, 0, 0, List.of(new MonsterLoot.Drop(WHEAT, 0.5, 0, 0)));
        List<Fighter> keen = List.of(winner(1, 10, 0, 400));

        assertThat(distribute(keen, loot, new Dice().rolls(0.0199).picks(0)).get(1L).items())
                .isEqualTo(Map.of(WHEAT, 1));
        assertThat(distribute(keen, loot, new Dice().rolls(0.02)).get(1L).items()).isEmpty();
        assertThat(distribute(List.of(winner(1, 10, 0, 0)), loot, new Dice().rolls(0.000049).picks(0)).get(1L)
                .items()).as("no prospection counts as one point").isEqualTo(Map.of(WHEAT, 1));
        assertThat(distribute(List.of(winner(1, 10, 0, 0)), loot, new Dice().rolls(0.00005)).get(1L).items())
                .isEmpty();
    }

    @Test
    void aMonsterGivesAnItemNoMoreThanItsMaximum() {
        MonsterLoot.Drop twiceAtMost = new MonsterLoot.Drop(WHEAT, 100, 0, 2);
        MonsterLoot loot = new MonsterLoot(31, 0, 0, List.of(twiceAtMost, twiceAtMost, twiceAtMost));

        assertThat(distribute(List.of(winner(1, 10, 0, 100)), loot, new Dice().rolls(0, 0).picks(0, 0)).get(1L)
                .items()).isEqualTo(Map.of(WHEAT, 2));
    }

    @Test
    void theItemGoesToTheWinnerWhoseProspectionHoldsTheTicket() {
        MonsterLoot loot = new MonsterLoot(31, 0, 0, List.of(new MonsterLoot.Drop(WHEAT, 100, 0, 0)));
        List<Fighter> winners = List.of(winner(1, 10, 0, 100), winner(2, 10, 0, 300));

        assertThat(distribute(winners, loot, new Dice().rolls(0).picks(99)).get(1L).items())
                .isEqualTo(Map.of(WHEAT, 1));
        assertThat(distribute(winners, loot, new Dice().rolls(0).picks(100)).get(2L).items())
                .isEqualTo(Map.of(WHEAT, 1));
        assertThat(distribute(winners, loot, new Dice().rolls(0).picks(399)).get(2L).items())
                .isEqualTo(Map.of(WHEAT, 1));
    }

    @Test
    void withoutProspectionTheItemGoesToAnyWinner() {
        MonsterLoot loot = new MonsterLoot(31, 0, 0, List.of(new MonsterLoot.Drop(WHEAT, 100, 0, 0)));
        List<Fighter> winners = List.of(winner(1, 10, 0, 0), winner(2, 10, 0, 0));

        Map<Long, FightRewards.Reward> rewards = distribute(winners, loot, new Dice().rolls(0).picks(1));

        assertThat(rewards.get(1L).items()).isEmpty();
        assertThat(rewards.get(2L).items()).isEqualTo(Map.of(WHEAT, 1));
    }

    @Test
    void aPersonalItemIsDrawnForEachEntitledWinner() {
        MonsterLoot loot = new MonsterLoot(31, 0, 0, List.of(
                new MonsterLoot.Drop(WHEAT, 0.5, 0, 0, new DropCondition.HunterLevel(1), Set.of())));
        List<Fighter> winners = List.of(winner(1, 10, 0, 50), winner(2, 10, 0, 50), winner(3, 10, 0, 0));

        Map<Long, FightRewards.Reward> rewards = FightRewards.distribute(winners, List.of(), larva(1, 0),
                Map.of(31, loot), CLASSIC, 0, (winner, drop) -> winner.id() != 3, winner -> 0, new Dice().rolls(0.0049, 0.005));
        Map<Long, FightRewards.Reward> nobody = FightRewards.distribute(winners, larva(1, 0), Map.of(31, loot), CLASSIC,
                0, new Dice());

        assertThat(rewards.get(1L).items()).isEqualTo(Map.of(WHEAT, 1));
        assertThat(rewards.get(2L).items()).isEmpty();
        assertThat(rewards.get(3L).items()).isEmpty();
        assertThat(nobody.values()).as("nobody is entitled by default").allMatch(reward -> reward.items().isEmpty());
    }

    @Test
    void experienceIsFullWithinFiveLevelsBelowAndTenLevelsAboveThePlayers() {
        assertThat(soloExperience(10, 5)).as("players exactly five levels above").isEqualTo(1000);
        assertThat(soloExperience(10, 4)).as("1000 × 4 / 10").isEqualTo(400);
        assertThat(soloExperience(10, 20)).as("monsters exactly ten levels above").isEqualTo(1000);
        assertThat(soloExperience(10, 21)).as("1000 × 20 / 21, rounded up").isEqualTo(953);
    }

    @Test
    void negativeWisdomDoesNotLowerTheExperience() {
        assertThat(FightRewards.distribute(List.of(winner(1, 10, -50, 100)), larva(10, 1000), Map.of(), CLASSIC, 0,
                new Dice()).get(1L).experience()).isEqualTo(1000);
        assertThat(FightRewards.distribute(List.of(winner(1, 10, 25, 100)), larva(10, 1000), Map.of(), new FightRates(2, 1, 1), 0,
                new Dice()).get(1L).experience()).as("wisdom then the rate of the server").isEqualTo(2500);
    }

    @Test
    void aRewardIsSplitWithTheMountAndTheGuildAndCanGrow() {
        FightRewards.Reward reward = new FightRewards.Reward(1000, 50, Map.of(WHEAT, 1, 287, 2));

        assertThat(reward.sharedWithMount(900))
                .isEqualTo(new FightRewards.Reward(900, 100, 0, 50, Map.of(WHEAT, 1, 287, 2)));
        assertThat(reward.sharedWithMount(900).sharedWithGuild(new GuildExperienceShare(800, 100)))
                .isEqualTo(new FightRewards.Reward(800, 100, 100, 50, Map.of(WHEAT, 1, 287, 2)));
        assertThat(reward.sharedWithMount(900).withoutExperience())
                .isEqualTo(new FightRewards.Reward(0, 100, 0, 50, Map.of(WHEAT, 1, 287, 2)));
        assertThat(reward.with(WHEAT).with(300).items()).isEqualTo(Map.of(WHEAT, 2, 287, 2, 300, 1));
        assertThat(reward.sortedItems()).containsExactly(Map.entry(287, 2), Map.entry(WHEAT, 1));
        assertThat(FightRewards.Reward.NONE).isEqualTo(new FightRewards.Reward(0, 0, 0, 0, Map.of()));
    }

    @Test
    void aLivingChestTakesItsShareOfTheLootButNoExperience() {
        MonsterLoot loot = new MonsterLoot(31, 100, 100, List.of(new MonsterLoot.Drop(WHEAT, 100, 400, 0)));
        List<Fighter> solo = List.of(winner(1, 10, 0, 100));
        List<LivingChest> chests = List.of(new LivingChest(-3, 1, 300));

        Map<Long, FightRewards.Reward> rewards = FightRewards.distribute(solo, chests, larva(10, 1000),
                Map.of(31, loot), CLASSIC, 0, (winner, drop) -> false, winner -> 0, new Dice().rolls(0).picks(100));

        assertThat(rewards.get(1L)).as("the experience of a lone winner, whatever the chest")
                .isEqualTo(new FightRewards.Reward(soloExperience(10, 10), 25, Map.of()));
        assertThat(rewards.get(-3L)).as("its prospection opens the threshold and wins the ticket")
                .isEqualTo(new FightRewards.Reward(0, 75, Map.of(WHEAT, 1)));
    }
}
