package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** Un bûcheron scie une planche signée pour un client qui le paie, avec les paquets du client Dofus. */
class JointCraftJourneyTest extends EndToEndTest {

    private static final int LUMBERJACK = 2;
    private static final int AXE = 454;
    private static final int WEAPON_SLOT = 1;
    /** Atelier de bûcherons : sa scie est sur la cellule 168. */
    private static final int SAWMILL = 898;
    private static final int SAW = 101;
    private static final int ASH = 303;
    private static final int PLANK = 459;
    private static final int SIGNATURE_RUNE = 7508;
    private static final int START_KAMAS = 1_000_000;

    private final JdbcTemplate save = database("test.db");

    @Test
    void aPublicCrafterWorksForAClient() throws Exception {
        try (TestPlayer crafter = newPlayer("Boiseur", 8); TestPlayer client = newPlayer("Commanditaire", 8)) {
            crafter.command("JOB " + LUMBERJACK + " MAX").wear(AXE, WEAPON_SLOT)
                    .command("ITEM " + SIGNATURE_RUNE + " 2").command("TELEPORT " + SAWMILL + " 182");
            client.command("ITEM " + ASH + " 40").command("TELEPORT " + SAWMILL + " 212");
            client.client().send("GI");
            readUntilPrefix(client.client(), "GDK");

            crafter.client().send("EW+");
            assertThat(readUntilPrefix(client.client(), "EW")).isEqualTo("EW+" + crafter.id() + '|' + SAW);
            readTheBookOfCrafters(client, crafter);
            client.client().send("ER13|" + crafter.id() + '|' + SAW);
            String request = "ERK" + client.id() + '|' + crafter.id();
            assertThat(readUntilPrefix(client.client(), "ER")).isEqualTo(request + "|13");
            assertThat(readUntilPrefix(crafter.client(), "ER")).isEqualTo(request + "|12");
            crafter.client().send("EA");
            assertThat(readUntilPrefix(client.client(), "ECK")).isEqualTo("ECK13|9;" + SAW + ";100");
            assertThat(readUntilPrefix(crafter.client(), "ECK")).isEqualTo("ECK12|9;" + SAW + ";100");

            client.client().send("EMO+" + itemOf(client, ASH) + "|20", "EP1G300", "EP2G200", "Ec2");
            assertThat(readUntilPrefix(crafter.client(), "Ep2")).isEqualTo("Ep2;G200");
            assertThat(readUntilPrefix(crafter.client(), "EQ")).isEqualTo("EQ2");
            crafter.client().send("Em1");
            assertThat(readUntilPrefix(client.client(), "Ex")).isEqualTo("Ex1");
            crafter.client().send("EK");
            readUntilPrefix(client.client(), "EK1");
            client.client().send("EK");

            assertThat(readUntilPrefix(client.client(), "Ed")).isEqualTo("Ed2");
            assertThat(readUntilPrefix(client.client(), "ErK")).contains("|1|" + PLANK + "|", "3dc#0#0#0#Boiseur");
            assertThat(readUntilPrefix(client.client(), "EcK")).startsWith("EcK;" + PLANK + ";BBoiseur;");
            assertThat(readUntilPrefix(crafter.client(), "EcK")).startsWith("EcK;" + PLANK + ";TCommanditaire;");
            assertThat(readUntilPrefix(client.client(), "Ea")).isEqualTo("Ea1");
            assertThat(save.queryForObject("SELECT text_value FROM character_item_effects WHERE item_id = ? "
                    + "AND effect_id = 988", String.class, itemOf(client, PLANK))).isEqualTo("Boiseur");
            assertThat(kamasOf(client)).isEqualTo(START_KAMAS - 1_000);
            assertThat(kamasOf(crafter)).isEqualTo(START_KAMAS + 1_000);

            client.client().send("EV");
            assertThat(readUntilPrefix(crafter.client(), "EV")).isEqualTo("EV");
        }
    }

    /** Le livre des artisans, sur la cellule 154, montre l'artisan, à son atelier. */
    private void readTheBookOfCrafters(TestPlayer client, TestPlayer crafter) throws Exception {
        client.client().send("GA500154;170");
        assertThat(readUntilPrefix(client.client(), "ECK")).isEqualTo("ECK14|" + LUMBERJACK);
        client.client().send("EJF" + LUMBERJACK);
        assertThat(readUntilPrefix(client.client(), "EJ"))
                .startsWith("EJ+" + LUMBERJACK + ';' + crafter.id() + ";Boiseur;100;" + SAWMILL + ";1;8;")
                .endsWith(";0,2");
        crafter.client().send("JO0|1|4");
        assertThat(readUntilPrefix(client.client(), "EJ")).endsWith(";1,4");
        client.client().send("EV");
        readUntilPrefix(client.client(), "EV");
    }

    private long itemOf(TestPlayer owner, int templateId) {
        return save.queryForObject("SELECT id FROM character_items WHERE character_id = ? AND template_id = ?",
                Long.class, owner.id(), templateId);
    }

    private long kamasOf(TestPlayer owner) {
        return save.queryForObject("SELECT kamas FROM characters WHERE id = ?", Long.class, owner.id());
    }
}
