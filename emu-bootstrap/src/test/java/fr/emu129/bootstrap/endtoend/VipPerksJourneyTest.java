package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** EMU129-375 : un VIP ouvre sa banque et la liste des zaaps depuis n'importe où ; tout le monde lit le canal VIP. */
class VipPerksJourneyTest extends EndToEndTest {

    private static final int ASTRUB = 7411;
    private static final int GAME_MASTER_JAIL = 666;

    @Test
    void aVipOpensTheBankAndTravelsByZaapFromAMapWithoutEither() throws Exception {
        int away = database("world.db").queryForObject("SELECT MIN(m.id) FROM maps m JOIN maps astrub ON astrub.id = ? "
                + "WHERE m.sub_area_id = astrub.sub_area_id "
                + "AND m.id NOT IN (SELECT map_id FROM map_capabilities) "
                + "AND m.id NOT IN (SELECT map_id FROM waypoints)", Integer.class, ASTRUB);
        int dungeon = database("world.db").queryForObject("SELECT MIN(map_id) FROM dungeon_maps", Integer.class);
        try (TestPlayer vip = newPlayer("Abonnee", 8)) {
            vip.command("TELEPORT " + away);
            vip.client().send("VB");
            assertThat(readUntilPrefix(vip.client(), "ECK")).startsWith("ECK5");
            readUntilPrefix(vip.client(), "EL");
            vip.client().send("VZ");
            assertThat(readUntilPrefix(vip.client(), "cs")).contains("Impossible d'ouvrir les zaaps pendant un échange.");
            vip.client().send("EV");
            readUntilPrefix(vip.client(), "EV");

            vip.client().send("VZ");
            assertThat(readUntilPrefix(vip.client(), "WC")).startsWith("WC" + ASTRUB + '|').contains("|" + ASTRUB + ';');
            vip.client().send("WU" + ASTRUB);
            assertThat(readUntilPrefix(vip.client(), "GDM")).startsWith("GDM|" + ASTRUB + '|');

            vip.command("TELEPORT " + dungeon);
            assertRefused(vip.client(), "dans un donjon");
            vip.command("TELEPORT " + GAME_MASTER_JAIL);
            assertRefused(vip.client(), "en prison");
        }
    }

    @Test
    void theOthersReadTheVipChannelButGetNoPerk() throws Exception {
        try (TestPlayer vip = newPlayer("Bavarde", 8); FakeClient other = joinGameServer("voisin")) {
            String id = createCharacter(other, "Lecteur|8|0|-1|-1|-1");
            enterGame(other, id, "Lecteur");

            vip.client().send("BM&|Bonjour à tous|");
            assertThat(readUntilPrefix(other, "cMK&")).contains("|Bavarde|").contains("Bonjour à tous");
            for (String request : List.of("BM&|Moi aussi|", "VB", "VZ")) {
                other.send(request);
                assertThat(readUntilPrefix(other, "cs")).as(request).containsAnyOf("Seuls les joueurs VIP peuvent écrire",
                        "Réservé aux abonnés VIP.");
            }
        }
    }

    private static void assertRefused(FakeClient client, String why) throws Exception {
        client.send("VB");
        assertThat(readUntilPrefix(client, "cs")).contains("Impossible d'ouvrir la banque " + why);
        client.send("VZ");
        assertThat(readUntilPrefix(client, "cs")).contains("Impossible d'ouvrir les zaaps " + why);
    }
}
