package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.in.bot.ManageBotsUseCase;
import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.bot.BotHabits;
import fr.emu129.domain.bot.BotPopulation;
import fr.emu129.domain.bot.BotSettings;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.character.Breed;

/** Un joueur parmi les bots : il les voit arriver, ils déclinent ses propositions, et partent tous quand on les coupe. */
class BotJourneyTest extends EndToEndTest {

    private final JdbcTemplate save = database("test.db");

    @Autowired
    private ManageBotsUseCase bots;

    @AfterEach
    void switchOff() {
        bots.switchTo(false);
        bots.renew();
    }

    @Test
    void aPlayerMeetsBots() throws Exception {
        int characters = save.queryForObject("SELECT COUNT(*) FROM characters", Integer.class);
        try (TestPlayer player = newPlayer("Badaude", 8)) {
            assertThat(bots.change(new BotSettings(true, new BotPopulation(BotPopulation.Mode.FIXED, 200, 0, 200,
                    BotPopulation.allDay()), Map.of(BotZone.ASTRUB, 1), Map.of(BotActivity.STROLL, 1), 20, 60,
                    EnumSet.allOf(Breed.class), false, BotHabits.DEFAULT))).isEmpty();
            String[] bot = readUntilItComes(player, "GM|+").stream().filter(message -> message.startsWith("GM|+"))
                    .findFirst().orElseThrow().substring("GM|+".length()).split(";");
            String id = bot[3];
            assertThat(Long.parseLong(id)).isGreaterThanOrEqualTo(1_900_000_000L);
            assertThat(bot[4]).matches("[A-Z][a-z]+(-[A-Z][a-z]+)?");

            player.client().send("ER1|" + id);
            assertThat(readUntilPrefix(player.client(), "ERK")).isEqualTo("ERK" + player.id() + '|' + id + "|1");
            assertThat(readUntilPrefix(player.client(), "EV")).isEqualTo("EV");
            player.client().send("PI" + bot[4]);
            assertThat(readUntilPrefix(player.client(), "PIK")).contains(bot[4]);
            assertThat(readUntilPrefix(player.client(), "PR")).isEqualTo("PR");

            assertThat(bots.status().bots()).isNotEmpty();
            bots.switchTo(false);
            assertThat(readUntilPrefix(player.client(), "GM|-")).startsWith("GM|-19");
            assertThat(bots.status().bots()).isEmpty();
        }
        assertThat(save.queryForObject("SELECT COUNT(*) FROM characters", Integer.class)).isEqualTo(characters + 1);
    }

    @Test
    void aBotJoinsTheFightOfAPlayerWhoAsksForHelp() throws Exception {
        Dummy dummy = Dummy.create(database("world.db"), 60, 1000, 0);
        try (TestPlayer player = newPlayer("Bagarreuse", 8).level(60)) {
            assertThat(bots.change(new BotSettings(true, new BotPopulation(BotPopulation.Mode.FIXED, 200, 0, 200,
                    BotPopulation.allDay()), Map.of(BotZone.ASTRUB, 1), Map.of(BotActivity.STROLL, 1), 55, 65,
                    EnumSet.allOf(Breed.class), false, BotHabits.DEFAULT.helping(1)))).isEmpty();
            readUntilItComes(player, "GM|+");

            player.meet(List.of(TestPlayer.PLAYER_CELL, TestPlayer.PLAYER_CELL - 1), dummy.monsterId());
            player.client().send("fH");
            List<String> fight = readUntilItComes(player, "GR119");
            assertThat(fight).as("on his side of the placement").anyMatch(message -> message.startsWith("GM|+")
                    && message.contains(";19000"));
        }
    }

    @Test
    void botsComeWhenAPlayerCallsThemAndFightAtHisSide() throws Exception {
        Dummy dummy = Dummy.create(database("world.db"), 60, 1000, 0);
        try (TestPlayer player = newPlayer("Meneuse", 8).level(60)) {
            assertThat(bots.change(new BotSettings(true, new BotPopulation(BotPopulation.Mode.FIXED, 200, 0, 200,
                    BotPopulation.allDay()), Map.of(BotZone.TAINELA, 1), Map.of(BotActivity.STROLL, 1), 55, 65,
                    EnumSet.allOf(Breed.class), false, BotHabits.DEFAULT.helping(0)))).isEmpty();
            for (int attempt = 0; attempt < 60 && bots.status().bots().size() < 3; attempt++) {
                Thread.sleep(500);
            }
            player.client().send("BM*|venez 2|");
            readUntilItComes(player, "cMK|19000");

            player.meet(List.of(TestPlayer.PLAYER_CELL, TestPlayer.PLAYER_CELL - 1), dummy.monsterId());
            assertThat(readUntilItComes(player, "GR119")).as("nobody asked for help").isNotEmpty();
        }
    }

    @Test
    void aBotInvitedInAPartyFollowsIntoADungeon() throws Exception {
        try (TestPlayer player = newPlayer("Exploratrice", 8).level(60)) {
            assertThat(bots.change(new BotSettings(true, new BotPopulation(BotPopulation.Mode.FIXED, 200, 0, 200,
                    BotPopulation.allDay()), Map.of(BotZone.ASTRUB, 1), Map.of(BotActivity.STROLL, 1), 55, 65,
                    EnumSet.of(Breed.ENIRIPSA), false, BotHabits.DEFAULT))).isEmpty();
            for (int attempt = 0; attempt < 60 && bots.status().bots().size() < 3; attempt++) {
                Thread.sleep(500);
            }
            player.client().send("BM*|cherche un soin|");
            String[] healer = readUntilItComes(player, "cMK|19000").stream().filter(message -> message.startsWith("cMK|19000"))
                    .findFirst().orElseThrow().split("\\|");
            player.client().send("PI" + healer[2]);
            readUntilItComes(player, "PCK");

            player.command("DUNGEON bouftou");
            List<String> room = new ArrayList<>();
            for (int attempt = 0; attempt < 20 && room.stream().noneMatch(message -> message.startsWith("GM|+")
                    && message.contains(";" + healer[1] + ";")); attempt++) {
                room.addAll(readUntilItComes(player, "GM|+"));
            }
            assertThat(room).as("in the first room").anyMatch(message -> message.startsWith("GM|+")
                    && message.contains(";" + healer[1] + ";"));
        }
    }

    /**
     * Les bots arrivent peu à peu, pas tous sur cette carte, et prennent leur temps : le joueur demande l'heure en les
     * attendant, pour ne pas rester muet.
     */
    private static List<String> readUntilItComes(TestPlayer player, String prefix) throws Exception {
        List<String> read = new ArrayList<>();
        for (int attempt = 0; attempt < 60; attempt++) {
            player.client().send("BD");
            read.addAll(player.readThrough("BD"));
            if (read.stream().anyMatch(message -> message.startsWith(prefix))) {
                return read;
            }
            Thread.sleep(500);
        }
        throw new AssertionError("no " + prefix + " in " + read);
    }
}
