package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Ajouts du Retro (EMU129-290) : les archimonstres évadés d'Otomaï et la loterie du donjon des Forgerons. */
class EscapeesAndForgeChestsTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int OTOMAI = 914;
    private static final int OTOMAI_MAP = 11242;
    private static final int USUAL_WELCOME = 4058;
    private static final int THEY_ESCAPED = 10040;
    private static final int WELL_DONE = 10041;
    private static final int TREASURE_CHEST = 252;
    private static final int TREASURE_ROOM = 2163;
    private static final int LOTTERY_ROOM = 2103;
    private static final int OUTSIDE = 1113;
    private static final int TAILOR_MANUAL = 966;

    @ParameterizedTest
    @CsvSource({"3040, 13669, 10313, 4800", "3041, 13668, 20313, 8000", "3042, 13667, 20314, 5800",
        "3043, 13666, 20315, 5800", "3044, 13665, 20316, 8800", "3045, 13664, 20317, 7500",
        "3046, 13663, 20318, 8000", "3047, 13662, 20319, 11000"})
    void escapeeFollowsItsWinnerToOtomai(int escapee, int captive, int delivery, int reward) throws Exception {
        try (TestPlayer player = newPlayer("Traqueur" + (char) ('a' + escapee - 3040), IOP)) {
            player.level(200).command("LIFE MAX");
            int hideout = world.queryForObject("SELECT g.map_id FROM fixed_monster_groups g "
                    + "JOIN fixed_monster_group_members m ON m.group_id = g.id WHERE m.monster_id = ?", Integer.class,
                    escapee);
            assertThat(groupsIn(goTo(player, hideout, TestPlayer.PLAYER_CELL))).as("escapee on map " + hideout)
                    .anyMatch(group -> group[4].equals(String.valueOf(escapee)));
            defeat(player, escapee);
            assertThat(carried(player, captive)).isEqualTo(1);

            int sprite = world.queryForObject("SELECT gfx_id FROM monsters WHERE id = ?", Integer.class, escapee);
            assertThat(goTo(player, OTOMAI_MAP, TestPlayer.PLAYER_CELL)).as("captive behind the player")
                    .anyMatch(message -> message.startsWith("GM") && message.contains("^100," + sprite + "^100;"));
            assertThat(greet(player, OTOMAI_MAP, OTOMAI)).isEqualTo("DQ" + THEY_ESCAPED + '|' + delivery);
            int before = kamas(player);
            answer(player, THEY_ESCAPED, delivery, WELL_DONE);
            assertThat(carried(player, captive)).isZero();
            assertThat(kamas(player)).isEqualTo(before + reward);
            talkOn(player, OTOMAI_MAP, OTOMAI, USUAL_WELCOME);
        }
    }

    @Test
    void treasureChestOpensTheLotteryRoom() throws Exception {
        try (TestPlayer player = newPlayer("Forgeron", IOP)) {
            player.level(200).command("LIFE MAX");
            List<String[]> guards = groupsIn(goTo(player, TREASURE_ROOM, 366));
            assertThat(guards).singleElement().satisfies(group -> assertThat(group[4]).startsWith("" + TREASURE_CHEST));
            attack(player, TREASURE_ROOM, Integer.parseInt(guards.getFirst()[0].substring(1)));
            assertThat(whereIs(player)).isEqualTo(LOTTERY_ROOM);
            assertThat(carried(player, TAILOR_MANUAL)).as("the treasure chest gives nothing any more").isZero();
        }
    }

    @ParameterizedTest
    @CsvSource({"1278, 7674, 7695, 441", "1279, 7675, 7697, 443", "1280, 7676, 7699, 444", "1281, 7677, 7701, 442"})
    void openedChestGivesItsLotAndEndsTheDungeon(int chest, int question, int open, int ore) throws Exception {
        try (TestPlayer player = newPlayer("Superstitieu" + (char) ('a' + chest - 1278), IOP)) {
            talkOn(player, LOTTERY_ROOM, chest, question);
            leave(player, question, open);
            assertThat(carried(player, TAILOR_MANUAL)).isEqualTo(1);
            assertThat(carried(player, ore)).isEqualTo(5);
            List<Integer> lots = world.queryForList("SELECT item_template_id FROM dialog_answer_lots WHERE answer_id = ?",
                    Integer.class, open);
            assertThat(lots).hasSize(7).filteredOn(lot -> carried(player, lot) == 1).as("one lot").hasSize(1);
            assertThat(whereIs(player)).isEqualTo(OUTSIDE);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1278, 1279, 1280, 1281})
    void superstitiousPlayerLeavesEmptyHanded(int chest) throws Exception {
        try (TestPlayer player = newPlayer("Prudent" + (char) ('a' + chest - 1278), IOP)) {
            int question = 7674 + chest - 1278;
            talkOn(player, LOTTERY_ROOM, chest, question);
            leave(player, question, 7696 + 2 * (chest - 1278));
            assertThat(carried(player, TAILOR_MANUAL)).isZero();
            assertThat(whereIs(player)).isEqualTo(OUTSIDE);
        }
    }

    private int whereIs(TestPlayer player) {
        return database("test.db").queryForObject("SELECT map_id FROM characters WHERE id = ?", Integer.class,
                Long.valueOf(player.id()));
    }
}
