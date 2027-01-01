package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Les attitudes s'apprennent en jeu, auprès des PNJ, avec des parchemins ou en portant certains objets. */
class EmotesJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int GRIZMINE = 80;
    private static final int SQUIRREL = 226;
    private static final int DON_ROUANN = 178;
    private static final int IGLOUTE = 798;
    private static final int IGLOUTE_LAST_ROOM = 10165;
    private static final int SQUIRREL_BOOK = 2173;
    private static final int NUT = 394;
    private static final int CLAIRVOYANCE = 2128;
    private static final int CRAB_CLAW = 379;
    private static final int COURAGE_RING = 1653;
    private static final int PATIENCE_RING = 1654;
    private static final int PANIC_SCROLL = 1635;

    @Test
    void grizmineOnlyLosesToAClairvoyantPlayer() throws Exception {
        try (TestPlayer player = newPlayer("Devin", IOP)) {
            player.command("KAMAS 1000");
            talk(player, SQUIRREL, 1380);
            reachLastRound(player);
            answer(player, 1358, 1025, 1355);

            player.command("ITEM " + SQUIRREL_BOOK + " 1");
            player.command("ITEM " + NUT + " 2");
            talk(player, SQUIRREL, 1380);
            answer(player, 1380, 1038, 1381);
            answer(player, 1381, 1039, 1384);
            assertThat(carried(player, CLAIRVOYANCE)).isEqualTo(1);
            assertThat(carried(player, NUT)).isEqualTo(1);

            reachLastRound(player);
            answer(player, 1358, 1026, 1362);
            assertThat(learnedAt(player, 1362, 1029, 1366)).containsSubsequence("eL1025|0", "eA11",
                    "eL3073|0", "eA12", "eL7169|0", "eA13");
            assertThat(play(player, 13)).startsWith("eUK");

            defeat(player, 31);
            assertThat(carried(player, CLAIRVOYANCE)).as("gone with the first fight").isZero();
        }
    }

    /** Deux manches gagnées : la première l'est toujours, les dés font le reste. */
    private void reachLastRound(TestPlayer player) throws Exception {
        talk(player, GRIZMINE, 134);
        answer(player, 134, 1003, 1345);
        answer(player, 1345, 1004, 1346);
        answer(player, 1346, 1006, 1348);
        answer(player, 1348, 1010, 1351);
        dice.next(0);
        answer(player, 1351, 1016, 1352);
        answer(player, 1352, 1019, 1358);
    }

    @Test
    void donRouannTeachesTheKissToPatientLovers() throws Exception {
        try (TestPlayer player = newPlayer("Romeo", IOP)) {
            assertThat(play(player, 10)).as("not known yet").isEqualTo("eUE");
            talk(player, DON_ROUANN, 681);
            answer(player, 681, 618, 682);
            answer(player, 682, 619, 683);
            answer(player, 683, 620, 684);
            player.command("ITEM " + CRAB_CLAW + " 1");
            talk(player, DON_ROUANN, 684);
            answer(player, 684, 621, 685);
            assertThat(carried(player, CRAB_CLAW)).isZero();
            assertThat(carried(player, COURAGE_RING)).isEqualTo(1);

            answer(player, 685, 622, 686);
            answer(player, 686, 624, 688);
            answer(player, 688, 643, 691);
            answer(player, 691, 646, 692);
            answer(player, 692, 637, 686);
            answer(player, 686, 628, 687);
            answer(player, 687, 634, 689);
            answer(player, 689, 648, 694);
            assertThat(carried(player, COURAGE_RING)).isZero();
            assertThat(carried(player, PATIENCE_RING)).isEqualTo(1);

            // Entre minuit et une heure, il livre son secret ; le reste du temps, il demande de la patience.
            assertThat(greet(player, 37, DON_ROUANN).split("[;|]")[0]).isIn("DQ695", "DQ696");
        }
    }

    @Test
    void captainIglouteTeachesToLieDownThenLetsThePlayerLeave() throws Exception {
        try (TestPlayer player = newPlayer("Naufrage", IOP)) {
            talkOn(player, IGLOUTE_LAST_ROOM, IGLOUTE, 3290);
            assertThat(learnedAt(player, 3290, 2945, 3291)).containsSubsequence("eL262145|0", "eA19");
            player.client().send("DR3291|2934");
            assertThat(readUntilPrefix(player.client(), "GDM")).startsWith("GDM|10155|");
        }
    }

    private static long itemOf(TestPlayer player, int templateId) {
        return database("test.db").queryForObject("SELECT id FROM character_items WHERE character_id = ? "
                + "AND template_id = ?", Long.class, Long.valueOf(player.id()), templateId);
    }

    @Test
    void aScrollTeachesOnceAndGearLendsItsEmote() throws Exception {
        try (TestPlayer player = newPlayer("Flutiste", IOP)) {
            player.command("ITEM " + PANIC_SCROLL + " 2");
            long scroll = itemOf(player, PANIC_SCROLL);
            player.client().send("OU" + scroll);
            assertThat(player.readThrough("eA")).contains("eL129|0", "eA8");
            player.client().send("OU" + scroll, "BD");
            assertThat(player.readThrough("BD")).noneMatch(message -> message.startsWith("eA"));
            assertThat(carried(player, PANIC_SCROLL)).as("the second one is of no use").isEqualTo(1);

            player.level(100);
            player.command("ITEM 10054 1");
            assertThat(play(player, 23)).isEqualTo("eUE");
            long ring = itemOf(player, 10054);
            player.client().send("OM" + ring + "|2");
            assertThat(readUntilPrefix(player.client(), "OM")).isEqualTo("OM" + ring + "|2");
            assertThat(play(player, 23)).startsWith("eUK");
            assertThat(play(player, 22)).as("aura of level 100").startsWith("eUK");
        }
    }

    private static List<String> learnedAt(TestPlayer player, int question, int answer, int next) throws Exception {
        player.client().send("DR" + question + '|' + answer);
        List<String> received = player.readThrough("DQ");
        assertThat(received.getLast()).startsWith("DQ" + next);
        return received;
    }

    private static String play(TestPlayer player, int emote) throws Exception {
        player.client().send("DV");
        player.client().send("eU" + emote);
        return readUntilPrefix(player.client(), "eU");
    }
}
