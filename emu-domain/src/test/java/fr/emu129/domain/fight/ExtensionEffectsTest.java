package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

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
import fr.emu129.domain.spell.EffectTargets;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Les effets que le client ne connaît pas, offerts aux modules (3000 et plus), et les sorts passifs. */
class ExtensionEffectsTest {

    private static final int WIDTH = 15;
    private static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final int PLAYER_CELL = 200;
    private static final int MONSTER_CELL = PLAYER_CELL + 2 * WIDTH;
    private static final int OTHER_CELL = PLAYER_CELL + 4 * WIDTH;
    private static final long PLAYER = 7;
    private static final long MONSTER = -1;
    private static final long OTHER = -2;
    private static final int HIT = 100;
    private static final int BEST_ELEMENT = 3000;
    private static final int EVERY_ELEMENT = 3001;
    private static final int STEP_BACK = 3002;
    private static final int PREY = 3003;
    private static final int END_OF_TURN_SPELL = 3008;
    private static final int START_OF_TURN_SPELL = 3009;
    private static final int LEECH = 3010;
    private static final int EXERTION = 3011;
    private static final int PULL_TO_CENTRE = 3012;
    private static final int STRONG_FISTS = 3013;
    private static final int CHARGE_SPELL = 3014;
    private static final int RAGE = 3015;
    private static final int DELAYED_SPELL = 3016;
    private static final int GIFT_TO_HEALED = 3017;
    private static final int GIFT_TO_HEALER = 3018;
    private static final int SHELTER = 3019;
    private static final int RETURN_AT_TURN_END = 3020;
    private static final int MIRROR = 3021;
    private static final int DRAW_CARDS = 3022;
    private static final int DISCARD_CARDS = 3023;
    private static final int FINAL_DAMAGE = 3024;
    private static final int DAMAGE_PER_SUMMON = 3025;
    private static final int DAMAGE_PER_WOUND = 3026;
    private static final int STEAL_CHARACTERISTICS = 3027;
    private static final int FIXED_DAMAGE = 3028;
    private static final int SHUFFLE = 3029;
    private static final int HEALING_BURN = 3030;
    private static final int STATIC_SUMMON = 185;
    private static final int TELEPORT = 4;
    private static final int FIXED_HEAL = 143;
    private static final int RANGE = 117;
    private static final int DISPEL = 132;

    private final Map<Integer, SpellLevel> spells = new HashMap<>();

    private void spell(int spellId, SpellEffect... effects) {
        spells.put(spellId, level(spellId, effects));
    }

    private static SpellLevel level(int spellId, SpellEffect... effects) {
        return new SpellLevel(spellId, 1, 1, 1, new SpellLevel.CastRange(0, 8, false, false, false, false), 0, 0,
                false, SpellLevel.CastLimits.NONE, List.of(effects), List.of(), Set.of(), Set.of());
    }

    private static SpellEffect effect(int effectId, int value, int duration) {
        return new SpellEffect(effectId, value, 0, 0, duration, 0, "", AreaOfEffect.SINGLE_CELL);
    }

    private Fight started(FighterStats stats, Resistances resistances) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(7), new AccountId(1),
                new CharacterName("Combattant"), Breed.CRA, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, PLAYER_CELL));
        Fighter player = new Fighter(PLAYER, FightTeam.CHALLENGERS, new Combatant.Player(character,
                Accessories.NONE), 1, PLAYER_CELL, 50, 50, 6, 3, 100, Resistances.NONE, stats, spells, false, false);
        Fight fight = new Fight(1, 1, new MonsterGroup(-1, 260, Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(LARVA, 2))), new FightPlaces(List.of(PLAYER_CELL),
                List.of(MONSTER_CELL, OTHER_CELL)), List.of(player, monster(MONSTER, MONSTER_CELL, resistances),
                monster(OTHER, OTHER_CELL, Resistances.NONE)));
        fight.start();
        fight.beginNextTurn();
        return fight;
    }

    private static Fighter monster(long id, int cell, Resistances resistances) {
        return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2, cell, 100, 100, 4, 3, 0,
                resistances, FighterStats.NONE, Map.of(), true, false);
    }

    private static SpellCasting.Outcome cast(Fight fight, int spellId, int cell) {
        return SpellCasting.cast(fight, GRID, PLAYER, spellId, cell, new SplittableRandom(1));
    }

    private static Fighter fighter(Fight fight, long id) {
        return fight.fighter(id).orElseThrow();
    }

    @Test
    void damageInTheBestElementFollowsTheCharacteristicsOfItsCaster() {
        spell(1, effect(BEST_ELEMENT, 10, 0));
        Fight fight = started(FighterStats.ofCharacteristics(20, 50, 100, 0), Resistances.NONE);

        assertThat(DamageForecast.of(fight, GRID, fighter(fight, PLAYER), spells.get(1), MONSTER_CELL))
                .as("what the AI expects").containsEntry(MONSTER, 20);
        assertThat(((SpellCasting.Outcome.Cast) cast(fight, 1, MONSTER_CELL)).events())
                .contains(new SpellCasting.Event.LifeChanged(MONSTER, -20, Optional.of(Element.WATER)));
    }

    @Test
    void theBestElementIsEarthWhenAllAreEqual() {
        assertThat(Element.bestOf(FighterStats.NONE)).isEqualTo(Element.EARTH);
        assertThat(Element.bestOf(FighterStats.ofCharacteristics(5, 6, 6, 5))).isEqualTo(Element.FIRE);
        assertThat(Element.bestOf(FighterStats.ofCharacteristics(5, 6, 6, 7))).isEqualTo(Element.AIR);
    }

    @Test
    void damageInEveryElementIgnoresCharacteristicsButNotResistances() {
        spell(1, effect(EVERY_ELEMENT, 10, 0));
        Fight fight = started(FighterStats.ofCharacteristics(500, 500, 500, 500),
                new Resistances(0, 50, 0, 100, 0, 0, 0));

        assertThat(DamageForecast.of(fight, GRID, fighter(fight, PLAYER), spells.get(1), MONSTER_CELL))
                .containsEntry(MONSTER, 35);
        cast(fight, 1, MONSTER_CELL);

        assertThat(fighter(fight, MONSTER).life()).as("10 + 5 + 10 + 0 + 10").isEqualTo(65);
    }

    @Test
    void fixedDamageIgnoresCharacteristicsButNotTheResistanceToTheBestElement() {
        spell(1, effect(FIXED_DAMAGE, 20, 0));
        Fight fight = started(FighterStats.ofCharacteristics(500, 0, 0, 0), new Resistances(0, 50, 0, 0, 0, 0, 0));

        assertThat(DamageForecast.of(fight, GRID, fighter(fight, PLAYER), spells.get(1), MONSTER_CELL))
                .containsEntry(MONSTER, 10);
        cast(fight, 1, MONSTER_CELL);

        assertThat(fighter(fight, MONSTER).life()).isEqualTo(90);
    }

    @Test
    void theElementsLeftDoNotHitADeadTarget() {
        spell(1, effect(EVERY_ELEMENT, 60, 0));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);

        assertThat(((SpellCasting.Outcome.Cast) cast(fight, 1, MONSTER_CELL)).events()).containsExactly(
                new SpellCasting.Event.LifeChanged(MONSTER, -60, Optional.of(Element.NEUTRAL)),
                new SpellCasting.Event.LifeChanged(MONSTER, -40, Optional.of(Element.EARTH)),
                new SpellCasting.Event.Died(MONSTER));
    }

    @Test
    void theCasterStepsBackFromHisTarget() {
        spell(1, effect(STEP_BACK, 2, 0));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);

        assertThat(((SpellCasting.Outcome.Cast) cast(fight, 1, MONSTER_CELL)).events())
                .containsExactly(new SpellCasting.Event.Slid(PLAYER, PLAYER_CELL - 2 * WIDTH));
        assertThat(fighter(fight, PLAYER).cellId()).isEqualTo(PLAYER_CELL - 2 * WIDTH);
        assertThat(fighter(fight, MONSTER).cellId()).isEqualTo(MONSTER_CELL);
    }

    @Test
    void theCasterStaysWhereHeIsWhenHeAimsAtHimselfOrIsRooted() {
        spell(1, effect(STEP_BACK, 2, 0));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);

        cast(fight, 1, PLAYER_CELL);
        assertThat(fighter(fight, PLAYER).cellId()).isEqualTo(PLAYER_CELL);

        fight.addBuff(PLAYER, new Buff(PLAYER, 0, effect(950, 0, -1), Buff.FOREVER, new Buff.Effect.State(6)));
        assertThat(fight.isRooted(PLAYER)).isTrue();
        cast(fight, 1, MONSTER_CELL);
        assertThat(fighter(fight, PLAYER).cellId()).isEqualTo(PLAYER_CELL);
    }

    @Test
    void aPreyTakesMoreDamageAndIsTheOnlyOneUntilItFalls() {
        spell(1, effect(PREY, 50, -1));
        spell(2, effect(HIT, 10, 0));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);

        assertThat(cast(fight, 1, MONSTER_CELL)).isInstanceOf(SpellCasting.Outcome.Cast.class);
        cast(fight, 2, MONSTER_CELL);
        cast(fight, 2, OTHER_CELL);

        assertThat(fighter(fight, MONSTER).life()).isEqualTo(85);
        assertThat(fighter(fight, OTHER).life()).as("not his prey").isEqualTo(90);
        assertThat(cast(fight, 1, OTHER_CELL)).isEqualTo(new SpellCasting.Outcome.Refused(CastRefusal.COOLDOWN));

        fight.damage(MONSTER, 100);
        assertThat(fighter(fight, MONSTER).dead()).isTrue();
        assertThat(cast(fight, 1, OTHER_CELL)).isInstanceOf(SpellCasting.Outcome.Cast.class);
    }

    @Test
    void aPassiveSpellActsWithoutBeingCastAndNothingRemovesIt() {
        spell(1, effect(DISPEL, 0, 0));
        spell(2, effect(RANGE, 5, -1));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);

        List<SpellCasting.Event> given = SpellCasting.applyPassives(fight, GRID, PLAYER,
                List.of(level(50, effect(RANGE, 3, -1))), new SplittableRandom(1));
        assertThat(given).singleElement().isInstanceOf(SpellCasting.Event.BuffAdded.class);
        assertThat(fight.remainingActionPoints()).as("it costs nothing").isEqualTo(6);
        cast(fight, 2, PLAYER_CELL);
        assertThat(fight.buffs(PLAYER)).hasSize(2);

        List<SpellCasting.Event> events = ((SpellCasting.Outcome.Cast) cast(fight, 1, PLAYER_CELL)).events();

        assertThat(fight.buffs(PLAYER)).singleElement().satisfies(kept -> assertThat(kept.spellId()).isEqualTo(50));
        assertThat(events).as("the client forgets everything, then learns what stays")
                .containsExactly(new SpellCasting.Event.BuffsRemoved(PLAYER), given.getFirst());
    }

    private static Fight withSpell(Fight fight, int spellId, SpellLevel level) {
        fight.useCatalog(new CombatCatalog() {
            @Override
            public Optional<SpellLevel> spellLevel(int id, int grade) {
                return id == spellId && grade == 1 ? Optional.of(level) : Optional.empty();
            }

            @Override
            public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
                return Optional.empty();
            }
        });
        return fight;
    }

    @Test
    void aSpellCastEveryTurnActsOnlyAtItsOwnMoment() {
        spell(1, effect(END_OF_TURN_SPELL, 60, -1));
        spell(2, effect(START_OF_TURN_SPELL, 60, -1));
        SpellLevel around = level(60, new SpellEffect(HIT, 5, 0, 0, 0, 0, "", new AreaOfEffect('C', 2),
                new EffectTargets(EffectTargets.NOT_CASTER)));
        Fight atEnd = withSpell(started(FighterStats.NONE, Resistances.NONE), 60, around);
        cast(atEnd, 1, PLAYER_CELL);
        assertThat(SpellCasting.startTurn(atEnd, GRID, PLAYER, new SplittableRandom(1))).isEmpty();
        assertThat(SpellCasting.endTurn(atEnd, GRID, PLAYER, new SplittableRandom(1)))
                .containsExactly(new SpellCasting.Event.LifeChanged(MONSTER, -5, Optional.of(Element.NEUTRAL)));

        Fight atStart = withSpell(started(FighterStats.NONE, Resistances.NONE), 60, around);
        cast(atStart, 2, PLAYER_CELL);
        assertThat(SpellCasting.endTurn(atStart, GRID, PLAYER, new SplittableRandom(1))).isEmpty();
        assertThat(SpellCasting.startTurn(atStart, GRID, PLAYER, new SplittableRandom(1))).hasSize(1);
        assertThat(fighter(atStart, MONSTER).life()).isEqualTo(95);
    }

    @Test
    void leechedDamageGivesBackItsShareInTheBestElement() {
        spell(1, new SpellEffect(LEECH, 20, 0, 50, 0, 0, "", AreaOfEffect.SINGLE_CELL));
        Fight fight = started(FighterStats.ofCharacteristics(0, 0, 100, 0), Resistances.NONE);
        fight.damage(PLAYER, 30);

        assertThat(DamageForecast.of(fight, GRID, fighter(fight, PLAYER), spells.get(1), MONSTER_CELL))
                .containsEntry(MONSTER, 40);
        cast(fight, 1, MONSTER_CELL);

        assertThat(fighter(fight, MONSTER).life()).isEqualTo(60);
        assertThat(fighter(fight, PLAYER).life()).isEqualTo(40);
    }

    @Test
    void anExertionCostsAShareOfTheCasterSMaximumLife() {
        spell(1, effect(EXERTION, 10, 0));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        cast(fight, 1, MONSTER_CELL);
        assertThat(fighter(fight, PLAYER).life()).isEqualTo(45);
        assertThat(fighter(fight, MONSTER).life()).isEqualTo(100);
    }

    @Test
    void everyoneButTheCasterIsPulledToTheCentre() {
        spell(1, new SpellEffect(PULL_TO_CENTRE, 1, 0, 0, 0, 0, "", new AreaOfEffect('C', 5)));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        cast(fight, 1, PLAYER_CELL + WIDTH);
        assertThat(fighter(fight, MONSTER).cellId()).isEqualTo(PLAYER_CELL + WIDTH);
        assertThat(fighter(fight, OTHER).cellId()).isEqualTo(OTHER_CELL - WIDTH);
        assertThat(fighter(fight, PLAYER).cellId()).isEqualTo(PLAYER_CELL);
    }

    @Test
    void strongFistsMultiplyOnlyTheDamageOfBareHands() {
        spell(1, effect(STRONG_FISTS, 300, -1));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        SpellLevel fists = level(0, new SpellEffect(HIT, 4, 4, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL),
                effect(RANGE, 2, 3));
        SpellCasting.closeCombat(fight, GRID, PLAYER, fists, MONSTER_CELL, new SplittableRandom(1));
        assertThat(fighter(fight, MONSTER).life()).isEqualTo(96);
        cast(fight, 1, PLAYER_CELL);
        SpellCasting.closeCombat(fight, GRID, PLAYER, fists, MONSTER_CELL, new SplittableRandom(1));
        assertThat(fighter(fight, MONSTER).life()).isEqualTo(84);
        assertThat(fight.bonus(MONSTER, Statistic.RANGE)).as("the other effects are left alone").isEqualTo(4);
    }

    @Test
    void aChargedSpellHitsHarderAndTheOthersDoNot() {
        spell(1, new SpellEffect(CHARGE_SPELL, 50, 0, 0, 2, 0, "", AreaOfEffect.SINGLE_CELL,
                        new EffectTargets(EffectTargets.AIMED_AT_SELF)),
                new SpellEffect(HIT, 10, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL,
                        new EffectTargets(EffectTargets.AIMED_ELSEWHERE)));
        spell(2, effect(HIT, 10, 0));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        cast(fight, 1, MONSTER_CELL);
        assertThat(fighter(fight, MONSTER).life()).isEqualTo(90);
        assertThat(fight.buffs(PLAYER)).as("nothing charged when aimed elsewhere").isEmpty();

        cast(fight, 1, PLAYER_CELL);
        assertThat(fighter(fight, PLAYER).life()).isEqualTo(50);
        assertThat(fight.buffs(PLAYER)).hasSize(1);
        cast(fight, 1, MONSTER_CELL);
        assertThat(fighter(fight, MONSTER).life()).isEqualTo(75);
        cast(fight, 2, MONSTER_CELL);
        assertThat(fighter(fight, MONSTER).life()).isEqualTo(65);
    }

    @Test
    void rageGrowsOnlyWhenAnEnemyIsHitAtContact() {
        spell(1, effect(RAGE, 5, -1));
        spell(2, effect(HIT, 10, 0));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        cast(fight, 1, PLAYER_CELL);

        cast(fight, 2, MONSTER_CELL);
        assertThat(fight.bonus(PLAYER, Statistic.DAMAGE)).as("two cells away").isZero();
        cast(fight, 2, PLAYER_CELL);
        assertThat(fight.bonus(PLAYER, Statistic.DAMAGE)).as("himself").isZero();

        fight.relocate(MONSTER, PLAYER_CELL + WIDTH);
        cast(fight, 2, PLAYER_CELL + WIDTH);
        assertThat(fight.bonus(PLAYER, Statistic.DAMAGE)).isEqualTo(5);
        cast(fight, 2, PLAYER_CELL + WIDTH);
        assertThat(fighter(fight, MONSTER).life()).as("10, 10 then 15").isEqualTo(65);
        assertThat(fight.bonus(PLAYER, Statistic.DAMAGE)).isEqualTo(10);
    }

    @Test
    void aDelayedSpellGoesOffAtTheEndOfTheTurnThenDisappears() {
        spell(1, new SpellEffect(DELAYED_SPELL, 60, 1, 3, 0, 0, "", new AreaOfEffect('C', 1)));
        Fight fight = withSpell(started(FighterStats.NONE, Resistances.NONE), 60,
                level(60, new SpellEffect(HIT, 5, 0, 0, 0, 0, "", new AreaOfEffect('C', 1))));
        assertThat(((SpellCasting.Outcome.Cast) cast(fight, 1, MONSTER_CELL)).events()).hasSize(2)
                .first().isInstanceOf(SpellCasting.Event.MarkPlaced.class);

        assertThat(SpellCasting.endTurn(fight, GRID, PLAYER, new SplittableRandom(1)))
                .containsExactly(new SpellCasting.Event.LifeChanged(MONSTER, -5, Optional.of(Element.NEUTRAL)));
        fight.beginNextTurn();
        assertThat(fight.takeExpiredMarks()).hasSize(1);
        assertThat(fight.buffs(PLAYER)).isEmpty();
    }

    @Test
    void aDelayedSpellThatDoesNotExistLeavesNothingBehind() {
        spell(1, effect(DELAYED_SPELL, 60, 0));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        assertThat(((SpellCasting.Outcome.Cast) cast(fight, 1, MONSTER_CELL)).events()).isEmpty();
        assertThat(fight.buffs(PLAYER)).isEmpty();
    }

    @Test
    void healingGivesDamageToTheHealedOrToTheHealerWhenItHeals() {
        spell(1, effect(GIFT_TO_HEALED, 10, -1));
        spell(2, effect(GIFT_TO_HEALER, 20, -1));
        spell(3, effect(FIXED_HEAL, 5, 0));
        Fight toHealed = started(FighterStats.NONE, Resistances.NONE);
        cast(toHealed, 1, PLAYER_CELL);
        cast(toHealed, 3, MONSTER_CELL);
        assertThat(toHealed.bonus(MONSTER, Statistic.DAMAGE)).as("already in full health").isZero();
        toHealed.damage(MONSTER, 20);
        cast(toHealed, 3, MONSTER_CELL);
        assertThat(toHealed.bonus(MONSTER, Statistic.DAMAGE)).isEqualTo(10);
        assertThat(toHealed.bonus(PLAYER, Statistic.DAMAGE)).isZero();

        Fight toHealer = started(FighterStats.NONE, Resistances.NONE);
        cast(toHealer, 2, PLAYER_CELL);
        toHealer.damage(MONSTER, 20);
        cast(toHealer, 3, MONSTER_CELL);
        assertThat(toHealer.bonus(MONSTER, Statistic.DAMAGE)).isZero();
        assertThat(toHealer.bonus(PLAYER, Statistic.DAMAGE)).isEqualTo(20);
    }

    @Test
    void healingBurnsWhoeverIsOnFire() {
        spell(1, effect(HEALING_BURN, 7, 2));
        spell(2, effect(FIXED_HEAL, 5, 0));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        cast(fight, 1, MONSTER_CELL);
        cast(fight, 2, MONSTER_CELL);
        assertThat(fight.fighter(MONSTER).orElseThrow()).as("nothing to heal, nothing to burn")
                .satisfies(monster -> assertThat(monster.life()).isEqualTo(monster.maxLife()));
        fight.damage(MONSTER, 20);
        cast(fight, 2, MONSTER_CELL);
        assertThat(fight.fighter(MONSTER).orElseThrow())
                .satisfies(monster -> assertThat(monster.life()).isEqualTo(monster.maxLife() - 20 + 5 - 7));
    }

    @Test
    void aShelterStopsTheNextDamageOnce() {
        spell(1, effect(SHELTER, 1, 2));
        spell(2, effect(HIT, 10, 0));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        cast(fight, 1, MONSTER_CELL);

        assertThat(((SpellCasting.Outcome.Cast) cast(fight, 2, MONSTER_CELL)).events())
                .containsExactly(new SpellCasting.Event.DamageReduced(MONSTER, 10),
                        new SpellCasting.Event.BuffsRefreshed(MONSTER, List.of()));
        assertThat(fight.buffs(MONSTER)).isEmpty();
        cast(fight, 2, MONSTER_CELL);
        assertThat(fighter(fight, MONSTER).life()).isEqualTo(90);
    }

    @Test
    void theCasterComesBackAtTheEndOfHisTurnIfTheCellIsFree() {
        spell(1, new SpellEffect(RETURN_AT_TURN_END, 1, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL,
                new EffectTargets(EffectTargets.ONLY_CASTER)), effect(TELEPORT, 1, 0));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        cast(fight, 1, PLAYER_CELL + WIDTH);
        assertThat(SpellCasting.endTurn(fight, GRID, PLAYER, new SplittableRandom(1)))
                .containsExactly(new SpellCasting.Event.Teleported(PLAYER, PLAYER_CELL));

        Fight taken = started(FighterStats.NONE, Resistances.NONE);
        cast(taken, 1, PLAYER_CELL + WIDTH);
        taken.relocate(MONSTER, PLAYER_CELL);
        assertThat(SpellCasting.endTurn(taken, GRID, PLAYER, new SplittableRandom(1))).isEmpty();
        assertThat(fighter(taken, PLAYER).cellId()).isEqualTo(PLAYER_CELL + WIDTH);
    }

    @Test
    void everyoneGoesToTheOtherSideOfTheCentre() {
        spell(1, new SpellEffect(MIRROR, 1, 0, 0, 0, 0, "", new AreaOfEffect('C', 2)));
        Fight facing = started(FighterStats.NONE, Resistances.NONE);
        cast(facing, 1, PLAYER_CELL + WIDTH);
        assertThat(fighter(facing, PLAYER).cellId()).isEqualTo(MONSTER_CELL);
        assertThat(fighter(facing, MONSTER).cellId()).isEqualTo(PLAYER_CELL);
        assertThat(fighter(facing, OTHER).cellId()).as("out of the area").isEqualTo(OTHER_CELL);

        Fight alone = started(FighterStats.NONE, Resistances.NONE);
        alone.relocate(OTHER, OTHER_CELL + 4 * WIDTH);
        cast(alone, 1, MONSTER_CELL + WIDTH);
        assertThat(fighter(alone, MONSTER).cellId()).isEqualTo(OTHER_CELL);

        Fight rooted = started(FighterStats.NONE, Resistances.NONE);
        rooted.addBuff(MONSTER, new Buff(PLAYER, 0, effect(950, 0, -1), Buff.FOREVER, new Buff.Effect.State(6)));
        cast(rooted, 1, PLAYER_CELL + WIDTH);
        assertThat(fighter(rooted, PLAYER).cellId()).isEqualTo(PLAYER_CELL);
        assertThat(fighter(rooted, MONSTER).cellId()).isEqualTo(MONSTER_CELL);
    }

    @Test
    void aShuffleGivesToEachThePlaceOfAnother() {
        spell(1, new SpellEffect(SHUFFLE, 1, 0, 0, 0, 0, "", new AreaOfEffect('C', 20)));
        Fight everyone = started(FighterStats.NONE, Resistances.NONE);
        cast(everyone, 1, PLAYER_CELL);
        assertThat(List.of(fighter(everyone, PLAYER).cellId(), fighter(everyone, MONSTER).cellId(),
                fighter(everyone, OTHER).cellId()))
                .containsExactlyInAnyOrder(PLAYER_CELL, MONSTER_CELL, OTHER_CELL)
                .satisfies(cells -> assertThat(cells.get(0)).isNotEqualTo(PLAYER_CELL))
                .satisfies(cells -> assertThat(cells.get(1)).isNotEqualTo(MONSTER_CELL))
                .satisfies(cells -> assertThat(cells.get(2)).isNotEqualTo(OTHER_CELL));

        Fight rooted = started(FighterStats.NONE, Resistances.NONE);
        rooted.addBuff(MONSTER, new Buff(PLAYER, 0, effect(950, 0, -1), Buff.FOREVER, new Buff.Effect.State(6)));
        cast(rooted, 1, PLAYER_CELL);
        assertThat(fighter(rooted, MONSTER).cellId()).isEqualTo(MONSTER_CELL);
        assertThat(fighter(rooted, PLAYER).cellId()).isEqualTo(OTHER_CELL);
        assertThat(fighter(rooted, OTHER).cellId()).isEqualTo(PLAYER_CELL);

        spell(2, effect(SHUFFLE, 1, 0));
        Fight alone = started(FighterStats.NONE, Resistances.NONE);
        assertThat(((SpellCasting.Outcome.Cast) cast(alone, 2, PLAYER_CELL)).events()).isEmpty();
    }

    @Test
    void anEffectOfOddRoundsWaitsForThem() {
        spell(1, new SpellEffect(HIT, 10, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL,
                new EffectTargets(EffectTargets.ODD_ROUNDS)));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        cast(fight, 1, MONSTER_CELL);
        do {
            fight.beginNextTurn();
        } while (!fight.isTurnOf(PLAYER));
        assertThat(fight.round()).isEqualTo(2);
        assertThat(DamageForecast.of(fight, GRID, fighter(fight, PLAYER), spells.get(1), MONSTER_CELL)).isEmpty();
        cast(fight, 1, MONSTER_CELL);
        assertThat(fighter(fight, MONSTER).life()).isEqualTo(90);
    }

    @Test
    void cardsAreDrawnUntilTheHandIsFullThenDiscarded() {
        spell(1, effect(DRAW_CARDS, 2, -1));
        spell(2, effect(HIT, 1, 0));
        spell(3, effect(DISCARD_CARDS, 1, 0));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        cast(fight, 2, MONSTER_CELL);
        assertThat(fight.buffs(PLAYER)).as("he does not know how to draw yet").isEmpty();
        cast(fight, 1, PLAYER_CELL);
        assertThat(fight.buffs(PLAYER)).hasSize(2);
        cast(fight, 2, MONSTER_CELL);
        cast(fight, 2, MONSTER_CELL);
        assertThat(fight.buffs(PLAYER)).as("two cards and the gift").hasSize(3).last().satisfies(card -> {
            assertThat(card.effectId()).isBetween(3031, 3034);
            assertThat(card.effect()).isEqualTo(new Buff.Effect.Card(card.effectId() - 3030));
        });

        List<Integer> hand = fight.hand(PLAYER);
        assertThat(((SpellCasting.Outcome.Cast) cast(fight, 3, PLAYER_CELL)).events())
                .containsExactly(new SpellCasting.Event.HandPlayed("Combattant", hand),
                        new SpellCasting.Event.BuffsRefreshed(PLAYER, fight.buffs(PLAYER)));
        assertThat(fight.buffs(PLAYER)).hasSize(1);
        assertThat(((SpellCasting.Outcome.Cast) cast(fight, 3, PLAYER_CELL)).events()).as("empty hand")
                .containsExactly(new SpellCasting.Event.HandPlayed("Combattant", List.of()));
    }

    @Test
    void finalDamageComesAfterEverythingElse() {
        spell(1, effect(FINAL_DAMAGE, 50, -1));
        spell(2, effect(HIT, 10, 0));
        Fight fight = started(FighterStats.ofCharacteristics(100, 0, 0, 0), Resistances.NONE);
        cast(fight, 1, PLAYER_CELL);
        cast(fight, 2, MONSTER_CELL);
        assertThat(fighter(fight, MONSTER).life()).as("10, doubled by strength, half more").isEqualTo(70);
    }

    @Test
    void woundsMakeTheCasterStronger() {
        spell(1, effect(DAMAGE_PER_WOUND, 50, -1));
        spell(2, effect(HIT, 10, 0));
        int[] lost = {10, 25, 48};
        int[] expected = {90, 80, 75};
        for (int i = 0; i < lost.length; i++) {
            Fight fight = started(FighterStats.NONE, Resistances.NONE);
            cast(fight, 1, PLAYER_CELL);
            fight.damage(PLAYER, lost[i]);
            cast(fight, 2, MONSTER_CELL);
            assertThat(fighter(fight, MONSTER).life()).isEqualTo(expected[i]);
        }
    }

    @Test
    void woundsAreCountedInQuartersOfLife() {
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        assertThat(fighter(fight, MONSTER).wounds()).isZero();
        fight.damage(MONSTER, 24);
        assertThat(fighter(fight, MONSTER).wounds()).as("76 %").isZero();
        fight.damage(MONSTER, 1);
        assertThat(fighter(fight, MONSTER).wounds()).as("75 %").isEqualTo(1);
        fight.damage(MONSTER, 25);
        assertThat(fighter(fight, MONSTER).wounds()).as("50 %").isEqualTo(2);
        fight.damage(MONSTER, 25);
        assertThat(fighter(fight, MONSTER).wounds()).as("25 %").isEqualTo(3);
        fight.damage(MONSTER, 25);
        assertThat(fighter(fight, MONSTER).wounds()).isEqualTo(3);
    }

    @Test
    void aSummonGetsItsPassivesAndStrengthensItsSummoner() {
        spell(1, effect(DAMAGE_PER_SUMMON, 4, -1));
        spell(2, effect(STATIC_SUMMON, 31, 0));
        spell(3, effect(HIT, 10, 0));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        fight.useCatalog(new CombatCatalog() {
            @Override
            public Optional<SpellLevel> spellLevel(int id, int grade) {
                return Optional.empty();
            }

            @Override
            public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
                return Optional.of(monster(id, cellId, Resistances.NONE).inTeam(team));
            }

            @Override
            public List<SpellLevel> passivesOf(Fighter fighter) {
                return List.of(level(70, effect(RANGE, 2, -1)));
            }
        });
        cast(fight, 1, PLAYER_CELL);
        cast(fight, 3, MONSTER_CELL);
        assertThat(fighter(fight, MONSTER).life()).as("no summon yet").isEqualTo(90);
        cast(fight, 2, PLAYER_CELL + WIDTH);
        long summon = fight.fighterAt(PLAYER_CELL + WIDTH).orElseThrow().id();
        assertThat(fight.bonus(summon, Statistic.RANGE)).isEqualTo(2);
        assertThat(fight.survivesDispel(summon, fight.buffs(summon).getFirst())).isTrue();
        cast(fight, 3, MONSTER_CELL);
        assertThat(fighter(fight, MONSTER).life()).isEqualTo(76);
        fight.kill(summon);
        cast(fight, 3, MONSTER_CELL);
        assertThat(fighter(fight, MONSTER).life()).isEqualTo(66);
    }

    @Test
    void theFourCharacteristicsAreStolenTogether() {
        spell(1, effect(STEAL_CHARACTERISTICS, 15, 2));
        Fight fight = started(FighterStats.NONE, Resistances.NONE);
        cast(fight, 1, MONSTER_CELL);
        assertThat(fighter(fight, PLAYER).stats()).isEqualTo(FighterStats.ofCharacteristics(15, 15, 15, 15));
        assertThat(fighter(fight, MONSTER).stats()).isEqualTo(FighterStats.ofCharacteristics(-15, -15, -15, -15));
    }
}
