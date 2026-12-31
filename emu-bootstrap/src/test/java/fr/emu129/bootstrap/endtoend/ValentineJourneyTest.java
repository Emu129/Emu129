package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** La Sain Ballotin (EMU129-355) : un Ballotin donne la rosissure, et les friandises de la fête s'utilisent. */
class ValentineJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int VALENTINE_GOBBALL = 1232;
    private static final int ROSINESS = 9491;
    private static final int TRANSFORMATION_SLOT = 20;
    private static final int CHOCOLATE = 9379;
    private static final int CANDY = 9472;
    private static final int FIREWORK = 9380;
    private static final String PINK = ";ff6fb5;ffb3d9;e0408f;";

    @Test
    void aValentineGobballTurnsItsWinnerPink() throws Exception {
        try (TestPlayer player = newPlayer("Rosie", IOP)) {
            player.level(100).command("LIFE MAX");
            defeat(player, VALENTINE_GOBBALL);

            assertThat(database("test.db").queryForMap("SELECT position, quantity FROM character_items "
                    + "WHERE character_id = ? AND template_id = ?", player.id(), ROSINESS))
                    .containsEntry("position", TRANSFORMATION_SLOT).containsEntry("quantity", 1);
            assertThat(goTo(player, 583, TestPlayer.PLAYER_CELL)).as("seen in pink")
                    .anyMatch(message -> message.startsWith("GM") && message.contains(";" + player.id() + ";")
                            && message.contains(PINK));
        }
    }

    @Test
    void theTreatsOfTheFeastAreUsed() throws Exception {
        try (TestPlayer player = newPlayer("Friande", IOP); TestPlayer friend = newPlayer("Aimee", IOP)) {
            goTo(player, 583, 300);
            goTo(friend, 583, 301);
            for (int treat : new int[] {CHOCOLATE, CANDY}) {
                player.command("LIFE 1").command("ITEM " + treat + " 2");
                use(player, treat, "|");
                assertThat(carried(player, treat)).as(treat + " for oneself").isOne();
                friend.command("LIFE 1");
                use(player, treat, "|" + friend.id());
                assertThat(carried(player, treat)).as(treat + " for another").isZero();
            }
            player.command("ITEM " + FIREWORK);
            use(player, FIREWORK, "||315");
            assertThat(carried(player, FIREWORK)).as("launched").isZero();
        }
    }

    private void use(TestPlayer player, int template, String target) throws Exception {
        long item = database("test.db").queryForObject("SELECT id FROM character_items WHERE character_id = ? "
                + "AND template_id = ?", Long.class, player.id(), template);
        player.client().send("OU" + item + target, "BD");
        player.readThrough("BD");
    }
}
