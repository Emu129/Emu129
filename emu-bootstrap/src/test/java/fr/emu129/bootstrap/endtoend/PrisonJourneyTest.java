package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Un Brâkmarien vaincu à Bonta finit en prison, et n'en sort qu'en payant sa caution. */
class PrisonJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int BONTA_STREET = 5120;
    private static final int JAIL = 6164;
    private static final int GUARD = 330;
    private static final int CHOICE = 2859;
    private static final int PAY = 2506;
    private static final int ASK = 2507;
    private static final int DETENTION_PAPER = 2207;

    @Test
    void theLoserIsLockedUpUntilHePaysHisBail() throws Exception {
        try (TestPlayer citizen = newPlayer("Geolier", IOP); TestPlayer intruder = newPlayer("Detenu", IOP)) {
            citizen.command("ALIGN 1");
            intruder.command("ALIGN 2");
            for (TestPlayer player : new TestPlayer[] {citizen, intruder}) {
                player.client().send("GP+");
            }
            goTo(intruder, BONTA_STREET, TestPlayer.PLAYER_CELL);
            goTo(citizen, BONTA_STREET, TestPlayer.TARGET_CELL);

            citizen.client().send("GA906" + intruder.id());
            readUntilPrefix(intruder.client(), "GJK");
            intruder.client().send("GQ");
            readUntilPrefix(intruder.client(), "GE");
            intruder.client().send("GC1");
            readUntilPrefix(intruder.client(), "GDM|" + JAIL + '|');
            intruder.client().send("GI");
            String guard = actorOf(GUARD, intruder.readThrough("GDK"));
            assertThat(database("test.db").queryForObject("SELECT COUNT(*) FROM character_items WHERE character_id = ? "
                    + "AND template_id = ?", Integer.class, intruder.id(), DETENTION_PAPER)).isEqualTo(1);

            intruder.client().send("DC" + guard);
            assertAsked(intruder, CHOICE, "the guard");
            intruder.client().send("DR" + CHOICE + '|' + ASK);
            assertThat(readUntilPrefix(intruder.client(), "cs")).contains("dans 2 min");
            assertThat(prisoners(intruder)).isEqualTo(1);

            intruder.client().send("DC" + guard);
            assertAsked(intruder, CHOICE, "the guard again");
            intruder.command("KAMAS 5000");
            intruder.client().send("DR" + CHOICE + '|' + PAY);
            readUntilPrefix(intruder.client(), "GDM|" + START_MAP + '|');
            assertThat(prisoners(intruder)).isZero();
        }
    }

    private int prisoners(TestPlayer player) {
        return database("test.db").queryForObject("SELECT COUNT(*) FROM prisoners WHERE character_id = ?",
                Integer.class, player.id());
    }
}
