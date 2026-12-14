package fr.emu129.application.service.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.InMemoryZaapRepository;
import fr.emu129.application.port.in.world.ImportWorldResult;
import fr.emu129.application.port.out.WorldArchive;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.Teleporter;
import fr.emu129.domain.world.Zaap;

class ImportWorldServiceTest {

    private static final int MAP_COUNT = ImportWorldService.BATCH_SIZE + 7;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final FixedExperience experience = new FixedExperience();
    private final InMemoryTeleporters teleporters = new InMemoryTeleporters();
    private final InMemoryNpcRepository npcs = new InMemoryNpcRepository();
    private final InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
    private final InMemoryZaapRepository zaaps = new InMemoryZaapRepository();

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
            public void readNpcTemplates(Consumer<NpcTemplate> consumer) {
                consumer.accept(new NpcTemplate(100, 9048, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0, -1));
            }

            @Override
            public void readNpcSpawns(Consumer<NpcSpawn> consumer) {
                consumer.accept(new NpcSpawn(100, new MapPosition(1, 200), Orientation.SOUTH_WEST));
                consumer.accept(new NpcSpawn(100, new MapPosition(2, 220), Orientation.SOUTH_WEST));
            }

            @Override
            public void readMonsters(Consumer<MonsterTemplate> consumer) {
                consumer.accept(new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1", List.of(2, 3, 4, 5, 6)));
            }

            @Override
            public void readMonsterRules(Consumer<MapMonsterRules> consumer) {
                consumer.accept(new MapMonsterRules(1, List.of(new MonsterGrade(31, 2)), 3, 8));
            }

            @Override
            public void readFixedMonsterGroups(Consumer<FixedMonsterGroup> consumer) {
                consumer.accept(new FixedMonsterGroup(new MapPosition(2, 100),
                        List.of(new FixedMonsterGroup.Member(31, 2, 6))));
            }

            @Override
            public void readNpcQuestions(Consumer<NpcQuestion> consumer) {
                consumer.accept(new NpcQuestion(10, List.of(), List.of(20)));
            }

            @Override
            public void readNpcAnswers(Consumer<NpcAnswer> consumer) {
                consumer.accept(new NpcAnswer(20, List.of(new AnswerAction.EndDialog())));
            }

            @Override
            public void readZaaps(Consumer<Zaap> consumer) {
                consumer.accept(new Zaap(new MapPosition(1, 300)));
            }

            @Override
            public void readMaps(Consumer<GameMap> consumer) {
                IntStream.rangeClosed(1, MAP_COUNT).mapToObj(id -> new GameMap(id, "0706131721", "", 15, 17,
                        MapCoordinates.UNKNOWN, "")).forEach(consumer);
            }
        };
    }

    private ImportWorldService service(boolean archiveAvailable) {
        return new ImportWorldService(archive(archiveAvailable), maps, experience, teleporters, npcs, monsters,
                zaaps);
    }

    @Test
    void importsMapsInBatchesAndExperienceOnce() {
        ImportWorldResult result = service(true).importIfEmpty();

        assertThat(result).isEqualTo(new ImportWorldResult.Imported(MAP_COUNT, 3, 1, 2, 1, 1, "test archive"));
        assertThat(teleporters.findAt(new MapPosition(1, 10))).isPresent();
        assertThat(npcs.findSpawnsOn(2)).hasSize(1);
        assertThat(npcs.findQuestion(10)).isPresent();
        assertThat(npcs.findAnswer(20)).isPresent();
        assertThat(zaaps.findOnMap(1)).isPresent();
        assertThat(monsters.findRules(1)).isPresent();
        assertThat(monsters.findFixedGroups(2)).hasSize(1);
        assertThat(maps.saveCalls()).isEqualTo(2);
        assertThat(experience.load().ceilingOf(new Level(2))).isEqualTo(650);

        assertThat(service(true).importIfEmpty())
                .isEqualTo(new ImportWorldResult.AlreadyImported(MAP_COUNT));
    }

    @Test
    void reportsMissingArchive() {
        assertThat(service(false).importIfEmpty())
                .isEqualTo(new ImportWorldResult.SourceUnavailable("test archive"));
        assertThat(maps.count()).isZero();
    }
}
