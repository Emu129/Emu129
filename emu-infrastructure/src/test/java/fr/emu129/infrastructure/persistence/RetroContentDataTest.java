package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.sqlite.SQLiteDataSource;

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

    @ParameterizedTest
    @CsvSource({"monsters, monsters", "items, item_templates"})
    void theClientKnowsEachMonsterAndItemByItsName(String text, String table) throws IOException {
        Map<Integer, String> names = new HashMap<>();
        for (String line : Files.readAllLines(TEXT.resolve(text + "_fr.txt"))) {
            Matcher found = NAME.matcher(line);
            if (found.find()) {
                names.put(Integer.valueOf(found.group(1)), found.group(2).strip());
            }
        }
        jdbc.query("SELECT id, name FROM " + table + " WHERE id BETWEEN 1170 AND 1220 OR id BETWEEN 11474 AND 11701",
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
    @CsvSource({"163", "164"})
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

    private static List<Integer> monstersIn(int map) {
        return jdbc.queryForList("""
                SELECT monster_id FROM fixed_monster_group_members member
                JOIN fixed_monster_groups found ON found.id = member.group_id WHERE map_id = ?""", Integer.class, map);
    }

    private static int number(String query) {
        Integer value = jdbc.queryForObject(query, Integer.class);
        return value == null ? 0 : value;
    }
}
