package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** EMU129-21, 173 et 174 : une maison achetée, meublée, verrouillée puis vendue, du paquet du client à la base. */
class HouseJourneyTest extends EndToEndTest {

    private static final int HOUSE = 68;
    private static final int PRICE = 100_000;
    private static final int STREET = 30;
    private static final int DOOR = 309;
    private static final int HALL = 1524;
    private static final int CHEST = 314;
    private static final int BREAD = 468;
    private static final int HOME_POTION = 2542;
    private static final int RECALL_POTION = 548;

    private final JdbcTemplate save = database("test.db");

    @Test
    void aHouseIsBoughtFurnishedLockedAndSold() throws Exception {
        TestPlayer owner = newPlayer("Proprio", 8);
        try (TestPlayer buyer = newPlayer("Acquereur", 9)) {
            owner.command("KAMAS " + PRICE).command("ITEM " + BREAD + " 3").command("ITEM " + HOME_POTION + " 2");
            use(owner, HOME_POTION);
            assertThat(readUntilPrefix(owner.client(), "Im")).as("no house yet").isEqualTo("Im161");

            // Achat à la porte : le voisin voit le nouveau propriétaire.
            stand(owner);
            stand(buyer);
            skill(owner, DOOR, 97);
            assertThat(readUntilPrefix(owner.client(), "hCK")).isEqualTo("hCK" + HOUSE + '|' + PRICE);
            owner.client().send("hB" + PRICE);
            assertThat(readUntilPrefix(owner.client(), "hBK")).isEqualTo("hBK" + HOUSE + '|' + PRICE);
            assertThat(readUntilPrefix(owner.client(), "hL+")).isEqualTo("hL+" + HOUSE + ";0;0;0");
            assertThat(readUntilPrefix(buyer.client(), "hP")).isEqualTo("hP" + HOUSE + "|Proprio;0");

            // Il entre, range son pain dans le coffre et verrouille sa porte.
            skill(owner, DOOR, 84);
            assertThat(readUntilPrefix(owner.client(), "GDM|")).startsWith("GDM|" + HALL + '|');
            skill(owner, CHEST, 104);
            assertThat(readUntilPrefix(owner.client(), "ECK")).isEqualTo("ECK5");
            owner.client().send("EMO+" + itemOf(owner, BREAD) + "|3");
            assertThat(readUntilPrefix(owner.client(), "EsKO+")).contains("|3|" + BREAD);
            owner.client().send("EV", "GA50781");
            assertThat(readUntilPrefix(owner.client(), "KCK")).isEqualTo("KCK1|8");
            owner.client().send("KK1|12______");
            assertThat(readUntilPrefix(owner.client(), "hX")).isEqualTo("hX" + HOUSE + "|1");
            assertThat(readUntilPrefix(owner.client(), "KKK")).isEqualTo("KKK");

            // Le voisin cherche le code.
            skill(buyer, DOOR, 84);
            assertThat(readUntilPrefix(buyer.client(), "KCK")).isEqualTo("KCK0|8");
            buyer.client().send("KK0|99______");
            assertThat(readUntilPrefix(buyer.client(), "KK")).isEqualTo("KKE");
            buyer.client().send("KK0|12______");
            assertThat(readUntilPrefix(buyer.client(), "GDM|")).startsWith("GDM|" + HALL + '|');

            // La Potion de Foyer ramène chez soi, et la Potion de Rappel au point de sauvegarde.
            use(owner, RECALL_POTION, "ITEM " + RECALL_POTION);
            assertThat(readUntilPrefix(owner.client(), "GDM|")).startsWith("GDM|7411|");
            use(owner, HOME_POTION);
            assertThat(readUntilPrefix(owner.client(), "GDM|")).startsWith("GDM|" + HALL + '|');

            // Il la met en vente de l'intérieur, puis quitte le jeu.
            owner.client().send("GA50798");
            assertThat(readUntilPrefix(owner.client(), "hCK")).isEqualTo("hCK" + HOUSE + "|0");
            owner.client().send("hS5000");
            assertThat(readUntilPrefix(owner.client(), "hSK")).isEqualTo("hSK" + HOUSE + "|5000");
            owner.close();

            buyer.command("KAMAS 5000");
            stand(buyer);
            skill(buyer, DOOR, 97);
            buyer.client().send("hB5000");
            assertThat(readUntilPrefix(buyer.client(), "hBK")).isEqualTo("hBK" + HOUSE + "|5000");
            assertThat(readUntilPrefix(buyer.client(), "hP")).isEqualTo("hP" + HOUSE + "|Acquereur;0");
        }

        // Tout ce que le vendeur avait est à la banque, et il apprend la vente en revenant.
        assertThat(save.queryForObject("""
                SELECT b.kamas FROM bank_kamas b JOIN accounts a ON a.id = b.account_id
                WHERE a.username = 'proprio'""", Long.class)).isEqualTo(5000);
        assertThat(save.queryForObject("""
                SELECT SUM(i.quantity) FROM bank_items i JOIN accounts a ON a.id = i.account_id
                WHERE a.username = 'proprio' AND i.template_id = ?""", Integer.class, BREAD)).isEqualTo(3);
        assertThat(save.queryForObject("SELECT COUNT(*) FROM house_chests WHERE house_id = ?", Integer.class, HOUSE))
                .isZero();
        try (FakeClient back = joinGameServer("proprio")) {
            back.send("AS" + owner.id(), "GC1");
            assertThat(readUntilPrefix(back, "M15")).isEqualTo("M15|5000;Acquereur|");
        }
    }

    private static void stand(TestPlayer player) throws Exception {
        player.command("TELEPORT " + STREET);
        player.client().send("GI");
        assertThat(readUntilPrefix(player.client(), "hP")).startsWith("hP" + HOUSE + '|');
        readUntilPrefix(player.client(), "GDK");
    }

    private static void skill(TestPlayer player, int cellId, int skillId) throws Exception {
        player.client().send("GA500" + cellId + ';' + skillId);
    }

    private void use(TestPlayer player, int templateId, String... commands) throws Exception {
        for (String command : commands) {
            player.command(command);
        }
        player.client().send("OU" + itemOf(player, templateId) + '|');
    }

    private long itemOf(TestPlayer player, int templateId) {
        return save.queryForObject("SELECT id FROM character_items WHERE character_id = ? AND template_id = ?",
                Long.class, player.id(), templateId);
    }
}
