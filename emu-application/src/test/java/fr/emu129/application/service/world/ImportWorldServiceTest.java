package fr.emu129.application.service.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.port.in.world.ImportWorldResult;
import fr.emu129.application.port.out.WorldArchive;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.Teleporter;

class ImportWorldServiceTest {

    private static final int MAP_COUNT = ImportWorldService.BATCH_SIZE + 7;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final FixedExperience experience = new FixedExperience();
    private final InMemoryTeleporters teleporters = new InMemoryTeleporters();

    ImportWorldServiceTest() {
        experience.save(ExperienceTable.empty());
    }

    private static WorldArchive archive(boolean available) {
        return new WorldArchive() {
            @Override
            public boolean isAvailable() {
                return available;
            }

            @Override
            public String description() {
                return "test archive";
            }

            @Override
            public ExperienceTable readExperience() {
                return ExperienceTable.of(Map.of(1, 0L, 2, 110L, 3, 650L));
            }

            @Override
            public void readTeleporters(Consumer<Teleporter> consumer) {
                consumer.accept(new Teleporter(new MapPosition(1, 10), new MapPosition(2, 20)));
            }

            @Override
            public void readMaps(Consumer<GameMap> consumer) {
                IntStream.rangeClosed(1, MAP_COUNT).mapToObj(id -> new GameMap(id, "0706131721", "", 15, 17,
                        MapCoordinates.UNKNOWN, "")).forEach(consumer);
            }
        };
    }

    @Test
    void importsMapsInBatchesAndExperienceOnce() {
        ImportWorldResult result = new ImportWorldService(archive(true), maps, experience, teleporters).importIfEmpty();

        assertThat(result).isEqualTo(new ImportWorldResult.Imported(MAP_COUNT, 3, 1, "test archive"));
        assertThat(teleporters.findAt(new MapPosition(1, 10))).isPresent();
        assertThat(maps.saveCalls()).isEqualTo(2);
        assertThat(experience.load().ceilingOf(new Level(2))).isEqualTo(650);

        assertThat(new ImportWorldService(archive(true), maps, experience, teleporters).importIfEmpty())
                .isEqualTo(new ImportWorldResult.AlreadyImported(MAP_COUNT));
    }

    @Test
    void reportsMissingArchive() {
        assertThat(new ImportWorldService(archive(false), maps, experience, teleporters).importIfEmpty())
                .isEqualTo(new ImportWorldResult.SourceUnavailable("test archive"));
        assertThat(maps.count()).isZero();
    }
}
