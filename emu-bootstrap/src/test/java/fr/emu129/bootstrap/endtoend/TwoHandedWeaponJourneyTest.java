package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Un arc prend les deux mains : le bouclier retourne dans le sac, et l'arc aussi quand le bouclier revient. */
class TwoHandedWeaponJourneyTest extends EndToEndTest {

    private static final int IOP = 8;
    private static final int BOW = 6783;
    private static final int SHIELD = 7077;
    private static final int WEAPON_SLOT = 1;
    private static final int SHIELD_SLOT = 15;

    @Test
    void theShieldAndTheBowTakeTurns() throws Exception {
        try (TestPlayer player = newPlayer("Bouclarcher", IOP)) {
            player.level(10);
            player.wear(SHIELD, SHIELD_SLOT);
            player.command("ITEM " + BOW);

            wearFromTheBag(player, BOW, WEAPON_SLOT);
            assertThat(readUntilPrefix(player.client(), "Im07")).isEqualTo("Im079");
            assertThat(slotOf(player, SHIELD)).isNull();
            assertThat(slotOf(player, BOW)).isEqualTo(WEAPON_SLOT);

            wearFromTheBag(player, SHIELD, SHIELD_SLOT);
            assertThat(readUntilPrefix(player.client(), "Im07")).isEqualTo("Im078");
            assertThat(slotOf(player, SHIELD)).isEqualTo(SHIELD_SLOT);
            assertThat(slotOf(player, BOW)).isNull();
        }
    }

    private void wearFromTheBag(TestPlayer player, int templateId, int slot) throws Exception {
        long item = database("test.db").queryForObject("SELECT id FROM character_items WHERE character_id = ? "
                + "AND template_id = ?", Long.class, player.id(), templateId);
        player.client().send("OM" + item + '|' + slot);
    }

    private Integer slotOf(TestPlayer player, int templateId) {
        return database("test.db").queryForObject("SELECT position FROM character_items WHERE character_id = ? "
                + "AND template_id = ?", Integer.class, player.id(), templateId);
    }
}
