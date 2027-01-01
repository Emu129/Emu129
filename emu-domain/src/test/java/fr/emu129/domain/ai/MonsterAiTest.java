package fr.emu129.domain.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.fight.CombatCatalog;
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
import fr.emu129.domain.world.MapPosition;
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

    /** Réussit toujours ses jets : nextInt(100) rend 0. */
    private static final RandomGenerator LUCKY = () -> 0L;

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
    void aBombChargesEveryTurnUntilItCanBlowItselfUp() {
        SpellLevel charge = new SpellLevel(2173, 5, 0, 2, new SpellLevel.CastRange(0, 0, false, false, false, false),
                0, 0, false, new SpellLevel.CastLimits(1, 0, 0),
                List.of(new SpellEffect(111, 1, 0, 0, 12, 0, "0d0+1", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
                Set.of());
        SpellLevel blast = new SpellLevel(2174, 5, 0, 8, new SpellLevel.CastRange(0, 0, false, false, false, false),
                0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(100, 8000, 0, 0, 0, 0, "0d0+8000", new AreaOfEffect('C', 9)),
                        new SpellEffect(141, 0, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
                Set.of());
        MonsterTemplate egg = new MonsterTemplate(2795, "Krokille", 1096, "-1,-1,-1", List.of(1));
        Fight fight = fight(monster(-1, egg, cell(10, 4), 8000, 8000, 0, Map.of(2173, charge, 2174, blast)),
                target(cell(10, 2)));

        int charges = 0;
        while (fight.fighter(-1).orElseThrow().life() > 0 && charges < 10) {
            List<AiStep> steps = new MonsterAi().play(fight, GRID, -1, new SplittableRandom(1));
            assertThat(steps).as("one charge a turn, or the blast").hasSize(1);
            int spell = ((AiStep.Cast) steps.getFirst()).spellId();
            if (spell == 2174) {
                break;
            }
            charges++;
            fight.beginNextTurn();
            fight.beginNextTurn();
        }
        assertThat(charges).as("from 6 to 8 action points").isEqualTo(2);
        assertThat(lifeOf(fight, TARGET)).isZero();
        assertThat(lifeOf(fight, -1)).isZero();
    }

    @Test
    void aTofuWalksUpHitsThenRunsAwayWithItsRemainingMovementPoints() {
        Fight fight = fight(monster(-1, TOFU, cell(10, 8), 10, 10, 12, Map.of(777, BITE)), target(cell(10, 2)));

        MonsterAi.Turn turn = new MonsterAi().playTurn(fight, GRID, -1, LUCKY);

        assertThat(turn.behavior()).isEqualTo(BehaviorKind.HIT_AND_RUN);
        assertThat(turn.steps()).hasSize(4);
        assertThat(turn.steps().getFirst()).isInstanceOfSatisfying(AiStep.Move.class,
                move -> assertThat(move.cost()).isEqualTo(5));
        assertThat(spellsCast(turn.steps())).containsExactly(777, 777);
        assertThat(turn.steps().getLast()).isInstanceOf(AiStep.Move.class);
        assertThat(GRID.distance(cellOf(fight, -1), cell(10, 2))).isEqualTo(8);
    }

    @Test
    void aTofuDoesNotComeBackOnceItHasRunAway() {
        // Un seul coup par tour : il lui reste des PA pour frapper, mais il ne doit pas revenir au contact
        SpellLevel peck = new SpellLevel(787, 1, 0, 3, new SpellLevel.CastRange(1, 1, false, false, true, false), 0, 0,
                false, new SpellLevel.CastLimits(1, 0, 0), BITE.effects(), List.of(), Set.of(), Set.of());
        Fight fight = fight(monster(-1, TOFU, cell(10, 3), 10, 10, 12, Map.of(787, peck)), target(cell(10, 2)));

        List<AiStep> steps = new MonsterAi().play(fight, GRID, -1, LUCKY);

        assertThat(steps).hasSize(2);
        assertThat(GRID.distance(cellOf(fight, -1), cell(10, 2))).isGreaterThan(8);
    }

    @Test
    void aTackledTofuStaysInContactAfterItsHit() {
        Fight fight = fight(monster(-1, TOFU, cell(10, 3), 10, 10, 12, Map.of(777, BITE)), target(cell(10, 2)));

        List<AiStep> steps = new MonsterAi().play(fight, GRID, -1, UNLUCKY);

        assertThat(spellsCast(steps)).containsExactly(777, 777);
        assertThat(steps.getLast()).isInstanceOf(AiStep.Tackled.class);
        assertThat(cellOf(fight, -1)).isEqualTo(cell(10, 3));
    }

    @Test
    void aHealthyTofuTooFarToHitComesCloser() {
        Fight fight = fight(monster(-1, TOFU, cell(10, 9), 10, 10, 3, Map.of(777, BITE)), target(cell(10, 2)));

        new MonsterAi().play(fight, GRID, -1, LUCKY);

        assertThat(GRID.distance(cellOf(fight, -1), cell(10, 2))).isEqualTo(4);
    }

    @Test
    void aHurtTofuKeepsAwayUnlessItCanHit() {
        Fight far = fight(monster(-1, TOFU, cell(10, 7), 3, 10, 3, Map.of(777, BITE)), target(cell(10, 2)));
        MonsterAi.Turn away = new MonsterAi().playTurn(far, GRID, -1, LUCKY);
        assertThat(away.behavior()).isEqualTo(BehaviorKind.COWARD);
        assertThat(GRID.distance(cellOf(far, -1), cell(10, 2))).isEqualTo(8);

        Fight near = fight(monster(-1, TOFU, cell(10, 4), 3, 10, 3, Map.of(777, BITE)), target(cell(10, 2)));
        MonsterAi.Turn hit = new MonsterAi().playTurn(near, GRID, -1, LUCKY);
        assertThat(hit.behavior()).isEqualTo(BehaviorKind.HIT_AND_RUN);
        assertThat(lifeOf(near, TARGET)).isEqualTo(40);
    }

    private static SpellLevel spell(int id, int actionPoints, int min, int max, boolean freeCell, AreaOfEffect area,
                                    int effectId, int param1, int duration) {
        return new SpellLevel(id, 1, 0, actionPoints, new SpellLevel.CastRange(min, max, false, false, false, freeCell),
                0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(effectId, param1, 0, 0, duration, 0, "", area)), List.of(), Set.of(), Set.of());
    }

    private static List<Integer> spellsCast(List<AiStep> steps) {
        return steps.stream().filter(AiStep.Cast.class::isInstance).map(step -> ((AiStep.Cast) step).spellId())
                .toList();
    }

    private static Fighter player(long id, int cell, int life) {
        Fighter player = target(cell);
        return new Fighter(id, player.team(), player.combatant(), 1, cell, life, 50, 6, 3, 0, Resistances.NONE,
                FighterStats.NONE, Map.of(), true, false);
    }

    @Test
    void aMonsterFinishesTheWeakestEnemyRatherThanTheNearest() {
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 5), 10, 10, 0, Map.of(779, ARROW)),
                player(TARGET, cell(10, 3), 50), player(8, cell(10, 1), 4));

        new MonsterAi().play(fight, GRID, -1, new SplittableRandom(1));

        // La ligne de vue passe par la première cible : il faut un sort qui l'ignore pour l'atteindre
        assertThat(lifeOf(fight, TARGET)).isEqualTo(42);

        SpellLevel lob = spell(780, 3, 1, 8, false, AreaOfEffect.SINGLE_CELL, 100, 4, 0);
        Fight open = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 5), 10, 10, 0, Map.of(780, lob)),
                player(TARGET, cell(10, 3), 50), player(8, cell(10, 1), 4));
        new MonsterAi().play(open, GRID, -1, new SplittableRandom(1));

        assertThat(open.fighter(8).orElseThrow().alive()).isFalse();
    }

    @Test
    void aMonsterDoesNotBlastItsAlliesForLess() {
        SpellLevel blast = spell(781, 6, 1, 8, false, new AreaOfEffect('C', 1), 100, 5, 0);
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 7), 10, 10, 0, Map.of(781, blast)),
                fighter(-2, FightTeam.DEFENDERS, cell(10, 4), 20, 20, 0, Map.of()),
                fighter(-3, FightTeam.DEFENDERS, cell(11, 3), 20, 20, 0, Map.of()), target(cell(10, 3)));

        assertThat(new MonsterAi().play(fight, GRID, -1, new SplittableRandom(1))).isEmpty();
        assertThat(lifeOf(fight, -2)).isEqualTo(20);
    }

    @Test
    void aMonsterBoostsItselfWhileItCannotReachAnyoneAndHitsWhenItCan() {
        SpellLevel rage = spell(782, 4, 0, 0, false, AreaOfEffect.SINGLE_CELL, 112, 10, 3);
        Map<Integer, SpellLevel> spells = Map.of(777, BITE, 782, rage);
        Fight far = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 9), 10, 10, 2, spells), target(cell(10, 2)));
        assertThat(spellsCast(new MonsterAi().play(far, GRID, -1, new SplittableRandom(1)))).containsExactly(782);

        Fight near = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 3), 10, 10, 2, spells), target(cell(10, 2)));
        assertThat(spellsCast(new MonsterAi().play(near, GRID, -1, new SplittableRandom(1))))
                .containsExactly(777, 777);
    }

    @Test
    void aMonsterPoisonsThenHits() {
        SpellLevel poison = spell(783, 3, 1, 5, false, AreaOfEffect.SINGLE_CELL, 97, 2, 3);
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 3), 10, 10, 2, Map.of(777, BITE, 783, poison)),
                target(cell(10, 2)));

        assertThat(spellsCast(new MonsterAi().play(fight, GRID, -1, new SplittableRandom(1))))
                .containsExactly(783, 777);
    }

    @Test
    void aMonsterTooFarToWalkLeapsAtThePlayer() {
        SpellLevel leap = spell(784, 3, 1, 6, true, AreaOfEffect.SINGLE_CELL, 4, 6, 0);
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 9), 10, 10, 1, Map.of(777, BITE, 784, leap)),
                target(cell(10, 2)));

        List<AiStep> steps = new MonsterAi().play(fight, GRID, -1, new SplittableRandom(1));

        assertThat(spellsCast(steps)).containsExactly(784, 777);
        assertThat(GRID.adjacent(cellOf(fight, -1), cell(10, 2))).isTrue();
    }

    @Test
    void anArcherStepsBackAfterShootingWithoutLeavingItsRange() {
        SpellLevel longbow = spell(785, 3, 1, 8, false, AreaOfEffect.SINGLE_CELL, 100, 4, 0);
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 6), 10, 10, 9, Map.of(785, longbow)),
                target(cell(10, 2)));

        MonsterAi.Turn turn = new MonsterAi().playTurn(fight, GRID, -1, new SplittableRandom(1));

        assertThat(turn.behavior()).isEqualTo(BehaviorKind.RANGED);
        assertThat(lifeOf(fight, TARGET)).isEqualTo(42);
        assertThat(GRID.distance(cellOf(fight, -1), cell(10, 2))).isEqualTo(8);
    }

    @Test
    void behaviorsFollowTheSpellsOfTheMonster() {
        SpellLevel summon = spell(786, 3, 1, 2, true, AreaOfEffect.SINGLE_CELL, 181, 43, 0);
        SpellLevel rage = spell(782, 4, 0, 0, false, AreaOfEffect.SINGLE_CELL, 112, 10, 3);
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 9), 10, 10, 2, Map.of()), target(cell(10, 2)));
        AiTurn turn = new AiTurn(fight, GRID, -1, new SplittableRandom(1));

        assertThat(profile(Map.of(786, summon)).choose(turn)).isEqualTo(BehaviorKind.SUMMONER);
        assertThat(profile(Map.of(782, rage)).choose(turn)).isEqualTo(BehaviorKind.SUPPORT);
        assertThat(profile(Map.of(786, summon, 777, BITE)).choose(turn)).isEqualTo(BehaviorKind.MELEE);
    }

    private static BehaviorProfile profile(Map<Integer, SpellLevel> spells) {
        return new DefaultBehaviorProfiles().profileOf(
                fighter(-1, FightTeam.DEFENDERS, cell(10, 9), 10, 10, 2, spells));
    }

    /** Un vrai Gloutage : vole de la vitalité et des PM, puis tue, au corps à corps et pour tous ses PA. */
    private static Fighter gloutoblop(int cell, int movementPoints) {
        SpellLevel devour = new SpellLevel(1164, 5, 0, 6, new SpellLevel.CastRange(1, 1, false, false, true, false),
                0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(267, 200, 0, 0, -1, 0, "0d0+200", AreaOfEffect.SINGLE_CELL),
                        new SpellEffect(77, 2, 0, 0, -1, 0, "0d0+2", AreaOfEffect.SINGLE_CELL),
                        new SpellEffect(141, 1, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
                Set.of());
        return monster(-1, new MonsterTemplate(1181, "Gloutoblop", 1652, "-1,-1,-1", List.of(5)), cell, 930, 930,
                movementPoints, Map.of(1164, devour));
    }

    @Test
    void aGloutoblopWalksToItsBossAndDevoursItWhenThePlayerIsOutOfReach() {
        Fight fight = fight(gloutoblop(cell(10, 7), 4), fighter(-2, FightTeam.DEFENDERS, cell(10, 9), 3000, 3000, 3,
                Map.of()), target(cell(10, 2)));

        MonsterAi.Turn turn = new MonsterAi().playTurn(fight, GRID, -1, new SplittableRandom(1));

        assertThat(turn.behavior()).isEqualTo(BehaviorKind.DEVOURER);
        assertThat(spellsCast(turn.steps())).containsExactly(1164);
        assertThat(fight.fighter(-2).orElseThrow().alive()).isFalse();
    }

    @Test
    void aGloutoblopDevoursAnAllyOrAPlayerAtRandom() {
        int bossesEaten = 0;
        int playersEaten = 0;
        for (int seed = 0; seed < 200; seed++) {
            Fight fight = fight(gloutoblop(cell(10, 3), 4), fighter(-2, FightTeam.DEFENDERS, cell(10, 4), 3000, 3000,
                    3, Map.of()), target(cell(10, 2)));
            new MonsterAi().play(fight, GRID, -1, new SplittableRandom(seed));
            bossesEaten += fight.fighter(-2).orElseThrow().alive() ? 0 : 1;
            playersEaten += fight.fighter(TARGET).orElseThrow().alive() ? 0 : 1;
        }
        assertThat(bossesEaten + playersEaten).as("one prey a turn").isEqualTo(200);
        assertThat(bossesEaten).isBetween(70, 130);
    }

    @Test
    void aGloutoblopWithNobodyInReachWalksToThePlayer() {
        Fight fight = fight(gloutoblop(cell(10, 9), 3), target(cell(10, 2)));

        List<AiStep> steps = new MonsterAi().play(fight, GRID, -1, new SplittableRandom(1));

        assertThat(steps).singleElement().isInstanceOf(AiStep.Move.class);
        assertThat(GRID.distance(cellOf(fight, -1), cell(10, 2))).isEqualTo(4);
    }

    /** Un vrai Gloutovore : Aspiration attire en ligne, Gobage tue au corps à corps (et soigne). */
    private static Fighter gloutovore(int cell, int movementPoints) {
        SpellLevel pull = new SpellLevel(288, 5, 0, 3, new SpellLevel.CastRange(0, 6, true, true, true, false), 0, 0,
                false, new SpellLevel.CastLimits(0, 1, 0),
                List.of(new SpellEffect(6, 4, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
                Set.of());
        SpellLevel gobble = new SpellLevel(289, 5, 0, 1, new SpellLevel.CastRange(1, 1, true, true, true, false), 0, 0,
                false, new SpellLevel.CastLimits(0, 1, 0),
                List.of(new SpellEffect(141, 1, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL),
                        new SpellEffect(108, 31, 50, 0, 0, 0, "1d20+30", AreaOfEffect.SINGLE_CELL)), List.of(),
                Set.of(), Set.of());
        return monster(-1, new MonsterTemplate(216, "Gloutovore", 1122, "-1,-1,-1", List.of(5)), cell, 1500, 1500,
                movementPoints, Map.of(288, pull, 289, gobble));
    }

    @Test
    void aGloutovorePullsThePlayerThenGobblesItAndSparesItsHurtAlly() {
        Fight fight = fight(gloutovore(cell(10, 7), 2), fighter(-2, FightTeam.DEFENDERS, cell(10, 8), 10, 100, 3,
                Map.of()), target(cell(10, 2)));

        MonsterAi.Turn turn = new MonsterAi().playTurn(fight, GRID, -1, new SplittableRandom(1));

        assertThat(turn.behavior()).isEqualTo(BehaviorKind.PREDATOR);
        assertThat(spellsCast(turn.steps())).containsExactly(288, 289);
        assertThat(fight.fighter(TARGET).orElseThrow().alive()).isFalse();
        assertThat(fight.fighter(-2).orElseThrow().alive()).isTrue();
    }

    @Test
    void aSpellThatKillsItsTargetIsNeverAHeal() {
        Fighter eater = gloutovore(cell(10, 7), 2);
        Fight fight = fight(monster(-1, LARVA, cell(10, 7), 10, 10, 0, eater.spells()),
                fighter(-2, FightTeam.DEFENDERS, cell(10, 8), 10, 100, 3, Map.of()), target(cell(10, 2)));

        new MonsterAi().play(fight, GRID, -1, new SplittableRandom(1));

        assertThat(fight.fighter(-2).orElseThrow().alive()).isTrue();
    }

    /** Un personnage joué par l'IA, face à une larve inoffensive. */
    private static Fighter hero(long id, Breed breed, int cell, int life, int initiative, Map<Integer, SpellLevel> spells) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(id), new AccountId(id), new CharacterName("Compagnon"),
                breed, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, cell));
        return new Fighter(id, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), 1, cell, life, 50,
                6, 3, initiative, Resistances.NONE, FighterStats.NONE, spells, true, false);
    }

    @Test
    void aHealerCaresForTheOthersBeforeItIsSerious() {
        Map<Integer, SpellLevel> spells = Map.of(778, CARE, 779, ARROW);
        for (Breed breed : List.of(Breed.ENIRIPSA, Breed.CRA)) {
            Fight fight = fight(hero(1, breed, cell(5, 0), 50, 100, spells), hero(2, Breed.IOP, cell(5, 1), 35, 0, Map.of()),
                    fighter(-2, FightTeam.DEFENDERS, cell(8, 0), 30, 30, 3, Map.of()));
            new MonsterAi().play(fight, GRID, 1, new SplittableRandom(1));
            if (breed == Breed.ENIRIPSA) {
                assertThat(lifeOf(fight, 2)).isGreaterThan(35);
            } else {
                assertThat(lifeOf(fight, 2)).as("others strike as long as nobody is in danger").isEqualTo(35);
            }
        }
    }

    @Test
    void aTankGoesToTheEnemyEvenWhenItStrikesFromAfar() {
        Fight fight = fight(hero(1, Breed.FECA, cell(5, 0), 50, 100, Map.of(777, BITE)),
                fighter(-2, FightTeam.DEFENDERS, cell(8, 0), 30, 30, 3, Map.of()));
        MonsterAi.Turn turn = new MonsterAi().playTurn(fight, GRID, 1, new SplittableRandom(1));
        assertThat(turn.behavior()).isEqualTo(BehaviorKind.GUARDIAN);
        assertThat(GRID.distance(cellOf(fight, 1), cellOf(fight, -2))).isEqualTo(1);
        assertThat(lifeOf(fight, -2)).isLessThan(30);
    }

    private static Fight betweenTotems(int... totemCells) {
        SpellLevel totem = spell(790, 2, 1, 1, true, AreaOfEffect.SINGLE_CELL, 185, 43, 0);
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, cell(10, 5), 10, 10, 0, Map.of(790, totem)),
                target(cell(10, 1)));
        long id = -10;
        for (int cell : totemCells) {
            fight.addSummon(fighter(id--, FightTeam.DEFENDERS, cell, 20, 20, 0, Map.of()), -1, false);
        }
        fight.useCatalog(new CombatCatalog() {
            @Override
            public Optional<SpellLevel> spellLevel(int spellId, int level) {
                return Optional.empty();
            }

            @Override
            public Optional<Fighter> summon(int monsterId, int grade, long summonId, FightTeam team, int cellId) {
                return Optional.of(fighter(summonId, team, cellId, 20, 20, 0, Map.of()));
            }
        });
        return fight;
    }

    @Test
    void aTotemNeverClosesTheLastWayToTheEnemies() {
        Fight fight = betweenTotems(cell(9, 5), cell(11, 5), cell(10, 6));

        assertThat(new MonsterAi().play(fight, GRID, -1, new SplittableRandom(1)))
                .noneMatch(AiStep.Cast.class::isInstance);
    }

    @Test
    void aTotemStandsNearTheEnemyWhenAnotherWayRemains() {
        Fight fight = betweenTotems(cell(9, 5), cell(11, 5));

        new MonsterAi().play(fight, GRID, -1, new SplittableRandom(1));

        assertThat(fight.occupiedCells()).contains(cell(10, 4));
    }
}
