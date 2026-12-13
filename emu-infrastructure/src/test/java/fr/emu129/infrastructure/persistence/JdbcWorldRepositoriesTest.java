package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.Teleporter;

/** Vérifie la base monde (migrations dédiées) sur une vraie base SQLite. */
class JdbcWorldRepositoriesTest {

    @TempDir
    Path directory;

    private JdbcTemplate jdbc;
    private TransactionTemplate transaction;
    private JdbcMapRepository maps;
    private JdbcExperienceRepository experience;

    @BeforeEach
    void migrateDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world/sqlite").load().migrate();
        jdbc = new JdbcTemplate(dataSource);
        transaction = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        maps = new JdbcMapRepository(jdbc, transaction);
        experience = new JdbcExperienceRepository(jdbc, transaction);
    }

    @Test
    void storesAndReplacesMaps() {
        GameMap astrub = new GameMap(7411, "0711291819", "6b6579", 15, 17, new MapCoordinates(4, -19, 440),
                "Hhaaeaaaaa".repeat(479));
        maps.saveAll(List.of(astrub, new GameMap(1, "0706131721", "", 15, 17, MapCoordinates.UNKNOWN, "")));
        assertThat(maps.count()).isEqualTo(2);
        assertThat(maps.findById(7411)).contains(astrub);
        assertThat(maps.findById(7411).orElseThrow().cellCount()).isEqualTo(479);

        GameMap updated = new GameMap(7411, "0801010101", "", 15, 17, MapCoordinates.UNKNOWN, "");
        maps.saveAll(List.of(updated));
        assertThat(maps.count()).isEqualTo(2);
        assertThat(maps.findById(7411)).contains(updated);
        assertThat(maps.findById(42)).isEmpty();
    }

    @Test
    void experienceIsEmptyUntilSaved() {
        assertThat(experience.load().isEmpty()).isTrue();

        experience.save(ExperienceTable.of(Map.of(1, 0L, 2, 110L, 3, 650L)));

        assertThat(experience.load().ceilingOf(new Level(2))).isEqualTo(650);
        JdbcExperienceRepository reloaded = new JdbcExperienceRepository(jdbc, transaction);
        assertThat(reloaded.load().floorsByLevel()).containsOnly(Map.entry(1, 0L), Map.entry(2, 110L), Map.entry(3, 650L));
    }

    @Test
    void storesTeleportersOnePerCell() {
        JdbcTeleporterRepository teleporters = new JdbcTeleporterRepository(jdbc, transaction);
        MapPosition border = new MapPosition(7411, 456);
        teleporters.saveAll(List.of(new Teleporter(border, new MapPosition(7412, 36))));
        teleporters.saveAll(List.of(new Teleporter(border, new MapPosition(7412, 1)),
                new Teleporter(border, new MapPosition(7412, 37))));

        assertThat(teleporters.count()).isEqualTo(1);
        assertThat(teleporters.findAt(border)).contains(new Teleporter(border, new MapPosition(7412, 37)));
        assertThat(teleporters.findAt(new MapPosition(7411, 1))).isEmpty();
    }
}
