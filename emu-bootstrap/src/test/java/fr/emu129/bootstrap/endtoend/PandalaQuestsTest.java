package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Quêtes de Pandala, du Dark Vlad, de l'Horloge divine et de Wogew, que seuls les textes du client gardaient. */
class PandalaQuestsTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int PANDAWA = 12;
    private static final int MASTER_OF_WATER = 634;
    private static final int MASTER_OF_EARTH = 641;
    private static final int MASTER_OF_AIR = 642;
    private static final int EARTH_GUARD = 676;
    private static final int BOUWADA = 645;
    private static final int SHIELD_MASTER = 654;
    private static final int LENALD = 633;
    private static final int DARK_VLAD = 673;
    private static final int CAPTAIN_BANWANA = 668;
    private static final int LILY = 134;
    private static final int WANALD = 640;
    private static final int FECA_MASTER = 79;
    private static final int IOP_MASTER = 38;
    private static final int IOP_TRAINER = 434;
    private static final int WALLY = 447;
    private static final int LANSEUFT = 88;
    private static final int PLUMAWA = 635;
    private static final int SHAMAN = 623;
    private static final int PYRITE = 624;
    private static final int GRANDAPAN = 632;
    private static final int CHACHA_POOCHAN = 647;
    private static final int POOCHAN = 648;
    private static final int LANMA = 649;
    private static final int GEMPA = 653;
    private static final int SLI = 650;
    private static final int NAKUNNE = 651;
    private static final int HENUAL = 446;
    private static final int PAST_HENUAL = 655;
    private static final int AMINE = 37;
    private static final int WOGEW = 196;
    private static final int ASSISTANT = 119;
    private static final int WABBIT_GM = 182;
    private static final int DOJO = 8323;
    private static final int DENTO_ROOM = 8312;

    @Test
    void theVillagesNeedBamboosAndShields() throws Exception {
        try (TestPlayer player = newPlayer("Bambouseraie", IOP)) {
            finish(player, 97);
            talk(player, MASTER_OF_WATER, 2548);
            answer(player, 2548, 2185, 2549);
            leave(player, 2549, 2187);
            talk(player, EARTH_GUARD, 2805);
            answer(player, 2805, 2392, 2806);
            player.client().send("DR2806|2415");
            assertThat(readUntilPrefix(player.client(), "GDM|")).startsWith("GDM|11587|");
            talk(player, MASTER_OF_EARTH, 2550);
            answer(player, 2550, 2213, 2552);
            answer(player, 2552, 2217, 2581);
            assertThat(carried(player, 7013)).as("bamboos").isEqualTo(10);
            talk(player, MASTER_OF_EARTH, 2581);
            talk(player, BOUWADA, 2605);
            answer(player, 2605, 2265, 2656);
            assertThat(carried(player, 7013)).isZero();
            assertThat(carried(player, 7097)).as("training shield").isEqualTo(1);
            talk(player, SHIELD_MASTER, 2655);
            fightFrom(player, 2655, 2401, true);
            assertFinished(player, 98);
            talk(player, MASTER_OF_WATER, 2553);
        }
    }

    @Test
    void poochanFindsHerHusband() throws Exception {
        try (TestPlayer player = newPlayer("Marieuse", IOP)) {
            talk(player, CHACHA_POOCHAN, 2612);
            answer(player, 2612, 2228, 2613);
            answer(player, 2613, 2229, 2614);
            leave(player, 2614, 2230);
            talk(player, POOCHAN, 2615);
            leave(player, 2615, 2254);
            talk(player, LANMA, 2643);
            leave(player, 2643, 2239);
            talk(player, POOCHAN, 2616);
            leave(player, 2616, 2231);
            talk(player, LANMA, 2644);
            answer(player, 2644, 2256, 2646);
            assertThat(carried(player, 7061) + carried(player, 7062)).as("quest items left").isZero();
            talk(player, POOCHAN, 2617);
            leave(player, 2617, 2232);

            talk(player, GEMPA, 2619);
            answer(player, 2619, 2234, 2620);
            answer(player, 2620, 2235, 2621);
            answer(player, 2621, 2236, 2622);
            fightFrom(player, 2622, 2237, true);
            talk(player, GEMPA, 2624);
            answer(player, 2624, 2238, 2625);
            answer(player, 2625, 2246, 2632);
            talk(player, POOCHAN, 2647);

            talk(player, SLI, 2633);
            answer(player, 2633, 2248, 2634);
            answer(player, 2634, 2249, 2635);
            answer(player, 2635, 2251, 2637);
            talkOn(player, DENTO_ROOM, NAKUNNE, 2638);
            answer(player, 2638, 2258, 2639);
            talkOn(player, DENTO_ROOM, NAKUNNE, 2639);
            talkOn(player, DOJO, NAKUNNE, 2649);
            fightFrom(player, 2649, 2402, true);
            talk(player, POOCHAN, 2640);
            answer(player, 2640, 2403, 2641);
            assertFinished(player, 99);

            player.command("KAMAS 2000");
            int kamas = kamas(player);
            talk(player, POOCHAN, 2890);
            leave(player, 2890, 2255);
            assertThat(kamas(player)).isEqualTo(kamas - 2000);
        }
    }

    @Test
    void lanmaMayBeBoughtFromHisFather() throws Exception {
        try (TestPlayer player = newPlayer("Marchandeuse", IOP)) {
            player.command("QUEST 99");
            player.command("QUESTNEXT 99");
            player.command("KAMAS 5000");
            int kamas = kamas(player);
            talk(player, GEMPA, 2619);
            answer(player, 2619, 2234, 2620);
            answer(player, 2620, 2235, 2621);
            answer(player, 2621, 2236, 2622);
            fightFrom(player, 2622, 2237, true);
            talk(player, GEMPA, 2624);
            answer(player, 2624, 2238, 2625);
            answer(player, 2625, 2240, 2626);
            answer(player, 2626, 2242, 2627);
            answer(player, 2627, 2244, 2629);
            answer(player, 2629, 2245, 2628);
            assertThat(kamas(player)).isEqualTo(kamas - 5000);
            talk(player, POOCHAN, 2647);
        }
    }

    @Test
    void pandawasBringTheFakeDofusThenSpyOnAerdala() throws Exception {
        try (TestPlayer player = newPlayer("Espionne", PANDAWA)) {
            finish(player, 102);
            talk(player, SHAMAN, 2692);
            answer(player, 2692, 2297, 2693);
            leave(player, 2693, 2298);
            talk(player, PYRITE, 2694);
            answer(player, 2694, 2300, 2695);
            answer(player, 2695, 2301, 2696);
            answer(player, 2696, 2302, 2697);
            talk(player, PYRITE, 2782);
            talk(player, GRANDAPAN, 2698);
            answer(player, 2698, 2304, 2699);
            assertThat(carried(player, 7044)).as("fake Dofus").isZero();
            goTo(player, 7893, 250);
            talk(player, LENALD, 2702);
            answer(player, 2702, 2309, 2703);
            leave(player, 2703, 2311);
            talk(player, LENALD, 2704);
            talk(player, MASTER_OF_WATER, 2543);
            assertFinished(player, 108);
            assertThat(carried(player, 7060)).as("special flask").isZero();

            talkOn(player, DOJO, PLUMAWA, 2780);
            leave(player, 2780, 2396);
            talkOn(player, 8027, PLUMAWA, 2824);
            answer(player, 2824, 2313, 2825);
            leave(player, 2825, 2314);
            assertFinished(player, 103);
            talk(player, MASTER_OF_AIR, 2826);
            answer(player, 2826, 2439, 2827);
            answer(player, 2827, 2440, 2828);
            fightFrom(player, 2828, 2406, true);
            talk(player, LENALD, 2560);
            assertFinished(player, 100);
        }
    }

    @Test
    void theLenaldsTellWhereTheCursedForestLies() throws Exception {
        try (TestPlayer player = newPlayer("Conteuse", IOP)) {
            finish(player, 100);
            talk(player, LENALD, 2560);
            answer(player, 2560, 2197, 2561);
            leave(player, 2561, 2203);
            talk(player, CAPTAIN_BANWANA, 2739);
            talk(player, LILY, 460);
            talk(player, WANALD, 2562);
            answer(player, 2562, 2198, 2563);
            answer(player, 2563, 2199, 2564);
            leave(player, 2564, 2200);

            talk(player, FECA_MASTER, 121);
            talk(player, IOP_TRAINER, 1771);
            talk(player, IOP_MASTER, 2594);
            answer(player, 2594, 2343, 2727);
            leave(player, 2727, 2344);
            talk(player, IOP_TRAINER, 2797);
            answer(player, 2797, 2412, 2750);
            answer(player, 2750, 2370, 2777);
            fightFrom(player, 2777, 2397, true);
            talk(player, IOP_TRAINER, 1771);

            talk(player, WALLY, 2733);
            answer(player, 2733, 2355, 2734);
            answer(player, 2734, 2356, 2735);
            leave(player, 2735, 2357);
            assertThat(carried(player, 7179)).as("book of the cursed forest").isEqualTo(1);
            talk(player, LANSEUFT, 243);
            answer(player, 243, 2408, 2776);
            player.client().send("DR2776|2393");
            assertThat(readUntilPrefix(player.client(), "GDM|")).startsWith("GDM|624|");
            assertFinished(player, 106);
            talk(player, DARK_VLAD, 2778);
        }
    }

    @Test
    void theDarkVladTellsTheColourOfHisDofus() throws Exception {
        try (TestPlayer player = newPlayer("Emeraude", IOP)) {
            finish(player, 106);
            talk(player, LENALD, 2571);
            answer(player, 2571, 2207, 2572);
            answer(player, 2572, 2208, 2573);
            leave(player, 2573, 2209);
            talk(player, DARK_VLAD, 2778);
            answer(player, 2778, 2413, 2801);
            talk(player, DARK_VLAD, 2802);
            talk(player, LENALD, 2574);
            answer(player, 2574, 2210, 2575);
            answer(player, 2575, 2211, 2576);
            assertFinished(player, 107);
            talk(player, LENALD, 2773);
        }
    }

    @Test
    void henualSendsAMessengerIntoThePast() throws Exception {
        try (TestPlayer player = newPlayer("Horlogere", IOP)) {
            talk(player, HENUAL, 2611);
            answer(player, 2611, 2272, 2661);
            answer(player, 2661, 2271, 2659);
            talk(player, HENUAL, 2659);
            talk(player, AMINE, 81);
            player.command("ITEM 750 1");
            talk(player, HENUAL, 2662);
            answer(player, 2662, 2273, 2663);
            player.client().send("DR2663|2274");
            assertThat(readUntilPrefix(player.client(), "GDM|")).startsWith("GDM|8271|");
            talk(player, PAST_HENUAL, 2664);
            answer(player, 2664, 2275, 2665);
            assertFinished(player, 101);
            assertThat(carried(player, 750)).as("kouartz").isZero();
            talk(player, HENUAL, 2660);
        }
    }

    @Test
    void wogewStudiesTheBloodOfAWabbitGm() throws Exception {
        try (TestPlayer player = newPlayer("Infirmiere", IOP)) {
            talk(player, WOGEW, 985);
            answer(player, 985, 685, 986);
            assertThat(carried(player, 1745)).as("syringe").isEqualTo(1);
            assertThat(world.queryForObject("SELECT COUNT(*) FROM fixed_monster_groups g "
                    + "JOIN fixed_monster_group_members m ON m.group_id = g.id WHERE g.map_id = 1775 "
                    + "AND m.monster_id = ?", Integer.class, WABBIT_GM)).isEqualTo(1);
            goTo(player, 1775, 235);
            assertThat(carried(player, 1745)).isZero();
            defeat(player, WABBIT_GM);
            player.command("ITEM 1746 1");
            talk(player, WOGEW, 988);
            talk(player, ASSISTANT, 386);
            talk(player, WOGEW, 987);
            leave(player, 987, 686);
            assertFinished(player, 18);
            assertThat(carried(player, 1748)).as("wabbit").isEqualTo(1);
        }
    }
}
