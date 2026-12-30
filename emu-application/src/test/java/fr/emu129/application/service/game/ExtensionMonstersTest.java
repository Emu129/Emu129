package fr.emu129.application.service.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Les monstres d'un module se trouvent comme ceux de la base monde, qui garde les siens. */
class ExtensionMonstersTest {

    private static final int TOTEM = 20420;
    private static final int MAP = 7411;

    private final InMemoryMonsterRepository world = new InMemoryMonsterRepository();
    private final InMemoryCombatData worldCombat = new InMemoryCombatData();
    private final ExtensionMonsters extensions = new ExtensionMonsters();
    private final MonsterRepository monsters = extensions.over(world);
    private final CombatDataRepository combatData = extensions.over(worldCombat);
    private final MonsterTemplate totem = new MonsterTemplate(TOTEM, "Totem", 1147, "-1,-1,-1", List.of(1));
    private final MonsterGradeStats grade = new MonsterGradeStats(TOTEM, 1, 1, 20, 0, 0, 0, 0,
            new MonsterGradeStats.MonsterCharacteristics(0, 0, 0, 0, 0), Resistances.NONE, List.of());

    @Test
    void aModuleAddsAMonsterWithItsGrades() {
        assertThat(monsters.findMonsters(List.of(TOTEM))).isEmpty();
        extensions.add(totem, List.of(grade));

        assertThat(monsters.findMonsters(List.of(TOTEM))).containsOnlyKeys(TOTEM).containsValue(totem);
        assertThat(monsters.findMonsters(List.of(31))).isEqualTo(world.findMonsters(List.of(31)));
        assertThat(combatData.findMonsterGrades(TOTEM)).containsExactly(grade);
        assertThat(combatData.findMonsterGrades(31)).isEqualTo(worldCombat.findMonsterGrades(31));
    }

    @Test
    void championsOfAModuleStandOnTheMapAndLaunchTheirFight() {
        extensions.add(totem, List.of(grade));
        ArrangedFight fight = new ArrangedFight(List.of(new SummonedMonster(TOTEM, 1)));
        extensions.place(new MapPosition(MAP + 1, 200), fight);

        assertThat(monsters.findFixedGroups(MAP + 1)).singleElement().satisfies(group -> {
            assertThat(group.position().cellId()).isEqualTo(200);
            assertThat(group.members()).containsExactly(new FixedMonsterGroup.Member(TOTEM, totem.levels().getFirst(),
                    totem.levels().getFirst()));
        });
        MonsterGroup standing = new MonsterGroup(-1, 214, Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(totem, totem.levels().getFirst())));
        assertThat(extensions.fightOf(MAP + 1, standing)).contains(fight);
        assertThat(extensions.fightOf(MAP, standing)).isEmpty();
        assertThatIllegalArgumentException().isThrownBy(() -> extensions.place(new MapPosition(MAP + 1, 201), fight));
    }

    @Test
    void twoModulesCannotTakeTheSameMonster() {
        extensions.add(totem, List.of(grade));
        assertThatIllegalArgumentException().isThrownBy(() -> extensions.add(totem, List.of()))
                .withMessageContaining("20420");
        assertThat(combatData.findMonsterGrades(TOTEM)).containsExactly(grade);
    }

    @Test
    void aModuleAddsADropToEveryMonster() {
        MonsterLoot.Drop own = new MonsterLoot.Drop(300, 10, 100, 0);
        MonsterLoot.Drop page = new MonsterLoot.Drop(20500, 4, 0, 0);
        worldCombat.save(new MonsterLoot(31, 5, 9, List.of(own)));
        MonsterLoot.Drop dofus = new MonsterLoot.Drop(20508, 100, 0, 0);
        extensions.addDropToAll(page);
        extensions.addDrop(31, dofus);

        assertThat(combatData.findMonsterLoot(31)).isEqualTo(new MonsterLoot(31, 5, 9, List.of(own, dofus, page)));
        assertThat(combatData.findMonsterLoot(TOTEM).drops()).containsExactly(page);
    }

    @Test
    void aModuleRemovesAnItemFromTheLootOfTheGame() {
        MonsterLoot.Drop kept = new MonsterLoot.Drop(300, 10, 100, 0);
        worldCombat.save(new MonsterLoot(31, 5, 9, List.of(kept, new MonsterLoot.Drop(8651, 1, 100, 0))));
        extensions.removeDrops(List.of(8651));

        assertThat(combatData.findMonsterLoot(31).drops()).containsExactly(kept);
    }

    @Test
    void everythingElseComesFromTheWorld() {
        assertThat(monsters.countMonsters()).isEqualTo(world.countMonsters());
        assertThat(monsters.findUncapturable(List.of(31))).isEqualTo(world.findUncapturable(List.of(31)));
        assertThat(monsters.findAggressions(MAP)).isEqualTo(world.findAggressions(MAP));
        assertThat(monsters.findRules(MAP)).isEqualTo(world.findRules(MAP));
        assertThat(monsters.findFixedGroups(MAP)).isEqualTo(world.findFixedGroups(MAP));
        assertThat(monsters.findArchmonsters(MAP)).isEqualTo(world.findArchmonsters(MAP));
        assertThat(combatData.findSpell(1)).isEqualTo(worldCombat.findSpell(1));
        assertThat(combatData.findMonsterLoot(31)).isEqualTo(worldCombat.findMonsterLoot(31));
        assertThat(combatData.findWeapon(40)).isEqualTo(worldCombat.findWeapon(40));
    }
}
