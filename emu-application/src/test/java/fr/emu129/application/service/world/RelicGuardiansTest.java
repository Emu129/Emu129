package fr.emu129.application.service.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

class RelicGuardiansTest {

    private static final int GAMINO = 668;
    private static final CharacterId WINNER = new CharacterId(1);

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
    private final ManualFightScheduler scheduler = new ManualFightScheduler();
    private final MapPopulations populations = new MapPopulations(new InMemoryNpcRepository(), monsters,
            new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)));
    private final RelicGuardians guardians = new RelicGuardians(populations, maps, new InMemoryPresence(), scheduler,
            new SplittableRandom(2));

    RelicGuardiansTest() {
        maps.saveAll(RelicGuardians.ROOMS.stream().map(room -> new GameMap(room, "v", "", 15, 17,
                MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))).toList());
        monsters.saveMonsters(List.of(
                new MonsterTemplate(GAMINO, "Gamino", 1, MonsterTemplate.DEFAULT_COLORS, List.of(60)),
                new MonsterTemplate(RelicGuardians.MOMINOTOR, "Mominotor", 1, MonsterTemplate.DEFAULT_COLORS,
                        List.of(100, 110)),
                new MonsterTemplate(RelicGuardians.DEMINOBOULE, "Déminoboule", 1, MonsterTemplate.DEFAULT_COLORS,
                        List.of(100, 110))));
        monsters.saveRules(RelicGuardians.ROOMS.stream()
                .map(room -> new MapMonsterRules(room, List.of(new MonsterGrade(GAMINO, 60)), 3, 8)).toList());
        guardians.release();
    }

    /** Les salles où se tient ce gardien, et son groupe. */
    private Map<Integer, MonsterGroup> groupsOf(int guardian) {
        Map<Integer, MonsterGroup> groups = new HashMap<>();
        RelicGuardians.ROOMS.forEach(room -> populations.ifPopulated(room).stream()
                .flatMap(population -> population.monsterGroups().stream())
                .filter(group -> group.members().stream().anyMatch(member -> member.monster().id() == guardian))
                .forEach(group -> groups.put(room, group)));
        return groups;
    }

    @Test
    void eachGuardianStandsInOneRoomOfItsOwn() {
        assertThat(groupsOf(RelicGuardians.MOMINOTOR)).hasSize(1);
        assertThat(groupsOf(RelicGuardians.DEMINOBOULE)).hasSize(1)
                .doesNotContainKeys(groupsOf(RelicGuardians.MOMINOTOR).keySet().iterator().next());
    }

    @Test
    void aDefeatedGuardianComesBackLater() {
        Map<Integer, Integer> defeated = Map.of(RelicGuardians.MOMINOTOR, 1);
        guardians.defeated(WINNER, defeated);
        assertThat(scheduler.delays()).as("beaten in the room of the Minotoror, still in the maze").isEmpty();

        groupsOf(RelicGuardians.MOMINOTOR).forEach((room, group) -> populations.takeGroup(room, group.actorId()));
        guardians.defeated(WINNER, defeated);
        guardians.defeated(new CharacterId(2), defeated);
        assertThat(scheduler.delays()).as("once for the whole team").containsExactly(Duration.ofMinutes(10));

        scheduler.runNext();
        assertThat(groupsOf(RelicGuardians.MOMINOTOR)).hasSize(1);
    }
}
