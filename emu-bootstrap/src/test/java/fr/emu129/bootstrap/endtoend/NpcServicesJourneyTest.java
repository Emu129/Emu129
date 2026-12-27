package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Petits services des PNJ : guides des labyrinthes, transformations, jeux de Grizmine, sort de Wob, et quêtes de Farle et
 * de Snori Nairb.
 */
class NpcServicesJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int LORKOS = 783;
    private static final int FWOUED = 784;
    private static final int JOSETTE = 797;
    private static final int WALAK = 748;
    private static final int OSHIMA = 753;
    private static final int GRIZMINE = 80;
    private static final int WOB = 146;
    private static final int FARLE = 53;
    private static final int SNORI = 1088;
    private static final int AMAYIRO = 180;
    private static final int OTO = 183;
    private static final int MORRIE = 1041;
    private static final int MINOTOROR_MAZE_KEY = 7924;
    private static final int PIG_MAZE_KEY = 7511;
    private static final int PIG_LAIR_KEY = 8320;
    private static final int CAWOTTE = 361;
    private static final int CAWOTTE_SPELL = 367;
    private static final String TREECHNID_LOOK = ";1001^";
    private static final String CHACHA_LOOK = ";1300^";
    private static final String WA_WABBIT_LOOK = ";1109^";

    @Test
    void lorkosAsksForTheRelicsAtTheHeartOfTheMaze() throws Exception {
        try (TestPlayer player = newPlayer("Thesee", IOP)) {
            assertThat(greet(player, 9538, LORKOS)).startsWith("DQ3204").doesNotContain("2844");
            player.command("ITEM " + MINOTOROR_MAZE_KEY + " 1");
            assertThat(greet(player, 9538, LORKOS)).contains("2844");
            passes(player, 3204, 2844, 9876);
            assertThat(carried(player, MINOTOROR_MAZE_KEY)).as("only shown").isEqualTo(1);

            greet(player, 9553, LORKOS);
            passes(player, 3207, 2836, 9876);
            assertThat(greet(player, 9557, LORKOS)).startsWith("DQ3208").doesNotContain("2837");
            player.command("ITEM 8305 1").command("ITEM 8306 1");
            assertThat(greet(player, 9557, LORKOS)).contains("2837");
            answer(player, 3208, 2837, 3209);
            passes(player, 3209, 2838, 9880);
            assertThat(carried(player, MINOTOROR_MAZE_KEY)).isZero();
            assertThat(carried(player, 8305) + carried(player, 8306)).isZero();
        }
    }

    @Test
    void fwouedTakesBothKeysAtTheDoorOfTheLair() throws Exception {
        try (TestPlayer player = newPlayer("Porchere", IOP)) {
            player.command("ITEM " + PIG_LAIR_KEY + " 1");
            assertThat(greet(player, 9397, FWOUED)).startsWith("DQ3216").doesNotContain("2847");
            assertThat(greet(player, 9395, FWOUED)).startsWith("DQ3223").doesNotContain("2856");
            player.command("ITEM " + PIG_MAZE_KEY + " 1");
            greet(player, 9397, FWOUED);
            passes(player, 3216, 2847, 9396);
            greet(player, 9371, FWOUED);
            passes(player, 3220, 2853, 9396);
            greet(player, 9396, FWOUED);
            answer(player, 3221, 2854, 3222);
            passes(player, 3222, 2855, 9397);
            greet(player, 9395, FWOUED);
            passes(player, 3223, 2856, 8541);
            assertThat(carried(player, PIG_MAZE_KEY) + carried(player, PIG_LAIR_KEY)).isZero();
        }
    }

    @Test
    void cursesGhostsAndPotionsChangeTheLookOfAPlayer() throws Exception {
        try (TestPlayer player = newPlayer("Maudite", IOP)) {
            greet(player, 8715, JOSETTE);
            assertThat(passes(player, 3279, 2946, 8716)).contains(TREECHNID_LOOK);
            greet(player, 8719, JOSETTE);
            assertThat(passes(player, 3280, 2933, 10154)).doesNotContain(TREECHNID_LOOK);

            greet(player, 9052, WALAK);
            answer(player, 6754, 6151, 6755);
            assertThat(passes(player, 6755, 6155, 8979)).contains(CHACHA_LOOK);
            greet(player, 9716, OSHIMA);
            assertThat(passes(player, 3118, 2741, 9052)).doesNotContain(CHACHA_LOOK);

            player.command("ITEM 8593 1");
            int potion = database("test.db").queryForObject("SELECT id FROM character_items WHERE character_id = ? "
                    + "AND template_id = 8593", Integer.class, Long.valueOf(player.id()));
            player.client().send("OM" + potion + "|20");
            assertThat(readUntilPrefix(player.client(), "GM|~")).contains(WA_WABBIT_LOOK);
            assertThat(carried(player, 8593)).isZero();
        }
    }

    @Test
    void grizmineLovesGamesOfChance() throws Exception {
        try (TestPlayer player = newPlayer("Flambeuse", IOP)) {
            player.command("KAMAS 1000");
            int purse = kamas(player);
            talk(player, GRIZMINE, 134);
            answer(player, 134, 121, 144);
            answer(player, 144, 122, 138);
            answer(player, 138, 136, 164);
            assertThat(kamas(player)).isEqualTo(purse - 100);

            talk(player, GRIZMINE, 134);
            answer(player, 134, 121, 144);
            answer(player, 144, 122, 138);
            dice.next(0);
            answer(player, 138, 133, 140);
            assertThat(kamas(player)).isEqualTo(purse);

            talk(player, GRIZMINE, 134);
            answer(player, 134, 116, 135);
            answer(player, 135, 118, 136);
            dice.next(0);
            answer(player, 136, 131, 163);
            assertThat(kamas(player)).isEqualTo(purse + 19_990);

            talk(player, GRIZMINE, 134);
            answer(player, 134, 1003, 1345);
            answer(player, 1345, 1004, 1346);
            answer(player, 1346, 1008, 1350);
            answer(player, 1350, 1014, 1351);
            dice.next(0);
            answer(player, 1351, 1018, 1354);
            answer(player, 1354, 1022, 1358);
            answer(player, 1358, 1027, 1357);
            assertThat(kamas(player)).isEqualTo(purse + 19_960);
        }
    }

    @Test
    void wobTradesHisSpellForCarrots() throws Exception {
        try (TestPlayer player = newPlayer("Marchande", IOP)) {
            player.command("ITEM " + CAWOTTE + " 100");
            assertThat(greet(player, 1779, WOB)).startsWith("DQ472").contains("398");
            answer(player, 472, 398, 473);
            assertThat(carried(player, CAWOTTE)).isZero();
            assertThat(database("test.db").queryForObject("SELECT COUNT(*) FROM character_spells WHERE character_id = ? "
                    + "AND spell_id = ?", Integer.class, Long.valueOf(player.id()), CAWOTTE_SPELL)).isEqualTo(1);
            assertThat(greet(player, 1779, WOB)).startsWith("DQ472").doesNotContain("398");
        }
    }

    @Test
    void farleTurnsACursedSwordIntoAScythe() throws Exception {
        try (TestPlayer player = newPlayer("Paysanne", IOP)) {
            talk(player, FARLE, 30);
            player.command("ITEM 8993 1");
            talk(player, FARLE, 4256);
            answer(player, 4256, 970, 4257);
            leave(player, 4257, 1695);
            talk(player, FARLE, 4258);
            player.command("ITEM 7183 1");
            talk(player, FARLE, 4260);
            assertFinished(player, 245);
            assertThat(carried(player, 8992)).isEqualTo(1);
            assertThat(carried(player, 8993) + carried(player, 7183)).isZero();
        }
    }

    @Test
    void snoriNairbEnrolsPlayersForBothCities() throws Exception {
        try (TestPlayer player = newPlayer("Enrolee", IOP)) {
            talk(player, SNORI, 6169);
            answer(player, 6169, 6016, 6659);
            answer(player, 6659, 6033, 6667);
            talk(player, AMAYIRO, 6178);
            answer(player, 6178, 6034, 6668);
            assertThat(alignment(player)).isEqualTo(1);
            talk(player, SNORI, 6170);
            assertFinished(player, 448);

            answerAfresh(player, SNORI, 6170, 6027, 6172);
            goTo(player, 936, 200);
            talk(player, OTO, 6174);
            answer(player, 6174, 5375, 6175);
            talk(player, MORRIE, 5519);
            talk(player, SNORI, 6169);
            assertFinished(player, 441);

            player.command("ALIGN 0");
            talk(player, SNORI, 6169);
            answer(player, 6169, 6016, 6659);
            answer(player, 6659, 6028, 6665);
            talk(player, OTO, 6177);
            answer(player, 6177, 6035, 6666);
            assertThat(alignment(player)).isEqualTo(2);
            talk(player, SNORI, 6171);
            assertFinished(player, 447);

            answerAfresh(player, SNORI, 6171, 6032, 6173);
            talk(player, AMAYIRO, 6178);
            answer(player, 6178, 5387, 6175);
            talk(player, MORRIE, 5517);
            talk(player, SNORI, 6169);
            assertFinished(player, 442);
        }
    }

    /** Aborde le PNJ puis lui répond. */
    private void answerAfresh(TestPlayer player, int npc, int question, int answer, int next) throws Exception {
        talk(player, npc, question);
        answer(player, question, answer, next);
    }

    /** Donne une réponse qui mène sur cette carte, et rend le joueur tel que les autres l'y voient. */
    private static String passes(TestPlayer player, int question, int answer, int map) throws Exception {
        player.client().send("DR" + question + '|' + answer);
        assertThat(readUntilPrefix(player.client(), "GDM|")).startsWith("GDM|" + map + '|');
        player.client().send("GI");
        List<String> arrival = player.readThrough("GDK");
        return arrival.stream().filter(message -> message.startsWith("GM"))
                .flatMap(message -> Arrays.stream(message.split("\\|")))
                .filter(actor -> actor.contains(';' + player.id() + ';')).findFirst().orElseThrow();
    }

    private int alignment(TestPlayer player) {
        return database("test.db").queryForObject("SELECT alignment FROM characters WHERE id = ?", Integer.class,
                Long.valueOf(player.id()));
    }

    private int kamas(TestPlayer player) {
        return database("test.db").queryForObject("SELECT kamas FROM characters WHERE id = ?", Integer.class,
                Long.valueOf(player.id()));
    }

    private int carried(TestPlayer player, int item) {
        return database("test.db").queryForObject("SELECT COALESCE(SUM(quantity), 0) FROM character_items "
                + "WHERE character_id = ? AND template_id = ?", Integer.class, Long.valueOf(player.id()), item);
    }
}
