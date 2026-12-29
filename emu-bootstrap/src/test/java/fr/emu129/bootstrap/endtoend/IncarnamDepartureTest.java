package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** EMU129-273, EMU129-348 : au bout d'Incarnam, en (7,4), Avaulé Ganymede envoie le joueur à la statue de sa classe. */
class IncarnamDepartureTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int LAKESIDE = 10317;
    private static final int WAY_TO_THE_EDGE = 318;
    private static final int EDGE_OF_INCARNAM = 10318;
    private static final int GANYMEDE = 888;
    private static final int READY_FOR_ADVENTURE = 3840;
    private static final int GO_TO_ASTRUB = 3373;
    private static final int STAY = 3380;

    @ParameterizedTest
    @CsvSource({"Partantiop, 8, 7427", "Partantcra, 9, 7378", "Partantpanda, 12, 8035"})
    void ganymedeSendsThePlayerToTheStatueOfItsClass(String name, int breed, int statueMap) throws Exception {
        try (TestPlayer player = newPlayer(name, breed)) {
            int before = neighbourOf(layoutOf(LAKESIDE), WAY_TO_THE_EDGE);
            goTo(player, LAKESIDE, before);
            assertThat(walk(player, before, WAY_TO_THE_EDGE)).isTrue();
            player.client().send("GKK0");
            assertThat(readUntilPrefix(player.client(), "GDM|")).startsWith("GDM|" + EDGE_OF_INCARNAM + '|');
            player.client().send("GI");
            List<String> arrival = player.readThrough("GDK");

            player.client().send("DC" + actorOf(GANYMEDE, arrival));
            assertThat(readUntilPrefix(player.client(), "DQ")).startsWith("DQ" + READY_FOR_ADVENTURE)
                    .contains(String.valueOf(GO_TO_ASTRUB), String.valueOf(STAY));
            player.client().send("DR" + READY_FOR_ADVENTURE + '|' + GO_TO_ASTRUB);
            assertThat(readUntilPrefix(player.client(), "GDM|")).startsWith("GDM|" + statueMap + '|');
        }
    }

    @Test
    void ganymedeLetsThePlayerStay() throws Exception {
        try (TestPlayer player = newPlayer("Restante", IOP)) {
            talk(player, GANYMEDE, READY_FOR_ADVENTURE);
            leave(player, READY_FOR_ADVENTURE, STAY);
        }
    }
}
