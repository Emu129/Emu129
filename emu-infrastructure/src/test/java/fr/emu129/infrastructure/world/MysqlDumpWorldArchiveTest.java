package fr.emu129.infrastructure.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.Teleporter;

class MysqlDumpWorldArchiveTest {

    private static final String DUMP = """
            -- Export de test, au format des émulateurs 1.29
            DROP TABLE IF EXISTS `experience`;
            CREATE TABLE `experience` (
              `lvl` int(11) NOT NULL,
              `perso` bigint(11) NOT NULL,
              `pvp` int(11) NOT NULL
            ) ENGINE=MyISAM DEFAULT CHARSET=latin1;
            INSERT INTO `experience` VALUES ('1', '0', '0');
            INSERT INTO `experience` VALUES ('3', '650', '1500');
            INSERT INTO `experience` VALUES ('2', '110', '500');
            CREATE TABLE `maps` (
              `id` int(11) NOT NULL,
              `date` varchar(50) NOT NULL,
              `width` int(11) NOT NULL DEFAULT '-1',
              `heigth` int(11) NOT NULL DEFAULT '-1',
              `places` varchar(300) NOT NULL DEFAULT '|',
              `key` text NOT NULL,
              `mapData` text NOT NULL,
              `mappos` varchar(15) NOT NULL DEFAULT '0,0,0',
              PRIMARY KEY (`id`)
            ) ENGINE=MyISAM DEFAULT CHARSET=latin1;
            INSERT INTO `maps` VALUES ('7411', '0711291819', '15', '17', 'ab|cd', '6b6579', 'Hhaaeaaaaa', '4,-19,440');
            INSERT INTO `maps` VALUES ('5', 'v', '15', '17', '|', '', 'it\\'s, (odd)', 'broken'), \
            ('6', 'w', '1', '1', NULL, '', '', '1,2,3');
            CREATE TABLE `scripted_cells` (
              `MapID` int(11) NOT NULL,
              `CellID` int(11) NOT NULL,
              `ActionID` int(11) NOT NULL,
              `EventID` int(11) NOT NULL,
              `ActionsArgs` text NOT NULL,
              `Conditions` text NOT NULL,
              KEY `MapID` (`MapID`)
            ) ENGINE=MyISAM DEFAULT CHARSET=latin1;
            INSERT INTO `scripted_cells` VALUES ('7411', '456', '0', '1', '7412,36', '');
            INSERT INTO `scripted_cells` VALUES ('7411', '22', '0', '1', '7410,458', '-1');
            INSERT INTO `scripted_cells` VALUES ('7411', '30', '0', '1', '7410,1', 'PL>5');
            INSERT INTO `scripted_cells` VALUES ('7411', '31', '101', '1', '1', '');
            """;

    @TempDir
    Path directory;

    private MysqlDumpWorldArchive archive() throws IOException {
        Path dump = directory.resolve("Database.sql");
        Files.writeString(dump, DUMP, MysqlDumpReader.DUMP_CHARSET);
        return new MysqlDumpWorldArchive(dump);
    }

    @Test
    void readsExperienceWhateverTheRowOrder() throws IOException {
        ExperienceTable table = archive().readExperience();
        assertThat(table.size()).isEqualTo(3);
        assertThat(table.floorOf(new Level(2))).isEqualTo(110);
    }

    @Test
    void readsMapsWithQuotesEscapesAndSeveralRowsPerInsert() throws IOException {
        List<GameMap> maps = new ArrayList<>();
        archive().readMaps(maps::add);

        assertThat(maps).containsExactly(
                new GameMap(7411, "0711291819", "6b6579", 15, 17, new MapCoordinates(4, -19, 440), "Hhaaeaaaaa"),
                new GameMap(5, "v", "", 15, 17, MapCoordinates.UNKNOWN, "it's, (odd)"),
                new GameMap(6, "w", "", 1, 1, new MapCoordinates(1, 2, 3), ""));
    }

    @Test
    void missingDumpIsReportedAsUnavailable() {
        assertThat(new MysqlDumpWorldArchive(directory.resolve("absent.sql")).isAvailable()).isFalse();
    }

    @Test
    void repairsATypoInTheExperienceTable() {
        Map<Integer, Long> floors = new HashMap<>(Map.of(1, 0L, 2, 534_476_000L, 3, 502_867_000L, 4, 567_839_000L));
        MysqlDumpWorldArchive.repairDecreasingLevels(floors);
        assertThat(floors).containsEntry(3, 551_157_500L);
        assertThat(ExperienceTable.of(floors).size()).isEqualTo(4);
    }

    @Test
    void readsOnlyUnconditionalTeleporters() throws IOException {
        List<Teleporter> teleporters = new ArrayList<>();
        archive().readTeleporters(teleporters::add);
        assertThat(teleporters).containsExactly(
                new Teleporter(new MapPosition(7411, 456), new MapPosition(7412, 36)),
                new Teleporter(new MapPosition(7411, 22), new MapPosition(7410, 458)));
    }
}
