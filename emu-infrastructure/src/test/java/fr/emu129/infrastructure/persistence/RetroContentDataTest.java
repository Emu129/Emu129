package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.calendar.GiftMission;
import fr.emu129.domain.calendar.StolenCrate;
import fr.emu129.domain.calendar.EggHunt;
import fr.emu129.domain.calendar.WorldEvent;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.item.SoulVessel;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.mount.BreedingItem;
import fr.emu129.domain.mount.BreedingItemKind;
import fr.emu129.domain.scene.SceneryTouch;
import fr.emu129.domain.world.MapPosition;

/** Les contenus repris du Dofus Retro (tools/generate_retro_content_migration.py) sont complets et jouables. */
class RetroContentDataTest {

    private static final Path TEXT = Path.of("..", "lang", "text");
    private static final Pattern NAME = Pattern.compile("^[MI](?:\\.u)?\\[(\\d+)] = .*\\bn: \"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final int SUMMON_EFFECT = 181;

    @TempDir
    static Path directory;

    private static JdbcTemplate jdbc;

    @BeforeAll
    static void migrateDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        jdbc = new JdbcTemplate(dataSource);
    }

    @Test
    void everythingAMigrationCitesExists() {
        assertThat(jdbc.queryForList("PRAGMA foreign_key_check")).isEmpty();
    }

    @Test
    void everyTempleTeachesTheDoppleSpellOfItsClass() {
        assertThat(jdbc.queryForList("SELECT breed_id, spell_id FROM dialog_answer_breed_spells"))
                .hasSize(Breed.values().length).allSatisfy(row ->
                        assertThat(Breed.fromId((int) row.get("breed_id")).orElseThrow().doppleSpellId())
                                .isEqualTo(row.get("spell_id")));
    }

    @ParameterizedTest
    @CsvSource({"monsters, monsters, 1170, 1220", "items, item_templates, 11474, 11701",
            "monsters, monsters, 2973, 3006", "items, item_templates, 13162, 13182",
            "items, item_templates, 13081, 13095"})
    void theClientKnowsEachMonsterAndItemByItsName(String text, String table, int first, int last)
            throws IOException {
        Map<Integer, String> names = new HashMap<>();
        for (String line : Files.readAllLines(TEXT.resolve(text + "_fr.txt"))) {
            Matcher found = NAME.matcher(line);
            if (found.find()) {
                names.put(Integer.valueOf(found.group(1)), found.group(2).strip());
            }
        }
        jdbc.query("SELECT id, name FROM " + table + " WHERE id BETWEEN " + first + " AND " + last,
                row -> {
                    assertThat(names.get(row.getInt("id"))).as(table + " " + row.getInt("id"))
                            .isEqualTo(row.getString("name").strip());
                });
    }

    /** Quatre combats, une salle de passage où l'on choisit de se protéger ou non, le boss, puis la sortie. */
    @ParameterizedTest
    @CsvSource({"11474, 11971, 11970, 11976, 1170, 11700, 7115", "11475, 11965, 11969, 11975, 1195, 11701, 7114"})
    void aDungeonLeadsFromItsGatekeeperToItsBossAndOut(int key, int firstRoom, int passage, int bossRoom, int boss,
                                                       int potion, int dofus) {
        int entrance = number("SELECT entrance_map_id FROM dungeons WHERE key_item_id = " + key);
        assertThat(number("SELECT first_room_map_id FROM dungeons WHERE key_item_id = " + key)).isEqualTo(firstRoom);
        int room = firstRoom;
        for (int fight = 1; fight <= 4; fight++) {
            assertThat(monstersIn(room)).as("monsters in room %d", fight).hasSizeGreaterThanOrEqualTo(5);
            room = number("SELECT target_map_id FROM dungeon_rooms WHERE map_id = " + room);
        }
        assertThat(room).isEqualTo(passage);
        assertThat(monstersIn(passage)).isEmpty();
        assertThat(jdbc.queryForList("""
                SELECT target_map_id FROM dialog_passages WHERE map_id = ? ORDER BY position""", Integer.class, passage))
                .containsExactly(bossRoom, bossRoom, entrance);
        assertThat(number("SELECT item_template_id FROM dialog_passage_items WHERE consumed = 1 AND map_id = " + passage))
                .isEqualTo(potion);
        assertThat(monstersIn(bossRoom)).hasSize(5).contains(boss);
        assertThat(number("SELECT target_map_id FROM dungeon_rooms WHERE map_id = " + bossRoom)).isEqualTo(entrance);
        assertThat(number("SELECT COUNT(*) FROM monster_drops WHERE availability = 'PERMANENT' AND monster_id = " + boss
                + " AND item_template_id = " + dofus)).isOne();
    }

    @ParameterizedTest
    @CsvSource({"163", "164", "216"})
    void aNewItemSetCanBeCraftedAndRewardsEachItem(int set) {
        List<Integer> items = jdbc.queryForList("SELECT item_template_id FROM item_set_items WHERE set_id = ?",
                Integer.class, set);

        assertThat(items).hasSize(4).allSatisfy(item -> {
            assertThat(number("SELECT COUNT(*) FROM skill_recipes WHERE item_template_id = " + item)).isPositive();
            assertThat(number("SELECT COUNT(*) FROM recipe_ingredients WHERE item_template_id = " + item)).isPositive();
            assertThat(number("SELECT COUNT(*) FROM item_template_effects WHERE template_id = " + item)).isPositive();
        });
        assertThat(jdbc.queryForList("SELECT DISTINCT item_count FROM item_set_bonuses WHERE set_id = ? ORDER BY 1",
                Integer.class, set)).containsExactly(2, 3, 4);
    }

    @Test
    void everyMonsterThatQuTanSummonsExistsAndCanFight() {
        List<Integer> summoned = jdbc.queryForList("SELECT DISTINCT param_1 FROM spell_effects WHERE spell_id = 1191 "
                + "AND effect_id = " + SUMMON_EFFECT, Integer.class);

        assertThat(summoned).containsExactlyInAnyOrder(1198, 1199, 1200, 1203).allSatisfy(monster -> assertThat(number(
                "SELECT COUNT(DISTINCT grade) FROM monster_grade_spells WHERE monster_id = " + monster)).isEqualTo(5));
    }

    /** Deux combats, puis la bougie qui laisse la relique de la branche et ramène à l'entrée. */
    @ParameterizedTest
    @CsvSource({"264, 12281, 12283, 2996, 13164", "288, 12284, 12286, 2976, 13162",
            "120, 12287, 12289, 2984, 13163", "442, 12290, 12292, 2973, 13165"})
    void aBranchOfTheSanctuaryLeadsToItsRelic(int sun, int firstRoom, int candleRoom, int master, int relic) {
        assertThat(number("SELECT target_map_id FROM map_exits WHERE map_id = 12280 AND cell_id = " + sun))
                .isEqualTo(firstRoom);
        int secondRoom = number("SELECT target_map_id FROM dungeon_rooms WHERE map_id = " + firstRoom);

        assertThat(monstersIn(firstRoom)).hasSize(6).doesNotContain(master);
        assertThat(monstersIn(secondRoom)).hasSize(5).contains(master);
        assertThat(number("SELECT target_map_id FROM dungeon_rooms WHERE map_id = " + secondRoom))
                .isEqualTo(candleRoom);
        assertThat(new JdbcSceneryTouchRepository(jdbc).findAt(new MapPosition(candleRoom,
                number("SELECT cell_id FROM relic_candles WHERE map_id = " + candleRoom))))
                .hasValueSatisfying(touch -> assertThat(touch).isInstanceOfSatisfying(SceneryTouch.RelicCandle.class,
                        candle -> {
                            assertThat(candle.relicTemplateId()).isEqualTo(relic);
                            assertThat(candle.destination().mapId()).isEqualTo(12280);
                        }));
    }

    /** Une réponse par choix de reliques : chaque maître dont on n'a pas la relique se bat près du boss. */
    @Test
    void theFewerRelicsAreGivenTheMoreMastersHelpTheGhost() {
        Map<Integer, Integer> masters = Map.of(13162, 2976, 13163, 2984, 13164, 2996, 13165, 2973);
        List<Integer> answers = jdbc.queryForList("""
                SELECT answer_id FROM dialog_question_answers WHERE question_id = 9942 AND position < 15""",
                Integer.class);

        assertThat(answers).hasSize(15).allSatisfy(answer -> {
            List<Integer> relics = jdbc.queryForList("""
                    SELECT item_template_id FROM dialog_answer_cost_items WHERE answer_id = ? AND consumed = 1""",
                    Integer.class, answer);
            int room = number("SELECT map_id FROM dialog_answer_effects WHERE answer_id = " + answer);
            String condition = jdbc.queryForObject("SELECT expression FROM dialog_answer_conditions WHERE answer_id = ?",
                    String.class, answer);
            assertThat(masters.keySet()).allSatisfy(relic ->
                    assertThat(condition).contains((relics.contains(relic) ? "PO=" : "PO!") + relic));
            assertThat(monstersIn(room)).contains(2997).hasSize(5 - relics.size())
                    .doesNotContainAnyElementsOf(relics.stream().map(masters::get).toList());
            assertThat(number("SELECT target_map_id FROM dungeon_rooms WHERE map_id = " + room)).isEqualTo(12279);
        });
        assertThat(answers.stream().map(answer -> number("SELECT map_id FROM dialog_answer_effects WHERE answer_id = "
                + answer))).doesNotHaveDuplicates();
    }

    private static List<Integer> monstersIn(int map) {
        return jdbc.queryForList("""
                SELECT monster_id FROM fixed_monster_group_members member
                JOIN fixed_monster_groups found ON found.id = member.group_id WHERE map_id = ?""", Integer.class, map);
    }

    private static int number(String query) {
        Integer value = jdbc.queryForObject(query, Integer.class);
        return value == null ? 0 : value;
    }

    /** Aucune phrase de Jack Kitshan n'est perdue, et chaque réponse mène quelque part. */
    @Test
    void jackKitshanSaysEverythingTheRetroGaveHim() {
        Set<Integer> heard = new HashSet<>(jdbc.queryForList(
                "SELECT question_id FROM npc_quest_greetings WHERE npc_template_id = 1485", Integer.class));
        heard.add(number("SELECT greeting_question_id FROM npc_templates WHERE id = 1485"));
        Deque<Integer> next = new ArrayDeque<>(heard);
        while (!next.isEmpty()) {
            int question = next.pop();
            List<Integer> leads = new ArrayList<>(jdbc.queryForList(
                    "SELECT target_question_id FROM dialog_question_redirects WHERE question_id = " + question,
                    Integer.class));
            leads.addAll(jdbc.queryForList("""
                    SELECT e.next_question_id FROM dialog_question_answers a
                    JOIN dialog_answer_effects e ON e.answer_id = a.answer_id
                    WHERE e.next_question_id IS NOT NULL AND a.question_id = """ + " " + question, Integer.class));
            leads.stream().filter(heard::add).forEach(next::push);
        }

        assertThat(heard).containsAll(IntStream.rangeClosed(9869, 9929).boxed().toList());
        assertThat(jdbc.queryForList("""
                SELECT a.answer_id FROM dialog_question_answers a WHERE a.question_id BETWEEN 9869 AND 9929
                AND a.answer_id NOT IN (SELECT answer_id FROM dialog_answer_effects)""", Integer.class)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"20283, DRINKING_TROUGH, 500, 10", "20304, SLAPPER, 4500, 110", "20305, STROKER, 250, 10",
            "20326, DRAGOBUTT, 10000, 90", "20332, MANGER, 3250, 100", "20348, LIGHTNING_THROWER, 10000, 90"})
    void theHandymenBuildTheEnclosureObjectsOfTheRetro(int item, BreedingItemKind kind, int durability, int gain) {
        assertThat(new JdbcMountCatalog(jdbc).findBreedingItem(item))
                .hasValue(new BreedingItem(item, kind, durability, gain));
        assertThat(number("SELECT COUNT(*) FROM skill_recipes WHERE skill_id = 171 AND item_template_id = " + item))
                .isEqualTo(1);
        assertThat(number("SELECT min_value FROM item_template_effects WHERE effect_id = 812 AND template_id = "
                + item))
                .as("it is new when built").isEqualTo(durability);
        assertThat(number("SELECT min_value FROM item_template_effects WHERE effect_id = 448 AND template_id = "
                + item))
                .as("it shows what it gives").isEqualTo(gain);
    }

    @Test
    void mountsAreCaughtWithBetterNetsAndKeptInWeightlessCertificates() {
        assertThat(jdbc.queryForList("""
                SELECT min_value FROM item_template_effects WHERE effect_id = 706 AND template_id IN (597, 20349, 20350)
                ORDER BY template_id""", Integer.class)).containsExactly(10, 20, 40);
        assertThat(number("SELECT COUNT(*) FROM skill_recipes WHERE item_template_id IN (597, 20349, 20350)"))
                .isEqualTo(3);
        assertThat(number("SELECT MAX(weight) FROM item_templates WHERE type_id = 97")).isZero();
        assertThat(new JdbcItemTemplateRepository(jdbc).findUseActions(2))
                .containsExactly(new UseAction.MakeMountChameleon());
        assertThat(number("SELECT COUNT(*) FROM recipe_ingredients WHERE item_template_id = 2")).isEqualTo(5);
    }

    @ParameterizedTest
    @CsvSource({"13081, 6000, 107, 557", "13082, 12000, 121, 558", "13083, 15000, 113, 559", "13084, 20000, 1045, 560",
            "13085, 25000, 1170, 561", "13086, 35000, 1195, 562"})
    void aDofusFragmentFeedsOnTheGuardianOfItsDofusAndFinishesItsQuest(int fragment, int capacity, int guardian,
                                                                      int quest) {
        SoulVessel vessel = new JdbcSoulVesselRepository(jdbc).findSoulVessel(fragment).orElseThrow();

        assertThat(vessel.capacity()).isEqualTo(capacity);
        assertThat(vessel.companions()).hasSize(1);
        assertThat(vessel.monsterIds()).contains(guardian);
        assertThat(vessel.objectiveIds()).hasSize(2);
        assertThat(number("""
                SELECT s.quest_id FROM quest_objectives o JOIN quest_steps s ON s.id = o.step_id
                WHERE o.id =""" + " " + vessel.objectiveIds().getFirst())).isEqualTo(quest);
        assertThat(number("""
                SELECT s.quest_id FROM quest_objectives o JOIN quest_steps s ON s.id = o.step_id
                WHERE o.id =""" + " " + vessel.objectiveIds().getLast())).isEqualTo(556);
        assertThat(number("SELECT item_template_id FROM quest_step_reward_items r JOIN quest_steps s ON s.id = r.step_id"
                + " WHERE s.quest_id = " + quest)).as("its bright version").isEqualTo(fragment + 6);
    }

    @Test
    void theStatueOfTheSourceGrantsItsGiftsAndTheFrescoNone() {
        JdbcSceneryTouchRepository touches = new JdbcSceneryTouchRepository(jdbc);

        assertThat(touches.findAt(new MapPosition(12332, 311))).hasValue(new SceneryTouch.Shrine(OptionalInt.of(4695),
                List.of(13813, 13814, 13815, 13816, 13817, 13818)));
        assertThat(touches.findAt(new MapPosition(12334, 166)))
                .hasValue(new SceneryTouch.Shrine(OptionalInt.of(4690), List.of()));
        assertThat(jdbc.queryForList("SELECT min_value FROM item_template_effects WHERE effect_id = 2196 "
                + "AND template_id BETWEEN 13813 AND 13818", Integer.class)).as("minutes").hasSize(6).containsOnly(120);
    }

    @Test
    void everyDialogOfTheSourceLeadsSomewhere() {
        assertThat(jdbc.queryForList("""
                SELECT a.answer_id FROM dialog_question_answers a WHERE a.question_id BETWEEN 10048 AND 10130
                AND a.answer_id NOT IN (SELECT answer_id FROM dialog_answer_effects)
                AND a.answer_id NOT IN (SELECT answer_id FROM dialog_answer_fights)""", Integer.class)).isEmpty();
        assertThat(jdbc.queryForList("""
                SELECT o.id FROM quest_objectives o JOIN quest_steps s ON s.id = o.step_id
                WHERE s.quest_id IN (1187, 1188)
                AND o.id NOT IN (SELECT objective_id FROM dialog_answer_quests WHERE objective_id IS NOT NULL)
                AND o.id NOT IN (SELECT objective_id FROM quest_objective_maps)
                AND o.id NOT IN (SELECT objective_id FROM shrines WHERE objective_id IS NOT NULL)
                AND o.monster_id IS NULL""", Integer.class)).as("objectives nothing completes").isEmpty();
    }

    @Test
    void felixHasAMissionForEveryLevelFromTwenty() {
        List<GiftMission> missions = new JdbcEventRepository(jdbc).findGiftMissions();

        assertThat(missions).hasSize(29).extracting(GiftMission::questId).containsExactlyElementsOf(
                IntStream.rangeClosed(495, 523).boxed().toList());
        assertThat(missions).contains(new GiftMission(495, 147, 20, 50));
        for (int level = 1; level <= 200; level++) {
            int current = level;
            // Deux au moins : on peut en demander une autre.
            assertThat(missions.stream().filter(mission -> mission.suits(current)).count()).as("level " + level)
                    .matches(count -> current < 20 ? count == 0 : count >= 2);
        }
        for (StolenCrate crate : StolenCrate.values()) {
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM item_surprises WHERE template_id = ?", Integer.class,
                    crate.giftTemplateId())).as(crate.name()).isGreaterThan(500);
        }
    }

    @Test
    void theVisitorsOfChristmasLeaveWithIt() {
        JdbcEventRepository events = new JdbcEventRepository(jdbc);

        assertThat(events.findNpcs(WorldEvent.CHRISTMAS)).hasSize(3).allSatisfy(visitor ->
                assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM npc_placements WHERE map_id = ? AND (cell_id = ? "
                        + "OR template_id = ?)", Integer.class, visitor.position().mapId(), visitor.position().cellId(),
                        visitor.templateId())).as(visitor.toString()).isZero());
        assertThat(events.findNpcs(WorldEvent.HALLOWEEN)).isEmpty();
        assertThat(events.findWanderers(WorldEvent.CHRISTMAS)).containsOnlyKeys(2819)
                .hasEntrySatisfying(2819, maps -> assertThat(maps).hasSizeGreaterThan(20));
    }

    @Test
    void theSiteTellsWhatEachEventBrings() {
        JdbcEventGuideSource guides = new JdbcEventGuideSource(jdbc);

        assertThat(guides.load(WorldEvent.HALLOWEEN)).satisfies(guide -> {
            assertThat(guide.monsters()).hasSize(8).contains(793, 3019);
            assertThat(guide.items()).contains(8168, 13106);
            assertThat(guide.visitors()).isEmpty();
        });
        assertThat(guides.load(WorldEvent.CHRISTMAS)).satisfies(guide -> {
            assertThat(guide.monsters()).containsExactly(2819);
            assertThat(guide.items()).contains(6962, 11732);
            assertThat(guide.visitors()).extracting(visitor -> visitor.name())
                    .containsExactly("Félix Nowel", "Hector Nowel", "Zezette Nowel");
        });
        assertThat(guides.load(WorldEvent.GROZILLA).monsters()).containsExactly(2795, 2800, 2801);
        assertThat(guides.load(WorldEvent.VALENTINE)).satisfies(guide -> {
            assertThat(guide.monsters()).containsExactly(1232);
            assertThat(guide.items()).containsExactly(9379, 9380, 9472);
        });
    }

    @Test
    void theEggsOfTheDragoeufPeninsulaWakeItsTwoDragons() {
        EggHunt hunt = new JdbcEventRepository(jdbc).findEggHunt(WorldEvent.GROZILLA).orElseThrow();

        assertThat(hunt.eggId()).isEqualTo(2795);
        assertThat(hunt.clutches()).hasSize(3).allSatisfy(clutch ->
                assertThat(clutch.maps()).hasSizeGreaterThanOrEqualTo(clutch.eggs()));
        assertThat(hunt.sleepers()).containsExactly(2800, 2801);
        assertThat(hunt.lairs()).hasSizeGreaterThan(20);
        assertThat(new JdbcEventRepository(jdbc).findEggHunt(WorldEvent.CHRISTMAS)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM map_monster_candidates WHERE monster_id IN "
                + "(2795, 2800, 2801)", Integer.class)).as("all year round").isZero();
    }

    @Test
    void halloweenOnlyReplacesMonstersThatLiveInItsAreas() {
        JdbcEventRepository events = new JdbcEventRepository(jdbc);

        assertThat(events.findReplacements(WorldEvent.HALLOWEEN)).hasSize(27).allSatisfy(replacement ->
                assertThat(jdbc.queryForObject("""
                        SELECT COUNT(*) FROM map_monster_candidates c JOIN maps m ON m.id = c.map_id
                        JOIN monster_grades g ON g.monster_id = ? AND g.grade = c.grade
                        WHERE m.sub_area_id = ? AND c.monster_id = ?""", Integer.class, replacement.replacementId(),
                        replacement.subAreaId(), replacement.monsterId())).as(replacement.toString()).isPositive());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM map_monster_candidates WHERE monster_id IN "
                + "(793, 794, 2964, 2965, 2966, 2967, 2968, 3019)", Integer.class)).as("all year round").isZero();
        assertThat(events.findWanderers(WorldEvent.HALLOWEEN)).containsOnlyKeys(3019)
                .hasEntrySatisfying(3019, maps -> assertThat(maps).hasSizeGreaterThan(20));
    }

    /** Vaut aussi pour les événements à venir (EMU129-357). */
    @ParameterizedTest
    @EnumSource(WorldEvent.class)
    void nothingOfAnEventLivesInTheWorldAllYearRound(WorldEvent event) {
        JdbcEventRepository events = new JdbcEventRepository(jdbc);
        Set<Integer> monsters = new HashSet<>(events.findWanderers(event).keySet());
        events.findReplacements(event).forEach(replacement -> monsters.add(replacement.replacementId()));
        events.findEggHunt(event).ifPresent(hunt -> {
            monsters.add(hunt.eggId());
            monsters.addAll(hunt.sleepers());
        });

        assertThat(monsters).as("what the event brings").isNotEmpty().allSatisfy(monster -> {
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM map_monster_candidates WHERE monster_id = ?",
                    Integer.class, monster)).as("maps with monster " + monster).isZero();
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM fixed_monster_group_members WHERE monster_id = ?",
                    Integer.class, monster)).as("fixed groups with monster " + monster).isZero();
        });
        assertThat(events.findNpcs(event)).allSatisfy(visitor ->
                assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM npc_placements WHERE map_id = ? AND template_id = ?",
                        Integer.class, visitor.position().mapId(), visitor.templateId())).as(visitor.toString()).isZero());
    }

    @Test
    void cursesLastThreeFightsRosinessFifteenAndMasksThirty() {
        JdbcEventRepository events = new JdbcEventRepository(jdbc);

        assertThat(events.findCurses()).hasSize(8).containsEntry(793, 8169).allSatisfy((monster, curse) ->
                assertThat(jdbc.queryForObject("SELECT min_value FROM item_template_effects WHERE template_id = ? "
                        + "AND effect_id = 811", Integer.class, curse)).as("curse of " + monster)
                        .isEqualTo(monster == 1232 ? 15 : 3));
        assertThat(events.findMasks()).hasSize(7).allSatisfy(mask -> {
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM item_cosmetics WHERE template_id = ?", Integer.class,
                    mask.templateId())).as("cosmetic " + mask).isOne();
            assertThat(jdbc.queryForObject("SELECT max_value FROM item_template_effects WHERE template_id = ? "
                    + "AND effect_id = 2149", Integer.class, mask.templateId())).isEqualTo(30);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM item_surprises WHERE template_id = ?", Integer.class,
                    mask.giftTemplateId())).isPositive();
        });
    }

    /** Une salle de donjon sans monstre doit avoir une raison : la lister ici, ou lui donner des monstres. */
    @Test
    void onlyKnownDungeonMapsHaveNoMonster() {
        List<Integer> entrancesExitsAndCharacters = List.of(2084, 6823, 6840, 8309, 8349, 8502, 8712, 8715, 8717, 8719,
                8978, 9120, 9123, 9126, 9522, 9579, 9604, 9717, 9767, 9785, 9786, 9877, 9881, 9989, 10110, 10112, 10150,
                10151, 10165, 10199, 10213, 10231, 10235, 10352, 10359, 10364, 10813, 11069, 11886, 11952, 11962, 11969,
                11970, 12279, 12280);
        List<Integer> doorsCorridorsAndRelics = List.of(6692, 6720, 6812, 6813, 6900, 6901, 6902, 6904, 7518, 7530, 7531,
                7532, 7533, 7534, 7535, 7536, 7537, 7538, 7539, 8289, 9124, 9526, 9558, 9588, 9753, 9754, 9756, 9876,
                10124, 10126, 10127, 10154, 11934, 11935, 12283, 12286, 12289, 12292);
        List<Integer> dragonPigMaze = List.of(9373, 9374, 9375, 9377, 9380, 9382, 9388, 9391, 9393, 9394, 9395, 9396,
                9397, 9398);
        Set<Integer> expected = new HashSet<>(entrancesExitsAndCharacters);
        expected.addAll(doorsCorridorsAndRelics);
        expected.addAll(dragonPigMaze);

        assertThat(jdbc.queryForList("""
                SELECT map_id FROM dungeon_maps
                WHERE map_id NOT IN (SELECT map_id FROM fixed_monster_groups)
                    AND map_id NOT IN (SELECT c.map_id FROM map_monster_candidates c
                        JOIN map_monster_spawns s ON s.map_id = c.map_id WHERE s.group_count > 0)""", Integer.class))
                .containsExactlyInAnyOrderElementsOf(expected);
    }

    @Test
    void theFirefouxDungeonHasSixRoomsOfEightMonstersBeforeItsBoss() {
        List<Integer> rooms = jdbc.queryForList(
                "SELECT map_id FROM dungeon_guide_rooms WHERE dungeon_id = 14 ORDER BY position", Integer.class);

        assertThat(rooms).containsExactly(8279, 8338, 8340, 8342, 8345, 8344, 8347, 8357);
        assertThat(rooms.subList(1, 7)).allSatisfy(map -> assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM fixed_monster_group_members m JOIN fixed_monster_groups g ON g.id = m.group_id
                WHERE g.map_id = ?""", Integer.class, map)).isEqualTo(8));
    }
}
