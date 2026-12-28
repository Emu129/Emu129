package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Les avis de recherche de la milice d'Astrub, de l'affiche à la récompense. */
class WantedQuestsTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int MILITIA = 7460;
    private static final int PRISON = 7601;
    private static final int GUARD = 606;
    private static final int WELCOME = 2450;
    private static final int WELL_DONE = 2906;

    @ParameterizedTest
    @CsvSource({"29, 459, 2108", "30, 460, 2109", "31, 461, 2110", "32, 481, 2111", "33, 464, 2112", "34, 463, 2113",
        "35, 462, 2114", "115, 550, 2550", "116, 552, 2551", "117, 554, 2552", "118, 555, 2553", "119, 446, 2554",
        "1186, 3018, 10265"})
    void outlawIsFoundDefeatedAndDelivered(int quest, int outlaw, int delivery) throws Exception {
        try (TestPlayer player = newPlayer("Chasseur" + letters(quest), IOP)) {
            player.level(200).command("LIFE MAX");
            int poster = world.queryForObject("SELECT m.cell_id FROM map_documents m JOIN documents d "
                    + "ON d.id = m.document_id WHERE m.map_id = ? AND d.quest_id = ?", Integer.class, MILITIA, quest);
            goTo(player, MILITIA, poster);
            player.client().send("GA034" + quest);

            int hideout = world.queryForObject("SELECT g.map_id FROM fixed_monster_groups g "
                    + "JOIN fixed_monster_group_members m ON m.group_id = g.id WHERE m.monster_id = ?", Integer.class, outlaw);
            assertThat(goTo(player, hideout, TestPlayer.PLAYER_CELL)).as("outlaw on map " + hideout)
                    .anyMatch(message -> message.startsWith("GM") && message.contains(";" + outlaw)
                            && message.contains(";-3;"));
            defeat(player, outlaw);

            int sprite = world.queryForObject("SELECT gfx_id FROM monsters WHERE id = ?", Integer.class, outlaw);
            String follower = "^100," + sprite + "^100;";
            assertThat(goTo(player, PRISON, TestPlayer.PLAYER_CELL)).as("prisoner behind the player")
                    .anyMatch(message -> message.startsWith("GM") && message.contains(follower));
            assertThat(greet(player, PRISON, GUARD)).isEqualTo("DQ" + WELCOME + '|' + delivery);
            answer(player, WELCOME, delivery, WELL_DONE);
            assertFinished(player, quest);
            assertThat(goTo(player, PRISON, TestPlayer.PLAYER_CELL)).as("prisoner left in prison")
                    .noneMatch(message -> message.contains(follower));
        }
    }

    @Test
    void guardOnlyTakesCapturedOutlaws() throws Exception {
        try (TestPlayer player = newPlayer("Badaud", IOP)) {
            List<String> asked = List.of(greet(player, PRISON, GUARD).split("\\|"));
            assertThat(asked).first().isEqualTo("DQ" + WELCOME);
            assertThat(asked).hasSizeLessThan(2);
        }
    }

    private static String letters(int number) {
        return "" + (char) ('a' + number / 676) + (char) ('a' + number / 26 % 26) + (char) ('a' + number % 26);
    }
}
