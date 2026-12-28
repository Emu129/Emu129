package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** Échange entre deux joueurs, du paquet du client jusqu'à la base : tout change de main, ou rien. */
class TradeJourneyTest extends EndToEndTest {

    private static final int TEMPLATE = 990_101;
    private static final int OFFERED_KAMAS = 500;
    /** Kamas de départ du plugin start-boost. */
    private static final int START_KAMAS = 1_000_000;

    private final JdbcTemplate save = database("test.db");

    @Test
    void aTradeThatFailsMidwayTakesNothingAndTheNextOneSucceeds() throws Exception {
        JdbcTemplate world = database("world.db");
        world.update("INSERT INTO item_types (id, super_type_id, name) VALUES (9911, 9, 'Ressource test')");
        world.update("INSERT INTO item_templates (id, type_id, name, level, weight, price) "
                + "VALUES (?, 9911, 'Caillou d''essai', 1, 1, 1)", TEMPLATE);

        try (FakeClient giver = joinGameServer(); FakeClient receiver = joinGameServer("voisin")) {
            String giverId = createCharacter(giver, "donneur|8|0|-1|-1|-1");
            enterGame(giver, giverId, "Donneur");
            String receiverId = createCharacter(receiver, "receveur|8|1|-1|-1|-1");
            enterGame(receiver, receiverId, "Receveur");
            giver.send("BAITEM " + TEMPLATE);
            readUntilPrefix(giver, "BAT2");

            save.execute(onPostgresql()
                    ? "ALTER TABLE character_items ADD CONSTRAINT refuse_items CHECK (template_id <> " + TEMPLATE
                            + ") NOT VALID"
                    : "CREATE TRIGGER refuse_items BEFORE INSERT ON character_items WHEN NEW.template_id = " + TEMPLATE
                            + " BEGIN SELECT RAISE(ABORT, 'simulated failure'); END");
            try {
                trade(giver, receiver, giverId, receiverId);
                assertThat(readUntilPrefix(giver, "EV")).as("cancelled").isEqualTo("EV");
                assertThat(readUntilPrefix(receiver, "EV")).as("cancelled").isEqualTo("EV");
            } finally {
                save.execute(onPostgresql() ? "ALTER TABLE character_items DROP CONSTRAINT refuse_items"
                        : "DROP TRIGGER refuse_items");
            }
            assertThat(itemsOf(giverId)).as("the giver keeps the item").isEqualTo(1);
            assertThat(itemsOf(receiverId)).isZero();
            assertThat(kamasOf(giverId)).isEqualTo(START_KAMAS);

            trade(giver, receiver, giverId, receiverId);
            assertThat(readUntilPrefix(giver, "EV")).as("concluded").isEqualTo("EVa");
            assertThat(readUntilPrefix(receiver, "EV")).as("concluded").isEqualTo("EVa");
            assertThat(itemsOf(giverId)).isZero();
            assertThat(itemsOf(receiverId)).isEqualTo(1);
            assertThat(kamasOf(giverId)).isEqualTo(START_KAMAS - OFFERED_KAMAS);
            assertThat(kamasOf(receiverId)).isEqualTo(START_KAMAS + OFFERED_KAMAS);
        }
    }

    /** Le premier propose son objet et des kamas, puis les deux valident. */
    private void trade(FakeClient giver, FakeClient receiver, String giverId, String receiverId) throws Exception {
        long itemId = save.queryForObject("SELECT id FROM character_items WHERE character_id = ? AND template_id = ?",
                Long.class, giverId, TEMPLATE);
        giver.send("ER1|" + receiverId);
        readUntilPrefix(receiver, "ERK");
        receiver.send("EA");
        readUntilPrefix(giver, "ECK1");
        giver.send("EMO+" + itemId + "|1", "EMG" + OFFERED_KAMAS, "EK");
        readUntilPrefix(receiver, "EK1");
        receiver.send("EK");
    }

    private int itemsOf(String characterId) {
        return save.queryForObject("SELECT COUNT(*) FROM character_items WHERE character_id = ?", Integer.class,
                characterId);
    }

    private long kamasOf(String characterId) {
        return save.queryForObject("SELECT kamas FROM characters WHERE id = ?", Long.class, characterId);
    }
}
