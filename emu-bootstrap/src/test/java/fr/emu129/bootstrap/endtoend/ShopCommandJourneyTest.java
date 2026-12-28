package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** EMU129-264 : « !shop » mène au Duty Free, dont le zaap ramène à tous les autres, sans retour. */
class ShopCommandJourneyTest extends EndToEndTest {

    private static final int DUTY_FREE = 10114;
    private static final int INCARNAM = 10297;
    private static final int AMAKNA_VILLAGE = 951;
    /** N'importe quelle case : le serveur ne regarde que la carte. */
    private static final String OPEN_LIST = "GA500268;114";

    @Test
    void shopLeadsToTheDutyFreeAndItsZaapLeadsBack() throws Exception {
        try (TestPlayer buyer = newPlayer("Flaneuse", 8)) {
            FakeClient client = buyer.client();
            client.send("BM*|!shop|");
            assertThat(readUntilPrefix(client, "GDM")).startsWith("GDM|" + DUTY_FREE + '|');

            client.send("GI", OPEN_LIST);
            assertThat(readUntilPrefix(client, "WC").split("\\|")).as("free ways out")
                    .contains(DUTY_FREE + ";0", INCARNAM + ";0", AMAKNA_VILLAGE + ";0").hasSize(34);
            client.send("WU" + INCARNAM);
            assertThat(readUntilPrefix(client, "GDM")).startsWith("GDM|" + INCARNAM + '|');

            client.send("GI", "BM*|!shop|");
            assertThat(readUntilPrefix(client, "GDM")).as("although Incarnam forbids recall potions")
                    .startsWith("GDM|" + DUTY_FREE + '|');
            client.send("GI", OPEN_LIST);
            readUntilPrefix(client, "WC");
            client.send("WU" + AMAKNA_VILLAGE);
            assertThat(readUntilPrefix(client, "GDM")).startsWith("GDM|" + AMAKNA_VILLAGE + '|');

            client.send("GI", OPEN_LIST);
            assertThat(readUntilPrefix(client, "WC")).contains("|7411;").doesNotContain("|" + DUTY_FREE + ';');
        }
    }
}
