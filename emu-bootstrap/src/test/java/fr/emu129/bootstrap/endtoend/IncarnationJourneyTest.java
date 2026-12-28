package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Un Tourmenteur transforme son porteur ; un autre doit attendre une minute. */
class IncarnationJourneyTest extends EndToEndTest {

    private static final int IOP = 8;
    private static final int CLOUD = 9548;
    private static final int FLAME = 9545;
    private static final int WEAPON_SLOT = 1;

    @Test
    void theWeaponLendsItsSpellsThenGivesBackTheirs() throws Exception {
        try (TestPlayer player = newPlayer("Tourmente", IOP)) {
            player.level(30);
            player.command("ITEM " + CLOUD);
            player.command("ITEM " + FLAME);

            move(player, CLOUD, WEAPON_SLOT);
            assertThat(readUntilPrefix(player.client(), "SL"))
                    .isEqualTo("SL1288~1~b;1289~1~c;1285~1~d;1290~1~e;1291~1~f;");

            move(player, CLOUD, -1);
            assertThat(readUntilPrefix(player.client(), "SL")).contains("141~").doesNotContain("1288~");

            move(player, FLAME, WEAPON_SLOT);
            assertThat(readUntilPrefix(player.client(), "Im1166")).isEqualTo("Im1166");
        }
    }

    private void move(TestPlayer player, int templateId, int position) throws Exception {
        long item = database("test.db").queryForObject("SELECT id FROM character_items WHERE character_id = ? "
                + "AND template_id = ?", Long.class, player.id(), templateId);
        player.client().send("OM" + item + '|' + position);
    }
}
