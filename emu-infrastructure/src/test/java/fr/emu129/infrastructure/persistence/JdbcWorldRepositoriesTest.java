package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogParameter;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapPlace;
import fr.emu129.domain.world.Teleporter;

/** Les migrations de la base monde (schéma et contenu) et les dépôts qui la lisent, sur une vraie base SQLite. */
class JdbcWorldRepositoriesTest {

    private static final int ASTRUB_START = 7411;

    @TempDir
    static Path directory;

    private static JdbcTemplate jdbc;
    private static JdbcMapRepository maps;

    @BeforeAll
    static void migrateDatabase() {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        jdbc = new JdbcTemplate(dataSource);
        maps = new JdbcMapRepository(jdbc, new TransactionTemplate(new DataSourceTransactionManager(dataSource)));
    }

    @Test
    void contentRespectsEveryForeignKey() {
        assertThat(jdbc.queryForList("PRAGMA foreign_key_check")).isEmpty();
    }

    @Test
    void readsMapsWithTheirZones() {
        assertThat(maps.count()).isGreaterThan(5000);
        GameMap start = maps.findById(ASTRUB_START).orElseThrow();
        assertThat(start.cellCount()).isEqualTo(479);
        assertThat(start.key()).isNotEmpty();

        MapPlace place = maps.findPlace(ASTRUB_START).orElseThrow();
        assertThat(place.area()).isEqualTo("Astrub");
        assertThat(place.superArea()).isEqualTo("Continent Amaknien");
    }

    @Test
    void sameCoordinatesExistInIncarnamAndOnTheContinent() {
        List<MapPlace> places = maps.findPlacesAt(-4, 3);

        assertThat(places).extracting(MapPlace::area).contains("Incarnam");
        assertThat(places).extracting(MapPlace::superArea).contains("Zone de départ", "Continent Amaknien");
        assertThat(places.stream().filter(found -> found.isIn("incarnam")))
                .allMatch(found -> found.area().equals("Incarnam"));
    }

    @Test
    void updatesTheVersionKeyAndCellsOfAMap() {
        GameMap original = maps.findById(ASTRUB_START + 1).orElseThrow();
        GameMap updated = new GameMap(original.id(), "0801010101", "", original.width(), original.height(),
                original.coordinates(), original.cellData());

        maps.updateAll(List.of(updated));

        assertThat(maps.findById(original.id())).contains(updated);
        assertThat(jdbc.queryForObject("SELECT cipher_key FROM maps WHERE id = ?", String.class, original.id())).isNull();
        maps.updateAll(List.of(original));
    }

    @Test
    void readsMapExitsAndZaaps() {
        JdbcTeleporterRepository exits = new JdbcTeleporterRepository(jdbc);
        List<Teleporter> fromStart = exits.findOnMap(ASTRUB_START);

        assertThat(fromStart).isNotEmpty();
        assertThat(exits.findAt(fromStart.getFirst().location())).contains(fromStart.getFirst());
        assertThat(new JdbcZaapRepository(jdbc).count()).isEqualTo(32);
    }

    @Test
    void readsNpcsWithNamesAccessoriesAndDialogs() {
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);
        NpcTemplate hersa = npcs.findTemplates(Set.of(192)).get(192);

        assertThat(hersa.name()).startsWith("Hersa Griffe Sombre");
        assertThat(hersa.accessories()).isEqualTo("5fa,2bf,309,0,0");
        assertThat(hersa.tertiaryColor()).isEqualTo(NpcTemplate.DEFAULT_COLOR);
        assertThat(hersa.talks()).isTrue();
        assertThat(npcs.countSpawns()).isGreaterThan(400);

        assertThat(npcs.findQuestion(318).orElseThrow().parameters()).containsExactly(DialogParameter.BANK_COST);
        assertThat(npcs.findAnswer(605).orElseThrow().actions())
                .contains(new AnswerAction.Teleport(new MapPosition(1856, 226)));
        assertThat(npcs.findQuestion(-5)).isEmpty();
    }

    @Test
    void readsMonstersInLevelsAlthoughTablesStoreGrades() {
        JdbcMonsterRepository monsters = new JdbcMonsterRepository(jdbc);

        assertThat(monsters.findMonsters(Set.of(31)).get(31).name()).isEqualTo("Larve Bleue");
        MapMonsterRules rules = monsters.findRules(5).orElseThrow();
        assertThat(rules.pool()).hasSize(10);
        for (MonsterGrade grade : rules.pool()) {
            assertThat(monsters.findMonsters(Set.of(grade.monsterId())).get(grade.monsterId()).hasLevel(grade.level()))
                    .isTrue();
        }
        List<FixedMonsterGroup> fixed = monsters.findFixedGroups(534);
        assertThat(fixed).extracting(FixedMonsterGroup::position).contains(new MapPosition(534, 211));
    }

    @Test
    void readsTheExperienceTable() {
        Map<Integer, Long> floors = new JdbcExperienceRepository(jdbc).load().floorsByLevel();

        assertThat(floors).hasSizeGreaterThanOrEqualTo(200).containsEntry(1, 0L);
        assertThat(new JdbcExperienceRepository(jdbc).load().ceilingOf(new Level(1))).isPositive();
    }
}
