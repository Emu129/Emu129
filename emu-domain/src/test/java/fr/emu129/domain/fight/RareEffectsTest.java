package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.ai.MonsterAi;
import fr.emu129.domain.ai.core.AiStep;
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

class RareEffectsTest {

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
    private final Map<Integer, SpellLevel> monsterSpells = new HashMap<>();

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
                MONSTER_CELL, 100, 100, 4, 3, 0, monsterResistances, FighterStats.NONE, monsterSpells, true, false);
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

    private static SpellEffect effect(int effectId, int p1, int p2, int p3, int duration) {
        return new SpellEffect(effectId, p1, p2, p3, duration, 0, "", AreaOfEffect.SINGLE_CELL);
    }

    @Test
    void monstersDoNotAimAtAnInvisiblePlayer() {
        spell(1, effect(150, 0, 0, 0, 2));
        monsterSpells.put(9, new SpellLevel(9, 1, 0, 2, new SpellLevel.CastRange(1, 8, false, false, false,
                false), 0, 0, false, SpellLevel.CastLimits.NONE, List.of(effect(97, 10, 0)), List.of(), Set.of(),
                Set.of()));
        Fight fight = started(Resistances.NONE);
        cast(fight, 1, PLAYER_CELL);
        assertThat(fight.isInvisible(PLAYER)).isTrue();

        fight.beginNextTurn();
        assertThat(new MonsterAi().play(fight, GRID, MONSTER, new SplittableRandom(1)))
                .noneMatch(AiStep.Cast.class::isInstance);
        assertThat(fight.reveal(PLAYER)).isTrue();
        assertThat(fight.isInvisible(PLAYER)).isFalse();
    }

    @Test
    void aCarriedFighterFollowsItsCarrierUntilThrown() {
        spell(1, effect(50, 0, 0, 0, 0));
        spell(2, effect(51, 0, 0, 0, 0));
        Fight fight = started(Resistances.NONE);
        fight.relocate(MONSTER, PLAYER_CELL + WIDTH);

        assertThat(cast(fight, 1, PLAYER_CELL + WIDTH).events())
                .containsExactly(new SpellCasting.Event.Carried(PLAYER, MONSTER));
        assertThat(fighter(fight, MONSTER).cellId()).isEqualTo(PLAYER_CELL);
        assertThat(fight.fighterAt(PLAYER_CELL).orElseThrow().id()).isEqualTo(PLAYER);
        assertThat(fight.states(PLAYER)).contains(Fight.CARRYING_STATE);

        fight.relocate(PLAYER, PLAYER_CELL - WIDTH);
        assertThat(fighter(fight, MONSTER).cellId()).isEqualTo(PLAYER_CELL - WIDTH);

        assertThat(cast(fight, 2, PLAYER_CELL + 2 * WIDTH).events())
                .containsExactly(new SpellCasting.Event.Thrown(PLAYER, MONSTER, PLAYER_CELL + 2 * WIDTH));
        assertThat(fighter(fight, MONSTER).cellId()).isEqualTo(PLAYER_CELL + 2 * WIDTH);
        assertThat(fight.states(PLAYER)).doesNotContain(Fight.CARRYING_STATE);
        assertThat(fight.states(MONSTER)).doesNotContain(Fight.CARRIED_STATE);
    }

    @Test
    void aDoubleIsASpellLessCopyOfTheCasterThatPlaysAfterHim() {
        spell(1, effect(180, 0, 0, 0, 0));
        Fight fight = started(Resistances.NONE);

        cast(fight, 1, PLAYER_CELL + WIDTH);

        Fighter copy = fight.fighterAt(PLAYER_CELL + WIDTH).orElseThrow();
        assertThat(fight.isSummon(copy.id())).isTrue();
        assertThat(copy.combatant()).isEqualTo(fighter(fight, PLAYER).combatant());
        assertThat(copy.spells()).isEmpty();
        assertThat(fight.order()).containsExactly(PLAYER, copy.id(), MONSTER);
    }

    @Test
    void aReflectedSpellHitsItsCaster() {
        spell(1, effect(106, 0, 6, 100, 2));
        spell(2, effect(97, 10, 0, 0, 0));
        Fight fight = started(Resistances.NONE);
        SpellCasting.cast(fight, GRID, PLAYER, 1, MONSTER_CELL, new SplittableRandom(1));

        cast(fight, 2, MONSTER_CELL);

        assertThat(fighter(fight, MONSTER).life()).isEqualTo(100);
        assertThat(fighter(fight, PLAYER).life()).isEqualTo(40);
    }

    @Test
    void aMultiplierDoublesTheDamageAndErosionEatsTheMaximumLife() {
        spell(1, effect(114, 2, 0, 0, 1));
        spell(2, effect(776, 50, 0, 0, 2));
        spell(3, effect(97, 10, 0, 0, 0));
        Fight fight = started(Resistances.NONE);
        cast(fight, 1, PLAYER_CELL);
        cast(fight, 2, MONSTER_CELL);

        cast(fight, 3, MONSTER_CELL);

        assertThat(fighter(fight, MONSTER).life()).isEqualTo(80);
        assertThat(fighter(fight, MONSTER).maxLife()).isEqualTo(90);
    }

    @Test
    void aDodgerStepsBackInsteadOfTakingAHitAtCloseRange() {
        spell(1, effect(9, 100, 1, 0, 2));
        spell(2, effect(97, 10, 0, 0, 0));
        Fight fight = started(Resistances.NONE);
        fight.relocate(MONSTER, PLAYER_CELL + WIDTH);
        cast(fight, 1, PLAYER_CELL + WIDTH);

        cast(fight, 2, PLAYER_CELL + WIDTH);

        assertThat(fighter(fight, MONSTER).life()).isEqualTo(100);
        assertThat(fighter(fight, MONSTER).cellId()).isEqualTo(PLAYER_CELL + 2 * WIDTH);
    }
}
