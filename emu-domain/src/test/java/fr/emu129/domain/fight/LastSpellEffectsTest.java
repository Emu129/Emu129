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

/** EMU129-3 : les derniers effets de sort du client. */
class LastSpellEffectsTest {

    private static final int WIDTH = 15;
    private static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final MonsterGroup GROUP = new MonsterGroup(-1, 260, Orientation.SOUTH_EAST,
            List.of(new MonsterGroup.Member(LARVA, 2)));
    private static final FightPlaces PLACES = new FightPlaces(List.of(200, 170), List.of(260));
    private static final int PLAYER_CELL = 200;
    private static final int ALLY_CELL = 170;
    private static final int MONSTER_CELL = PLAYER_CELL + 2 * WIDTH;
    private static final long PLAYER = 7;
    private static final long ALLY = 8;
    private static final long MONSTER = -1;

    private final Map<Integer, SpellLevel> spells = new HashMap<>();

    /** Un sort à 1 PA, portée 0 à 8, sans ligne de vue, fait de ces effets. */
    private void spell(int spellId, SpellEffect... effects) {
        spells.put(spellId, level(spellId, effects));
    }

    private static SpellLevel level(int spellId, SpellEffect... effects) {
        return new SpellLevel(spellId, 1, 1, 1, new SpellLevel.CastRange(0, 8, false, false, false, false), 0, 0,
                false, SpellLevel.CastLimits.NONE, List.of(effects), List.of(), Set.of(), Set.of());
    }

    private static SpellEffect effect(int effectId, int p1, int p2, int p3, int duration) {
        return new SpellEffect(effectId, p1, p2, p3, duration, 0, "", AreaOfEffect.SINGLE_CELL);
    }

    private static Fighter player(long id, int cell, String name) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(id), new AccountId(1),
                new CharacterName(name), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, cell));
        return new Fighter(id, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), 1, cell,
                50, 50, 6, 3, 100 - (int) id, Resistances.NONE, FighterStats.NONE, Map.of(), false, false);
    }

    private Fight started() {
        Fighter caster = player(PLAYER, PLAYER_CELL, "Combattant");
        caster = new Fighter(caster.id(), caster.team(), caster.combatant(), caster.level(), caster.cellId(),
                caster.life(), caster.maxLife(), caster.actionPoints(), caster.movementPoints(), caster.initiative(),
                caster.resistances(), caster.stats(), spells, false, false);
        Fighter monster = new Fighter(MONSTER, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2,
                MONSTER_CELL, 100, 100, 4, 3, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
        Fight fight = new Fight(1, 1, GROUP, PLACES, List.of(caster, player(ALLY, ALLY_CELL, "Allie"), monster));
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
    void everyClientEffectLeftIsNowKnown() {
        for (int effectId : List.of(130, 201, 276, 279, 284, 285, 286, 287, 290, 333, 666, 671, 672, 750, 751, 770,
                771, 772, 773, 774, 775, 780, 783, 784, 786, 787)) {
            assertThat(EffectKind.of(effectId)).as("effect %d", effectId).isPresent();
        }
    }

    @Test
    void tamingLastsAsLongAsItsSpell() {
        spell(1, effect(751, 35, 0, 0, 2));
        Fight fight = started();
        assertThat(fight.taming(PLAYER)).isEmpty();

        cast(fight, 1, PLAYER_CELL);

        assertThat(fight.taming(PLAYER)).hasValue(35);
        assertThat(fight.taming(MONSTER)).isEmpty();
    }

    @Test
    void soulCaptureLastsAsLongAsItsSpell() {
        spell(1, effect(750, 20, 0, 0, 2));
        Fight fight = started();
        assertThat(fight.soulCapture(PLAYER)).isEmpty();

        cast(fight, 1, PLAYER_CELL);

        assertThat(fight.soulCapture(PLAYER)).hasValue(20);
        assertThat(fight.soulCapture(MONSTER)).isEmpty();
    }

    @Test
    void damageGrowsWithTheLifeTheCasterIsMissing() {
        spell(1, effect(276, 50, 0, 0, 0));
        Fight fight = started();
        fight.damage(PLAYER, 20);

        cast(fight, 1, MONSTER_CELL);

        assertThat(fighter(fight, MONSTER).life()).isEqualTo(90);
    }

    @Test
    void spontaneousCombustionHitsForAShareOfTheCasterLife() {
        spell(1, effect(671, 10, 0, 0, 0));
        Fight fight = started();

        cast(fight, 1, MONSTER_CELL);

        assertThat(fighter(fight, MONSTER).life()).isEqualTo(95);
    }

    @Test
    void anArmorReducesDamageDrawnFromTheLifeOfTheCaster() {
        for (int drawnFromLife : List.of(89, 671, 279, 672)) {
            spell(1, effect(105, 3, 0, 0, 2));
            spell(2, effect(drawnFromLife, 40, 0, 0, 0));
            Fight bare = started();
            bare.damage(PLAYER, 20);
            Fight armored = started();
            armored.damage(PLAYER, 20);
            cast(armored, 1, MONSTER_CELL);

            cast(bare, 2, MONSTER_CELL);
            List<SpellCasting.Event> events = cast(armored, 2, MONSTER_CELL).events();

            assertThat(events).as("effect " + drawnFromLife).contains(new SpellCasting.Event.DamageReduced(MONSTER, 3));
            assertThat(fighter(armored, MONSTER).life()).as("effect " + drawnFromLife)
                    .isEqualTo(fighter(bare, MONSTER).life() + 3);
        }
    }

    @Test
    void aLastingShareOfTheCasterLifeHitsAtEachTurnOfItsCarrier() {
        spell(1, effect(87, 10, 0, 0, 2));
        Fight fight = started();

        assertThat(cast(fight, 1, MONSTER_CELL).events()).singleElement()
                .isInstanceOf(SpellCasting.Event.BuffAdded.class);
        assertThat(fighter(fight, MONSTER).life()).as("nothing at once").isEqualTo(100);

        fight.beginNextTurn();
        assertThat(SpellCasting.startTurn(fight, GRID, MONSTER, new SplittableRandom(1)))
                .containsExactly(new SpellCasting.Event.LifeChanged(MONSTER, -5, Optional.of(Element.AIR)));
        fight.beginNextTurn();
        fight.damage(PLAYER, 30);
        fight.beginNextTurn();
        assertThat(SpellCasting.startTurn(fight, GRID, MONSTER, new SplittableRandom(1)))
                .as("a tenth of the life the caster has left")
                .containsExactly(new SpellCasting.Event.LifeChanged(MONSTER, -2, Optional.of(Element.AIR)));
        fight.beginNextTurn();
        fight.beginNextTurn();
        assertThat(SpellCasting.startTurn(fight, GRID, MONSTER, new SplittableRandom(1))).as("worn off").isEmpty();
    }

    @Test
    void punishmentPeaksAtHalfLife() {
        assertThat(SpellCasting.punishmentDamage(50, 100, 100)).isEqualTo(100);
        assertThat(SpellCasting.punishmentDamage(100, 100, 100)).isZero();
        assertThat(SpellCasting.punishmentDamage(25, 100, 100)).isEqualTo(25);

        spell(1, effect(672, 30, 0, 0, 0));
        Fight fight = started();
        fight.damage(PLAYER, 25);
        cast(fight, 1, MONSTER_CELL);

        assertThat(fighter(fight, MONSTER).life()).isEqualTo(85);
    }

    @Test
    void hittingTheBearerOfSylvanHealHealsTheAttacker() {
        spell(1, effect(786, 0, 0, 100, 2));
        spell(2, effect(100, 10, 0, 0, 0));
        Fight fight = started();
        fight.damage(PLAYER, 30);
        cast(fight, 1, MONSTER_CELL);

        cast(fight, 2, MONSTER_CELL);

        assertThat(fighter(fight, MONSTER).life()).isEqualTo(90);
        assertThat(fighter(fight, PLAYER).life()).isEqualTo(30);
    }

    @Test
    void lotofWordMakesTheBearerCastASpellOnItselfAtTheStartOfItsTurn() {
        spell(1, effect(787, 50, 1, 0, 1));
        Fight fight = started();
        fight.useCatalog(new CombatCatalog() {
            @Override
            public Optional<SpellLevel> spellLevel(int spellId, int grade) {
                return spellId == 50 ? Optional.of(level(50, effect(100, 10, 0, 0, 0))) : Optional.empty();
            }

            @Override
            public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
                return Optional.empty();
            }
        });
        cast(fight, 1, MONSTER_CELL);
        assertThat(fighter(fight, MONSTER).life()).isEqualTo(100);

        while (!fight.isTurnOf(MONSTER)) {
            fight.beginNextTurn();
        }
        List<SpellCasting.Event> events = SpellCasting.startTurn(fight, GRID, MONSTER, new SplittableRandom(1));

        assertThat(events).contains(new SpellCasting.Event.LifeChanged(MONSTER, -10, Optional.of(Element.NEUTRAL)));
        assertThat(fighter(fight, MONSTER).life()).isEqualTo(90);
    }

    @Test
    void spiritualLeashRevivesTheLastFallenAllyOnTheTargetCell() {
        spell(1, effect(780, 50, 0, 0, 0));
        Fight fight = started();
        fight.kill(ALLY);
        int cell = PLAYER_CELL - WIDTH;

        SpellCasting.Outcome.Cast done = cast(fight, 1, cell);

        Fighter revived = fighter(fight, ALLY);
        assertThat(revived.alive()).isTrue();
        assertThat(revived.cellId()).isEqualTo(cell);
        assertThat(revived.life()).isEqualTo(25);
        assertThat(done.events()).containsExactly(new SpellCasting.Event.Revived(PLAYER, revived, fight.order()));
        assertThat(fight.lastFallen(FightTeam.CHALLENGERS)).isEmpty();
    }

    @Test
    void aFighterWhoLeftTheFightCannotBeRevived() {
        spell(1, effect(780, 50, 0, 0, 0));
        Fight fight = started();
        fight.kill(ALLY);
        fight.forbidRevival(ALLY);

        assertThat(cast(fight, 1, PLAYER_CELL - WIDTH).events()).isEmpty();
        assertThat(fighter(fight, ALLY).dead()).isTrue();
    }

    @Test
    void raulebaqueSendsEveryoneBackToTheirStartCell() {
        spell(1, effect(784, 0, 0, 0, 0));
        Fight fight = started();
        fight.relocate(PLAYER, PLAYER_CELL - WIDTH);
        fight.relocate(MONSTER, PLAYER_CELL);

        cast(fight, 1, PLAYER_CELL - WIDTH);

        assertThat(fighter(fight, PLAYER).cellId()).isEqualTo(PLAYER_CELL);
        assertThat(fighter(fight, MONSTER).cellId()).isEqualTo(MONSTER_CELL);
        assertThat(fighter(fight, ALLY).cellId()).isEqualTo(ALLY_CELL);
    }

    @Test
    void fearPushesTheNeighbourUpToTheTargetCell() {
        spell(1, effect(783, 0, 0, 0, 0));
        Fight fight = started();
        fight.relocate(MONSTER, PLAYER_CELL + WIDTH);
        int target = PLAYER_CELL + 4 * WIDTH;

        cast(fight, 1, target);

        assertThat(fighter(fight, MONSTER).cellId()).isEqualTo(target);
    }

    @Test
    void scamStealsKamasFromItsTarget() {
        spell(1, effect(130, 40, 0, 0, 0));
        Fight fight = started();

        assertThat(cast(fight, 1, MONSTER_CELL).events())
                .containsExactly(new SpellCasting.Event.KamasStolen(PLAYER, MONSTER, 40));
    }

    @Test
    void effectsWithoutCombatMeaningDoNothing() {
        spell(1, effect(666, 0, 0, 0, 0), effect(333, 1, 2, 3, 0), effect(201, 1, 0, 0, 0));
        Fight fight = started();

        assertThat(cast(fight, 1, MONSTER_CELL).events()).isEmpty();
        assertThat(fighter(fight, MONSTER).life()).isEqualTo(100);
    }

    private static SpellEffect uncertain(int effectId, int value, int chance) {
        return new SpellEffect(effectId, value, 0, 0, 0, chance, "", AreaOfEffect.SINGLE_CELL);
    }

    @Test
    void onlyOneOfTheEffectsWithAChanceIsDrawn() {
        SpellEffect always = effect(97, 1, 0, 0, 0);
        SpellEffect often = uncertain(96, 10, 90);
        SpellEffect rarely = uncertain(98, 20, 10);
        SplittableRandom random = new SplittableRandom(3);
        int rare = 0;
        for (int i = 0; i < 1000; i++) {
            List<SpellEffect> drawn = SpellCasting.drawn(List.of(always, often, rarely), random);
            assertThat(drawn).hasSize(2).contains(always);
            rare += drawn.contains(rarely) ? 1 : 0;
        }
        assertThat(rare).isBetween(70, 130);
    }

    @Test
    void aLoneEffectWithAChanceMayNotStart() {
        SplittableRandom random = new SplittableRandom(3);
        int started = 0;
        for (int i = 0; i < 1000; i++) {
            started += SpellCasting.drawn(List.of(uncertain(96, 10, 25)), random).size();
        }
        assertThat(started).isBetween(200, 300);
    }

    @Test
    void aRootedFighterIsNeitherMovedNorTackled() {
        for (int effectId : List.of(5, 6, 8, 50)) {
            spell(1, effect(950, 0, 0, Fight.ROOTED_STATE, 3), effect(effectId, 2, 0, 0, 0));
            Fight fight = started();

            cast(fight, 1, MONSTER_CELL);

            assertThat(fighter(fight, MONSTER).cellId()).as("effect %d", effectId).isEqualTo(MONSTER_CELL);
            assertThat(fighter(fight, PLAYER).cellId()).as("effect %d", effectId).isEqualTo(PLAYER_CELL);
            assertThat(fight.carriedBy(PLAYER)).isEmpty();
        }
        spell(1, effect(950, 0, 0, Fight.ROOTED_STATE, 3));
        Fight fight = started();
        fight.relocate(MONSTER, GRID.cellAt(GRID.x(PLAYER_CELL) + 1, GRID.y(PLAYER_CELL)).orElseThrow());
        assertThat(fight.tacklers(PLAYER, GRID)).hasSize(1);
        cast(fight, 1, PLAYER_CELL);
        assertThat(fight.tacklers(PLAYER, GRID)).isEmpty();
        assertThat(fight.tacklers(MONSTER, GRID)).isEmpty();
    }
}
