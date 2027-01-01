package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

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

class SpellCastingTest {

    private static final int WIDTH = 15;
    private static final MapLayout LAYOUT = MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479)));
    private static final FightGrid GRID = new FightGrid(LAYOUT);
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final MonsterGroup GROUP = new MonsterGroup(-1, 260, Orientation.SOUTH_EAST,
            List.of(new MonsterGroup.Member(LARVA, 2)));
    private static final FightPlaces PLACES = new FightPlaces(List.of(200), List.of(260));
    private static final int PLAYER_CELL = 200;

    /** Pression : 3 PA, portée 1 à 4, 10 dégâts terre fixes. */
    private static final SpellLevel PRESSURE = level(161, 3, new SpellLevel.CastRange(1, 4, false, false, true,
            false), SpellLevel.CastLimits.NONE, List.of(effect(97, 10, AreaOfEffect.SINGLE_CELL)));
    /** Un soin de zone sur soi : 2 PA, portée 0, cercle de 1. */
    private static final SpellLevel CARE = level(121, 2, new SpellLevel.CastRange(0, 0, false, false, false,
            false), SpellLevel.CastLimits.NONE, List.of(effect(108, 10, new AreaOfEffect('C', 1))));
    /** Vol de vie en ligne, deux fois par tour au plus, une fois par cible. */
    private static final SpellLevel LEECH = level(150, 1, new SpellLevel.CastRange(1, 6, true, true, true, false),
            new SpellLevel.CastLimits(2, 1, 0), List.of(effect(92, 20, AreaOfEffect.SINGLE_CELL)));
    /** Un sort qui ne se relance que deux tours plus tard. */
    private static final SpellLevel SLOW = level(170, 1, new SpellLevel.CastRange(1, 8, false, false, false,
            false), new SpellLevel.CastLimits(0, 0, 2), List.of(effect(99, 1, AreaOfEffect.SINGLE_CELL)));

    /** Comme Guide de Bravoure : des dommages pour deux tours sur toute la carte, au seul camp du lanceur. */
    private static final SpellLevel BRAVERY = level(147, 3, new SpellLevel.CastRange(0, 0, false, false, false,
            false), SpellLevel.CastLimits.NONE, List.of(new SpellEffect(112, 5, 0, 0, 2, 0, "", new AreaOfEffect('C', 63),
            new EffectTargets(EffectTargets.NOT_ENEMIES))));
    /** Des dégâts sur la cible et un soin du lanceur seul, bien qu'il soit hors de la zone. */
    private static final SpellLevel DRAIN = level(123, 2, new SpellLevel.CastRange(1, 4, false, false, false,
            false), SpellLevel.CastLimits.NONE, List.of(effect(97, 10, AreaOfEffect.SINGLE_CELL),
            new SpellEffect(108, 10, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL,
                    new EffectTargets(EffectTargets.ONLY_CASTER))));

    /** Une explosion qui blesse tout le monde à deux cases du point visé, lanceur compris. */
    private static final SpellLevel BLAST = level(180, 1, new SpellLevel.CastRange(0, 8, false, false, false,
            false), SpellLevel.CastLimits.NONE, List.of(effect(97, 60, new AreaOfEffect('C', 2))));

    private static SpellLevel level(int spellId, int actionPoints, SpellLevel.CastRange range,
                                    SpellLevel.CastLimits limits, List<SpellEffect> effects) {
        return new SpellLevel(spellId, 1, 1, actionPoints, range, 0, 0, false, limits, effects, List.of(), Set.of(),
                Set.of());
    }

    private static SpellEffect effect(int effectId, int value, AreaOfEffect area) {
        return new SpellEffect(effectId, value, 0, 0, 0, 0, "", area);
    }

    private static Fighter player(int strength) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(7), new AccountId(1),
                new CharacterName("Combattant"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, PLAYER_CELL));
        return new Fighter(7, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), 1,
                PLAYER_CELL, 40, 55, 6, 3, 100, Resistances.NONE, FighterStats.ofCharacteristics(strength, 0, 0, 0),
                Map.of(161, PRESSURE, 121, CARE, 150, LEECH, 170, SLOW, 147, BRAVERY, 123, DRAIN, 180, BLAST), false, false);
    }

    private static Fighter monster(long id, int cell, int life, Resistances resistances) {
        return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2, cell, life, life, 4, 2, 0,
                resistances, FighterStats.NONE, Map.of(), true, false);
    }

    private static Fight started(Fighter... fighters) {
        Fight fight = new Fight(1, 1, GROUP, PLACES, List.of(fighters));
        fight.start();
        fight.beginNextTurn();
        return fight;
    }

    private static SpellCasting.Outcome cast(Fight fight, int spellId, int cell) {
        return SpellCasting.cast(fight, GRID, 7, spellId, cell, new SplittableRandom(1));
    }

    @Test
    void damageIsBoostedByTheCasterAndReducedByTheTarget() {
        Fight fight = started(player(100), monster(-1, PLAYER_CELL + 2 * WIDTH, 50,
                new Resistances(0, 25, 0, 0, 0, 0, 0)));

        SpellCasting.Outcome outcome = cast(fight, 161, PLAYER_CELL + 2 * WIDTH);

        assertThat(outcome).isInstanceOf(SpellCasting.Outcome.Cast.class);
        assertThat(((SpellCasting.Outcome.Cast) outcome).events())
                .containsExactly(new SpellCasting.Event.LifeChanged(-1, -15, Optional.of(Element.EARTH)));
        assertThat(fight.fighter(-1).orElseThrow().life()).isEqualTo(35);
        assertThat(fight.remainingActionPoints()).isEqualTo(3);
    }

    @Test
    void anAreaHitsTheNearestToItsCentreFirst() {
        // Une case de chaque côté du lanceur dans l'ordre de la zone : seule la distance peut expliquer l'ordre.
        for (int side : List.of(-1, 1)) {
            int monsterCell = PLAYER_CELL + side * WIDTH;
            int farther = PLAYER_CELL + 2 * side * WIDTH;

            Fight won = started(player(0), monster(-1, monsterCell, 8, Resistances.NONE));
            assertThat(fallen(cast(won, 180, monsterCell))).containsExactly(-1L, 7L);
            assertThat(won.winner()).contains(FightTeam.CHALLENGERS);

            Fight lost = started(player(0), monster(-2, farther, 8, Resistances.NONE),
                    monster(-1, monsterCell, 8, Resistances.NONE));
            assertThat(fallen(cast(lost, 180, PLAYER_CELL))).containsExactly(7L, -1L, -2L);
            assertThat(lost.winner()).contains(FightTeam.DEFENDERS);
        }
    }

    private static List<Long> fallen(SpellCasting.Outcome outcome) {
        return ((SpellCasting.Outcome.Cast) outcome).events().stream()
                .filter(SpellCasting.Event.Died.class::isInstance)
                .map(event -> ((SpellCasting.Event.Died) event).fighterId()).toList();
    }

    @Test
    void aFighterWithoutLifeLeftFallsAndTheFightIsWon() {
        Fight fight = started(player(0), monster(-1, PLAYER_CELL + WIDTH, 8, Resistances.NONE));

        SpellCasting.Outcome.Cast outcome = (SpellCasting.Outcome.Cast) cast(fight, 161, PLAYER_CELL + WIDTH);

        assertThat(outcome.events()).containsExactly(new SpellCasting.Event.LifeChanged(-1, -8, Optional.of(Element.EARTH)),
                new SpellCasting.Event.Died(-1));
        assertThat(fight.winner()).contains(FightTeam.CHALLENGERS);
    }

    @Test
    void rangeLineAndActionPointsAreChecked() {
        Fight fight = started(player(0), monster(-1, PLAYER_CELL + 5 * WIDTH, 50, Resistances.NONE));

        assertThat(cast(fight, 161, PLAYER_CELL + 5 * WIDTH))
                .isEqualTo(new SpellCasting.Outcome.Refused(CastRefusal.OUT_OF_RANGE));
        assertThat(cast(fight, 161, PLAYER_CELL)).isEqualTo(new SpellCasting.Outcome.Refused(CastRefusal.OUT_OF_RANGE));
        assertThat(cast(fight, 150, PLAYER_CELL + WIDTH + WIDTH - 1))
                .isEqualTo(new SpellCasting.Outcome.Refused(CastRefusal.NOT_IN_LINE));
        assertThat(cast(fight, 999, PLAYER_CELL + WIDTH))
                .isEqualTo(new SpellCasting.Outcome.Refused(CastRefusal.UNKNOWN_SPELL));
        cast(fight, 161, PLAYER_CELL + WIDTH);
        cast(fight, 161, PLAYER_CELL + WIDTH);
        assertThat(cast(fight, 161, PLAYER_CELL + WIDTH))
                .isEqualTo(new SpellCasting.Outcome.Refused(CastRefusal.NOT_ENOUGH_ACTION_POINTS));
    }

    @Test
    void aFighterInTheWayHidesTheTarget() {
        Fight fight = started(player(0), monster(-1, PLAYER_CELL + WIDTH, 50, Resistances.NONE),
                monster(-2, PLAYER_CELL + 3 * WIDTH, 50, Resistances.NONE));

        assertThat(cast(fight, 161, PLAYER_CELL + 3 * WIDTH))
                .isEqualTo(new SpellCasting.Outcome.Refused(CastRefusal.NO_LINE_OF_SIGHT));
    }

    @Test
    void healsReachEveryoneInTheAreaWithoutGoingOverTheMaximum() {
        Fight fight = started(player(0), monster(-1, PLAYER_CELL + WIDTH, 50, Resistances.NONE));
        fight.damage(-1, 5);

        SpellCasting.Outcome.Cast outcome = (SpellCasting.Outcome.Cast) cast(fight, 121, PLAYER_CELL);

        assertThat(outcome.events()).containsExactlyInAnyOrder(new SpellCasting.Event.LifeChanged(7, 10),
                new SpellCasting.Event.LifeChanged(-1, 5));
        assertThat(fight.fighter(7).orElseThrow().life()).isEqualTo(50);
    }

    @Test
    void anAllyOnlyBoostSkipsTheEnemiesInItsArea() {
        Fight fight = started(player(0), monster(-1, PLAYER_CELL + WIDTH, 50, Resistances.NONE));

        assertThat(cast(fight, 147, PLAYER_CELL)).isInstanceOf(SpellCasting.Outcome.Cast.class);

        assertThat(fight.buffTotal(7, Statistic.DAMAGE)).isEqualTo(5);
        assertThat(fight.buffTotal(-1, Statistic.DAMAGE)).isZero();
    }

    @Test
    void aCasterOnlyEffectReachesTheCasterOutsideTheArea() {
        Fight fight = started(player(0), monster(-1, PLAYER_CELL + 2 * WIDTH, 50, Resistances.NONE));
        fight.damage(7, 20);

        SpellCasting.Outcome.Cast outcome = (SpellCasting.Outcome.Cast) cast(fight, 123, PLAYER_CELL + 2 * WIDTH);

        assertThat(outcome.events()).containsExactly(new SpellCasting.Event.LifeChanged(-1, -10, Optional.of(Element.EARTH)),
                new SpellCasting.Event.LifeChanged(7, 10));
    }

    @Test
    void stealingLifeHealsTheCasterByHalfTheDamage() {
        Fight fight = started(player(0), monster(-1, PLAYER_CELL + 2 * WIDTH, 50, Resistances.NONE),
                monster(-2, PLAYER_CELL - 2 * WIDTH, 50, Resistances.NONE));

        SpellCasting.Outcome.Cast outcome = (SpellCasting.Outcome.Cast) cast(fight, 150, PLAYER_CELL + 2 * WIDTH);

        assertThat(outcome.events()).containsExactly(new SpellCasting.Event.LifeChanged(-1, -20, Optional.of(Element.EARTH)),
                new SpellCasting.Event.LifeChanged(7, 10));
        assertThat(cast(fight, 150, PLAYER_CELL + 2 * WIDTH))
                .isEqualTo(new SpellCasting.Outcome.Refused(CastRefusal.TOO_MANY_ON_TARGET));
        assertThat(cast(fight, 150, PLAYER_CELL - 2 * WIDTH)).isInstanceOf(SpellCasting.Outcome.Cast.class);
        assertThat(cast(fight, 150, PLAYER_CELL - 2 * WIDTH))
                .isEqualTo(new SpellCasting.Outcome.Refused(CastRefusal.TOO_MANY_CASTS));
    }

    @Test
    void aSpellWithACooldownWaitsForTheCastersLaterTurns() {
        Fight fight = started(player(0), monster(-1, PLAYER_CELL + 4 * WIDTH, 50, Resistances.NONE));

        assertThat(cast(fight, 170, PLAYER_CELL + 4 * WIDTH)).isInstanceOf(SpellCasting.Outcome.Cast.class);
        nextPlayerTurn(fight);
        assertThat(cast(fight, 170, PLAYER_CELL + 4 * WIDTH))
                .isEqualTo(new SpellCasting.Outcome.Refused(CastRefusal.COOLDOWN));
        nextPlayerTurn(fight);
        assertThat(cast(fight, 170, PLAYER_CELL + 4 * WIDTH)).isInstanceOf(SpellCasting.Outcome.Cast.class);
    }

    private static void nextPlayerTurn(Fight fight) {
        do {
            fight.beginNextTurn();
        } while (!fight.isTurnOf(7));
    }

    @Test
    void movingStopsWhenTouchingAnEnemyAndATackleTakesTheRemainingMovementPoints() {
        Fight fight = started(player(0), monster(-1, PLAYER_CELL + 3 * WIDTH - 1, 50, Resistances.NONE));
        MovementPath threeCells = MovementPath.validate(LAYOUT, PLAYER_CELL,
                List.of(new PathStep(Orientation.SOUTH_EAST, PLAYER_CELL + 3 * WIDTH))).orElseThrow();

        MovementPath stopped = fight.stopAtContact(7, threeCells, LAYOUT);

        assertThat(stopped.destination()).isEqualTo(PLAYER_CELL + 2 * WIDTH);
        assertThat(fight.adjacentEnemies(7, GRID)).isEmpty();
        fight.move(7, stopped, LAYOUT);
        fight.finishMove(7);
        assertThat(fight.adjacentEnemies(7, GRID)).extracting(Fighter::id).containsExactly(-1L);
        assertThat(fight.tackle(7)).isEqualTo(1);
        assertThat(fight.remainingMovementPoints()).isZero();
    }
}
