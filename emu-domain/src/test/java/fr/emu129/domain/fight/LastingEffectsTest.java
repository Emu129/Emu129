package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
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

class LastingEffectsTest {

    private static final int WIDTH = 15;
    private static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final MonsterGroup GROUP = new MonsterGroup(-1, 260, Orientation.SOUTH_EAST,
            List.of(new MonsterGroup.Member(LARVA, 2)));
    private static final FightPlaces PLACES = new FightPlaces(List.of(200), List.of(260));
    private static final int PLAYER_CELL = 200;
    private static final int MONSTER_CELL = PLAYER_CELL + 2 * WIDTH;
    private static final long PLAYER = 7;
    private static final long MONSTER = -1;

    private final Map<Integer, SpellLevel> spells = new HashMap<>();

    /** Un sort à 1 PA, portée 0 à 8, sans ligne de vue, fait de ces effets. */
    private void spell(int spellId, SpellEffect... effects) {
        spells.put(spellId, new SpellLevel(spellId, 1, 1, 1, new SpellLevel.CastRange(0, 8, false, false, false,
                false), 0, 0, false, SpellLevel.CastLimits.NONE, List.of(effects), List.of(), Set.of(), Set.of()));
    }

    private static SpellEffect effect(int effectId, int value, int duration) {
        return new SpellEffect(effectId, value, 0, 0, duration, 0, "", AreaOfEffect.SINGLE_CELL);
    }

    private Fight started(Resistances monsterResistances) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(7), new AccountId(1),
                new CharacterName("Combattant"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, PLAYER_CELL));
        Fighter player = new Fighter(PLAYER, FightTeam.CHALLENGERS, new Combatant.Player(character,
                Accessories.NONE), 1, PLAYER_CELL, 50, 50, 6, 3, 100, Resistances.NONE, FighterStats.NONE, spells,
                false, false);
        Fighter monster = new Fighter(MONSTER, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2,
                MONSTER_CELL, 100, 100, 4, 3, 0, monsterResistances, FighterStats.NONE, Map.of(), true, false);
        Fight fight = new Fight(1, 1, GROUP, PLACES, List.of(player, monster));
        fight.start();
        fight.beginNextTurn();
        return fight;
    }

    private static SpellCasting.Outcome.Cast cast(Fight fight, int spellId, int cell) {
        return (SpellCasting.Outcome.Cast) SpellCasting.cast(fight, GRID, PLAYER, spellId, cell,
                new SplittableRandom(1));
    }

    private static Fighter fighter(Fight fight, long id) {
        return fight.fighter(id).orElseThrow();
    }

    @Test
    void aBoostOnOneselfCountsNowAndUntilTheEndOfTheNextTurn() {
        spell(1, effect(111, 2, 1));
        Fight fight = started(Resistances.NONE);

        cast(fight, 1, PLAYER_CELL);
        assertThat(fight.remainingActionPoints()).isEqualTo(7);

        fight.beginNextTurn();
        fight.beginNextTurn();
        assertThat(fight.isTurnOf(PLAYER)).isTrue();
        assertThat(fight.remainingActionPoints()).isEqualTo(8);

        fight.beginNextTurn();
        fight.beginNextTurn();
        assertThat(fight.remainingActionPoints()).isEqualTo(6);
        assertThat(fight.buffs(PLAYER)).isEmpty();
    }

    @Test
    void aMovementPointRemovalLastsForTheTargetsNextTurn() {
        spell(1, effect(169, 2, 1));
        Fight fight = started(Resistances.NONE);

        SpellCasting.Outcome.Cast outcome = cast(fight, 1, MONSTER_CELL);
        assertThat(outcome.events()).singleElement().isInstanceOf(SpellCasting.Event.BuffAdded.class);

        fight.beginNextTurn();
        assertThat(fight.remainingMovementPoints()).isEqualTo(1);
        fight.beginNextTurn();
        assertThat(fighter(fight, MONSTER).movementPoints()).isEqualTo(3);
    }

    @Test
    void aStrongDodgeAvoidsActionPointRemovals() {
        spell(1, effect(101, 3, 1));
        Fight fight = started(new Resistances(0, 0, 0, 0, 0, 1000, 0));

        SpellCasting.Outcome.Cast outcome = cast(fight, 1, MONSTER_CELL);

        assertThat(outcome.events()).containsExactly(new SpellCasting.Event.PointsDodged(MONSTER, true, 3));
        assertThat(fighter(fight, MONSTER).actionPoints()).isEqualTo(4);
    }

    @Test
    void aPoisonHurtsAtTheStartOfEachOfTheTargetsTurns() {
        spell(1, effect(99, 10, 2));
        Fight fight = started(Resistances.NONE);
        cast(fight, 1, MONSTER_CELL);

        List<Integer> lives = new ArrayList<>();
        for (int turn = 0; turn < 3; turn++) {
            fight.beginNextTurn();
            assertThat(fight.isTurnOf(MONSTER)).isTrue();
            List<SpellCasting.Event> events = SpellCasting.startTurn(fight, GRID, MONSTER, new SplittableRandom(1));
            lives.add(fighter(fight, MONSTER).life());
            assertThat(events).hasSize(turn < 2 ? 1 : 0);
            fight.beginNextTurn();
        }
        assertThat(lives).containsExactly(90, 80, 80);
    }

    @Test
    void aStateAllowsTheSpellsThatNeedItUntilItIsRemoved() {
        spell(1, new SpellEffect(950, 0, 0, 42, -1, 0, "", AreaOfEffect.SINGLE_CELL));
        spell(2, new SpellEffect(951, 0, 0, 42, 0, 0, "", AreaOfEffect.SINGLE_CELL));
        spells.put(3, new SpellLevel(3, 1, 1, 1, new SpellLevel.CastRange(0, 8, false, false, false, false), 0, 0,
                false, SpellLevel.CastLimits.NONE, List.of(), List.of(), Set.of(42), Set.of()));
        Fight fight = started(Resistances.NONE);

        assertThat(fight.castRefusal(PLAYER, 3, PLAYER_CELL, GRID)).contains(CastRefusal.STATE);
        cast(fight, 1, PLAYER_CELL);
        assertThat(fight.states(PLAYER)).containsExactly(42);
        assertThat(fight.castRefusal(PLAYER, 3, PLAYER_CELL, GRID)).isEmpty();

        assertThat(cast(fight, 2, PLAYER_CELL).events())
                .containsExactly(new SpellCasting.Event.StateRemoved(PLAYER, 42));
        assertThat(fight.states(PLAYER)).isEmpty();
    }

    @Test
    void anArmorReducesEachHitAndADispelTakesEverythingBack() {
        spell(1, effect(105, 4, 2), effect(118, 100, 2));
        spell(2, effect(132, 0, 0));
        spell(3, effect(97, 10, 0));
        Fight fight = started(Resistances.NONE);
        cast(fight, 1, PLAYER_CELL);
        assertThat(fighter(fight, PLAYER).stats().strength()).isEqualTo(100);

        // Le joueur se frappe lui-même : 10 × 2 (force) - 4 (armure).
        SpellCasting.Outcome.Cast hit = cast(fight, 3, PLAYER_CELL);
        assertThat(hit.events()).containsExactly(new SpellCasting.Event.DamageReduced(PLAYER, 4),
                new SpellCasting.Event.LifeChanged(PLAYER, -16, Optional.of(Element.EARTH)));

        assertThat(cast(fight, 2, PLAYER_CELL).events()).containsExactly(new SpellCasting.Event.BuffsRemoved(PLAYER));
        assertThat(fighter(fight, PLAYER).stats().strength()).isZero();
        assertThat(fight.buffs(PLAYER)).isEmpty();
    }

    @Test
    void stealingMovementPointsGivesThemToTheCaster() {
        spell(1, effect(77, 2, 0));
        Fight fight = started(Resistances.NONE);

        cast(fight, 1, MONSTER_CELL);

        assertThat(fight.remainingMovementPoints()).isEqualTo(3 + lost(fight));
        assertThat(fighter(fight, MONSTER).movementPoints()).isEqualTo(3 - lost(fight));
    }

    private static int lost(Fight fight) {
        return fight.buffs(MONSTER).stream().map(Buff::effect).map(Buff.Effect.Modifier.class::cast)
                .mapToInt(modifier -> -modifier.amount()).sum();
    }

    @Test
    void aSkippedTurnIsTakenOnceAndAKillDropsTheTarget() {
        spell(1, effect(140, 1, 0));
        spell(2, effect(141, 1, 0));
        Fight fight = started(Resistances.NONE);

        assertThat(cast(fight, 1, MONSTER_CELL).events()).containsExactly(new SpellCasting.Event.TurnSkipped(MONSTER));
        assertThat(fight.takeSkippedTurn(MONSTER)).isTrue();
        assertThat(fight.takeSkippedTurn(MONSTER)).isFalse();

        assertThat(cast(fight, 2, MONSTER_CELL).events()).containsExactly(new SpellCasting.Event.Died(MONSTER));
        assertThat(fight.winner()).contains(FightTeam.CHALLENGERS);
    }

    private static SpellEffect lasting(int effectId, int param1, int param2, int param3, int duration) {
        return new SpellEffect(effectId, param1, param2, param3, duration, 0, "", AreaOfEffect.SINGLE_CELL);
    }

    @Test
    void stealingAStatisticTakesItFromTheTargetAndGivesItToTheCaster() {
        spell(1, effect(271, 20, 2));
        Fight fight = started(Resistances.NONE);

        SpellCasting.Outcome.Cast outcome = cast(fight, 1, MONSTER_CELL);

        assertThat(outcome.events()).extracting(event -> ((SpellCasting.Event.BuffAdded) event).buff().effectId())
                .containsExactly(157, 118);
        assertThat(fighter(fight, MONSTER).stats().strength()).isEqualTo(-20);
        assertThat(fighter(fight, PLAYER).stats().strength()).isEqualTo(20);
    }

    @Test
    void criticalFailureBonusesBringTheChanceCloserToOneInOne() {
        assertThat(SpellCasting.criticalFailureRate(50, 10)).isEqualTo(40);
        assertThat(SpellCasting.criticalFailureRate(5, 10)).isEqualTo(1);
        assertThat(SpellCasting.criticalFailureRate(0, 10)).isZero();
    }

    @Test
    void anActionPointPoisonHurtsAtTheEndOfTheTurnForTheActionPointsUsed() {
        spell(1, lasting(131, 2, 5, 0, 2));
        spell(2, effect(666, 0, 0));
        Fight fight = started(Resistances.NONE);

        cast(fight, 1, PLAYER_CELL);
        cast(fight, 2, PLAYER_CELL);
        cast(fight, 2, PLAYER_CELL);
        cast(fight, 2, PLAYER_CELL);

        // 4 PA dépensés : 2 fois 2 PA, 5 PDV chaque fois.
        assertThat(SpellCasting.endTurn(fight, GRID, PLAYER, new SplittableRandom(1)))
                .containsExactly(new SpellCasting.Event.LifeChanged(PLAYER,
                -10));
        assertThat(fighter(fight, PLAYER).life()).isEqualTo(40);
    }

    @Test
    void ecaflipsChanceEitherMultipliesTheDamageOrHealsInstead() {
        spell(1, lasting(79, 2, 1, 100, 2));
        spell(2, lasting(79, 2, 1, 0, 2));
        spell(3, effect(97, 10, 0));
        Fight fight = started(Resistances.NONE);

        cast(fight, 1, PLAYER_CELL);
        assertThat(cast(fight, 3, PLAYER_CELL).events()).containsExactly(new SpellCasting.Event.LifeChanged(PLAYER,
                -20, Optional.of(Element.EARTH)));

        fight.removeBuffs(PLAYER);
        cast(fight, 2, PLAYER_CELL);
        assertThat(cast(fight, 3, PLAYER_CELL).events()).containsExactly(new SpellCasting.Event.LifeChanged(PLAYER,
                10));
    }

    @Test
    void underBrokleEveryRollIsTheMaximum() {
        spell(1, lasting(782, 0, 0, 0, 2));
        spell(2, lasting(97, 1, 20, 0, 0));
        Fight fight = started(Resistances.NONE);

        cast(fight, 1, PLAYER_CELL);

        assertThat(cast(fight, 2, PLAYER_CELL).events()).containsExactly(new SpellCasting.Event.LifeChanged(PLAYER,
                -20, Optional.of(Element.EARTH)));
    }

    @Test
    void punishmentTurnsTheDamageTakenIntoABonusUpToItsMaximum() {
        spell(1, lasting(788, 138, 15, 5, 3));
        spell(2, effect(97, 10, 0));
        Fight fight = started(Resistances.NONE);
        cast(fight, 1, PLAYER_CELL);

        cast(fight, 2, PLAYER_CELL);
        assertThat(fighter(fight, PLAYER).stats().damagePercent()).isEqualTo(10);

        cast(fight, 2, PLAYER_CELL);
        assertThat(fighter(fight, PLAYER).stats().damagePercent()).isEqualTo(15);
    }

    @Test
    void physicalBonusesAndReductionsOnlyCountForNeutralAndEarthHits() {
        spell(1, effect(142, 7, 2), effect(184, 5, 2), effect(183, 2, 2));
        spell(2, effect(97, 10, 0));
        spell(3, effect(99, 10, 0));
        Fight fight = started(Resistances.NONE);
        cast(fight, 1, PLAYER_CELL);

        // Terre : 10 + 7 - 5 ; feu : 10 - 2.
        assertThat(cast(fight, 2, PLAYER_CELL).events()).containsExactly(new SpellCasting.Event.LifeChanged(PLAYER,
                -12, Optional.of(Element.EARTH)));
        assertThat(cast(fight, 3, PLAYER_CELL).events()).containsExactly(new SpellCasting.Event.LifeChanged(PLAYER,
                -8, Optional.of(Element.FIRE)));
    }

    @Test
    void theBuffsOfAFallenCasterEndWithHim() {
        spell(1, effect(169, 2, 2));
        Fight fight = started(Resistances.NONE);
        cast(fight, 1, MONSTER_CELL);
        assertThat(fighter(fight, MONSTER).movementPoints()).isEqualTo(1);
        Buff removal = fight.buffs(MONSTER).getFirst();

        fight.kill(PLAYER);

        assertThat(fighter(fight, MONSTER).movementPoints()).isEqualTo(3);
        assertThat(fight.buffs(MONSTER)).isEmpty();
        assertThat(fight.takeEndedBuffs()).containsExactly(new Fight.EndedBuff(MONSTER, removal, true));
    }

    @Test
    void aStateThatRunsOutIsReportedOnce() {
        spell(1, lasting(950, 0, 0, 42, 1));
        Fight fight = started(Resistances.NONE);
        cast(fight, 1, MONSTER_CELL);
        Buff state = fight.buffs(MONSTER).getFirst();

        fight.beginNextTurn();
        assertThat(fight.takeEndedBuffs()).isEmpty();
        fight.beginNextTurn();

        assertThat(fight.states(MONSTER)).isEmpty();
        assertThat(fight.takeEndedBuffs()).containsExactly(new Fight.EndedBuff(MONSTER, state, false));
        assertThat(fight.takeEndedBuffs()).isEmpty();
    }

    @Test
    void aChangedAppearanceRemembersTheOriginalOne() {
        spell(1, lasting(149, 0, 0, 8002, 2));
        Fight fight = started(Resistances.NONE);

        cast(fight, 1, MONSTER_CELL);

        assertThat(fight.buffs(MONSTER)).extracting(Buff::effect)
                .containsExactly(new Buff.Effect.Appearance(8002, 1563));
    }
}
