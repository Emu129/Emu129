package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Les succès du client Retro : obtenus en jouant, et leur récompense réclamée une seule fois. */
class AchievementJourneyTest extends EndToEndTest {

    /** « Niveau 60 », sans récompense ; un nouveau personnage est au niveau 42. */
    private static final int LEVEL_60 = 546;
    /** Milimilou, gardien du donjon d'Incarnam, et le succès « Duo » contre lui à partir du niveau 10. */
    private static final int GUARDIAN = 1001;
    private static final int GUARDIAN_DUO = 4;
    private static final int DUO = 113;

    @Test
    void aLevelEarnsAnAchievementWithoutReward() throws Exception {
        try (TestPlayer player = newPlayer("Collectionneur", 8)) {
            player.client().send("BALEVEL 60", "BD");

            assertThat(player.readThrough("BD"))
                    .anyMatch(message -> message.startsWith("jC" + LEVEL_60 + ';'))
                    .anyMatch(message -> message.startsWith("jS"))
                    .doesNotContain("jR" + LEVEL_60 + ";0");
        }
    }

    @Test
    void aGuardianBringsTheTrialsOfHisAchievements() throws Exception {
        try (TestPlayer player = newPlayer("Chasseur", 8)) {
            player.level(12);
            player.attack(GUARDIAN);
            player.client().send("BAWIN", "BD");
            List<String> victory = player.readThrough("BD");
            assertThat(victory).as("alone, in one turn").contains("GdOK" + DUO, "jR" + GUARDIAN_DUO + ";0")
                    .anyMatch(message -> message.startsWith("jC" + GUARDIAN_DUO + ';'));

            player.client().send("jR" + GUARDIAN_DUO, "BD");
            assertThat(player.readThrough("BD")).contains("jR" + GUARDIAN_DUO + ";1");
            player.client().send("jR" + GUARDIAN_DUO, "BD");
            assertThat(player.readThrough("BD")).as("only once").noneMatch(message -> message.startsWith("jR"));
        }
    }
}
