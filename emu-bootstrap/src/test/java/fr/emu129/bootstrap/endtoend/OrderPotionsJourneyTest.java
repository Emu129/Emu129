package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Les potions des ordres : l'un se cache dans un tonneau, puis attaque de lui-même l'ennemi qui passe trop près. */
class OrderPotionsJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    /** Sans monstres : un groupe qui se promène attaquerait le joueur au milieu du parcours. */
    private static final int FIELD = 287;
    private static final int BARREL_POTION = 9882;
    private static final String BARREL_GFX = "9902^";
    private static final int AGGRESSION_POTION = 9038;
    private static final int ATTENTIVE_EYE = 13;
    private static final int VALIANT_HEART = 2;

    @Test
    void aBarrelIsFoundOutWhenItWalksAndAGuardAttacksWhoComesClose() throws Exception {
        try (TestPlayer guard = newPlayer("Factionnaire", IOP); TestPlayer enemy = newPlayer("Maraudeur", IOP)) {
            guard.command("ALIGN 1").command("ALIGNLEVEL 30").command("SPECIALIZATION " + ATTENTIVE_EYE);
            enemy.command("ALIGN 2");
            goTo(enemy, FIELD, TestPlayer.TARGET_CELL);
            goTo(guard, FIELD, TestPlayer.PLAYER_CELL);

            drink(guard, BARREL_POTION);
            assertThat(readUntilLook(enemy, guard)).contains(BARREL_GFX);
            guard.client().send("GA001" + "cfu");
            assertThat(readUntilLook(enemy, guard)).doesNotContain(BARREL_GFX);
            readUntilPrefix(guard.client(), "GA0;1;" + guard.id());
            guard.client().send("GKK0");

            goTo(guard, FIELD, TestPlayer.PLAYER_CELL);
            guard.command("SPECIALIZATION " + VALIANT_HEART);
            drink(guard, AGGRESSION_POTION);
            enemy.client().send("GA001" + "ge3");
            readUntilPrefix(enemy.client(), "GA0;1;" + enemy.id());
            enemy.client().send("GKK0");

            assertThat(readUntilPrefix(enemy.client(), "GA;906"))
                    .isEqualTo("GA;906;" + guard.id() + ';' + enemy.id());
            readUntilPrefix(enemy.client(), "GJK");
        }
    }

    private static void drink(TestPlayer player, int potion) throws Exception {
        player.client().send("BAITEM " + potion);
        String added = readUntilPrefix(player.client(), "OAKO");
        assertThat(readUntilPrefix(player.client(), "BAT")).startsWith("BAT2");
        player.client().send("OU" + Long.parseLong(added.substring("OAKO".length()).split("~")[0], 16) + '|');
        readUntilPrefix(player.client(), "OR");
    }

    /** La prochaine allure de ce joueur que reçoit ce témoin. */
    private static String readUntilLook(TestPlayer witness, TestPlayer player) throws Exception {
        String look;
        do {
            look = readUntilPrefix(witness.client(), "GM|~");
        } while (!look.contains(";" + player.id() + ";"));
        return look;
    }
}
