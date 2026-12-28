package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Un village et des champs que l'on se dispute, du paquet du client jusqu'à la base. */
class ConquestJourneyTest extends QuestPlaythroughTest {

    private static final int FOREST_VILLAGE = 62;
    /** Salle de son cœur, celui de chaque cité, et la carte que gardent ses gardiens. */
    private static final int HEART_ROOM = 5383;
    private static final int HEART_CELL = 239;
    private static final int HEART_ROOM_ENTRY = 266;
    private static final int WHITE_HEART = 363;
    private static final int DARK_HEART = 364;
    private static final int VILLAGE_DOOR = 5349;
    private static final int VILLAGE_ARRIVAL = 5287;
    private static final int VILLAGE_POTION = 7431;
    private static final int RECALL_POTION = 9039;
    /** Une carte des champs de Cania, voisins de Bonta. */
    private static final int CANIA_FIELDS = 68;
    private static final int CANIA_MAP = 2579;
    private static final int OTHER_CANIA_MAP = 2610;
    /** Une carte d'une zone voisine. */
    private static final int NEXT_ZONE_MAP = 2905;
    private static final int BONTA_AREA = 7;
    private static final int BRAKMAR_AREA = 11;
    private static final String ACTOR_TYPE = ";-10;";

    private static void enlist(TestPlayer player, int side) throws Exception {
        player.level(100).command("ALIGN " + side).command("GRADE 5").command("KAMAS 5000");
    }

    private static void goTo(TestPlayer player, int mapId) throws Exception {
        player.command("TELEPORT " + mapId);
        player.client().send("GI");
    }

    /** L'acteur de carte du prisme que ce joueur découvre. */
    private static String prismSeenBy(TestPlayer player) throws Exception {
        String shown;
        do {
            shown = readUntilPrefix(player.client(), "GM|+");
        } while (!shown.contains(ACTOR_TYPE));
        return List.of(shown.split("\\|")).stream().filter(entry -> entry.contains(ACTOR_TYPE)).findFirst()
                .orElseThrow().split(";")[3];
    }

    private void use(TestPlayer player, int templateId) throws Exception {
        long item = database("test.db").queryForObject("SELECT id FROM character_items WHERE character_id = ? "
                + "AND template_id = ?", Long.class, player.id(), templateId);
        player.client().send("OU" + item + '|');
    }

    private int villageOwnerInTheSave() {
        assertThat(prismsIn(FOREST_VILLAGE)).isZero();
        return database("test.db").queryForObject("SELECT alignment FROM village_owners WHERE sub_area_id = ?",
                Integer.class, FOREST_VILLAGE);
    }

    private int prismsIn(int subArea) {
        return database("test.db").queryForObject("SELECT COUNT(*) FROM prisms WHERE sub_area_id = ?", Integer.class,
                subArea);
    }

    /** Quartiers, égouts, fortifications, bordures et « Bonta » pour les cartes sans quartier. */
    @Test
    void everyDistrictOfACityHasItsSideAsSoonAsThePlayerEnters() throws Exception {
        createAccount("citadine", 1);
        try (FakeClient client = joinGameServer("citadine")) {
            client.send("AS" + createCharacter(client, "Citadine|8|0|-1|-1|-1"));
            client.send("GC1");
            List<String> owners = List.of(readUntilPrefix(client, "al|").substring(3).split("\\|"));

            assertThat(owners).containsAll(districts(BONTA_AREA, 1)).containsAll(districts(BRAKMAR_AREA, 2));
        }
    }

    private List<String> districts(int area, int side) {
        return database("world.db").queryForList("SELECT id || ';' || ? FROM sub_areas WHERE area_id = ?",
                String.class, side, area);
    }

    /** Aucun prisme dans un village, mais le cœur du camp qui le tient : le battre, c'est le prendre. */
    @Test
    void aVillageIsTakenByDefeatingItsHeart() throws Exception {
        try (TestPlayer white = newPlayer("Aileblanche", 8); TestPlayer dark = newPlayer("Ailesombre", 8)) {
            enlist(white, 1);
            enlist(dark, 2);
            goTo(white, HEART_ROOM);
            white.command("PRISM GIVE BONTA");
            assertThat(readUntilPrefix(dark.client(), "am")).isEqualTo("am" + FOREST_VILLAGE + "|1|0");
            assertThat(villageOwnerInTheSave()).isEqualTo(1);
            goTo(white, VILLAGE_DOOR);

            assertHeart(dark, WHITE_HEART);
            attack(dark, HEART_ROOM, HEART_CELL);
            assertThat(readUntilPrefix(white.client(), "am" + FOREST_VILLAGE)).endsWith("|2|0");
            assertThat(villageOwnerInTheSave()).isEqualTo(2);
            dark.client().send("GC1");
            assertHeart(dark, DARK_HEART);
        }
    }

    private static void assertHeart(TestPlayer player, int heart) throws Exception {
        List<String> arrival = goTo(player, HEART_ROOM, HEART_ROOM_ENTRY);
        assertThat(groupsIn(arrival)).singleElement()
                .satisfies(group -> assertThat(group[4]).isEqualTo(String.valueOf(heart)));
        assertThat(arrival).noneMatch(message -> message.contains(ACTOR_TYPE));
    }

    @Test
    void aPrismIsDefendedThenLost() throws Exception {
        try (TestPlayer white = newPlayer("Plumeblanche", 8); TestPlayer dark = newPlayer("Plumesombre", 8)) {
            enlist(white, 1);
            enlist(dark, 2);
            goTo(dark, NEXT_ZONE_MAP);
            dark.command("PRISM GIVE BRAKMAR");
            goTo(white, CANIA_MAP);
            white.command("PRISM GIVE BONTA").command("PRISM UNPROTECT");
            goTo(white, OTHER_CANIA_MAP);
            goTo(dark, CANIA_MAP);
            String prism = prismSeenBy(dark);

            timers.next(Duration.ofSeconds(2));
            dark.client().send("GA912" + prism);
            assertThat(readUntilPrefix(dark.client(), "GA;909")).isEqualTo("GA;909;" + dark.id() + ';' + prism);
            readUntilPrefix(dark.client(), "GJK2|");
            assertThat(readUntilPrefix(white.client(), "CA")).startsWith("CA" + CANIA_MAP + '|');
            white.client().send("CIJ");
            assertThat(readUntilPrefix(white.client(), "CIJ")).startsWith("CIJ0;");
            white.client().send("CFJ");
            assertThat(readUntilPrefix(white.client(), "CP+")).contains(";Plumeblanche;");
            readUntilPrefix(white.client(), "GDM|" + CANIA_MAP + '|');
            readUntilPrefix(white.client(), "GJK2|");
            white.client().send("GI");
            assertThat(readUntilPrefix(white.client(), "GM|+")).contains(';' + prism + ';').contains(";Plumeblanche;")
                    .contains(";Plumesombre;");
            white.client().send("GR1");
            dark.client().send("GR1");
            readUntilPrefix(white.client(), "GS");
            white.client().send("BAWIN");
            readUntilPrefix(white.client(), "GE");
            readUntilPrefix(white.client(), "CS");
            white.client().send("GC1");
            readUntilPrefix(white.client(), "GDM|" + OTHER_CANIA_MAP + '|');
            dark.client().send("GC1");


            goTo(dark, CANIA_MAP);
            assertThat(prismSeenBy(dark)).isEqualTo(prism);
            dark.client().send("GA912" + prism);
            readUntilPrefix(dark.client(), "GJK");
            dark.client().send("BAWIN");
            readUntilPrefix(white.client(), "CD");
            assertThat(readUntilPrefix(white.client(), "am")).isEqualTo("am" + CANIA_FIELDS + "|-1|0");
            assertThat(prismsIn(CANIA_FIELDS)).isZero();
        }
    }

    @Test
    void prismsCarryTheirSideAndTheWindowShowsTheWorld() throws Exception {
        try (TestPlayer white = newPlayer("Prismatique", 8)) {
            enlist(white, 1);
            goTo(white, CANIA_MAP);
            white.command("PRISM GIVE BONTA").command("PRISM UNPROTECT");
            goTo(white, NEXT_ZONE_MAP);
            white.command("PRISM GIVE BONTA");
            goTo(white, HEART_ROOM);
            white.command("PRISM GIVE BONTA");
            white.client().send("CWJ");
            assertThat(readUntilPrefix(white.client(), "CW").split("\\|")[3]).contains(CANIA_FIELDS + ",1,0,")
                    .contains(FOREST_VILLAGE + ",1,0,0,");
            white.client().send("CB");
            assertThat(readUntilPrefix(white.client(), "CB").split(";")[1]).isEqualTo("2,2,2");
            white.client().send("Cb");
            assertThat(readUntilPrefix(white.client(), "Cb")).startsWith("Cb100;");

            goTo(white, NEXT_ZONE_MAP);
            String prism = prismSeenBy(white);
            white.client().send("GA512" + prism);
            assertThat(readUntilPrefix(white.client(), "Wp")).startsWith("Wp" + NEXT_ZONE_MAP + '|')
                    .contains("|" + CANIA_MAP + ';');
            white.client().send("Wp" + CANIA_MAP);
            readUntilPrefix(white.client(), "Ww");
            readUntilPrefix(white.client(), "GDM|" + CANIA_MAP + '|');

            white.command("ITEM " + VILLAGE_POTION).command("ITEM " + RECALL_POTION);
            use(white, VILLAGE_POTION);
            readUntilPrefix(white.client(), "GDM|" + VILLAGE_ARRIVAL + '|');
            use(white, RECALL_POTION);
            readUntilPrefix(white.client(), "GDM|" + CANIA_MAP + '|');
            white.command("PRISM GIVE NEUTRAL");
            assertThat(prismsIn(CANIA_FIELDS)).isZero();
        }
    }
}
