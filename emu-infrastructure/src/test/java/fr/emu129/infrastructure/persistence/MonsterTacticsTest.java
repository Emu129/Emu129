package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.Set;
import java.util.TreeMap;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.ai.MonsterAi;
import fr.emu129.domain.ai.behavior.BehaviorKind;
import fr.emu129.domain.ai.core.AiStep;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** L'IA avec les vrais monstres et les vrais sorts de la base monde. */
class MonsterTacticsTest {

    private static final int WIDTH = 15;
    private static final int ROUNDS = 5;
    private static final long PLAYER = 7;
    private static final int TOFU = 43;
    private static final int GLOUTOBLOP = 1181;
    private static final int CHERRY_ROYAL_BLOP = 1185;
    private static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));

    @Test
    void everyMonsterPlaysItsTurnsWithItsOwnSpells(@TempDir Path directory) {
        SQLiteDataSource source = new SQLiteDataSource();
        source.setUrl("jdbc:sqlite:" + directory.resolve("world.db"));
        Flyway.configure().dataSource(source).locations("classpath:db/world").load().migrate();
        JdbcTemplate jdbc = new JdbcTemplate(source);
        JdbcCombatDataRepository combat = new JdbcCombatDataRepository(jdbc);
        Map<Integer, MonsterTemplate> monsters = new JdbcMonsterRepository(jdbc,
                new TransactionTemplate(new DataSourceTransactionManager(source)))
                .findMonsters(jdbc.queryForList("SELECT id FROM monsters", Integer.class));
        MonsterAi ai = new MonsterAi();
        Map<BehaviorKind, Integer> behaviors = new TreeMap<>();
        Map<SpellRole, Integer> casts = new TreeMap<>();
        for (MonsterTemplate template : monsters.values()) {
            List<MonsterGradeStats> grades = combat.findMonsterGrades(template.id());
            if (grades.isEmpty()) {
                continue;
            }
            Fighter first = monster(-1, template, grades.getLast(), combat, GRID.cellAt(12, 2).orElseThrow());
            Fighter second = monster(-2, template, grades.getLast(), combat, GRID.cellAt(12, 0).orElseThrow());
            Fight fight = new Fight(1, 1, new MonsterGroup(-1, 1, Orientation.SOUTH_EAST,
                    List.of(new MonsterGroup.Member(template, 1))), new FightPlaces(List.of(1), List.of(2)),
                    List.of(player(), first, second));
            fight.start();
            for (int turn = 0; turn < 3 * ROUNDS && fight.winner().isEmpty(); turn++) {
                Fighter next = fight.beginNextTurn().orElseThrow();
                if (next.isPlayer()) {
                    continue;
                }
                MonsterAi.Turn played = ai.playTurn(fight, GRID, next.id(), new SplittableRandom(turn));
                behaviors.merge(played.behavior(), 1, Integer::sum);
                played.steps().stream().filter(AiStep.Cast.class::isInstance).map(AiStep.Cast.class::cast)
                        .forEach(cast -> casts.merge(SpellRole.of(cast.outcome().level()), 1, Integer::sum));
            }
        }
        // Personne ne blesse les monstres ici : le fuyard, qui ne joue que blessé, est vérifié à part. Le soigneur et le
        // gardien sont les rôles des personnages que joue l'IA, jamais ceux d'un monstre.
        Set<BehaviorKind> ofCharacters = Set.of(BehaviorKind.HEALER, BehaviorKind.GUARDIAN);
        assertThat(behaviors).doesNotContainKeys(ofCharacters.toArray(BehaviorKind[]::new))
                .containsKeys(Arrays.stream(BehaviorKind.values())
                        .filter(kind -> kind != BehaviorKind.COWARD && !ofCharacters.contains(kind))
                        .toArray(BehaviorKind[]::new));
        assertTofuHitsThenRunsAway(monsters.get(TOFU), combat, ai);
        assertGloutoblopDevoursItsBoss(monsters, combat, ai);
        assertThat(casts).containsKeys(SpellRole.ATTACK, SpellRole.SUMMON, SpellRole.BOOST, SpellRole.HINDER,
                SpellRole.MOVE);
    }

    private static void assertTofuHitsThenRunsAway(MonsterTemplate tofu, JdbcCombatDataRepository combat, MonsterAi ai) {
        MonsterGradeStats grade = combat.findMonsterGrades(TOFU).getLast();
        Fighter player = player();
        Fight fight = new Fight(1, 1, new MonsterGroup(-1, 1, Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(tofu, 1))), new FightPlaces(List.of(1), List.of(2)),
                List.of(player, monster(-1, tofu, grade, combat, GRID.cellAt(12, -2).orElseThrow())));
        fight.start();
        while (fight.beginNextTurn().orElseThrow().isPlayer()) {
            // Au tour du tofu
        }
        MonsterAi.Turn turn = ai.playTurn(fight, GRID, -1, () -> Long.MAX_VALUE / 2);

        assertThat(turn.behavior()).isEqualTo(BehaviorKind.HIT_AND_RUN);
        assertThat(turn.steps()).hasAtLeastOneElementOfType(AiStep.Cast.class);
        assertThat(turn.steps().getLast()).isInstanceOf(AiStep.Move.class);
        assertThat(GRID.distance(fight.fighter(-1).orElseThrow().cellId(), player.cellId())).isGreaterThan(6);
    }

    private static void assertGloutoblopDevoursItsBoss(Map<Integer, MonsterTemplate> monsters,
                                                       JdbcCombatDataRepository combat, MonsterAi ai) {
        MonsterTemplate glouto = monsters.get(GLOUTOBLOP);
        MonsterTemplate boss = monsters.get(CHERRY_ROYAL_BLOP);
        Fight fight = new Fight(1, 1, new MonsterGroup(-1, 1, Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(glouto, 1))), new FightPlaces(List.of(1), List.of(2)),
                List.of(player(), monster(-1, glouto, combat.findMonsterGrades(GLOUTOBLOP).getLast(), combat,
                        GRID.cellAt(12, 2).orElseThrow()), monster(-2, boss,
                        combat.findMonsterGrades(CHERRY_ROYAL_BLOP).getLast(), combat,
                        GRID.cellAt(12, 4).orElseThrow())));
        fight.start();
        while (fight.beginNextTurn().orElseThrow().id() != -1) {
            // Au tour du Gloutoblop
        }
        ai.playTurn(fight, GRID, -1, () -> Long.MAX_VALUE / 2);

        assertThat(fight.fighter(-2).orElseThrow().alive()).as("the boss is devoured").isFalse();
    }

    private static Fighter player() {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(PLAYER), new AccountId(1),
                new CharacterName("Combattant"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, 200));
        return new Fighter(PLAYER, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), 100,
                GRID.cellAt(12, -8).orElseThrow(), 100_000, 100_000, 6, 3, 0, Resistances.NONE, FighterStats.NONE,
                Map.of(), true, false);
    }

    private static Fighter monster(long id, MonsterTemplate template, MonsterGradeStats grade,
                                   JdbcCombatDataRepository combat, int cell) {
        Map<Integer, SpellLevel> spells = new HashMap<>();
        grade.spells().forEach(known -> combat.findSpell(known.spellId())
                .flatMap(spell -> spell.level(known.level())).ifPresent(level -> spells.put(known.spellId(), level)));
        int life = Math.max(1, grade.life());
        return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(template, grade.grade()), grade.level(),
                cell, life, life, grade.actionPoints(), grade.movementPoints(), grade.initiative(),
                grade.resistances(), FighterStats.ofMonster(grade.characteristics()), spells, true, false);
    }
}
