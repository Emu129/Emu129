package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Les commandes de la console sur les guildes, les camps, les succès, les quêtes et les sanctions, vues par le joueur. */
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
        try (TestPlayer master = newPlayer("Regisseur", IOP); TestPlayer recruit = newPlayer("Apprentie", IOP)) {
            master.command("GUILD NEW Les_Regisseurs");
            assertThat(refused(master, "GUILD NEW Les_Autres")).anyMatch(line -> line.contains("a déjà une guilde"));
            master.command("GUILD ADD Apprentie");
            assertThat(readUntilPrefix(recruit.client(), "gS")).startsWith("gSLes Regisseurs|").endsWith("|0");
            master.command("GUILD RANK 3 Apprentie");
            master.command("GUILD RIGHTS ALL Apprentie");
            master.command("GUILD LEVEL 20");
            master.client().send("BAGUILD INFO", "BD");
            assertThat(master.readThrough("BD")).anyMatch(line -> line.contains("Les Regisseurs : niveau 20, 2 membres"))
                    .anyMatch(line -> line.contains("Apprentie, niveau 42, rang 3, tous les droits, en jeu"));
            master.command("GUILD RENAME Les_Intendants");
            assertThat(readUntilPrefix(recruit.client(), "gSLes Intendants|")).isNotEmpty();
            master.command("GUILD KICK Apprentie");
            readUntilPrefix(recruit.client(), "gKK");
            master.command("GUILD JOIN les_intendants Apprentie");
            master.command("GUILD RANK 1 Apprentie");
            master.command("GUILD DISBAND");
            assertThat(refused(master, "GUILD INFO")).anyMatch(line -> line.contains("n'a pas de guilde"));
        }
    }

    @Test
    void aGradeIsRaisedAsAfterAFight() throws Exception {
        try (TestPlayer player = newPlayer("Gradeur", IOP)) {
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
        try (TestPlayer player = newPlayer("Primee", IOP)) {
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
        try (TestPlayer player = newPlayer("Hatif", IOP)) {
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
        try (TestPlayer player = newPlayer("Flaneur", IOP)) {
            assertThat(refused(player, "UNMERCHANT Flaneur")).anyMatch(line -> line.contains("mode marchand"));
        }
    }

    /** Le panel du client met le joueur visé avant la commande que le maître du jeu finit de taper. */
    @Test
    void aCommandIsAimedAtAPlayer() throws Exception {
        try (TestPlayer master = newPlayer("Viseur", IOP); TestPlayer target = newPlayer("Visee", IOP)) {
            master.command("FOR visee KAMAS 500");
            assertThat(readUntilPrefix(target.client(), "As")).contains("|1000500|");
            assertThat(refused(master, "FOR Personne KAMAS 500")).isNotEmpty();
        }
    }

    @Test
    void aKickedPlayerComesBackButNotABannedOne() throws Exception {
        try (TestPlayer master = newPlayer("Surveillant", IOP)) {
            FakeClient player = newPlayer("Turbulent", IOP).client();
            master.command("KICK Turbulent Insultes");
            assertThat(readUntilPrefix(player, "M0")).isEqualTo("M018|Surveillant;\nInsultes");
            assertThat(player.isClosedByServer()).isTrue();

            FakeClient back = joinGameServer("turbulent");
            master.command("BAN Turbulent");
            assertThat(back.isClosedByServer()).isTrue();
            try (FakeClient login = new FakeClient(servers.loginPort())) {
                assertThat(sendCredentials(login, "turbulent")).isEqualTo("AlEb");
            }

            master.command("UNBAN Turbulent");
            joinGameServer("turbulent").close();
        }
    }

    @Test
    void aPrisonerIsStillThereAfterReconnecting() throws Exception {
        try (TestPlayer master = newPlayer("Cerbere", IOP)) {
            FakeClient player;
            String id;
            TestPlayer prisoner = newPlayer("Captif", IOP);
            id = prisoner.id();
            master.command("JAIL Captif");
            assertThat(readUntilPrefix(prisoner.client(), "GDM")).startsWith("GDM|666|");
            prisoner.client().close();

            player = joinGameServer("captif");
            player.send("AS" + id);
            readUntilPrefix(player, "ASK");
            player.send("GC1");
            assertThat(readUntilPrefix(player, "GDM")).startsWith("GDM|666|");
            master.command("UNJAIL Captif");
            assertThat(readUntilPrefix(player, "GDM")).startsWith("GDM|7411|");
            player.close();
        }
    }
}
