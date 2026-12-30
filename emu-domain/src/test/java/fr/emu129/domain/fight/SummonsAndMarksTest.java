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
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;

class SummonsAndMarksTest {

    private static final int WIDTH = 15;
    private static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final MonsterGroup GROUP = new MonsterGroup(-1, 260, Orientation.SOUTH_EAST,
            List.of(new MonsterGroup.Member(LARVA, 2)));
    private static final FightPlaces PLACES = new FightPlaces(List.of(200), List.of(260));
    private static final int PLAYER_CELL = 200;
    private static final long PLAYER = 7;

    private static final int MONSTER_CELL = PLAYER_CELL + 4 * WIDTH;
    /** Le sort que lancent pièges et glyphes : 10 dégâts feu. */
    private static final SpellLevel BURN = new SpellLevel(900, 1, 0, 0, new SpellLevel.CastRange(0, 0, false, false,
            false, false), 0, 0, false, SpellLevel.CastLimits.NONE,
            List.of(new SpellEffect(99, 10, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(), Set.of());

    /** Invocations : une larve de grade 1, 30 points de vie. */
    private static final CombatCatalog CATALOG = new CombatCatalog() {
        @Override
        public Optional<SpellLevel> spellLevel(int spellId, int level) {
            return spellId == 900 ? Optional.of(BURN) : Optional.empty();
        }

        @Override
        public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
            return Optional.of(new Fighter(id, team, new Combatant.Monster(LARVA, grade), 1, cellId, 30, 30, 4, 3, 0,
                    Resistances.NONE, FighterStats.NONE, Map.of(), true, false));
        }
    };

    private final Map<Integer, SpellLevel> spells = new HashMap<>();

    private void spell(int spellId, SpellEffect effect) {
        spells.put(spellId, new SpellLevel(spellId, 1, 1, 1, new SpellLevel.CastRange(0, 8, false, false, false,
                false), 0, 0, false, SpellLevel.CastLimits.NONE, List.of(effect), List.of(), Set.of(), Set.of()));
    }

    private Fight started() {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(7), new AccountId(1),
                new CharacterName("Combattant"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, PLAYER_CELL));
        Fight fight = new Fight(1, 1, GROUP, PLACES, List.of(
                new Fighter(PLAYER, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), 50,
                        PLAYER_CELL, 50, 50, 6, 3, 100, Resistances.NONE, FighterStats.NONE, spells, false, false),
                new Fighter(-1, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2, MONSTER_CELL, 100, 100, 4,
                        3, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, false)));
        fight.useCatalog(CATALOG);
        fight.start();
        fight.beginNextTurn();
        return fight;
    }

    private static SpellCasting.Outcome.Cast cast(Fight fight, int spellId, int cell) {
        return (SpellCasting.Outcome.Cast) SpellCasting.cast(fight, GRID, PLAYER, spellId, cell,
                new SplittableRandom(1));
    }

    @Test
    void aSummonPlaysRightAfterItsSummonerAndFallsWithIt() {
        spell(1, new SpellEffect(181, 31, 2, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL));
        Fight fight = started();

        SpellCasting.Outcome.Cast first = cast(fight, 1, PLAYER_CELL + WIDTH);
        assertThat(first.events()).singleElement().isInstanceOf(SpellCasting.Event.Summoned.class);
        assertThat(fight.order()).containsExactly(PLAYER, -2L, -1L);
        assertThat(fight.isSummon(-2)).isTrue();
        assertThat(fight.fighter(-2).orElseThrow().team()).isEqualTo(FightTeam.CHALLENGERS);

        assertThat(cast(fight, 1, PLAYER_CELL - WIDTH).events()).as("one summon at a time").isEmpty();

        fight.beginNextTurn();
        assertThat(fight.isTurnOf(-2)).isTrue();

        fight.damage(PLAYER, 50);
        assertThat(fight.dropSummonsOf(PLAYER)).containsExactly(-2L);
        assertThat(fight.winner()).contains(FightTeam.DEFENDERS);
    }

    /** Une larve dont l'aura donne 300 % de dommages à deux cases, et qui prend 1 % de vie par niveau de son lanceur. */
    private static final CombatCatalog AURA_CATALOG = new CombatCatalog() {
        private final SpellLevel strength = passive(901, new SpellEffect(138, 300, 0, 0, 1, 0, "",
                new AreaOfEffect('C', 2), new EffectTargets(EffectTargets.NOT_CASTER)));

        @Override
        public Optional<SpellLevel> spellLevel(int spellId, int level) {
            return spellId == strength.spellId() ? Optional.of(strength) : Optional.empty();
        }

        @Override
        public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
            return CATALOG.summon(monsterId, grade, id, team, cellId);
        }

        @Override
        public List<SpellLevel> passivesOf(Fighter fighter) {
            return List.of(passive(902, new SpellEffect(3037, 1, 0, 0, -1, 0, "", AreaOfEffect.SINGLE_CELL),
                    new SpellEffect(3036, 901, 1, 0, -1, 0, "", AreaOfEffect.SINGLE_CELL)));
        }

        private static SpellLevel passive(int spellId, SpellEffect... effects) {
            return new SpellLevel(spellId, 1, 0, 0, BURN.range(), 0, 0, false, SpellLevel.CastLimits.NONE,
                    List.of(effects), List.of(), Set.of(), Set.of());
        }
    };

    private Fight withAnAura() {
        spells.put(1, new SpellLevel(1, 1, 1, 1, new SpellLevel.CastRange(0, 8, false, false, false, false), 0, 0,
                false, SpellLevel.CastLimits.NONE, List.of(
                new SpellEffect(3035, 31, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL),
                new SpellEffect(181, 31, 1, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(), Set.of()));
        Fight fight = started();
        fight.useCatalog(AURA_CATALOG);
        return fight;
    }

    @Test
    void castingAgainMovesTheSummonAndKeepsItsWounds() {
        Fight fight = withAnAura();
        cast(fight, 1, PLAYER_CELL + WIDTH);
        assertThat(fight.fighter(-2).orElseThrow().maxLife()).as("30, and half more at level 50").isEqualTo(45);
        fight.damage(-2, 10);

        assertThat(cast(fight, 1, PLAYER_CELL - WIDTH).events())
                .contains(new SpellCasting.Event.Teleported(-2, PLAYER_CELL - WIDTH));
        assertThat(fight.fighter(-2).orElseThrow()).returns(PLAYER_CELL - WIDTH, Fighter::cellId)
                .returns(35, Fighter::life);
        assertThat(fight.order()).containsExactly(PLAYER, -2L, -1L);
    }

    @Test
    void anAuraReachesThoseWhoComeNearAndNeverStacks() {
        Fight fight = withAnAura();
        cast(fight, 1, PLAYER_CELL - 3 * WIDTH);
        assertThat(damagePercent(fight)).as("too far").isZero();

        fight.relocate(PLAYER, PLAYER_CELL - 2 * WIDTH);
        assertThat(SpellCasting.enterAuras(fight, GRID, PLAYER, new SplittableRandom(1))).isNotEmpty();
        assertThat(damagePercent(fight)).isEqualTo(300);
        assertThat(SpellCasting.enterAuras(fight, GRID, PLAYER, new SplittableRandom(1))).as("already there").isEmpty();
        SpellCasting.startTurn(fight, GRID, -2, new SplittableRandom(1));
        assertThat(damagePercent(fight)).isEqualTo(300);

        fight.relocate(PLAYER, PLAYER_CELL);
        assertThat(SpellCasting.enterAuras(fight, GRID, PLAYER, new SplittableRandom(1))).isEmpty();
    }

    private static int damagePercent(Fight fight) {
        return fight.fighter(PLAYER).orElseThrow().stats().damagePercent();
    }

    @Test
    void aGlyphHitsThoseWhoStartTheirTurnInsideUntilItWearsOff() {
        spell(1, new SpellEffect(401, 900, 1, 4, 1, 0, "", new AreaOfEffect('C', 1)));
        Fight fight = started();
        assertThat(cast(fight, 1, MONSTER_CELL).events()).singleElement()
                .isInstanceOf(SpellCasting.Event.MarkPlaced.class);
        assertThat(fight.marks().getFirst().cells()).hasSize(5);

        fight.beginNextTurn();
        assertThat(SpellCasting.startTurn(fight, GRID, -1, new SplittableRandom(1)))
                .containsExactly(new SpellCasting.Event.LifeChanged(-1, -10, Optional.of(Element.FIRE)));

        fight.beginNextTurn();
        fight.beginNextTurn();
        assertThat(fight.takeExpiredMarks()).hasSize(1);
        assertThat(fight.marks()).isEmpty();
        assertThat(SpellCasting.startTurn(fight, GRID, -1, new SplittableRandom(1))).isEmpty();
    }

    @Test
    void aTrapStopsTheOneWhoWalksInAndGoesOff() {
        int trapCell = PLAYER_CELL + 2 * WIDTH;
        spell(1, new SpellEffect(400, 900, 1, 7, 0, 0, "", AreaOfEffect.SINGLE_CELL));
        Fight fight = started();
        cast(fight, 1, trapCell);

        MovementPath walk = MovementPath.validate(GRID.layout(), MONSTER_CELL,
                List.of(new PathStep(Orientation.NORTH_WEST, PLAYER_CELL + WIDTH))).orElseThrow();
        assertThat(fight.stopAtTrap(walk, GRID.layout()).destination()).isEqualTo(trapCell);

        fight.relocate(-1, trapCell);
        SpellCasting.TrapTriggered triggered = SpellCasting.enterCell(fight, GRID, -1, new SplittableRandom(1))
                .orElseThrow();
        assertThat(triggered.events()).containsExactly(new SpellCasting.Event.LifeChanged(-1, -10, Optional.of(Element.FIRE)));
        assertThat(fight.marks()).isEmpty();
        assertThat(SpellCasting.enterCell(fight, GRID, -1, new SplittableRandom(1))).isEmpty();
    }

    @Test
    void aRevealingSpellDiscoversTheEnemyTrapsOfItsArea() {
        spell(1, new SpellEffect(202, 0, 0, 0, 0, 0, "", new AreaOfEffect('C', 3)));
        Fight fight = started();
        Mark near = new Mark(-1, FightTeam.DEFENDERS, PLAYER_CELL + WIDTH, Set.of(PLAYER_CELL + WIDTH), 0, 7, BURN,
                true, 1);
        Mark far = new Mark(-1, FightTeam.DEFENDERS, MONSTER_CELL + 4 * WIDTH, Set.of(MONSTER_CELL + 4 * WIDTH), 0, 7,
                BURN, true, 1);
        Mark own = new Mark(PLAYER, FightTeam.CHALLENGERS, PLAYER_CELL - WIDTH, Set.of(PLAYER_CELL - WIDTH), 0, 7,
                BURN, true, 1);
        List.of(near, far, own).forEach(fight::addMark);

        assertThat(cast(fight, 1, PLAYER_CELL).events()).containsExactly(new SpellCasting.Event.MarkRevealed(near));
    }
}
