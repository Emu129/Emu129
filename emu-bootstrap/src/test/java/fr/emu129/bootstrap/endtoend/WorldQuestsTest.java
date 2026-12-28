package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Chaque quête du monde jouée par un faux client, de son premier dialogue à sa fin. Le joueur lit la base monde pour
 * savoir quoi faire, mais n'avance que par ce que le serveur lui propose : une quête que rien ne donne, un objectif
 * que rien ne remplit ou un PNJ qui parle d'autre chose la laissent inachevée.
 */
class WorldQuestsTest extends QuestPlaythroughTest {

    private static final Pattern OWNED_ITEM = Pattern.compile("PO=(\\d+)");
    private static final Pattern FULFILLED_OBJECTIVE = Pattern.compile("Qo=(\\d+)");
    /** Niveau d'alignement que donne la dernière quête de la première série. */
    private static final Pattern CARRIED_SOUL = Pattern.compile("SC=(\\d+)(?:,(\\d+))?");
    private static final int SOULS_PER_STONE = 8;
    private static final int VETERAN_LEVEL = 41;
    private static final int IOP = 8;
    private static final int LAST_INCARNAM_QUEST = 200;
    private static final int FIRST_INCARNAM_QUEST = 171;
    private static final int MOST_ACTIONS = 60;
    /** Caractéristique vitalité pour le client, et points que le maître du jeu lui donne à dépenser. */
    private static final int VITALITY = 11;
    private static final int CAPITAL = 9000;
    private static final int AMAYIRO = 180;
    private static final int DAME_CLOUDE = 185;
    private static final int DANATHOR = 318;
    private static final int TALK = 1;
    private static final int SHOW = 2;
    private static final int BRING = 3;
    private static final int MAP = 4;
    private static final int AREA = 5;
    private static final int ONE_FIGHT = 6;
    private static final int DEFEAT = 7;
    private static final int RETURN = 9;
    private static final int DUEL = 11;
    private static final int DISCIPLE_QUEST = 104;
    private static final int DISCIPLE_DUEL = 376;
    private static final int ESCORT = 10;
    private static final int SOULS = 12;
    private static final int JERHYN = 305;
    private static final int DIVAD = 684;
    private static final int GUILDALOGEM = 1575;
    private static final int IOP_MASTER = 434;
    private static final int IOP_DOPLOON = 10307;
    private static final int SMALL_STRENGTH_SCROLL = 683;
    private static final int MILONE = 277;
    private static final int TACTICIAN = 969;
    private static final int THIEF = 1117;
    private static final int SOUL_LESSON = 440;
    private static final int ETERNAL_HARVEST = 439;
    private static final int BULBIG = 701;
    private static final int OCHRE_DOFUS = 7754;
    private static final int FULL_SOUL_STONE = 7010;
    private static final int PERFECT_SOUL_STONE = 9686;
    private static final int SOUL_CAPTURE = 413;
    private static final int WEAPON_SLOT = 1;
    private static final int SOUL_ARENA = 10131;
    private static final int ARENA_CELL = 324;
    private static final int DEVOTION = 471;
    private static final int LETTER_OF_THE_THIEF = 9066;

    /** Le mariage royal (208 à 225) fait choisir son camp : {@link RoyalWeddingJourneyTest} joue les deux. */
    @ParameterizedTest
    @CsvSource({"Astrubien, 1, 60", "Pandaliste, 61, 125", "Chatelain, 126, 150", "Clefeur, 151, 160",
        "Bworkeur, 161, 170", "Otomaien, 226, 252"})
    void everyQuestCanBePlayedFromItsFirstDialogToItsEnd(String name, int first, int last) throws Exception {
        try (TestPlayer player = newPlayer(name, IOP)) {
            prepare(player);
            assertThat(playAll(player, questsOf(first, last, 0))).as("quests left unfinished").isEmpty();
        }
    }

    /** Le maître d'arme élève au niveau 3 par ses deux premières épreuves, puis d'un niveau à chaque quête. */
    @ParameterizedTest
    @CsvSource({"Bontarienne, 1, 3, 57, 94, 41", "Brakmarienne, 2, 1, 375, 414, 41"})
    void eachCityRaisesWhoServesIt(String name, int city, int level, int first, int last, int finalLevel)
            throws Exception {
        try (TestPlayer player = newPlayer(name, IOP)) {
            prepare(player);
            player.command("ALIGN " + city).command("ALIGNLEVEL " + level);
            Set<Integer> quests = new TreeSet<>(world.queryForList(
                    "SELECT quest_id FROM quest_alignment_levels WHERE quest_id BETWEEN ? AND ?", Integer.class, first,
                    last));
            assertThat(quests).hasSize(last - first + 1);
            assertThat(playAll(player, quests)).as("quests left unfinished").isEmpty();
            assertThat(alignmentLevel(player)).isEqualTo(finalLevel);
        }
    }

    /** La suite s'offre à qui a fini la première série, dont la dernière quête donne le niveau 41. */
    @ParameterizedTest
    @CsvSource({"Enquetrice, 1, 94",
        "Corneuse, 2, 414"})
    void eachCityHasFurtherQuestsForItsVeterans(String name, int city, int previous) throws Exception {
        try (TestPlayer player = newPlayer(name, IOP)) {
            prepare(player);
            player.command("ALIGN " + city).command("ALIGNLEVEL " + VETERAN_LEVEL).command("QUEST " + previous)
                    .command("QUESTNEXT " + previous);
            Map<Integer, List<Integer>> left = new LinkedHashMap<>();
            for (int quest : world.queryForList("SELECT quest_id FROM quest_alignment_levels WHERE alignment = ? "
                    + "AND level > ? ORDER BY level, quest_id", Integer.class, city, VETERAN_LEVEL)) {
                if (!play(player, quest) && !anotherWasChosen(player, quest)) {
                    left.put(quest, leftOf(player, quest));
                    skip(player, quest);
                }
            }
            assertThat(left).as("objectives left, by quest").isEmpty();
            assertThat(alignmentLevel(player)).isEqualTo(71);
        }
    }

    /** De plusieurs quêtes au même rang, ce que fait le joueur n'en ouvre qu'une. */
    private boolean anotherWasChosen(TestPlayer player, int quest) throws Exception {
        if (isStarted(player, quest)) {
            return false;
        }
        for (int other : world.queryForList("SELECT o.quest_id FROM quest_alignment_levels o "
                + "JOIN quest_alignment_levels q ON q.alignment = o.alignment AND q.level = o.level "
                + "WHERE q.quest_id = ? AND o.quest_id <> q.quest_id", Integer.class, quest)) {
            if (isStarted(player, other)) {
                return true;
            }
        }
        return false;
    }

    /** Vaincre les voleurs de Milone ou perdre contre eux : chaque issue ouvre sa propre quête. */
    @Test
    void theThievesRewardOrPunish() throws Exception {
        try (TestPlayer player = newPlayer("Indecise", IOP)) {
            prepare(player);
            player.command("ALIGN 2").command("ALIGNLEVEL 47").command("QUEST 253")
                    .command("ITEM " + LETTER_OF_THE_THIEF + " 1");
            talk(player, MILONE, 4320);
            leave(player, 4320, 5464);
            assertFinished(player, 253);
            assertThat(play(player, 249)).as("the reward of the skilled").isTrue();

            player.command("UNQUEST 253").command("QUEST 253");
            sayOneOf(player, fightAnswers(THIEF), false);
            talk(player, MILONE, 4321);
            leave(player, 4321, 5629);
            assertFinished(player, 253);
            assertThat(play(player, 254)).as("the punishment of the unskilled").isTrue();
        }
    }

    /** Le tacticien de Bonta se bat aux échecs, se laisse payer, ou se fait vaincre. */
    @ParameterizedTest
    @CsvSource({"Joueuse, 3867, 4452, 273", "Payeuse, 3868, 4453, 274", "Cogneuse, 3869, 0, 272"})
    void theTacticianIsPlayedPaidOrBeaten(String name, int answer, int next, int quest) throws Exception {
        try (TestPlayer player = newPlayer(name, IOP)) {
            prepare(player);
            player.command("ALIGN 2").command("ALIGNLEVEL 55").command("QUEST 271").command("QUESTNEXT 271")
                    .command("KAMAS 50000");
            talk(player, TACTICIAN, 4449);
            answer(player, 4449, 3865, 4450);
            if (next > 0) {
                answer(player, 4450, answer, next);
            } else {
                fightFrom(player, 4450, answer, true);
            }
            assertFinished(player, 271);
            assertThat(play(player, quest)).as(() -> "left " + leftOf(player, quest)).isTrue();
            assertThat(alignmentLevel(player)).isEqualTo(56);
        }
    }

    /** Le Dopeul se combat une fois par jour, au niveau du joueur, et ses doplons s'échangent chez son maître. */
    @Test
    void templeDopplesAreFoughtOnceADayAndTheirDoploonsBuyScrolls() throws Exception {
        try (TestPlayer player = newPlayer("Dopeuline", IOP)) {
            player.level(8);
            talk(player, IOP_MASTER, 1784);
            prepare(player);
            assertThat(play(player, 470)).as(() -> "left " + leftOf(player, 470)).isTrue();

            for (int quest : IntStream.rangeClosed(458, 469).toArray()) {
                assertThat(play(player, quest)).as(() -> "quest " + quest + ", left " + leftOf(player, quest)).isTrue();
            }
            assertThat(countCarried(player, IOP_DOPLOON)).isEqualTo(1);
            talk(player, IOP_MASTER, 1834);
            answer(player, 1834, 6697, 7108);
            answer(player, 7108, 7355, 7510);
            answer(player, 7510, 7356, 7511);
            answer(player, 7511, 7363, 7523);
            answer(player, 7523, 7402, 7519);

            player.command("ITEM " + IOP_DOPLOON + " 6");
            talk(player, IOP_MASTER, 1834);
            answer(player, 1834, 6697, 7108);
            answer(player, 7108, 7355, 7510);
            answer(player, 7510, 7356, 7511);
            answer(player, 7511, 7363, 7523);
            leave(player, 7523, 7402);
            assertThat(countCarried(player, IOP_DOPLOON)).isZero();
            assertThat(countCarried(player, SMALL_STRENGTH_SCROLL)).isEqualTo(2);
        }
    }

    private int countCarried(TestPlayer player, int item) {
        return database("test.db").queryForObject("SELECT COALESCE(SUM(quantity), 0) FROM character_items "
                + "WHERE character_id = ? AND template_id = ?", Integer.class, Long.valueOf(player.id()), item);
    }

    /** La leçon de capture, puis les trente-quatre récoltes, puis le Kralamoure : la plus longue quête du jeu. */
    @Test
    void theEternalHarvestIsRewardedByTheOchreDofus() throws Exception {
        try (TestPlayer player = newPlayer("Moissonneur", IOP)) {
            prepare(player);
            assertThat(play(player, SOUL_LESSON)).isTrue();
            greet(player, BULBIG);
            leave(player, 2888, 2528);
            boolean done = play(player, ETERNAL_HARVEST);
            assertThat(done).as(() -> "left " + leftOf(player, ETERNAL_HARVEST)).isTrue();
            assertThat(countCarried(player, OCHRE_DOFUS)).isEqualTo(1);
        }
    }

    /** Le groupe vaincu se capture, puis reparaît : une pierre pleine ne s'ouvre que dans une arène. */
    @Test
    void capturedSoulsAreReleasedInTheArena() throws Exception {
        try (TestPlayer player = newPlayer("Invocateur", IOP)) {
            player.spell(SOUL_CAPTURE, 5).wear(PERFECT_SOUL_STONE, WEAPON_SLOT);
            player.attack(31, 31);
            player.cast(SOUL_CAPTURE, TestPlayer.PLAYER_CELL);
            player.client().send("BAWIN");
            assertThat(readUntilPrefix(player.client(), "GE")).contains(FULL_SOUL_STONE + "~1");
            assertThat(countCarried(player, PERFECT_SOUL_STONE)).isZero();

            String use = "OU" + database("test.db").queryForObject("SELECT id FROM character_items WHERE character_id = ? "
                    + "AND template_id = ?", Long.class, Long.valueOf(player.id()), FULL_SOUL_STONE) + '|';
            goTo(player, START_MAP, TestPlayer.PLAYER_CELL);
            player.client().send(use);
            player.command("KAMAS 1");
            assertThat(countCarried(player, FULL_SOUL_STONE)).as("kept outside the arena").isEqualTo(1);

            goTo(player, SOUL_ARENA, ARENA_CELL);
            player.client().send(use);
            assertThat(readUntilPrefix(player.client(), "GM")).contains(";31,31;");
            player.command("KAMAS 1");
            assertThat(countCarried(player, FULL_SOUL_STONE)).isZero();
        }
    }

    @Test
    void aDuelWonAgainstAPlayerPleasesThePandawushuMaster() throws Exception {
        try (TestPlayer challenger = newPlayer("Duelliste", IOP); TestPlayer rival = newPlayer("Rivale", IOP)) {
            challenger.command("QUEST " + DISCIPLE_QUEST);
            for (int step = 0; step < 5; step++) {
                challenger.command("QUESTNEXT " + DISCIPLE_QUEST);
            }
            assertThat(pendingObjectives(challenger, DISCIPLE_QUEST)).contains(DISCIPLE_DUEL);
            goTo(challenger, START_MAP, TestPlayer.PLAYER_CELL);
            goTo(rival, START_MAP, TestPlayer.PLAYER_CELL + 1);
            challenger.client().send("GA900" + rival.id());
            readUntilPrefix(rival.client(), "GA;900");
            rival.client().send("GA901" + challenger.id());
            readUntilPrefix(challenger.client(), "GJK");
            challenger.command("WIN");
            assertThat(pendingObjectives(challenger, DISCIPLE_QUEST)).doesNotContain(DISCIPLE_DUEL);
        }
    }

    @Test
    void amayiroTrainsHisRecruits() throws Exception {
        try (TestPlayer player = newPlayer("Aspirante", IOP)) {
            prepare(player);
            player.command("ALIGN 1").command("ITEM 1726 1");
            talk(player, AMAYIRO, 712);
            answer(player, 712, 666, 922);
            assertThat(alignmentLevel(player)).isEqualTo(2);
            talk(player, AMAYIRO, 713);
            talk(player, DAME_CLOUDE, 924);
            leave(player, 924, 668);
            talk(player, AMAYIRO, 713);
            answer(player, 713, 669, 926);
            assertThat(alignmentLevel(player)).isEqualTo(3);
            talk(player, AMAYIRO, 714);
        }
    }

    /** Refuser d'empoisonner un milicien mène en cuisine ; le tuer oblige à fabriquer de fausses preuves. */
    @Test
    void someQuestsLeaveTheChoice() throws Exception {
        try (TestPlayer player = newPlayer("Hesitant", IOP)) {
            prepare(player);
            player.command("ALIGN 1").command("ALIGNLEVEL 3");
            assertThat(playAll(player, new TreeSet<>(IntStream.rangeClosed(57, 79).boxed().toList()))).isEmpty();
            talk(player, AMAYIRO, 737);
            leave(player, 737, 706);
            player.command("ITEM 2139 1").command("ITEM 1773 3").command("ITEM 1732 1").command("ITEM 1734 2");
            talk(player, DANATHOR, 1301);
            answer(player, 1301, 972, 1303);
            answer(player, 1303, 991, 1403);
            answer(player, 1403, 1052, 1404);
            talk(player, AMAYIRO, 1425);
            assertThat(play(player, 80)).as("the cook is served").isTrue();

            assertThat(playAll(player, new TreeSet<>(Set.of(81)))).isEmpty();
            talk(player, AMAYIRO, 738);
            leave(player, 738, 706);
            player.command("ITEM 2176 1");
            talk(player, DANATHOR, 1298);
            answer(player, 1298, 1082, 1433);
            answer(player, 1433, 1083, 1439);
            player.command("ITEM 2149 1");
            talk(player, AMAYIRO, 738);
            answer(player, 738, 995, 1332);
            assertFinished(player, 82);
            assertThat(alignmentLevel(player)).isEqualTo(29);
        }
    }

    /** Entrer dans l'ordre, puis y monter deux fois : les numéros de rang sont ceux du client. */
    @ParameterizedTest
    @CsvSource({"Vaillante, 1, 433, 109, 120, 4", "Salvatrice, 1, 434, 111, 121, 9", "Attentive, 1, 435, 110, 122, 15",
        "Saignante, 2, 436, 112, 123, 21", "Malsaine, 2, 437, 114, 124, 26", "Putride, 2, 438, 113, 125, 31"})
    void eachOrderRaisesItsMembers(String name, int city, int joining, int second, int third, int specialization)
            throws Exception {
        try (TestPlayer player = newPlayer(name, IOP)) {
            prepare(player);
            player.command("ALIGN " + city).command("ALIGNLEVEL 60");
            for (int trial : List.of(joining, second, third)) {
                boolean done = play(player, trial);
                assertThat(done).as(() -> "trial " + trial + ", left " + leftOf(player, trial)).isTrue();
            }
            assertThat(allegiance(player, "specialization")).isEqualTo(specialization);
        }
    }

    /** Finit la quête d'office, pour que celles qui la suivent soient jouées malgré tout. */
    private void skip(TestPlayer player, int quest) throws Exception {
        if (!isStarted(player, quest)) {
            player.command("QUEST " + quest);
        }
        while (!isFinished(player, quest)) {
            player.command("QUESTNEXT " + quest);
        }
    }

    private static List<Integer> leftOf(TestPlayer player, int quest) {
        try {
            return pendingObjectives(player, quest);
        } catch (Exception silent) {
            return List.of();
        }
    }

    @Test
    void anOrderIsLeftForAGuildalogemAndCanBeJoinedAgain() throws Exception {
        try (TestPlayer player = newPlayer("Repentie", IOP)) {
            prepare(player);
            player.command("ALIGN 1").command("ALIGNLEVEL 19");
            talk(player, JERHYN, 1192);
            player.command("ALIGNLEVEL 20");
            assertThat(play(player, 433)).isTrue();
            talk(player, JERHYN, 1213);
            answer(player, 1213, 2444, 2833);
            player.command("ITEM " + GUILDALOGEM + " 1");
            leave(player, 2833, 4661);
            assertThat(allegiance(player, "specialization")).as("plain citizen of Bonta").isEqualTo(1);
            assertThat(play(player, 433)).isTrue();
            assertThat(allegiance(player, "specialization")).isEqualTo(2);
            talk(player, DIVAD, 1210);
        }
    }

    private int alignmentLevel(TestPlayer player) {
        return allegiance(player, "alignment_level");
    }

    private int allegiance(TestPlayer player, String column) {
        return database("test.db").queryForObject("SELECT " + column + " FROM characters WHERE id = ?", Integer.class,
                Long.valueOf(player.id()));
    }

    @Test
    void eachBreedHasItsOwnQuests() throws Exception {
        List<Integer> breeds = world.queryForList("SELECT DISTINCT breed_id FROM npc_quest_greetings "
                + "WHERE breed_id IS NOT NULL AND quest_id < " + FIRST_INCARNAM_QUEST, Integer.class);
        assertThat(breeds).hasSize(12);
        Map<Integer, Set<Integer>> unfinished = new HashMap<>();
        for (int breed : breeds) {
            try (TestPlayer player = newPlayer("Classe" + (char) ('a' + breed), breed)) {
                prepare(player);
                Set<Integer> quests = questsOf(1, FIRST_INCARNAM_QUEST, breed);
                quests.add(DEVOTION);
                Set<Integer> left = playAll(player, quests);
                if (!left.isEmpty()) {
                    unfinished.put(breed, left);
                }
            }
        }
        assertThat(unfinished).as("quests left unfinished, by breed").isEmpty();
    }

    /** Assez de vie pour supporter le premier coup des plus gros monstres : la suite se gagne par commande. */
    private static void prepare(TestPlayer player) throws Exception {
        player.level(200).command("CAPITAL " + CAPITAL);
        player.client().send("AB" + VITALITY + '|' + CAPITAL);
        readUntilPrefix(player.client(), "As");
    }

    /** Les quêtes que donne un dialogue, hors Incarnam et cités ; breed : réservées à cette classe, ou 0 pour toutes. */
    private Set<Integer> questsOf(int first, int last, int breed) {
        return new TreeSet<>(world.queryForList("""
                SELECT DISTINCT a.quest_id FROM dialog_answer_quests a
                WHERE a.quest_id BETWEEN ? AND ? AND a.quest_id NOT BETWEEN ? AND ?
                AND a.quest_id NOT IN (SELECT quest_id FROM quest_alignment_levels)
                AND a.quest_id NOT IN (SELECT quest_id FROM quest_specializations)
                AND COALESCE((SELECT MAX(g.breed_id) FROM npc_quest_greetings g
                    WHERE g.quest_id = a.quest_id AND g.situation = 'AVAILABLE'), 0) = ?""",
                Integer.class, first, last, FIRST_INCARNAM_QUEST, LAST_INCARNAM_QUEST, breed));
    }

    /** Joue ces quêtes, en revenant sur celles qui en attendent une autre, et rend celles qui restent inachevées. */
    private Set<Integer> playAll(TestPlayer player, Set<Integer> quests) throws Exception {
        assertThat(quests).isNotEmpty();
        Set<Integer> left = new TreeSet<>(quests);
        boolean advanced = true;
        while (advanced && !left.isEmpty()) {
            advanced = false;
            for (int quest : List.copyOf(left)) {
                if (play(player, quest)) {
                    left.remove(quest);
                    advanced = true;
                }
            }
        }
        return left;
    }

    /** Objectifs que le joueur sait n'avoir pas encore remplis : inutile de préparer ce qui les attend. */
    private Set<Integer> waited = Set.of();

    private boolean play(TestPlayer player, int quest) throws Exception {
        if (!isStarted(player, quest) && !sayOneOf(player, answers("quest_id = " + quest))) {
            return false;
        }
        for (int action = 0; action < MOST_ACTIONS && !isFinished(player, quest); action++) {
            List<Integer> pending = pendingObjectives(player, quest);
            // L'objectif bloqué passe en dernier : revenir voir le donneur attend souvent la fin du reste.
            waited = Set.copyOf(pending);
            Collections.rotate(pending, -action);
            if (pending.isEmpty()) {
                return false;
            }
            fulfil(player, pending.getFirst());
        }
        return isFinished(player, quest);
    }

    private void fulfil(TestPlayer player, int objective) throws Exception {
        List<Integer> replies = answers("objective_id = " + objective);
        if (!replies.isEmpty()) {
            sayOneOf(player, replies);
            return;
        }
        Map<String, Object> asked = world.queryForMap("SELECT type, npc_template_id, item_template_id, monster_id, "
                + "quantity, step_id, to_lose FROM quest_objectives WHERE id = ?", objective);
        if (number(asked, "to_lose") > 0) {
            sayOneOf(player, fightAnswers(number(asked, "monster_id")), false);
            return;
        }
        switch (number(asked, "type")) {
            case TALK, RETURN -> greet(player, number(asked, "npc_template_id"));
            case SHOW, BRING -> {
                int npc = number(asked, "npc_template_id");
                giveItems(player, "SELECT item_template_id, quantity FROM quest_objectives WHERE type IN (2, 3) "
                        + "AND step_id = ? AND npc_template_id = ?", number(asked, "step_id"), npc);
                greet(player, npc);
            }
            case MAP, AREA, ESCORT -> discover(player, objective, asked.get("item_template_id"), number(asked, "quantity"));
            case DUEL, ONE_FIGHT, DEFEAT -> {
                if (boundToMaps(objective)) {
                    sayOneOf(player, fightAnswers(number(asked, "monster_id")));
                } else {
                    fight(player, number(asked, "monster_id"), number(asked, "quantity"));
                }
            }
            case SOULS -> handOverSouls(player, number(asked, "npc_template_id"), number(asked, "step_id"));
            default -> throw new AssertionError("Nothing fulfils objective " + objective);
        }
    }

    /** Toutes les âmes que ce PNJ attend dans cette étape, par pierres de huit. */
    private void handOverSouls(TestPlayer player, int npc, int step) throws Exception {
        List<Integer> souls = new ArrayList<>();
        for (Map<String, Object> asked : world.queryForList("SELECT monster_id, quantity FROM quest_objectives "
                + "WHERE type = ? AND step_id = ? AND npc_template_id = ?", SOULS, step, npc)) {
            souls.addAll(Collections.nCopies(number(asked, "quantity"), number(asked, "monster_id")));
        }
        giveSoulStones(player, souls);
        waited = Set.of();
        sayOneOf(player, world.queryForList("SELECT answer_id FROM dialog_answer_soul_deliveries "
                + "WHERE npc_template_id = ?", Integer.class, npc));
    }

    private static void giveSoulStones(TestPlayer player, List<Integer> souls) throws Exception {
        for (int start = 0; start < souls.size(); start += SOULS_PER_STONE) {
            player.command("SOULSTONE " + souls.subList(start, Math.min(souls.size(), start + SOULS_PER_STONE)).stream()
                    .map(String::valueOf).collect(Collectors.joining(" ")));
        }
    }

    private boolean boundToMaps(int objective) {
        return !world.queryForList("SELECT map_id FROM quest_objective_maps WHERE objective_id = ?", objective).isEmpty();
    }

    private void discover(TestPlayer player, int objective, Object carried, int quantity) throws Exception {
        if (carried != null) {
            player.command("ITEM " + carried + ' ' + quantity);
        }
        goTo(player, world.queryForObject("SELECT MIN(map_id) FROM quest_objective_maps WHERE objective_id = ?",
                Integer.class, objective), 200);
    }

    /** Un monstre des cartes s'attaque sur place ; les autres ne se battent que si un PNJ les appelle. */
    private void fight(TestPlayer player, int monster, int quantity) throws Exception {
        int seen = world.queryForObject("SELECT (SELECT COUNT(*) FROM map_monster_candidates WHERE monster_id = ?) "
                + "+ (SELECT COUNT(*) FROM fixed_monster_group_members WHERE monster_id = ?)", Integer.class, monster, monster);
        if (seen > 0) {
            player.command("LIFE MAX");
            defeat(player, IntStream.generate(() -> monster).limit(quantity).toArray());
        } else {
            sayOneOf(player, fightAnswers(monster));
        }
    }

    private List<Integer> fightAnswers(int monster) {
        return world.queryForList("SELECT answer_id FROM dialog_answer_fights WHERE monster_id = ? "
                + "UNION SELECT answer_id FROM dialog_answer_matching_fights WHERE monster_id = ?",
                Integer.class, monster, monster);
    }

    private List<Integer> answers(String condition) {
        return world.queryForList("SELECT answer_id FROM dialog_answer_quests WHERE " + condition, Integer.class);
    }

    private boolean sayOneOf(TestPlayer player, List<Integer> goals) throws Exception {
        return sayOneOf(player, goals, true);
    }

    /**
     * Va dire l'une de ces réponses au premier PNJ dont l'accueil du moment y mène, avec sur lui ce que demandent
     * l'accueil et les réponses du chemin.
     */
    private boolean sayOneOf(TestPlayer player, List<Integer> goals, boolean won) throws Exception {
        for (Map<String, Object> place : world.queryForList("""
                SELECT p.map_id, p.template_id, t.greeting_question_id AS question, CAST(NULL AS INTEGER) AS item,
                    CAST(NULL AS VARCHAR(500)) AS expression
                FROM npc_placements p
                JOIN npc_templates t ON t.id = p.template_id
                UNION SELECT p.map_id, p.template_id, r.target_question_id, NULL, NULL FROM npc_placements p
                JOIN npc_templates t ON t.id = p.template_id
                JOIN dialog_question_redirects r ON r.question_id = t.greeting_question_id
                UNION SELECT p.map_id, p.template_id, g.question_id, g.item_template_id, g.expression FROM npc_placements p
                JOIN npc_quest_greetings g ON g.npc_template_id = p.template_id
                UNION SELECT p.map_id, p.template_id, g.question_id, NULL, NULL FROM npc_placements p
                JOIN npc_map_greetings g ON g.npc_template_id = p.template_id AND g.map_id = p.map_id""")) {
            if (place.get("question") == null || pathTo(number(place, "question"), goals).isEmpty()) {
                continue;
            }
            if (place.get("item") != null) {
                player.command("ITEM " + place.get("item") + " 1");
            }
            if (place.get("expression") != null && !mustWait(place.get("expression").toString())) {
                giveOwned(player, place.get("expression").toString());
            }
            String greeting = greet(player, number(place, "map_id"), number(place, "template_id"));
            Optional<List<Integer>> path = pathTo(questionId(greeting), goals);
            if (path.isEmpty()) {
                continue;
            }
            if (provide(player, path.get())) {
                greeting = greet(player, number(place, "map_id"), number(place, "template_id"));
                path = pathTo(questionId(greeting), goals);
            }
            if (path.isPresent() && offers(greeting, path.get().getFirst())) {
                follow(player, greeting, goals, won);
                return true;
            }
        }
        return false;
    }

    private boolean mustWait(String condition) {
        return FULFILLED_OBJECTIVE.matcher(condition).results()
                .anyMatch(objective -> waited.contains(Integer.valueOf(objective.group(1))));
    }

    private static void giveOwned(TestPlayer player, String condition) throws Exception {
        for (Matcher owned = OWNED_ITEM.matcher(condition); owned.find();) {
            player.command("ITEM " + owned.group(1) + " 1");
        }
        for (Matcher soul = CARRIED_SOUL.matcher(condition); soul.find();) {
            int quantity = soul.group(2) == null ? 1 : Integer.parseInt(soul.group(2));
            giveSoulStones(player, Collections.nCopies(quantity, Integer.valueOf(soul.group(1))));
        }
    }

    /** Donne ce que ces réponses coûtent, et les objets sans lesquels elles restent cachées. */
    private boolean provide(TestPlayer player, List<Integer> path) throws Exception {
        for (int answer : path) {
            if (conditions(answer).stream().anyMatch(this::mustWait)) {
                return false;
            }
        }
        boolean hidden = false;
        for (int answer : path) {
            pay(player, answer);
            for (String condition : conditions(answer)) {
                giveOwned(player, condition);
                hidden = true;
            }
        }
        return hidden;
    }

    private List<String> conditions(int answer) {
        return world.queryForList("SELECT expression FROM dialog_answer_conditions WHERE answer_id = ?", String.class,
                answer);
    }

    private void pay(TestPlayer player, int answer) throws Exception {
        giveItems(player, "SELECT item_template_id, quantity FROM dialog_answer_cost_items WHERE answer_id = ?", answer);
        for (int kamas : world.queryForList(
                "SELECT kamas FROM dialog_answer_costs WHERE kamas > 0 AND answer_id = ?", Integer.class, answer)) {
            player.command("KAMAS " + kamas);
        }
    }

    /** Va jusqu'à l'une de ces réponses, puis donne la première proposée tant que le PNJ a autre chose à dire. */
    private void follow(TestPlayer player, String greeting, List<Integer> goals, boolean won) throws Exception {
        String asked = greeting;
        boolean said = false;
        Set<Integer> known = new HashSet<>();
        while (known.add(questionId(asked))) {
            int question = questionId(asked);
            int answer;
            if (!said) {
                answer = pathTo(question, goals).orElseThrow(() -> new AssertionError(
                        "question " + question + " leads to none of " + goals)).getFirst();
                assertThat(offeredBy(asked)).as("answers to question " + question).contains(answer);
                said = goals.contains(answer);
            } else if (offeredBy(asked).isEmpty()) {
                return;
            } else {
                answer = offeredBy(asked).getFirst();
                pay(player, answer);
            }
            if (!world.queryForList("SELECT answer_id FROM dialog_answer_fights WHERE answer_id = ? "
                    + "UNION SELECT answer_id FROM dialog_answer_matching_fights WHERE answer_id = ?", answer, answer)
                    .isEmpty()) {
                player.command("LIFE MAX");
                fightFrom(player, question, answer, won);
                return;
            }
            player.client().send("DR" + question + '|' + answer);
            do {
                asked = player.client().read();
            } while (!asked.startsWith("DQ") && !asked.equals("DV") && !asked.equals("DCE"));
            if (!asked.startsWith("DQ")) {
                return;
            }
        }
    }

    private static boolean offers(String asked, int answer) {
        return offeredBy(asked).contains(answer);
    }

    /** Les réponses proposées : « DQquestion;paramètres|réponse;réponse ». */
    private static List<Integer> offeredBy(String asked) {
        int answers = asked.indexOf('|');
        return answers < 0 ? List.of()
                : Arrays.stream(asked.substring(answers + 1).split(";")).map(Integer::valueOf).toList();
    }

    /** Les réponses qui mènent au plus court de cette question à l'une des réponses voulues. */
    private Optional<List<Integer>> pathTo(int question, List<Integer> goals) {
        Map<Integer, List<Integer>> paths = new LinkedHashMap<>(Map.of(question, List.of()));
        Deque<Integer> waiting = new ArrayDeque<>(List.of(question));
        while (!waiting.isEmpty()) {
            int current = waiting.poll();
            for (int answer : repliesTo(current)) {
                List<Integer> path = new ArrayList<>(paths.get(current));
                path.add(answer);
                if (goals.contains(answer)) {
                    return Optional.of(path);
                }
                for (int next : nextQuestions(answer)) {
                    if (paths.putIfAbsent(next, path) == null) {
                        waiting.add(next);
                    }
                }
            }
        }
        return Optional.empty();
    }

    private final Map<Integer, List<Integer>> replies = new HashMap<>();
    private final Map<Integer, List<Integer>> following = new HashMap<>();

    private List<Integer> repliesTo(int question) {
        if (replies.isEmpty()) {
            world.query("SELECT question_id, answer_id FROM dialog_question_answers", rows -> {
                replies.computeIfAbsent(rows.getInt(1), key -> new ArrayList<>()).add(rows.getInt(2));
            });
        }
        return replies.getOrDefault(question, List.of());
    }

    /** La question suivante, et celles qui peuvent la remplacer selon le joueur. */
    private List<Integer> nextQuestions(int answer) {
        if (following.isEmpty()) {
            world.query("""
                    SELECT answer_id, next_question_id FROM dialog_answer_effects WHERE next_question_id IS NOT NULL
                    UNION SELECT e.answer_id, r.target_question_id FROM dialog_answer_effects e
                    JOIN dialog_question_redirects r ON r.question_id = e.next_question_id""", rows -> {
                        following.computeIfAbsent(rows.getInt(1), key -> new ArrayList<>()).add(rows.getInt(2));
                    });
        }
        return following.getOrDefault(answer, List.of());
    }

    private void giveItems(TestPlayer player, String query, Object... arguments) throws Exception {
        for (Map<String, Object> item : world.queryForList(query, arguments)) {
            player.command("ITEM " + item.get("item_template_id") + ' ' + item.get("quantity"));
        }
    }

    private void greet(TestPlayer player, int npc) throws Exception {
        greet(player, world.queryForObject("SELECT MIN(map_id) FROM npc_placements WHERE template_id = ?", Integer.class,
                npc), npc);
    }

    private static int questionId(String asked) {
        return asked.equals("DCE") ? 0 : Integer.parseInt(asked.substring("DQ".length()).split("[;|]")[0]);
    }

    private static boolean isStarted(TestPlayer player, int quest) throws Exception {
        player.client().send("QL");
        return Arrays.stream(readUntilPrefix(player.client(), "QL").substring("QL".length()).split("\\|"))
                .anyMatch(entry -> entry.replace("+", "").startsWith(quest + ";"));
    }

    /** Objectifs de l'étape en cours qui restent à remplir, d'après la page du journal. */
    private static List<Integer> pendingObjectives(TestPlayer player, int quest) throws Exception {
        player.client().send("QS" + quest);
        String objectives = readUntilPrefix(player.client(), "QS").split("\\|", -1)[2];
        return Arrays.stream(objectives.split(";"))
                .filter(objective -> objective.endsWith(",0"))
                .map(objective -> Integer.valueOf(objective.split(",")[0]))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private static int number(Map<String, Object> row, String column) {
        return ((Number) row.get(column)).intValue();
    }
}
