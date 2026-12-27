package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Les quêtes d'Incarnam jouées par un faux client, du premier dialogue à la récompense, sur la vraie base monde. */
class IncarnamQuestsTest extends QuestPlaythroughTest {

    private static final int IOP = 8;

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

    @ParameterizedTest
    @CsvSource({"Cueilleuse, 3187, 3601, 3192, 3592, 3177, 421, 10, 205, 1182, 1, 202",
        "Faucheuse, 3185, 3599, 3190, 3590, 3175, 289, 10, 206, 285, 5, 203",
        "Pecheuse, 3186, 3600, 3191, 3591, 3176, 1782, 2, 207, 1783, 1, 204"})
    void eachJobHasItsOwnWork(String name, int ask, int lesson, int learn, int order, int accept, int harvest,
                              int harvested, int harvestQuest, int craft, int crafted, int craftQuest)
            throws Exception {
        try (TestPlayer worker = newPlayer(name, IOP)) {
            learnFromTheForeman(worker, ask, lesson, learn);
            talk(worker, 848, order);
            leave(worker, order, accept);
            talk(worker, 848, 3593);
            worker.command("ITEM " + harvest + ' ' + harvested);
            talk(worker, 849, 3605);
            assertFinished(worker, harvestQuest);
            talk(worker, 848, 3594);

            talk(worker, 850, 3606);
            answer(worker, 3606, 3193, 3607);
            leave(worker, 3607, 3195);
            worker.command("ITEM " + craft + ' ' + crafted);
            talk(worker, 850, 3608);
            assertFinished(worker, craftQuest);
        }
    }

    private void learnFromTheForeman(TestPlayer player, int ask, int lesson, int learn) throws Exception {
        talk(player, 849, 3596);
        answer(player, 3596, 3182, 3597);
        answer(player, 3597, ask, lesson);
        answer(player, lesson, learn, 3603);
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

            // Potan n'a de travail que pour qui a appris un métier de son contremaître, qui attend la récolte.
            talk(iop, 848, 3588);
            learnFromTheForeman(iop, 3184, 3598, 3189);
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
}
