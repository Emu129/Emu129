package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** Les quêtes d'Incarnam jouées par un faux client, du premier dialogue à la récompense, sur la vraie base monde. */
class IncarnamQuestsTest extends EndToEndTest {

    private static final int IOP = 8;
    private static final int START_MAP = 7411;

    private final JdbcTemplate world = database("world.db");

    @Test
    void theTrainerSendsEachBreedToItsFirstFight() throws Exception {
        try (TestPlayer iop = newPlayer("Debutant", IOP)) {
            talk(iop, 843, 3540);
            answer(iop, 3540, 3135, 3557);
            leave(iop, 3557, 3120);
            defeat(iop, 973);
            talk(iop, 843, 3548);
            assertFinished(iop, 172);
            talk(iop, 843, 3549);
        }
    }

    @Test
    void theItemsAskedForAreTakenAndRewarded() throws Exception {
        try (TestPlayer iop = newPlayer("Livreur", IOP)) {
            talk(iop, 846, 3567);
            answer(iop, 3567, 3150, 3568);
            answer(iop, 3568, 3152, 3569);
            leave(iop, 3569, 3154);
            talk(iop, 846, 3678);
            iop.command("ITEM 384 3");
            talk(iop, 846, 3571);
            talk(iop, 846, 3685);
            goTo(iop, 10307, 294);
            assertFinished(iop, 173);

            // Le contremaître attend les objets que Potan demande.
            talk(iop, 848, 3589);
            leave(iop, 3589, 3174);
            iop.command("ITEM 303 10");
            talk(iop, 849, 3605);
            assertFinished(iop, 175);
            talk(iop, 848, 3594);

            talk(iop, 850, 3606);
            answer(iop, 3606, 3193, 3607);
            leave(iop, 3607, 3195);
            iop.command("ITEM 459");
            talk(iop, 850, 3608);
            assertFinished(iop, 176);

            talk(iop, 870, 3718);
            leave(iop, 3718, 3258);
            iop.command("ITEM 311 4");
            talk(iop, 870, 3719);
            assertFinished(iop, 185);

            talk(iop, 887, 3832);
            leave(iop, 3832, 3363);
            iop.command("ITEM 884 2");
            talk(iop, 887, 3844);
            assertFinished(iop, 199);

            // Anta Brok ne propose rien à qui ne porte pas l'objet qu'il cherche.
            talk(iop, 874, 3860);
            iop.command("ITEM 8546");
            talk(iop, 874, 3802);
            answer(iop, 3802, 3339, 3804);
            answer(iop, 3804, 3345, 3805);
            answer(iop, 3805, 3344, 3806);
            leave(iop, 3806, 3342);
            talk(iop, 874, 3811);
            iop.command("ITEM 421 5").command("ITEM 303 10").command("ITEM 1782").command("ITEM 289 10");
            talk(iop, 874, 3808);
            assertFinished(iop, 192);
        }
    }

    @Test
    void theMilitiaHandsOutItsMissionsOneAfterTheOther() throws Exception {
        try (TestPlayer iop = newPlayer("Milicien", IOP)) {
            talk(iop, 847, 3573);
            answer(iop, 3573, 3158, 3575);
            leave(iop, 3575, 3159);
            defeat(iop, 976, 974, 971, 980);
            talk(iop, 847, 3577);
            assertFinished(iop, 174);

            int[][] missions = {{196, 976, 977, 975}, {195, 979, 980, 981}, {178, 998, 998, 983}, {197, 996, 996}};
            for (int[] mission : missions) {
                talk(iop, 854, 3629);
                answer(iop, 3629, 3205, 3633);
                leave(iop, 3633, 3207);
                talk(iop, 854, 3767);
                defeat(iop, Arrays.copyOfRange(mission, 1, mission.length));
                talk(iop, 854, 3770);
                assertFinished(iop, mission[0]);
            }
            talk(iop, 854, 3765);
        }
    }

    @Test
    void theNhinFamilySendsThePlayerFromOneNpcToTheNext() throws Exception {
        try (TestPlayer iop = newPlayer("Voyageur", IOP)) {
            talk(iop, 855, 3636);
            leave(iop, 3636, 3208);
            talk(iop, 855, 3688);
            talk(iop, 860, 3674);
            talk(iop, 861, 3690);
            talk(iop, 862, 3691);
            talk(iop, 855, 3635);
            assertFinished(iop, 179);

            talk(iop, 855, 3637);
            answer(iop, 3637, 3240, 3681);
            talk(iop, 858, 3683);
            talk(iop, 859, 3682);
            talk(iop, 848, 3684);
            talk(iop, 855, 3638);
            assertFinished(iop, 180);

            talk(iop, 857, 3654);
            talk(iop, 856, 3646);
            answer(iop, 3646, 3214, 3647);
            answer(iop, 3647, 3216, 3648);
            answer(iop, 3648, 3217, 3649);
            answer(iop, 3649, 3218, 3650);
            answer(iop, 3650, 3219, 3651);
            answer(iop, 3651, 3221, 3652);
            leave(iop, 3652, 3222);
            talk(iop, 857, 3655);
            answer(iop, 3655, 3223, 3656);
            // Posteur remet la lettre que Pipelette attend.
            answer(iop, 3656, 3224, 3657);
            talk(iop, 857, 3653);
            talk(iop, 858, 3659);
            assertFinished(iop, 181);

            talk(iop, 857, 3660);
            answer(iop, 3660, 3227, 3661);
            answer(iop, 3661, 3229, 3662);
            answer(iop, 3662, 3230, 3663);
            answer(iop, 3663, 3231, 3664);
            talk(iop, 859, 3666);
            assertFinished(iop, 182);
        }
    }

    @Test
    void npcsThrowTheirMonsterAtThePlayer() throws Exception {
        try (TestPlayer iop = newPlayer("Cogneur", IOP)) {
            talk(iop, 880, 3797);
            fightFrom(iop, 3797, 3335, false);
            // Un combat perdu se redemande : la quête reste en cours.
            assertThat(isFinished(iop, 191)).isFalse();
            talk(iop, 880, 3800);
            fightFrom(iop, 3800, 3336, true);
            assertFinished(iop, 191);
            talk(iop, 880, 3799);

            talk(iop, 884, 3813);
            fightFrom(iop, 3813, 3349, true);
            talk(iop, 884, 3815);
            assertFinished(iop, 193);
            talk(iop, 884, 3818);
        }
    }

    @Test
    void theOtherQuestsOfIncarnamCanBeFinishedToo() throws Exception {
        try (TestPlayer iop = newPlayer("Curieux", IOP)) {
            talk(iop, 871, 3726);
            answer(iop, 3726, 3267, 3727);
            answer(iop, 3727, 3270, 3728);
            leave(iop, 3728, 3272);
            talk(iop, 870, 3730);
            assertFinished(iop, 186);

            talk(iop, 876, 3771);
            leave(iop, 3771, 3398);
            talk(iop, 876, 3772);
            defeat(iop, 999);
            assertFinished(iop, 188);

            talk(iop, 879, 3791);
            answer(iop, 3791, 3328, 3792);
            leave(iop, 3792, 3330);
            talk(iop, 879, 3793);
            assertFinished(iop, 189);

            talk(iop, 878, 3786);
            answer(iop, 3786, 3323, 3787);
            leave(iop, 3787, 3325);
            talk(iop, 878, 3789);
            goTo(iop, 10347, 200);
            talk(iop, 878, 3788);
            assertFinished(iop, 190);
            leave(iop, 3788, 3347);
            talk(iop, 872, 3814);
            talk(iop, 878, 3817);
            assertFinished(iop, 194);

            // Devant la grotte seulement : aux portes du donjon, Ma'ster Donge garde ses propres questions.
            talkOn(iop, 10359, 886, 3828);
            talkOn(iop, 10352, 886, 3823);
            answer(iop, 3823, 3353, 3824);
            answer(iop, 3824, 3355, 3826);
            leave(iop, 3826, 3356);
            talkOn(iop, 10364, 886, 3829);
            defeat(iop, 1001);
            talkOn(iop, 10364, 886, 3830);
            assertFinished(iop, 198);

            talk(iop, 891, 3850);
            answer(iop, 3850, 3389, 3851);
            leave(iop, 3851, 3390);
            assertFinished(iop, 200);
            talk(iop, 891, 3855);
        }
    }

    private void talk(TestPlayer player, int npc, int expectedQuestion) throws Exception {
        int map = world.queryForObject("SELECT MIN(map_id) FROM npc_placements WHERE template_id = ?", Integer.class,
                npc);
        talkOn(player, map, npc, expectedQuestion);
    }

    /** Rejoint ce PNJ et lui parle : il doit accueillir le joueur par cette question. */
    private void talkOn(TestPlayer player, int map, int npc, int expectedQuestion) throws Exception {
        player.client().send("DV");
        int cell = world.queryForObject("SELECT cell_id FROM npc_placements WHERE map_id = ? AND template_id = ?",
                Integer.class, map, npc);
        String actorId = goTo(player, map, cell).stream()
                .filter(message -> message.startsWith("GM"))
                .flatMap(message -> Arrays.stream(message.split("\\|")))
                .map(actor -> actor.split(";"))
                .filter(actor -> actor.length > 5 && actor[4].equals(String.valueOf(npc)) && actor[5].startsWith("-4"))
                .map(actor -> actor[3])
                .findFirst().orElseThrow(() -> new AssertionError("NPC " + npc + " not on map " + map));
        player.client().send("DC" + actorId);
        assertAsked(player, expectedQuestion, "NPC " + npc);
    }

    private static void answer(TestPlayer player, int question, int answer, int nextQuestion) throws Exception {
        player.client().send("DR" + question + '|' + answer);
        assertAsked(player, nextQuestion, "answer " + answer);
    }

    private static void assertAsked(TestPlayer player, int question, String cause) throws Exception {
        String asked = readUntilPrefix(player.client(), "DQ");
        assertThat(asked.split("[;|]")[0]).as(cause).isEqualTo("DQ" + question);
    }

    /** Donne une réponse qui ferme le dialogue. */
    private static void leave(TestPlayer player, int question, int answer) throws Exception {
        player.client().send("DR" + question + '|' + answer);
        assertThat(player.readThrough("DV")).as("answer " + answer).noneMatch(message -> message.startsWith("DQ"));
    }

    /** Rejoint cette carte et demande qui s'y trouve, comme le client. */
    private static List<String> goTo(TestPlayer player, int map, int cell) throws Exception {
        player.command("TELEPORT " + map + ' ' + cell);
        player.client().send("GI");
        return player.readThrough("GDK");
    }

    /** Vainc ces monstres en un seul combat, sur la carte de départ. */
    private static void defeat(TestPlayer player, int... monsters) throws Exception {
        goTo(player, START_MAP, TestPlayer.PLAYER_CELL);
        player.attack(monsters);
        player.command("WIN");
    }

    private static void fightFrom(TestPlayer player, int question, int answer, boolean won) throws Exception {
        leave(player, question, answer);
        readUntilPrefix(player.client(), "GJK");
        player.client().send("GR1");
        player.awaitTurn();
        if (won) {
            player.command("WIN");
        } else {
            player.client().send("GQ");
            readUntilPrefix(player.client(), "GV");
        }
    }

    private static void assertFinished(TestPlayer player, int quest) throws Exception {
        assertThat(isFinished(player, quest)).as("quest " + quest + " finished").isTrue();
    }

    /** D'après le journal de quêtes que voit le joueur : « quête;terminée;position ». */
    private static boolean isFinished(TestPlayer player, int quest) throws Exception {
        player.client().send("QL");
        List<String> journal = List.of(readUntilPrefix(player.client(), "QL").split("\\|"));
        return journal.stream().anyMatch(entry -> entry.startsWith(quest + ";1"));
    }
}
