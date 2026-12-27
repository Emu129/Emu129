package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Les commandes de la console sur les guildes, les camps, les succès et les quêtes, vues par le client du joueur. */
class AdminJourneyTest extends EndToEndTest {

    private static final int IOP = 8;
    /** « Niveau 100 » : un nouveau personnage est au niveau 42. */
    private static final int LEVEL_100 = 548;

    private static List<String> refused(TestPlayer player, String command) throws Exception {
        player.client().send("BA" + command, "BD");
        List<String> reply = player.readThrough("BD");
        assertThat(reply).as(command).noneMatch(message -> message.startsWith("BAT2"));
        return reply;
    }

    @Test
    void aGameMasterRunsAGuildFromTheConsole() throws Exception {
        try (TestPlayer master = newPlayer("Intendant", IOP); TestPlayer recruit = newPlayer("Novice", IOP)) {
            master.command("GUILD NEW Les_Intendants");
            assertThat(refused(master, "GUILD NEW Les_Autres")).anyMatch(line -> line.contains("a déjà une guilde"));
            master.command("GUILD ADD Novice");
            assertThat(readUntilPrefix(recruit.client(), "gS")).startsWith("gSLes Intendants|").endsWith("|0");
            master.command("GUILD RANK 3 Novice");
            master.command("GUILD RIGHTS ALL Novice");
            master.command("GUILD LEVEL 20");
            master.client().send("BAGUILD INFO", "BD");
            assertThat(master.readThrough("BD")).anyMatch(line -> line.contains("Les Intendants : niveau 20, 2 membres"))
                    .anyMatch(line -> line.contains("Novice, niveau 42, rang 3, tous les droits, en jeu"));
            master.command("GUILD RENAME Les_Gardiens");
            assertThat(readUntilPrefix(recruit.client(), "gSLes Gardiens|")).isNotEmpty();
            master.command("GUILD KICK Novice");
            readUntilPrefix(recruit.client(), "gKK");
            master.command("GUILD JOIN les_gardiens Novice");
            master.command("GUILD RANK 1 Novice");
            master.command("GUILD DISBAND");
            assertThat(refused(master, "GUILD INFO")).anyMatch(line -> line.contains("n'a pas de guilde"));
        }
    }

    @Test
    void aGradeIsRaisedAsAfterAFight() throws Exception {
        try (TestPlayer player = newPlayer("Milicien", IOP)) {
            assertThat(refused(player, "GRADE 3")).anyMatch(line -> line.contains("est neutre"));
            player.command("ALIGN 1");
            player.client().send("BAGRADE 3", "BD");
            assertThat(player.readThrough("BD")).anyMatch(line -> line.startsWith("As") && line.contains("|1~1,1,3,1500,"))
                    .anyMatch(line -> line.startsWith("BAT2") && line.contains("grade 3, 1500 honneur"));
            player.command("GRADE UP");
            player.command("GRADE DOWN");
            player.command("ALIGN INFO");
            refused(player, "GRADE 3");
            refused(player, "GRADE 11");
        }
    }

    @Test
    void achievementsAreFoundGrantedAndTakenBack() throws Exception {
        try (TestPlayer player = newPlayer("Laureat", IOP)) {
            player.client().send("BAACHIEVEMENT niveau 100", "BD");
            assertThat(player.readThrough("BD")).anyMatch(line -> line.contains(LEVEL_100 + " : Niveau 100"));
            player.client().send("BAACHIEVEMENT " + LEVEL_100, "BD");
            assertThat(player.readThrough("BD")).anyMatch(line -> line.startsWith("jC" + LEVEL_100 + ';'))
                    .anyMatch(line -> line.startsWith("BAT2"));
            player.command("ACHIEVEMENTS");
            player.command("UNACHIEVEMENT " + LEVEL_100);
            refused(player, "UNACHIEVEMENT " + LEVEL_100);
        }
    }

    @Test
    void aQuestIsFinishedStepByStep() throws Exception {
        try (TestPlayer player = newPlayer("Presse", IOP)) {
            refused(player, "QUESTNEXT 183");
            player.command("QUEST 183");
            for (int step = 0; step < 50 && !finished(player); step++) {
                player.command("QUESTNEXT 183");
            }
            assertThat(finished(player)).isTrue();
            refused(player, "QUESTNEXT 183");
        }
    }

    private static boolean finished(TestPlayer player) throws Exception {
        player.client().send("BAQUESTS", "BD");
        return player.readThrough("BD").stream().anyMatch(line -> line.contains("quête 183 : terminée"));
    }

    @Test
    void onlyAStandingMerchantIsClosed() throws Exception {
        try (TestPlayer player = newPlayer("Badaud", IOP)) {
            assertThat(refused(player, "UNMERCHANT Badaud")).anyMatch(line -> line.contains("mode marchand"));
        }
    }
}
