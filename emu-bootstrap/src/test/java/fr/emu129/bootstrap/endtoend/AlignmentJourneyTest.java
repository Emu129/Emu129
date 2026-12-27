package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** La vie d'un citoyen : recruté par sa cité, il agresse un ennemi, range ses ailes puis redevient neutre. */
class AlignmentJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int BONTA_RECRUITER = 180;
    private static final int BRAKMAR_RECRUITER = 183;
    private static final int DESERTION_CLERK = 1041;
    private static final int WOODEN_SWORDS = 42;
    private static final int WOODEN_AXES = 95;
    /** Aux portes d'Astrub : la cité elle-même interdit les agressions. */
    private static final int FIELD = 7559;

    @Test
    void citizensFightForHonourThenOneOfThemDeserts() throws Exception {
        try (TestPlayer bontarian = newPlayer("Bontarien", IOP); TestPlayer brakmarian = newPlayer("Brakmarien", IOP)) {
            enlist(bontarian, BONTA_RECRUITER, WOODEN_SWORDS, 711, 664, 920, "ZC1");
            enlist(brakmarian, BRAKMAR_RECRUITER, WOODEN_AXES, 811, 728, 1031, "ZC18");

            goTo(brakmarian, FIELD, TestPlayer.PLAYER_CELL);
            assertThat(goTo(bontarian, FIELD, TestPlayer.TARGET_CELL)).as("the wings of a first grade")
                    .anyMatch(message -> message.startsWith("GM") && message.contains(";2,0,1,"));

            bontarian.client().send("GA906" + brakmarian.id());
            assertThat(readUntilPrefix(brakmarian.client(), "GA;906"))
                    .isEqualTo("GA;906;" + bontarian.id() + ';' + brakmarian.id());
            readUntilPrefix(brakmarian.client(), "GJK");
            brakmarian.client().send("GQ");
            assertThat(readUntilPrefix(bontarian.client(), "As")).contains("|1~1,1,1,115,0,1|");
            String result = readUntilPrefix(bontarian.client(), "GE");
            assertThat(result.split("\\|")[2]).as("the window shows honour").isEqualTo("1");
            assertThat(result).contains("|2;" + bontarian.id() + ";Bontarien;42;0;0;115;500;115;1;0;0;");

            readUntilPrefix(bontarian.client(), "fC");
            bontarian.client().send("GP*");
            assertThat(readUntilPrefix(bontarian.client(), "GIP")).isEqualTo("GIP5");
            bontarian.client().send("GP-");
            assertThat(readUntilPrefix(bontarian.client(), "As")).contains("|1~1,1,1,110,0,0|");

            desert(bontarian);
        }
    }

    private void enlist(TestPlayer player, int recruiter, int weapon, int question, int answer, int next,
                        String specialization) throws Exception {
        player.command("ITEM " + weapon + " 10");
        talk(player, recruiter, question);
        player.client().send("DR" + question + '|' + answer);
        readUntilPrefix(player.client(), specialization);
        assertAsked(player, next, "enlisted");
    }

    /** Il vient de changer de camp : il doit attendre deux semaines. */
    private void desert(TestPlayer citizen) throws Exception {
        talk(citizen, DESERTION_CLERK, 5519);
        answer(citizen, 5519, 4628, 5522);
        database("test.db").update("UPDATE characters SET aligned_at = 0 WHERE id = ?", Long.valueOf(citizen.id()));

        talk(citizen, DESERTION_CLERK, 5519);
        citizen.client().send("DR5519|4628");
        assertThat(readUntilPrefix(citizen.client(), "DQ")).as("only the price of his grade is offered")
                .startsWith("DQ5521").contains("4643").doesNotContain("4644");
        answer(citizen, 5521, 4643, 5527);
        answer(citizen, 5527, 4653, 5528);
        citizen.client().send("DR5528|4655");
        assertThat(readUntilPrefix(citizen.client(), "ZC")).isEqualTo("ZC0");
        assertThat(readUntilPrefix(citizen.client(), "As")).contains("|0~0,0,0,0,0,0|");
    }
}
