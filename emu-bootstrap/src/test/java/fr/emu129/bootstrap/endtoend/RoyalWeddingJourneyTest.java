package fr.emu129.bootstrap.endtoend;

import org.junit.jupiter.api.Test;

/** Mariage royal d'Amakna : l'un sert l'intendant du roi jusqu'à la cérémonie, l'autre les Roublards jusqu'à l'attentat. */
class RoyalWeddingJourneyTest extends QuestPlaythroughTest {

    private static final int SRAM = 4;
    private static final int RIGAL = 45;
    private static final int SHIKA = 54;
    private static final int BOUDE = 82;
    private static final int VIL = 84;
    private static final int LILY = 134;
    private static final int UBA = 166;
    private static final int KANDE = 167;
    private static final int BOFF = 168;
    private static final int VID = 169;
    private static final int BENN = 170;
    private static final int FERAYEUR = 296;
    private static final int PARO = 315;
    private static final int SBAB = 335;
    private static final int PANDAWUSHU = 664;
    private static final int KLAKO = 771;
    private static final int YSE = 893;
    private static final int SETH = 894;
    private static final int LAVALSS = 897;
    private static final int AL = 900;
    private static final int NOBLE = 902;
    private static final int LADY = 903;
    private static final int PRINCE = 904;
    private static final int BOB = 906;
    private static final int DEAUJ = 907;
    private static final int LELISDANLA = 911;

    @Test
    void aLoyalSubjectLeadsThePrinceToTheAltar() throws Exception {
        try (TestPlayer player = newPlayer("Loyale", SRAM)) {
            player.level(200);
            findTheLair(player);

            talk(player, YSE, 3899);
            fightFrom(player, 3899, 3447, true);
            talk(player, LAVALSS, 3897);
            answer(player, 3897, 3442, 3898);
            answer(player, 3898, 3450, 3903);
            assertFinished(player, 211);

            talk(player, LAVALSS, 3909);
            answer(player, 3909, 3452, 3910);
            answer(player, 3910, 3453, 3911);
            talk(player, FERAYEUR, 3918);
            talk(player, LAVALSS, 4057);
            leave(player, 4057, 3467);
            talk(player, PRINCE, 3983);
            assertFinished(player, 215);

            answer(player, 3983, 3478, 3985);
            fightFrom(player, 3985, 3519, true);
            talk(player, PRINCE, 3986);
            answer(player, 3986, 3481, 3987);
            answer(player, 3987, 3482, 3988);
            talk(player, PRINCE, 4041);
            fightFrom(player, 4041, 3515, true);
            talk(player, PRINCE, 3990);
            assertFinished(player, 221);

            gatherTheSuite(player);

            talk(player, LAVALSS, 4035);
            answer(player, 4035, 3526, 4036);
            player.command("ITEM 361 10").command("ITEM 654 10");
            talk(player, LAVALSS, 4036);
            answer(player, 4036, 3520, 4091);
            talk(player, PARO, 4092);
            leave(player, 4092, 3522);
            talk(player, LAVALSS, 4040);
            assertFinished(player, 224);

            standInForThePrince(player);
        }
    }

    @Test
    void aTraitorPlotsWithTheRogues() throws Exception {
        try (TestPlayer player = newPlayer("Traitresse", SRAM)) {
            player.level(200).command("KAMAS 30000");
            findTheLair(player);

            talk(player, YSE, 3899);
            answer(player, 3899, 3446, 3900);
            assertFinished(player, 211);
            talk(player, LAVALSS, 3897);
            leave(player, 3897, 3441);

            talk(player, VIL, 3921);
            leave(player, 3921, 3434);
            talk(player, PARO, 3931);
            answer(player, 3931, 3455, 3932);
            leave(player, 3932, 3457);
            player.command("ITEM 643 10");
            talk(player, PARO, 3934);
            talk(player, VIL, 3923);
            leave(player, 3923, 3529);
            talk(player, LILY, 3935);
            talk(player, VIL, 3924);
            assertFinished(player, 216);

            poseAsThePrince(player);

            talk(player, VIL, 3957);
            leave(player, 3957, 3463);
            talk(player, SHIKA, 3982);
            fightFrom(player, 3982, 3509, true);
            talk(player, VIL, 3958);
            talk(player, KLAKO, 3960);
            leave(player, 3960, 3518);
            talk(player, VIL, 3959);
            leave(player, 3959, 3525);
            assertFinished(player, 218);

            talk(player, VIL, 3961);
            leave(player, 3961, 3463);
            player.command("ITEM 2151 1");
            talk(player, VIL, 3963);
            answer(player, 3963, 3516, 3965);
            assertFinished(player, 219);

            talk(player, VIL, 3966);
            leave(player, 3966, 3463);
            talk(player, BOB, 3976);
            answer(player, 3976, 3473, 3977);
            answer(player, 3977, 3474, 3978);
            answer(player, 3978, 3475, 3980);
            answer(player, 3980, 3477, 3979);
            talk(player, LADY, 3950);
            fightFrom(player, 3950, 3469, true);
            assertFinished(player, 220);
        }
    }

    /** « Le Guide du Roublard » et « Crypte Honnie », jusqu'à l'accord de Vil Smisse. */
    private void findTheLair(TestPlayer player) throws Exception {
        talk(player, YSE, 3865);
        answer(player, 3865, 3410, 3866);
        answer(player, 3866, 3418, 3869);
        answer(player, 3869, 3416, 3868);
        leave(player, 3868, 3414);
        talk(player, RIGAL, 98);
        answer(player, 98, 153, 185);
        answer(player, 185, 158, 191);
        talk(player, YSE, 3871);
        goTo(player, 1174, TestPlayer.PLAYER_CELL);
        talk(player, YSE, 3872);
        assertFinished(player, 208);

        talk(player, SETH, 3873);
        answer(player, 3873, 3421, 3874);
        leave(player, 3874, 3423);
        for (int crypt : new int[] {1505, 1507, 1503, 1504, 1509}) {
            goTo(player, crypt, TestPlayer.PLAYER_CELL);
        }
        talk(player, SETH, 3877);
        talk(player, AL, 3908);
        talk(player, SETH, 3878);
        talk(player, YSE, 3879);
        talk(player, BOUDE, 3887);
        leave(player, 3887, 3436);
        talk(player, VIL, 3880);
        assertFinished(player, 209);
        answer(player, 3880, 3428, 3881);
        answer(player, 3881, 3430, 3883);
    }

    /** « Suite Woyale ». */
    private void gatherTheSuite(TestPlayer player) throws Exception {
        talk(player, PRINCE, 3992);
        leave(player, 3992, 3487);
        player.command("KAMAS 25000").command("ITEM 2273 1").command("ITEM 643 10");
        talk(player, LELISDANLA, 4014);
        answer(player, 4014, 3505, 4015);
        answer(player, 4015, 3507, 4042);
        talk(player, DEAUJ, 4010);
        leave(player, 4010, 3517);
        talk(player, PARO, 4016);
        answer(player, 4016, 3521, 4017);
        talk(player, DEAUJ, 4012);
        talk(player, PANDAWUSHU, 3993);
        answer(player, 3993, 3492, 3994);
        answer(player, 3994, 3493, 3999);
        fightFrom(player, 3999, 3425, true);
        talk(player, SBAB, 4003);
        answer(player, 4003, 3488, 4004);
        answer(player, 4004, 3499, 4005);
        talk(player, SBAB, 4003);
        answer(player, 4003, 3488, 4004);
        answer(player, 4004, 3501, 4007);
        assertFinished(player, 222);
    }

    /** « Qui veut la peau du Wabbit? ». */
    private void standInForThePrince(TestPlayer player) throws Exception {
        talk(player, PRINCE, 4019);
        fightFrom(player, 4019, 3485, true);
        talk(player, PRINCE, 4024);
        talk(player, UBA, 4026);
        leave(player, 4026, 3467);
        talk(player, VID, 4029);
        talk(player, UBA, 4033);
        player.command("ITEM 2288 10").command("ITEM 305 10").command("ITEM 336 2").command("ITEM 360 20")
                .command("ITEM 361 10").command("ITEM 406 2").command("ITEM 428 50");
        talk(player, UBA, 4034);
        leave(player, 4034, 3530);
        talk(player, NOBLE, 3949);
        answer(player, 3949, 3464, 3948);
        talk(player, LADY, 3950);
        fightFrom(player, 3950, 3471, true);
        assertFinished(player, 225);
        talk(player, PRINCE, 4025);
    }

    /** « Usuwpation d'identité ». */
    private void poseAsThePrince(TestPlayer player) throws Exception {
        talk(player, VIL, 3941);
        leave(player, 3941, 3460);
        talk(player, UBA, 3942);
        leave(player, 3942, 3467);
        talk(player, BOFF, 3955);
        talk(player, KANDE, 3954);
        talk(player, BENN, 3956);
        talk(player, UBA, 3945);
        player.command("ITEM 336 2").command("ITEM 360 20").command("ITEM 361 10").command("ITEM 406 10")
                .command("ITEM 428 50").command("ITEM 2288 10");
        talk(player, UBA, 3947);
        talk(player, LAVALSS, 3951);
        answer(player, 3951, 3465, 3953);
        assertFinished(player, 217);
    }
}
