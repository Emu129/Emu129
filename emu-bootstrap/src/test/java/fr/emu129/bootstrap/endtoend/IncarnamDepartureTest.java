package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** EMU129-273 : au bout d'Incarnam, en (7,4), Avaulé Ganymede envoie le joueur à Astrub. */
class IncarnamDepartureTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int LAKESIDE = 10317;
    private static final int WAY_TO_THE_EDGE = 318;
    private static final int EDGE_OF_INCARNAM = 10318;
    private static final int GANYMEDE = 888;
    private static final int READY_FOR_ADVENTURE = 3840;
    private static final int GO_TO_ASTRUB = 3373;
    private static final int STAY = 3380;

    @Test
    void ganymedeSendsThePlayerToAstrub() throws Exception {
        try (TestPlayer player = newPlayer("Partante", IOP)) {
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
            assertThat(readUntilPrefix(player.client(), "GDM|")).startsWith("GDM|" + START_MAP + '|');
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
