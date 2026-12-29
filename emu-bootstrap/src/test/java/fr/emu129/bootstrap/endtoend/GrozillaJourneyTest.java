package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/** Grozilla et Grasmera (EMU129-317) : les Krokilles paraissent avec l'événement, et Syn Jorge reprend ce qu'on leur prend. */
class GrozillaJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int KROKILLE = 2795;
    private static final int GROZILLA = 2800;
    private static final int GRASMERA = 2801;
    private static final int VILLAGE = 7858;
    private static final int SYN_JORGE = 1234;
    private static final int SHELL = 10900;
    private static final int FANG = 10901;
    private static final int AMULET = 10904;
    private static final int SHIELD = 10906;

    @Test
    void theEggsAreLaidOnThePeninsulaWhileTheEventLasts() throws Exception {
        try (TestPlayer player = newPlayer("Omelette", IOP)) {
            try {
                String state = String.join("\n", player.replyTo("EVENT GROZILLA ON"));
                Matcher places = Pattern.compile("œufs sur les cartes \\[(\\d+)").matcher(state);
                assertThat(places.find()).as(state).isTrue();
                int nest = Integer.parseInt(places.group(1));
                assertThat(speciesOn(player, nest)).contains(KROKILLE);
                player.command("EVENT GROZILLA OFF");
                assertThat(speciesOn(player, nest)).isNotEmpty().doesNotContain(KROKILLE);
            } finally {
                player.command("EVENT GROZILLA OFF");
            }
        }
    }

    @Test
    void synJorgeTradesTheShellAndTheFang() throws Exception {
        try (TestPlayer player = newPlayer("Dragonnier", IOP)) {
            player.level(200).command("LIFE MAX");
            assertThat(greet(player, VILLAGE, SYN_JORGE)).startsWith("DQ7614").contains("7621")
                    .doesNotContain("7625").doesNotContain("7627");
            answer(player, 7614, 7621, 7615);
            answer(player, 7615, 7622, 7616);
            answer(player, 7616, 7623, 7617);
            answer(player, 7617, 7624, 7618);
            player.client().send("DV");

            beat(player, KROKILLE);
            assertThat(carried(player, SHELL)).isOne();
            beat(player, GROZILLA, GRASMERA);
            assertThat(carried(player, FANG)).isOne();

            assertThat(greet(player, VILLAGE, SYN_JORGE)).startsWith("DQ7614").contains("7625").contains("7627");
            answer(player, 7614, 7625, 7619);
            leave(player, 7619, 7626);
            assertThat(carried(player, SHELL)).isZero();
            assertThat(carried(player, AMULET)).isOne();
            talkOn(player, VILLAGE, SYN_JORGE, 7614);
            answer(player, 7614, 7627, 7620);
            leave(player, 7620, 7628);
            assertThat(carried(player, FANG)).isZero();
            assertThat(carried(player, SHIELD)).isOne();
        }
    }

    private static void beat(TestPlayer player, int... monsters) throws Exception {
        goTo(player, START_MAP, TestPlayer.PLAYER_CELL);
        player.meet(List.of(TestPlayer.PLAYER_CELL), monsters);
        win(player);
    }

    private static List<Integer> speciesOn(TestPlayer player, int map) throws Exception {
        return groupsIn(goTo(player, map, TestPlayer.PLAYER_CELL)).stream()
                .flatMap(group -> Stream.of(group[4].split(","))).map(Integer::valueOf).distinct().toList();
    }
}
