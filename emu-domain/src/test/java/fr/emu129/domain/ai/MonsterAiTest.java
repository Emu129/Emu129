package fr.emu129.domain.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.ai.behavior.BehaviorKind;
import fr.emu129.domain.ai.core.AiStep;
import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.selection.BehaviorProfile;
import fr.emu129.domain.ai.selection.Conditions;
import fr.emu129.domain.ai.selection.DefaultBehaviorProfiles;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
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
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.Orientation;

class MonsterAiTest {

    private static final int WIDTH = 15;
    private static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final MonsterTemplate TOFU = new MonsterTemplate(43, "Tofu", 1563, "-1,-1,-1", List.of(2));
    private static final SpellLevel BITE = new SpellLevel(777, 1, 0, 3,
            new SpellLevel.CastRange(1, 1, false, false, true, false), 0, 0, false, SpellLevel.CastLimits.NONE,
            List.of(new SpellEffect(100, 5, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
            Set.of());
    private static final SpellLevel CARE = new SpellLevel(778, 1, 0, 2,
            new SpellLevel.CastRange(0, 5, false, false, false, false), 0, 0, false, SpellLevel.CastLimits.NONE,
            List.of(new SpellEffect(108, 10, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
            Set.of());
    private static final SpellLevel ARROW = new SpellLevel(779, 1, 0, 3,
            new SpellLevel.CastRange(2, 5, false, false, true, false), 0, 0, false, SpellLevel.CastLimits.NONE,
            List.of(new SpellEffect(100, 4, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
            Set.of());
    private static final int TARGET = 7;

    private static int cell(int x, int y) {
        return GRID.cellAt(x, y).orElseThrow();
    }

    private static Fighter fighter(long id, FightTeam team, int cell, int life, int maxLife, int movementPoints,
                                   Map<Integer, SpellLevel> spells) {
        return monster(id, LARVA, cell, life, maxLife, movementPoints, spells);
    }

    private static Fighter monster(long id, MonsterTemplate template, int cell, int life, int maxLife,
                                   int movementPoints, Map<Integer, SpellLevel> spells) {
        return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(template, 1), 2, cell, life, maxLife, 6,
                movementPoints, id == -1 ? 100 : 0, Resistances.NONE, FighterStats.NONE, spells, true, false);
    }

    private static Fight fight(Fighter... fighters) {
        Fight fight = new Fight(1, 1, new MonsterGroup(-1, 1, Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(LARVA, 2))), new FightPlaces(List.of(1), List.of(2)),
                List.of(fighters));
        fight.start();
        fight.beginNextTurn();
        return fight;
    }

    /** Le joueur que les monstres visent. */
    private static Fighter target(int cell) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(TARGET), new AccountId(1),
                new CharacterName("Combattant"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, cell));
        return new Fighter(TARGET, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), 1,
                cell, 50, 50, 6, 3, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
    }

    private static int cellOf(Fight fight, long id) {
        return fight.fighter(id).orElseThrow().cellId();
    }

    private static int lifeOf(Fight fight, long id) {
        return fight.fighter(id).orElseThrow().life();
    }

    /** Rate toujours ses jets : nextInt(100) rend 99. */
    private static final RandomGenerator UNLUCKY = () -> ((long) (1_999_999_999 << 1)) << 32;

    @Test
    void aMonsterWalksToThePlayerThenHitsUntilItHasNoActionPointsLeft() {
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, 200 + 3 * WIDTH, 10, 10, 3, Map.of(777, BITE)),
                target(200));

        List<AiStep> actions = new MonsterAi().play(fight, GRID, -1, new SplittableRandom(1));

        assertThat(actions).hasSize(3);
        assertThat(actions.getFirst()).isInstanceOf(AiStep.Move.class);
        assertThat(((AiStep.Move) actions.getFirst()).cost()).isEqualTo(2);
        assertThat(actions.subList(1, 3)).allMatch(AiStep.Cast.class::isInstance);
        assertThat(lifeOf(fight, TARGET)).isEqualTo(40);
        assertThat(fight.remainingActionPoints()).isZero();
    }

    @Test
    void aMonsterHealsAHurtAllyFirst() {
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, 200, 10, 10, 3, Map.of(778, CARE)),
                fighter(-2, FightTeam.DEFENDERS, 200 + 2 * WIDTH, 3, 20, 3, Map.of()), target(100));

        MonsterAi.Turn turn = new MonsterAi().playTurn(fight, GRID, -1, new SplittableRandom(1));

        assertThat(turn.behavior()).isEqualTo(BehaviorKind.SUPPORT);
        assertThat(turn.steps().getFirst()).isInstanceOf(AiStep.Cast.class);
        assertThat(lifeOf(fight, -2)).isEqualTo(13);
    }

    @Test
    void aMonsterGoesAroundTheAllyStandingBetweenItAndThePlayer() {
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(12, 2), 10, 10, 3, Map.of(777, BITE)),
                fighter(-2, FightTeam.DEFENDERS, cell(11, 2), 10, 10, 3, Map.of()), target(cell(10, 2)));

        new MonsterAi().play(fight, GRID, -1, new SplittableRandom(1));

        assertThat(GRID.adjacent(cellOf(fight, -1), cell(10, 2))).isTrue();
        assertThat(lifeOf(fight, TARGET)).isEqualTo(40);
    }

    @Test
    void aMonsterTooFarToReachThePlayerThisTurnStillWalksAroundItsAlly() {
        // Ancienne IA : à vol d'oiseau, aucune case atteignable n'était plus proche du joueur, il restait derrière.
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(12, 2), 10, 10, 2, Map.of(777, BITE)),
                fighter(-2, FightTeam.DEFENDERS, cell(11, 2), 10, 10, 3, Map.of()), target(cell(10, 2)));

        List<AiStep> actions = new MonsterAi().play(fight, GRID, -1, new SplittableRandom(1));

        assertThat(actions).singleElement().isInstanceOf(AiStep.Move.class);
        assertThat(cellOf(fight, -1)).isIn(cell(11, 1), cell(11, 3));
    }

    @Test
    void aMonsterThatOnlyHitsFromAfarStaysAtRange() {
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 8), 10, 10, 3, Map.of(779, ARROW)),
                target(cell(10, 2)));

        MonsterAi.Turn turn = new MonsterAi().playTurn(fight, GRID, -1, new SplittableRandom(1));

        assertThat(turn.behavior()).isEqualTo(BehaviorKind.RANGED);
        assertThat(GRID.distance(cellOf(fight, -1), cell(10, 2))).isEqualTo(5);
        assertThat(lifeOf(fight, TARGET)).isEqualTo(42);
    }

    @Test
    void aCowardMonsterRunsAwayWhenItsLifeIsLow() {
        MonsterAi ai = new MonsterAi(fighter -> BehaviorProfile.always(BehaviorKind.MELEE)
                .first(Conditions.lifeBelow(50), BehaviorKind.COWARD));
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 4), 3, 10, 3, Map.of(777, BITE)),
                target(cell(10, 2)));

        MonsterAi.Turn turn = ai.playTurn(fight, GRID, -1, new SplittableRandom(1));

        assertThat(turn.behavior()).isEqualTo(BehaviorKind.COWARD);
        assertThat(GRID.distance(cellOf(fight, -1), cell(10, 2))).isEqualTo(5);
        assertThat(lifeOf(fight, TARGET)).isEqualTo(50);
    }

    @Test
    void theSameMonsterFightsInMeleeWhileItsLifeIsHigh() {
        MonsterAi ai = new MonsterAi(fighter -> BehaviorProfile.always(BehaviorKind.MELEE)
                .first(Conditions.lifeBelow(50), BehaviorKind.COWARD));
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 4), 10, 10, 3, Map.of(777, BITE)),
                target(cell(10, 2)));

        MonsterAi.Turn turn = ai.playTurn(fight, GRID, -1, new SplittableRandom(1));

        assertThat(turn.behavior()).isEqualTo(BehaviorKind.MELEE);
        assertThat(lifeOf(fight, TARGET)).isEqualTo(40);
    }

    @Test
    void aFleeingMonsterInContactMustEscapeTheTackleFirst() {
        MonsterAi ai = new MonsterAi(fighter -> BehaviorProfile.always(BehaviorKind.COWARD));
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 3), 10, 10, 3, Map.of()),
                target(cell(10, 2)));

        List<AiStep> actions = ai.play(fight, GRID, -1, UNLUCKY);

        assertThat(actions).containsExactly(new AiStep.Tackled(3));
        assertThat(cellOf(fight, -1)).isEqualTo(cell(10, 3));
    }

    @Test
    void aPassiveMonsterPassesItsTurn() {
        MonsterAi ai = new MonsterAi(fighter -> BehaviorProfile.always(BehaviorKind.PASSIVE));
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 4), 10, 10, 3, Map.of(777, BITE)),
                target(cell(10, 2)));

        assertThat(ai.play(fight, GRID, -1, new SplittableRandom(1))).isEmpty();
        assertThat(cellOf(fight, -1)).isEqualTo(cell(10, 4));
    }

    @Test
    void tofusRunAwayOnceHurt() {
        Fight fight = fight(monster(-1, TOFU, cell(10, 4), 3, 10, 3, Map.of(777, BITE)), target(cell(10, 2)));
        AiTurn turn = new AiTurn(fight, GRID, -1, new SplittableRandom(1));

        BehaviorProfile profile = new DefaultBehaviorProfiles().profileOf(turn.self());

        assertThat(profile.choose(turn)).isEqualTo(BehaviorKind.COWARD);
    }
}
