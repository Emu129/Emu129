package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Quêtes d'Amakna, d'Astrub et d'Otomaï que seuls les textes du client gardaient. */
class LostQuestsTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int KARTIER = 739;
    private static final int MONABELLA = 742;
    private static final int VERUMACHA = 743;
    private static final int GUEDIN = 744;
    private static final int SQUALE = 745;
    private static final int GEMFE = 746;
    private static final int HARAQUIRI = 740;
    private static final int KOKA = 808;
    private static final int KLAKO = 771;
    private static final int MISTER_EL = 819;
    private static final int MADAME_EL = 820;
    private static final int PAINDEP = 821;
    private static final int MARIE_ZOTO = 822;
    private static final int FRED_AUSTERE = 823;
    private static final int JORG_DY = 824;
    private static final int POL_BOKUZ = 825;
    private static final int MOUSS_BOUFF = 826;
    private static final int KRAZYBWORK = 831;
    private static final int BWORKNROLL = 833;
    private static final int GOBIERE = 836;
    private static final int PLASTIK = 837;
    private static final int GRANKROK = 841;
    private static final int DOCTOR_NAUH = 930;
    private static final int JEAN_NAUH = 932;
    private static final int NIBE = 486;
    private static final int MAGE_AX = 726;
    private static final int SEL_DAWA = 1225;
    private static final int PANDALE = 1226;
    private static final int PHIL_ARTHUR = 1227;

    @Test
    void thePortOfMadrestamPlaysItsRomance() throws Exception {
        try (TestPlayer player = newPlayer("Galante", IOP)) {
            finish(player, 132);
            finish(player, 134);
            talk(player, MONABELLA, 3108);
            supply(player, 133);
            talk(player, KARTIER, 3064);
            leave(player, 3064, 2726);
            talk(player, KARTIER, 3065);
            talk(player, KARTIER, 3066);
            talk(player, MONABELLA, 3070);
            leave(player, 3070, 2727);
            talk(player, KARTIER, 3067);
            talk(player, VERUMACHA, 3071);
            answer(player, 3071, 2728, 3072);
            talk(player, KARTIER, 3068);
            // Il prend la bière la fois suivante.
            talk(player, KARTIER, 3068);
            talk(player, GUEDIN, 3073);
            leave(player, 3073, 2734);
            assertFinished(player, 133);
            talk(player, KARTIER, 3069);

            talk(player, SQUALE, 3084);
            answer(player, 3084, 2732, 3164);
            talk(player, SQUALE, 3164);
            supply(player, 135, 8480);
            talk(player, SQUALE, 3085);
            assertThat(carried(player, 8480)).as("bootlicking potion").isEqualTo(1);
            talk(player, MONABELLA, 3089);
            talk(player, SQUALE, 3086);
            talk(player, HARAQUIRI, 3090);
            assertThat(carried(player, 8480)).isZero();
            talk(player, SQUALE, 3087);
            assertFinished(player, 135);

            talk(player, MONABELLA, 3101);
            answer(player, 3101, 2737, 3102);
            talkOn(player, 1000, GEMFE, 3109);
            talk(player, MONABELLA, 3103);
            goTo(player, 9030, 200);
            talk(player, MONABELLA, 3104);
            supply(player, 137);
            talk(player, MONABELLA, 3105);
            talk(player, MONABELLA, 3106);
            assertFinished(player, 137);
        }
    }

    @Test
    void kokaDekolakAndKlakoSendPlayersToTheKoalaks() throws Exception {
        try (TestPlayer player = newPlayer("Muletiere", IOP)) {
            talk(player, KOKA, 3336);
            player.level(85);
            fetchForKoka(player, 148, 3331, 2976, 3333);
            assertThat(carried(player, 281)).as("reward").isEqualTo(2);
            fetchForKoka(player, 149, 3337, 2978, 3338);
            fetchForKoka(player, 150, 3339, 3004, 3340);

            talk(player, KLAKO, 3160);
            leave(player, 3160, 2782);
            goTo(player, 8950, 200);
            assertFinished(player, 129);
        }
    }

    private void fetchForKoka(TestPlayer player, int quest, int offer, int accept, int thanks) throws Exception {
        talk(player, KOKA, offer);
        leave(player, offer, accept);
        talk(player, KOKA, 3334);
        supply(player, quest);
        talk(player, KOKA, thanks);
        assertFinished(player, quest);
    }

    @Test
    void theElChildrenAreTradedForAFiltounga() throws Exception {
        try (TestPlayer player = newPlayer("Gretel", IOP)) {
            assertThat(greet(player, 10232, PAINDEP)).startsWith("DQ3440").doesNotContain("3043");
            talk(player, MISTER_EL, 3430);
            answer(player, 3430, 3039, 3431);
            talk(player, MADAME_EL, 3432);
            answer(player, 3432, 3041, 3433);
            talk(player, FRED_AUSTERE, 3434);
            talk(player, MARIE_ZOTO, 3435);
            talk(player, JORG_DY, 3438);
            goTo(player, 10233, 200);
            talk(player, PAINDEP, 3440);
            answer(player, 3440, 3043, 3441);
            answer(player, 3441, 3044, 3442);
            leave(player, 3442, 3045);
            talk(player, POL_BOKUZ, 3443);
            talk(player, MOUSS_BOUFF, 3445);
            answer(player, 3445, 3047, 3446);
            talk(player, POL_BOKUZ, 3448);
            supply(player, 158, 8497, 8508);
            talk(player, POL_BOKUZ, 3449);
            talk(player, MOUSS_BOUFF, 3450);
            assertThat(carried(player, 8497)).as("recipe given back").isZero();
            talk(player, POL_BOKUZ, 3452);
            talk(player, PAINDEP, 3453);
            assertFinished(player, 158);
            talk(player, MISTER_EL, 3426);
        }
    }

    @Test
    void krazybworkBecomesStupidAgain() throws Exception {
        try (TestPlayer player = newPlayer("Marteau", IOP)) {
            talk(player, KRAZYBWORK, 3484);
            answer(player, 3484, 3066, 3485);
            answer(player, 3485, 3075, 3487);
            answer(player, 3487, 3076, 3488);
            answer(player, 3488, 3087, 3489);
            answer(player, 3489, 3078, 3490);
            assertThat(greet(player, 10244, KRAZYBWORK)).startsWith("DQ3483");
            fightFrom(player, 3483, 3071, true);
            talk(player, KRAZYBWORK, 3491);
            assertFinished(player, 164);
            assertThat(carried(player, 8527)).as("Gobtrotters").isEqualTo(1);
        }
    }

    @Test
    void titiIsTakenToHisMasterOrSoldOnTheWay() throws Exception {
        try (TestPlayer loyal = newPlayer("Chaperonne", IOP); TestPlayer greedy = newPlayer("Vendeuse", IOP)) {
            takeTitiAway(loyal, 3107);
            fightFrom(loyal, 3529, 3104, true);
            talk(loyal, BWORKNROLL, 3532);
            leave(loyal, 3532, 3101);
            assertThat(carried(loyal, 8521)).isZero();
            talk(loyal, PLASTIK, 3525);
            leave(loyal, 3525, 3109);
            assertFinished(loyal, 167);

            int kamas = kamas(greedy);
            takeTitiAway(greedy, 3106);
            answer(greedy, 3529, 3110, 3530);
            assertThat(kamas(greedy)).isEqualTo(kamas + 1573 + 10000);
            assertThat(carried(greedy, 8521)).isZero();
            assertFinished(greedy, 167);
        }
    }

    private void takeTitiAway(TestPlayer player, int accept) throws Exception {
        talk(player, PLASTIK, 3527);
        answer(player, 3527, accept, 3528);
        supply(player, 167);
        talk(player, PLASTIK, 3526);
        talk(player, GRANKROK, 3529);
    }

    @Test
    void gobiereTradesBeerForDelicacies() throws Exception {
        try (TestPlayer player = newPlayer("Brasseuse", IOP)) {
            talk(player, GOBIERE, 3502);
            assertThat(world.queryForObject("SELECT quantity FROM npc_barter_costs WHERE npc_template_id = ? "
                    + "AND position = 0", Integer.class, GOBIERE)).isEqualTo(20);
        }
    }

    @Test
    void doctorNauhHearsFromHisSon() throws Exception {
        try (TestPlayer player = newPlayer("Messagere", IOP)) {
            talk(player, DOCTOR_NAUH, 4154);
            player.client().send("DR4154|3643");
            readUntilPrefix(player.client(), "GDM|11254|");
            talk(player, DOCTOR_NAUH, 4155);
            talk(player, JEAN_NAUH, 4157);
            player.client().send("DR4157|3644");
            readUntilPrefix(player.client(), "GDM|10620|");
            talk(player, DOCTOR_NAUH, 4156);
            assertFinished(player, 237);
        }
    }

    @Test
    void selDawaUnravelsTheDrinkTraffic() throws Exception {
        try (TestPlayer player = newPlayer("Livreuse", IOP)) {
            assertThat(greet(player, 7461, SEL_DAWA)).startsWith("DQ7552").doesNotContain("7534", "7538", "7541");
            talkOn(player, 7552, PANDALE, 7556);
            talkOn(player, 7408, PANDALE, 7553);
            answer(player, 7553, 7531, 7555);
            talkOn(player, 7552, PANDALE, 7557);
            answer(player, 7557, 7533, 7558);
            assertThat(carried(player, 10814)).as("crate").isEqualTo(1);
            talkOn(player, 7552, PANDALE, 7559);
            talkOn(player, 7408, PANDALE, 7560);
            goTo(player, 7551, 200);
            assertThat(carried(player, 10813)).as("list of names").isEqualTo(1);
            talk(player, PHIL_ARTHUR, 7602);
            fightFrom(player, 7602, 7631, true);
            talk(player, SEL_DAWA, 7552);
            answer(player, 7552, 7534, 7561);
            answer(player, 7561, 7535, 7562);
            talk(player, MAGE_AX, 7563);
            answer(player, 7563, 7537, 7564);
            talk(player, SEL_DAWA, 7552);
            answer(player, 7552, 7538, 7565);
            talk(player, NIBE, 2030);
            answer(player, 2030, 7539, 7566);
            defeat(player, 78);
            talk(player, NIBE, 7566);
            answer(player, 7566, 7540, 7567);
            talk(player, SEL_DAWA, 7552);
            answer(player, 7552, 7541, 7568);
            assertFinished(player, 493);
            assertThat(carried(player, 10818)).as("initiate axe").isEqualTo(1);
        }
    }

    /** Commence cette quête et la mène au bout, par la console. */
    private static void finish(TestPlayer player, int quest) throws Exception {
        player.command("QUEST " + quest);
        for (int step = 0; step < 10 && !isFinished(player, quest); step++) {
            player.command("QUESTNEXT " + quest);
        }
        assertFinished(player, quest);
    }

    /** Donne au joueur tout ce que les PNJ de cette quête demandent, sauf ces objets que la quête procure elle-même. */
    private void supply(TestPlayer player, int quest, Integer... givenByTheQuest) throws Exception {
        List<Map<String, Object>> items = world.queryForList("SELECT o.item_template_id AS item, o.quantity AS quantity "
                + "FROM quest_objectives o JOIN quest_steps s ON s.id = o.step_id "
                + "WHERE s.quest_id = ? AND o.type IN (2, 3) GROUP BY o.item_template_id", quest);
        for (Map<String, Object> item : items) {
            if (!List.of(givenByTheQuest).contains(item.get("item"))) {
                player.command("ITEM " + item.get("item") + ' ' + item.get("quantity"));
            }
        }
    }

    private int carried(TestPlayer player, int item) {
        return database("test.db").queryForObject("SELECT COALESCE(SUM(quantity), 0) FROM character_items "
                + "WHERE character_id = ? AND template_id = ?", Integer.class, Long.valueOf(player.id()), item);
    }

    private int kamas(TestPlayer player) {
        return database("test.db").queryForObject("SELECT kamas FROM characters WHERE id = ?", Integer.class,
                Long.valueOf(player.id()));
    }
}
