package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** La Source de Retro 1.50 : le rêve du Père Stocar, le bateau de Kebenil et les dons de la statue. */
class SourceQuestsTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int DREAM_QUEST = 1187;
    private static final int BOAT_QUEST = 1188;
    private static final int STOCAR = 1551;
    private static final int YOHAV = 1552;
    private static final int EMMA = 1553;
    private static final int MITOV = 1554;
    private static final int BOUFTOU = 1555;
    private static final int DARDONDAKAL = 1556;
    private static final int KEBENIL = 1557;
    private static final int CHAFERFU = 175;
    private static final int DREAM = 15224;
    private static final int END_OF_DREAM = 15240;
    private static final int PIER = 1911;
    private static final int SHORE = 12335;
    private static final int FRESCO_MAP = 12334;
    private static final int STATUE_MAP = 12332;
    private static final int LAST_SKELETON_ROOM_EXIT = 2109;
    private static final int SKIPPING_ROPE = 6626;
    private static final int OLIVE_OIL = 7904;
    private static final int HYRKUL_SWORD = 13637;
    private static final int DIVING_HAT = 20278;

    @Test
    void theStoryOfStocarEndsInADream() throws Exception {
        try (TestPlayer player = newPlayer("Reveuse", IOP)) {
            talk(player, STOCAR, 10050);
            answer(player, 10050, 10324, 10092);
            player.level(120);
            talk(player, STOCAR, 10050);
            answer(player, 10050, 10324, 10051);
            answer(player, 10051, 10325, 10052);
            answer(player, 10052, 10326, 10053);
            leave(player, 10053, 10327);

            calmTheSheep(player);
            findTheRope(player);
            calmTheUndead(player);

            talk(player, STOCAR, 10054);
            answer(player, 10054, 10328, 10055);
            leave(player, 10055, 10329);
            player.command("ITEM " + OLIVE_OIL + " 2");
            talk(player, STOCAR, 10056);
            answer(player, 10056, 10330, 10057);
            assertThat(carried(player, OLIVE_OIL)).isZero();
            answer(player, 10057, 10332, 10058);
            answer(player, 10058, 10333, 10059);
            answer(player, 10059, 10334, 10060);
            answer(player, 10060, 10335, 10061);
            answer(player, 10061, 10336, 10062);
            leave(player, 10062, 10337);
            assertThat(mapOf(player)).isEqualTo(DREAM);
            goTo(player, DREAM, 357);
            assertThat(carried(player, HYRKUL_SWORD)).isEqualTo(1);

            becomeHyrkul(player);
            int cell = Integer.parseInt(groupsIn(goTo(player, DREAM, 357)).getFirst()[0].replace("+", ""));
            attack(player, DREAM, cell);
            assertThat(mapOf(player)).as("the winner goes on").isEqualTo(END_OF_DREAM);
            talkOn(player, END_OF_DREAM, DARDONDAKAL, 10062);
            leave(player, 10062, 10366);

            talk(player, STOCAR, 10063);
            answer(player, 10063, 10338, 10064);
            answer(player, 10064, 10339, 10065);
            leave(player, 10065, 10340);
            assertFinished(player, DREAM_QUEST);
            talk(player, STOCAR, 10048);
        }
    }

    private void calmTheSheep(TestPlayer player) throws Exception {
        talk(player, YOHAV, 10093);
        answer(player, 10093, 10341, 10068);
        leave(player, 10068, 10342);
        talk(player, BOUFTOU, 10069);
        answer(player, 10069, 10343, 10070);
        answer(player, 10070, 10344, 10071);
        leave(player, 10071, 10345);
        talk(player, YOHAV, 10072);
        answer(player, 10072, 10346, 10073);
        answer(player, 10073, 10347, 10074);
        answer(player, 10074, 10348, 10075);
        leave(player, 10075, 10349);
    }

    private void findTheRope(TestPlayer player) throws Exception {
        talk(player, EMMA, 10076);
        answer(player, 10076, 10350, 10077);
        answer(player, 10077, 10351, 10078);
        answer(player, 10078, 10352, 10079);
        leave(player, 10079, 10353);
        player.command("ITEM " + SKIPPING_ROPE);
        talk(player, EMMA, 10080);
        answer(player, 10080, 10354, 10081);
        assertThat(carried(player, SKIPPING_ROPE)).isZero();
        answer(player, 10081, 10356, 10082);
        answer(player, 10082, 10357, 10083);
        leave(player, 10083, 10358);
    }

    private void calmTheUndead(TestPlayer player) throws Exception {
        talk(player, MITOV, 10084);
        answer(player, 10084, 10359, 10086);
        answer(player, 10086, 10360, 10087);
        leave(player, 10087, 10361);
        talk(player, CHAFERFU, 10094);
        answer(player, 10094, 10367, 10095);
        answer(player, 10095, 10368, 10096);
        answer(player, 10096, 10369, 674);
        goTo(player, LAST_SKELETON_ROOM_EXIT, 133);
        talk(player, MITOV, 10088);
        answer(player, 10088, 10362, 10089);
        answer(player, 10089, 10363, 10090);
        answer(player, 10090, 10364, 10091);
        leave(player, 10091, 10365);
    }

    /** L'épée ne se porte que dans le rêve, et quitte la main de qui en sort. */
    private void becomeHyrkul(TestPlayer player) throws Exception {
        long sword = database("test.db").queryForObject("SELECT id FROM character_items WHERE character_id = ? "
                + "AND template_id = ?", Long.class, Long.valueOf(player.id()), HYRKUL_SWORD);
        player.client().send("OM" + sword + "|1");
        assertThat(readUntilPrefix(player.client(), "SL"))
                .isEqualTo("SL101080~1~b;101081~1~c;101082~1~d;101084~1~e;101085~1~f;101077~1~g;");
    }

    @Test
    void kebenilSailsToTheSourceAndItsStatueGrantsAGift() throws Exception {
        try (TestPlayer player = newPlayer("Matelote", IOP)) {
            talkOn(player, PIER, KEBENIL, 10097);
            leave(player, 10097, 102982);
            player.level(120);
            talkOn(player, PIER, KEBENIL, 10097);
            answer(player, 10097, 102951, 10099);
            answer(player, 10099, 102952, 10100);
            answer(player, 10100, 102953, 10101);
            answer(player, 10101, 102954, 10102);
            answer(player, 10102, 102955, 10103);
            answer(player, 10103, 102956, 10104);
            answer(player, 10104, 102957, 10105);
            leave(player, 10105, 102958);

            for (String supply : List.of("2584 1", "2278 1", "2283 1", "398 5")) {
                player.command("ITEM " + supply);
            }
            talkOn(player, PIER, KEBENIL, 10106);
            answer(player, 10106, 102959, 10107);
            assertThat(carried(player, DIVING_HAT)).isEqualTo(1);
            assertThat(carried(player, 398)).isZero();
            answer(player, 10107, 102966, 10110);
            answer(player, 10110, 102960, 10111);
            answer(player, 10111, 102983, 10112);
            assertThat(slotOf(player, DIVING_HAT)).as("worn").isEqualTo(6);
            leave(player, 10112, 102962);
            assertThat(mapOf(player)).isEqualTo(SHORE);

            exploreTheIsland(player);

            stopAt(player, STATUE_MAP, 340, 325);
            assertThat(gifts(player)).isEqualTo(1);
            stopAt(player, STATUE_MAP, 340, 325);
            assertThat(gifts(player)).as("one gift at a time").isEqualTo(1);
            talkOn(player, STATUE_MAP, KEBENIL, 10128);
            leave(player, 10128, 102979);
            assertFinished(player, BOAT_QUEST);
            talkOn(player, PIER, KEBENIL, 10130);
            leave(player, 10130, 102981);
            assertThat(mapOf(player)).isEqualTo(SHORE);
        }
    }

    private void exploreTheIsland(TestPlayer player) throws Exception {
        talkOn(player, SHORE, KEBENIL, 10117);
        answer(player, 10117, 102968, 10118);
        answer(player, 10118, 102969, 10119);
        answer(player, 10119, 102970, 10120);
        answer(player, 10120, 102971, 10121);
        leave(player, 10121, 102972);
        talkOn(player, SHORE, KEBENIL, 10122);
        leave(player, 10122, 102973);
        stopAt(player, FRESCO_MAP, 181, 166);
        talkOn(player, STATUE_MAP, KEBENIL, 10123);
        answer(player, 10123, 102974, 10124);
        fightFrom(player, 10124, 102975, true);
        talkOn(player, STATUE_MAP, KEBENIL, 10125);
        answer(player, 10125, 102976, 10126);
        leave(player, 10126, 102977);
        talkOn(player, STATUE_MAP, KEBENIL, 10127);
        leave(player, 10127, 102978);
    }

    /** Marche jusqu'à cette cellule, voisine de celle de départ, et y reste. */
    private static void stopAt(TestPlayer player, int map, int from, int cell) throws Exception {
        goTo(player, map, from);
        assertThat(walk(player, from, cell)).isTrue();
        player.client().send("GKK0");
        player.client().send("BD");
        player.readThrough("BD");
    }

    private int gifts(TestPlayer player) {
        return database("test.db").queryForObject("SELECT COUNT(*) FROM character_items WHERE character_id = ? "
                + "AND template_id BETWEEN 13813 AND 13818", Integer.class, Long.valueOf(player.id()));
    }

    private int slotOf(TestPlayer player, int item) {
        return database("test.db").queryForObject("SELECT position FROM character_items WHERE character_id = ? "
                + "AND template_id = ?", Integer.class, Long.valueOf(player.id()), item);
    }

    private int mapOf(TestPlayer player) {
        return database("test.db").queryForObject("SELECT map_id FROM characters WHERE id = ?", Integer.class,
                Long.valueOf(player.id()));
    }
}
