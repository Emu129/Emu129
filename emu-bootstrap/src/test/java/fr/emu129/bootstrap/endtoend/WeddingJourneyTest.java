package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Deux faux clients achètent leurs alliances, se marient à l'église d'Amakna, se rejoignent puis divorcent. */
class WeddingJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int LEFT_RING_SLOT = 2;
    private static final int JEWELLER = 52;
    private static final int GOLD = 313;
    private static final int WEDDING_RING = 1501;
    private static final int PRIEST = 163;
    private static final int CHURCH = 2019;
    private static final int GROOM_CELL = 282;
    private static final int BRIDE_CELL = 297;
    /** Le village d'Amakna, à quelques cartes de l'église. */
    private static final int NEARBY_MAP = 7411;

    @Test
    void aCoupleMarriesJoinsEachOtherAndDivorces() throws Exception {
        try (TestPlayer groom = newPlayer("Epoux", IOP); TestPlayer bride = newPlayer("Epousee", IOP)) {
            groom.command("ITEM " + GOLD + " 25").command("KAMAS 60000");
            talk(groom, JEWELLER, 35);
            answer(groom, 35, 561, 659);
            leave(groom, 659, 562);
            long ring = database("test.db").queryForObject("SELECT id FROM character_items WHERE character_id = ? "
                    + "AND template_id = ?", Long.class, Long.valueOf(groom.id()), WEDDING_RING);
            groom.client().send("OM" + ring + '|' + LEFT_RING_SLOT);
            assertThat(readUntilPrefix(groom.client(), "OM")).isEqualTo("OM" + ring + '|' + LEFT_RING_SLOT);
            bride.wear(WEDDING_RING, LEFT_RING_SLOT);

            String priest = actorOf(PRIEST, goTo(groom, CHURCH, GROOM_CELL));
            goTo(bride, CHURCH, BRIDE_CELL);
            String couple = groom.id() + "," + bride.id() + "," + priest;
            String reversed = bride.id() + "," + groom.id() + "," + priest;
            openPriest(groom, priest, "560;559;518;2582");
            leave(groom, 613, 518);
            assertThat(readUntilPrefix(bride.client(), "GA;617")).isEqualTo("GA;617;" + groom.id() + ';' + couple);
            groom.client().send("GA618" + groom.id());
            assertThat(readUntilPrefix(bride.client(), "GA;617")).isEqualTo("GA;617;" + bride.id() + ';' + reversed);
            bride.client().send("GA618" + bride.id());
            assertThat(readUntilPrefix(groom.client(), "GA;618")).isEqualTo("GA;618;" + groom.id() + ';' + couple);

            goTo(bride, NEARBY_MAP, TestPlayer.PLAYER_CELL);
            groom.client().send("FL");
            assertThat(readUntilPrefix(groom.client(), "FS")).startsWith("FS" + bride.name() + '|')
                    .endsWith("|" + NEARBY_MAP + "|42|0|0|" + bride.id());

            openPriest(groom, priest, "560;559;2582");
            answer(groom, 613, 2582, 2951);
            leave(groom, 2951, 2591);
            assertThat(readUntilPrefix(bride.client(), "Im047")).isEqualTo("Im047;" + groom.name());
            groom.client().send("FL", "BD");
            assertThat(groom.readThrough("BD")).noneMatch(message -> message.startsWith("FS"));
        }
    }

    private static void openPriest(TestPlayer player, String actor, String answers) throws Exception {
        player.client().send("DC" + actor);
        assertThat(readUntilPrefix(player.client(), "DQ")).isEqualTo("DQ613|" + answers);
    }
}
