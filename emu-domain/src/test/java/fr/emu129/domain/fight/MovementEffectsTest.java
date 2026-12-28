package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

class MovementEffectsTest {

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

    private final Map<Integer, SpellLevel> spells = new HashMap<>();

    private void spell(int spellId, int effectId, int value) {
        spells.put(spellId, new SpellLevel(spellId, 1, 1, 1, new SpellLevel.CastRange(0, 8, false, false, false,
                false), 0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(effectId, value, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(),
                Set.of(), Set.of()));
    }

    private Fight started(int... monsterCells) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(7), new AccountId(1),
                new CharacterName("Combattant"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, PLAYER_CELL));
        List<Fighter> fighters = new ArrayList<>();
        fighters.add(new Fighter(PLAYER, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), 50,
                PLAYER_CELL, 50, 50, 6, 3, 100, Resistances.NONE, FighterStats.NONE, spells, false, false));
        for (int i = 0; i < monsterCells.length; i++) {
            fighters.add(new Fighter(-1 - i, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2,
                    monsterCells[i], 100, 100, 4, 3, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, false));
        }
        Fight fight = new Fight(1, 1, GROUP, PLACES, fighters);
        fight.start();
        fight.beginNextTurn();
        return fight;
    }

    private static SpellCasting.Outcome.Cast cast(Fight fight, int spellId, int cell) {
        return (SpellCasting.Outcome.Cast) SpellCasting.cast(fight, GRID, PLAYER, spellId, cell,
                new SplittableRandom(1));
    }

    private static int cellOf(Fight fight, long id) {
        return fight.fighter(id).orElseThrow().cellId();
    }

    @Test
    void aPushMovesTheTargetAwayFromTheCaster() {
        spell(1, 5, 2);
        Fight fight = started(PLAYER_CELL + WIDTH);

        assertThat(cast(fight, 1, PLAYER_CELL + WIDTH).events())
                .containsExactly(new SpellCasting.Event.Slid(-1, PLAYER_CELL + 3 * WIDTH));
        assertThat(cellOf(fight, -1)).isEqualTo(PLAYER_CELL + 3 * WIDTH);
    }

    @Test
    void aPushStoppedByAnotherFighterHurtsForEachCellLeft() {
        spell(1, 5, 3);
        Fight fight = started(PLAYER_CELL + WIDTH, PLAYER_CELL + 3 * WIDTH);

        List<SpellCasting.Event> events = cast(fight, 1, PLAYER_CELL + WIDTH).events();

        assertThat(events.getFirst()).isEqualTo(new SpellCasting.Event.Slid(-1, PLAYER_CELL + 2 * WIDTH));
        // 2 cases restantes, de 8 + (1 à 8) × 50 / 50 chacune.
        assertThat(((SpellCasting.Event.LifeChanged) events.get(1)).delta()).isBetween(-32, -18);
    }

    @Test
    void aPullBringsTheTargetUpToTheCaster() {
        spell(1, 6, 5);
        Fight fight = started(PLAYER_CELL + 4 * WIDTH);

        cast(fight, 1, PLAYER_CELL + 4 * WIDTH);

        assertThat(cellOf(fight, -1)).isEqualTo(PLAYER_CELL + WIDTH);
    }

    @Test
    void aChargeBringsTheCasterUpToItsTarget() {
        spell(1, 2127, 5);
        Fight fight = started(PLAYER_CELL + 4 * WIDTH);

        assertThat(cast(fight, 1, PLAYER_CELL + 4 * WIDTH).events())
                .containsExactly(new SpellCasting.Event.Slid(PLAYER, PLAYER_CELL + 3 * WIDTH));
    }

    @Test
    void aChargeStopsAfterItsNumberOfCells() {
        spell(1, 2127, 2);
        Fight fight = started(PLAYER_CELL + 5 * WIDTH);

        cast(fight, 1, PLAYER_CELL + 5 * WIDTH);

        assertThat(cellOf(fight, PLAYER)).isEqualTo(PLAYER_CELL + 2 * WIDTH);
    }

    @Test
    void theCasterTeleportsToAFreeCellOrSwapsPlacesWithItsTarget() {
        spell(1, 4, 0);
        spell(2, 8, 0);
        Fight fight = started(PLAYER_CELL + 4 * WIDTH);

        assertThat(cast(fight, 1, PLAYER_CELL + 2 * WIDTH).events())
                .containsExactly(new SpellCasting.Event.Teleported(PLAYER, PLAYER_CELL + 2 * WIDTH));
        cast(fight, 2, PLAYER_CELL + 4 * WIDTH);

        assertThat(cellOf(fight, PLAYER)).isEqualTo(PLAYER_CELL + 4 * WIDTH);
        assertThat(cellOf(fight, -1)).isEqualTo(PLAYER_CELL + 2 * WIDTH);
    }
}
