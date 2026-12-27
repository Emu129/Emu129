package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Repartir de zéro chez les PNJ : au temple contre des doplons, chez Otomaï contre des reliques, chez Risette. */
class ResetJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    /** Cinq points par niveau, au niveau 42 où commencent les personnages de test. */
    private static final int ALL_POINTS = 205;
    private static final int PRESSURE = 141;
    private static final int IOP_MASTER = 434;
    private static final int IOP_DOPLOON = 10307;
    private static final int TEMPLE_SERVICES = 7108;
    private static final int DOPPLE_SPELL = 1908;
    private static final int KEYRING = 10207;
    private static final int OTOMAI = 914;
    private static final int CORAILLEUR_RELIC = 8671;
    private static final int GOURLO_RELIC = 8672;
    private static final int RISETTE = 1223;

    @Test
    void doploonsPayForTheServicesOfATemple() throws Exception {
        try (TestPlayer player = newPlayer("Doplonneur", IOP)) {
            player.strength(150).spell(PRESSURE, 5).command("ITEM " + IOP_DOPLOON + " 16");

            askTemple(player);
            answer(player, TEMPLE_SERVICES, 7326, 4105);
            leave(player, 4105, 5880);
            assertThat(column(player, "strength")).isZero();
            assertThat(column(player, "characteristic_points")).isEqualTo(ALL_POINTS);
            assertThat(carried(player, IOP_DOPLOON)).isEqualTo(15);

            int spellPoints = column(player, "spell_points");
            openSpellForgetting(player);
            player.client().send("SF-1");
            player.client().send("SF" + PRESSURE);
            player.command("KAMAS 1");
            assertThat(level(player, PRESSURE)).as("the window was closed").isEqualTo(5);
            openSpellForgetting(player);
            player.client().send("SF" + PRESSURE);
            assertThat(readUntilPrefix(player.client(), "Im0154")).isEqualTo("Im0154;5~10");
            player.command("KAMAS 1");
            assertThat(level(player, PRESSURE)).isEqualTo(1);
            assertThat(column(player, "spell_points")).isEqualTo(spellPoints + 10);
            assertThat(carried(player, IOP_DOPLOON)).as("paid once").isEqualTo(8);

            askTemple(player);
            leave(player, TEMPLE_SERVICES, 6699);
            assertThat(level(player, DOPPLE_SPELL)).isEqualTo(1);
            askTemple(player);
            leave(player, TEMPLE_SERVICES, 6701);
            assertThat(carried(player, KEYRING)).isEqualTo(1);
            assertThat(carried(player, IOP_DOPLOON)).isZero();
        }
    }

    private void askTemple(TestPlayer player) throws Exception {
        talk(player, IOP_MASTER, 1771);
        answer(player, 1771, 6697, TEMPLE_SERVICES);
    }

    private void openSpellForgetting(TestPlayer player) throws Exception {
        askTemple(player);
        answer(player, TEMPLE_SERVICES, 6599, 7115);
        player.client().send("DR7115|6717");
        readUntilPrefix(player.client(), "SF+");
    }

    /** La potion qui garde les points de parchemin ne rend que ce qui dépasse 101. */
    @Test
    void otomaiAsksForRelicsAndHelpForHisFriends() throws Exception {
        try (TestPlayer player = newPlayer("Curiste", IOP)) {
            player.strength(150).command("ITEM " + CORAILLEUR_RELIC + " 1").command("ITEM " + GOURLO_RELIC + " 1");
            talk(player, OTOMAI, 4058);
            answer(player, 4058, 3577, 4104);
            answer(player, 4104, 3795, 4214);
            for (int quest : new int[] {234, 236}) {
                player.command("QUEST " + quest);
                while (!isFinished(player, quest)) {
                    player.command("QUESTNEXT " + quest);
                }
            }
            talk(player, OTOMAI, 4058);
            answer(player, 4058, 3577, 4103);
            answer(player, 4103, 3579, 4106);
            leave(player, 4106, 3587);
            assertThat(column(player, "strength")).isEqualTo(101);
            assertThat(column(player, "characteristic_points")).isEqualTo(ALL_POINTS - 150 + 48);
            assertThat(carried(player, CORAILLEUR_RELIC)).isZero();
            assertThat(carried(player, GOURLO_RELIC)).as("only asked from level 61").isEqualTo(1);
        }
    }

    @Test
    void risetteHelpsBeginnersForFree() throws Exception {
        try (TestPlayer player = newPlayer("Novice", IOP)) {
            assertThat(greet(player, 10354, RISETTE)).as("nothing offered above level 30").isEqualTo("DQ5452");
            player.level(20).strength(20);
            talk(player, RISETTE, 5452);
            leave(player, 5452, 7490);
            assertThat(column(player, "strength")).isZero();
            assertThat(column(player, "characteristic_points")).isEqualTo(95);
        }
    }

    private int column(TestPlayer player, String name) {
        return database("test.db").queryForObject("SELECT " + name + " FROM characters WHERE id = ?", Integer.class,
                Long.valueOf(player.id()));
    }

    private int level(TestPlayer player, int spell) {
        return database("test.db").queryForObject("SELECT level FROM character_spells WHERE character_id = ? "
                + "AND spell_id = ?", Integer.class, Long.valueOf(player.id()), spell);
    }

    private int carried(TestPlayer player, int item) {
        return database("test.db").queryForObject("SELECT COALESCE(SUM(quantity), 0) FROM character_items "
                + "WHERE character_id = ? AND template_id = ?", Integer.class, Long.valueOf(player.id()), item);
    }
}
