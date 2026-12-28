package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Nowel (EMU129-316) : la traversée d'Hector, une mission de Félix menée au bout, et les échanges de Zezette. */
class ChristmasJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int VILLAGE = 6;
    private static final int HARBOUR = 9468;
    private static final int ISLAND = 9979;
    private static final int HECTOR = 795;
    private static final int FELIX = 1232;
    private static final int ZEZETTE = 1233;
    private static final int ORDER = 10915;
    private static final int LARGE_CRATE = 10919;
    private static final int BEST_GIFT = 10914;
    private static final int HAT = 8334;
    private static final int CAPE = 8333;
    private static final int HAT_SLOT = 6;
    private static final int CAPE_SLOT = 7;
    private static final int BISCUITS = 10920;

    @Test
    void felixTradesTheCrateOfAThiefForAGift() throws Exception {
        try (TestPlayer player = newPlayer("Lutin", IOP)) {
            player.level(200).command("LIFE MAX").wear(HAT, HAT_SLOT).wear(CAPE, CAPE_SLOT);
            try {
                player.command("EVENT NOWEL ON");
                talkOn(player, VILLAGE, FELIX, 7603);
                answer(player, 7603, 7604, 7604);
                answer(player, 7604, 7605, 7605);
                answer(player, 7605, 7606, 7606);
                player.client().send("DV");
                assertThat(carried(player, ORDER)).isOne();
                int quest = database("test.db").queryForObject("SELECT quest_id FROM character_quests "
                        + "WHERE character_id = ? AND finished = FALSE", Integer.class, player.id());
                int thief = world.queryForObject("SELECT o.monster_id FROM quest_objectives o JOIN quest_steps s "
                        + "ON s.id = o.step_id WHERE s.quest_id = ? AND o.monster_id IS NOT NULL", Integer.class, quest);

                assertThat(greet(player, VILLAGE, FELIX)).as("no crate, and too soon for another order")
                        .startsWith("DQ7607").contains("7611").doesNotContain("7610").doesNotContain("|7607");
                goTo(player, START_MAP, TestPlayer.PLAYER_CELL);
                player.meet(List.of(TestPlayer.PLAYER_CELL), thief);
                win(player);
                assertThat(carried(player, LARGE_CRATE)).isOne();
                assertThat(greet(player, VILLAGE, FELIX)).startsWith("DQ7607").contains("7610");
                answer(player, 7607, 7610, 7610);
                player.client().send("DV");

                assertFinished(player, quest);
                assertThat(carried(player, LARGE_CRATE)).isZero();
                assertThat(carried(player, ORDER)).isZero();
                assertThat(carried(player, BISCUITS)).isOne();
                assertThat(carried(player, BEST_GIFT)).isOne();
                talkOn(player, VILLAGE, FELIX, 7612);
                player.client().send("DV");
                talkOn(player, VILLAGE, ZEZETTE, 7611);
            } finally {
                player.command("EVENT NOWEL OFF");
            }
        }
    }

    @Test
    void hectorOnlyCrossesWhileTheSeasonLastsAndAlwaysBringsBack() throws Exception {
        try (TestPlayer player = newPlayer("Marin", IOP)) {
            assertThat(goTo(player, HARBOUR, TestPlayer.PLAYER_CELL)).as("out of season")
                    .noneMatch(message -> message.startsWith("GM") && message.contains(";" + HECTOR + ";-4"));
            try {
                player.command("EVENT CHRISTMAS ON");
                talkOn(player, HARBOUR, HECTOR, 3254);
                answer(player, 3254, 2896, 3257);
                answer(player, 3257, 2897, 3258);
                answer(player, 3258, 2898, 3259);
                player.client().send("DR3259|2900");
                readUntilPrefix(player.client(), "GDM|" + ISLAND + '|');
            } finally {
                player.command("EVENT CHRISTMAS OFF");
            }
            talkOn(player, ISLAND, HECTOR, 3255);
            answer(player, 3255, 2902, 3261);
            player.client().send("DR3261|2903");
            readUntilPrefix(player.client(), "GDM|" + HARBOUR + '|');
        }
    }
}
