package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/** L'Halouine (EMU129-315) : un maître du jeu la lance, un Bouftou maudit donne son allure, un masque se pose. */
class HalloweenJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int GOBBALL_FIELD = 583;
    private static final int GOBBALL = 101;
    private static final int CURSED_GOBBALL = 793;
    private static final int GOBBALL_CURSE = 8169;
    private static final int GOBBALL_MASK = 13106;
    private static final int GOBBALL_HAT = 2411;
    private static final int HAT_SLOT = 6;
    private static final int TRANSFORMATION_SLOT = 20;
    private static final int DRAWS = 10;

    @Test
    void aCursedMonsterLendsItsLookToItsWinner() throws Exception {
        try (TestPlayer player = newPlayer("Hante", IOP)) {
            player.level(100).command("LIFE MAX");
            assertThat(speciesOn(player, GOBBALL_FIELD)).contains(GOBBALL).doesNotContain(CURSED_GOBBALL);
            try {
                assertThat(player.replyTo("EVENT 2 3600")).anyMatch(line -> line.contains("lancé pour encore"));
                assertThat(speciesOn(player, GOBBALL_FIELD)).contains(CURSED_GOBBALL).doesNotContain(GOBBALL);

                defeat(player, CURSED_GOBBALL);
                assertThat(database("test.db").queryForMap("SELECT position, quantity FROM character_items "
                        + "WHERE character_id = ? AND template_id = ?", player.id(), GOBBALL_CURSE))
                        .containsEntry("position", TRANSFORMATION_SLOT).containsEntry("quantity", 1);
                int sprite = world.queryForObject("SELECT gfx_id FROM monsters WHERE id = ?", Integer.class,
                        CURSED_GOBBALL);
                assertThat(goTo(player, GOBBALL_FIELD, TestPlayer.PLAYER_CELL)).as("seen as a gobball")
                        .anyMatch(message -> message.startsWith("GM") && message.contains(";" + player.id() + ";")
                                && message.contains(";" + sprite + "^100;"));
            } finally {
                player.command("EVENT HALLOWEEN OFF");
            }
            assertThat(speciesOn(player, GOBBALL_FIELD)).contains(GOBBALL).doesNotContain(CURSED_GOBBALL);
        }
    }

    @Test
    void aMaskWearsOutOnTheHatThatCarriesIt() throws Exception {
        try (TestPlayer player = newPlayer("Masque", IOP)) {
            player.level(100).command("LIFE MAX").wear(GOBBALL_HAT, HAT_SLOT).command("ITEM " + GOBBALL_MASK);
            long mask = database("test.db").queryForObject("SELECT id FROM character_items WHERE character_id = ? "
                    + "AND template_id = ?", Long.class, player.id(), GOBBALL_MASK);
            player.client().send("OU" + mask + '|');
            assertThat(readUntilPrefix(player.client(), "OCK")).as("30 / 30").contains("865#0#1e#1e");

            defeat(player, GOBBALL);
            assertThat(carried(player, GOBBALL_MASK)).as("on the hat").isZero();
        }
    }

    /** Les espèces de la carte, dont les groupes sont tirés au hasard : plusieurs tirages, pour les voir presque toutes. */
    private static Set<Integer> speciesOn(TestPlayer player, int map) throws Exception {
        Set<Integer> species = new HashSet<>();
        for (int draw = 0; draw < DRAWS; draw++) {
            groupsIn(goTo(player, map, TestPlayer.PLAYER_CELL)).stream()
                    .flatMap(group -> Stream.of(group[4].split(","))).map(Integer::valueOf).forEach(species::add);
            player.command("MOBRELOAD");
        }
        return species;
    }
}
