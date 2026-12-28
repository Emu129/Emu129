package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Jeux de la foire du Trool : le client joue le scénario, le serveur encaisse la partie et remet le lot. */
class TroolFairJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int PAT_POTT = 407;
    private static final int BELGUEL = 399;
    private static final int KA_TUOR = 410;
    private static final int FEY_GNAN = 406;
    private static final int RUDLA = 408;
    private static final int HINSS = 398;
    private static final int TOKEN = 1749;
    private static final int CONSOLATION_CANDY = 2332;
    private static final int TOFU_PLUSH = 6618;
    private static final int FIRST_JACKPOT = 13_450;

    @Test
    void stallKeepersPayTokensForGoodGames() throws Exception {
        try (TestPlayer player = newPlayer("Foraine", IOP)) {
            player.command("KAMAS 1000");
            int purse = kamas(player);

            talk(player, PAT_POTT, 1677);
            plays(player, 1677, 1297, 6864, "TC21|");
            returnsTo(player, "TV3|169|1", 3297);
            assertThat(carried(player, TOKEN)).isEqualTo(20);
            assertThat(kamas(player)).isEqualTo(purse - 20);

            talk(player, KA_TUOR, 1672);
            plays(player, 1672, 1290, 6876, "TC24|");
            returnsTo(player, "TV1|284|1", 3334);
            assertThat(carried(player, CONSOLATION_CANDY)).isEqualTo(1);

            talk(player, BELGUEL, 1667);
            plays(player, 1667, 1286, 6866, "TC28|");
            returnsTo(player, "TV4|422|1", 3452);
            assertThat(carried(player, TOKEN)).as("lost").isEqualTo(20);

            talk(player, FEY_GNAN, 1681);
            player.client().send("DR1681|1299");
            assertThat(readUntilPrefix(player.client(), "TC")).startsWith("TC25|");
            player.client().send("TV1|364|1");
            player.client().send("TV1|364|1");
            player.client().send("DV");
            player.readThrough("DV");
            assertThat(carried(player, TOKEN)).as("paid only once").isEqualTo(60);
        }
    }

    @Test
    void tokensBuyToysFromHinss() throws Exception {
        try (TestPlayer player = newPlayer("Peluche", IOP)) {
            talk(player, HINSS, 1648);
            answer(player, 1648, 1306, 1690);
            answer(player, 1690, 1307, 1691);
            answer(player, 1691, 1314, 1696);
            assertThat(carried(player, TOFU_PLUSH)).isZero();

            player.command("ITEM " + TOKEN + " 60");
            talk(player, HINSS, 1648);
            answer(player, 1648, 1306, 1690);
            answer(player, 1690, 1307, 1691);
            leave(player, 1691, 1314);
            assertThat(carried(player, TOFU_PLUSH)).isEqualTo(1);
            assertThat(carried(player, TOKEN)).isEqualTo(10);
        }
    }

    @Test
    void theWheelFillsItsJackpotUntilSomeoneWins() throws Exception {
        try (TestPlayer player = newPlayer("Chanceuse", IOP)) {
            player.command("KAMAS 1000");
            int purse = kamas(player);
            assertThat(greet(player, 3336, RUDLA)).startsWith("DQ1646;" + FIRST_JACKPOT + '|');
            player.client().send("DR1646|1273");
            assertThat(readUntilPrefix(player.client(), "TC")).startsWith("TC30|");
            player.client().send("TV0|213|7");

            assertThat(greet(player, 3336, RUDLA)).startsWith("DQ1646;" + (FIRST_JACKPOT + 50) + '|');
            dice.next(0);
            player.client().send("DR1646|1273");
            assertThat(readUntilPrefix(player.client(), "TC")).startsWith("TC31|");
            player.client().send("TV1|213|7");

            assertThat(greet(player, 3336, RUDLA)).startsWith("DQ1646;" + FIRST_JACKPOT + '|');
            assertThat(kamas(player)).isEqualTo(purse - 200 + FIRST_JACKPOT + 50);
        }
    }

    /** Commence la partie : le client charge l'arène, puis reçoit le scénario à jouer. */
    private static void plays(TestPlayer player, int question, int answer, int arena, String scenario) throws Exception {
        player.client().send("DR" + question + '|' + answer);
        assertThat(readUntilPrefix(player.client(), "GDM|")).startsWith("GDM|" + arena + '|');
        player.client().send("GI");
        List<String> arrival = player.readThrough("GDK");
        assertThat(arrival).noneMatch(message -> message.startsWith("TC"));
        assertThat(readUntilPrefix(player.client(), "TC")).startsWith(scenario);
    }

    private static void returnsTo(TestPlayer player, String outcome, int map) throws Exception {
        player.client().send(outcome);
        assertThat(readUntilPrefix(player.client(), "GDM|")).startsWith("GDM|" + map + '|');
        player.client().send("GI");
        player.readThrough("GDK");
    }
}
