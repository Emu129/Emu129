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
}
