package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.conquest.Prism;
import fr.emu129.domain.conquest.Territories;
import fr.emu129.domain.conquest.Village;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.prison.PenalCode;
import fr.emu129.domain.prison.Prison;
import fr.emu129.domain.world.MapLayout;

/** Les territoires du monde livré, et les prismes d'une vraie sauvegarde SQLite. */
class JdbcConquestRepositoriesTest {

    private static final int VILLAGES = 7;
    private static final int ZONES = 109;
    private static final int ASTRUB_AREA = 18;
    private static final int INCARNAM_AREA = 45;
    private static final int BONTA_AREA = 7;
    private static final int BRAKMAR_AREA = 11;
    private static final int GREEN_HEART = 5383;

    @TempDir
    static Path directory;

    private static JdbcTemplate world;
    private static Territories territories;

    private static SQLiteDataSource sqlite(Path file) {
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + file);
        return dataSource;
    }

    @BeforeAll
    static void migrateWorld() {
        SQLiteDataSource dataSource = sqlite(directory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        world = new JdbcTemplate(dataSource);
        territories = new JdbcTerritoryRepository(world).load();
    }

    @Test
    void villagesAreSharedBetweenTheCities() {
        assertThat(territories.villages()).hasSize(VILLAGES).extracting(Village::founder)
                .contains(Alignment.BONTA, Alignment.BRAKMAR);
    }

    @Test
    void astrubAndIncarnamCannotBeConquered() {
        assertThat(territories.all()).hasSize(ZONES)
                .noneMatch(territory -> Set.of(ASTRUB_AREA, INCARNAM_AREA).contains(territories.areaOf(territory)));
    }

    /** Une zone affichée neutre est une zone où un prisme se pose. */
    @Test
    void aPrismFitsInEveryTerritory() {
        List<Integer> welcoming = world.queryForList("""
                SELECT DISTINCT maps.sub_area_id FROM maps
                JOIN map_fight_places ON map_fight_places.map_id = maps.id
                LEFT JOIN map_capabilities ON map_capabilities.map_id = maps.id
                WHERE COALESCE(capabilities, 0) & 64 = 0""", Integer.class);
        assertThat(territories.all()).filteredOn(territory -> territories.village(territory).isEmpty())
                .isSubsetOf(welcoming);
    }

    private static JdbcMapRepository maps() {
        return new JdbcMapRepository(world, new TransactionTemplate(
                new DataSourceTransactionManager(world.getDataSource())));
    }

    @Test
    void eachCityHasItsPrisonAndOnlyTheHighestGradesAreHopeless() {
        PenalCode code = new JdbcPrisonRepository(world).load();
        assertThat(code.prisons()).extracting(Prison::city)
                .containsExactlyInAnyOrder(Alignment.BONTA, Alignment.BRAKMAR);
        assertThat(code.sentences().keySet()).containsExactlyInAnyOrder(1, 2, 3, 4, 5, 6, 7, 8);
        code.prisons().forEach(prison -> {
            assertThat(MapLayout.of(maps().findById(prison.cell().mapId()).orElseThrow())
                    .isWalkable(prison.cell().cellId())).as("cell of " + prison.city()).isTrue();
            assertThat(world.queryForObject("SELECT COUNT(*) FROM npc_placements WHERE map_id = ? AND template_id = ?",
                    Integer.class, prison.cell().mapId(), prison.guardNpcId())).as("guard").isEqualTo(1);
        });
    }

    /** On ne pose un prisme qu'à côté d'une zone de son camp : de proche en proche, tout doit pouvoir se prendre. */
    @ParameterizedTest
    @ValueSource(ints = {BONTA_AREA, BRAKMAR_AREA})
    void eachCityCanReachTheWholeContinent(int cityArea) {
        Set<Integer> reached = new HashSet<>();
        Deque<Integer> toVisit = new ArrayDeque<>();
        territories.all().stream().filter(territory -> territories.neighboursOf(territory).stream()
                .anyMatch(neighbour -> territories.areaOf(neighbour) == cityArea)).forEach(toVisit::add);
        while (!toVisit.isEmpty()) {
            int territory = toVisit.poll();
            if (territories.all().contains(territory) && reached.add(territory)) {
                toVisit.addAll(territories.neighboursOf(territory));
            }
        }

        assertThat(territories.all()).allMatch(reached::contains);
    }

    @Test
    void villagesAreWhereOneCanStand() {
        JdbcMapRepository maps = maps();
        for (Village village : territories.villages()) {
            for (MapPosition place : List.of(village.heart().position(), village.arrival())) {
                assertThat(MapLayout.of(maps.findById(place.mapId()).orElseThrow()).isWalkable(place.cellId()))
                        .as("%s", place).isTrue();
            }
            assertThat(world.queryForObject("SELECT COUNT(*) FROM map_exits WHERE target_map_id = ? AND map_id <> ?",
                    Integer.class, village.heart().mapId(), village.heart().mapId())).as("a way in").isPositive();
        }
    }

    /** Le cœur du village, et non un prisme, attend au fond de sa salle : le client en a un par cité. */
    @Test
    void everyVillageHasItsHeart() {
        for (Village village : territories.villages()) {
            MapPosition place = village.heart().position();
            assertThat(new JdbcMonsterRepository(world, new TransactionTemplate(
                    new DataSourceTransactionManager(world.getDataSource()))).findFixedGroups(place.mapId()))
                    .as("heart of %d", village.subAreaId()).singleElement().satisfies(group -> {
                        assertThat(group.position()).isEqualTo(place);
                        assertThat(group.motionless()).isTrue();
                        assertThat(group.members()).extracting(FixedMonsterGroup.Member::monsterId)
                                .containsExactly(village.heart().monsterOf(Alignment.BONTA));
                    });
            for (Alignment city : List.of(Alignment.BONTA, Alignment.BRAKMAR)) {
                assertThat(world.queryForMap("SELECT alignment, name LIKE 'Coeur d%' AS heart FROM monsters WHERE id = ?",
                        village.heart().monsterOf(city))).containsEntry("alignment", city.id()).containsEntry("heart", 1);
            }
            assertThat(maps().findFightPlaces(place.mapId())).as("one can fight there").isPresent();
        }
    }

    @Test
    void guardsOfBothSidesExistWithTheirCharacteristics() {
        List<Integer> guards = world.queryForList("""
                SELECT bonta_monster_id FROM conquest_village_guards
                UNION SELECT brakmar_monster_id FROM conquest_village_guards""", Integer.class);
        assertThat(guards).hasSize(46);
        for (int guard : guards) {
            assertThat(world.queryForObject("SELECT MIN(life) FROM monster_grades WHERE monster_id = ?",
                    Integer.class, guard)).as("life of %d", guard).isGreaterThanOrEqualTo(100);
        }
    }

    @Test
    void itemsOfTheConquestAreUsable() {
        JdbcItemTemplateRepository items = new JdbcItemTemplateRepository(world);
        assertThat(items.findUseActions(8990)).containsExactly(new UseAction.PlacePrism());
        assertThat(items.findUseActions(9039)).containsExactly(new UseAction.ReturnToPrism());
        for (int potion : List.of(7426, 7427, 7428, 7429, 7430, 7431, 9036)) {
            assertThat(items.findUseActions(potion).getFirst()).isInstanceOfSatisfying(UseAction.GoToVillage.class,
                    action -> assertThat(territories.village(action.subAreaId())).isPresent());
        }
    }

    @Test
    void prismsAreKept(@TempDir Path saveDirectory) {
        SQLiteDataSource dataSource = sqlite(saveDirectory.resolve("save.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").load().migrate();
        JdbcPrismRepository prisms = new JdbcPrismRepository(JdbcClient.create(dataSource));
        Instant noon = Instant.parse("2026-12-27T12:00:00Z");

        Prism placed = prisms.add(54, Alignment.BRAKMAR, new MapPosition(1770, 200), noon);
        Prism other = prisms.add(68, Alignment.BONTA, new MapPosition(2579, 200), noon);
        Prism stronger = placed.gainingHonour(250);
        prisms.update(stronger);
        assertThat(prisms.findAll()).containsExactlyInAnyOrder(stronger, other);
        prisms.remove(other.id());
        assertThat(prisms.findAll()).containsExactly(stronger);
    }

    @Test
    void anOldSaveLosesItsVillagePrismsButNotTheirOwners(@TempDir Path saveDirectory) {
        SQLiteDataSource dataSource = sqlite(saveDirectory.resolve("save.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").target("54").load().migrate();
        JdbcClient jdbc = JdbcClient.create(dataSource);
        JdbcPrismRepository prisms = new JdbcPrismRepository(jdbc);
        prisms.add(62, Alignment.BONTA, new MapPosition(GREEN_HEART, 239), Instant.EPOCH);
        prisms.add(76, Alignment.NEUTRAL, new MapPosition(6848, 240), Instant.EPOCH);
        Prism plain = prisms.add(68, Alignment.BRAKMAR, new MapPosition(2579, 200), Instant.EPOCH);

        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").load().migrate();

        assertThat(prisms.findAll()).containsExactly(plain);
        JdbcVillageOwnerRepository owners = new JdbcVillageOwnerRepository(jdbc);
        assertThat(owners.findAll()).containsExactly(Map.entry(62, Alignment.BONTA));
        owners.save(62, Alignment.BRAKMAR);
        owners.save(468, Alignment.BONTA);
        assertThat(owners.findAll()).containsOnly(Map.entry(62, Alignment.BRAKMAR), Map.entry(468, Alignment.BONTA));
    }
}
