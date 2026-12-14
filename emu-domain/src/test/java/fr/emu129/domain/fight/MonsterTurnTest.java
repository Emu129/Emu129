package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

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

class MonsterTurnTest {

    private static final int WIDTH = 15;
    private static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final SpellLevel BITE = new SpellLevel(777, 1, 0, 3,
            new SpellLevel.CastRange(1, 1, false, false, true, false), 0, 0, false, SpellLevel.CastLimits.NONE,
            List.of(new SpellEffect(100, 5, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
            Set.of());
    private static final SpellLevel CARE = new SpellLevel(778, 1, 0, 2,
            new SpellLevel.CastRange(0, 5, false, false, false, false), 0, 0, false, SpellLevel.CastLimits.NONE,
            List.of(new SpellEffect(108, 10, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
            Set.of());

    private static Fighter fighter(long id, FightTeam team, int cell, int life, int maxLife, int movementPoints,
                                   Map<Integer, SpellLevel> spells) {
        return new Fighter(id, team, new Combatant.Monster(LARVA, 1), 2, cell, life, maxLife, 6, movementPoints,
                id == -1 ? 100 : 0, Resistances.NONE, FighterStats.NONE, spells, true, false);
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
        PlayerCharacter character = new PlayerCharacter(new CharacterId(7), new AccountId(1),
                new CharacterName("Combattant"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, cell));
        return new Fighter(7, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), 1, cell, 50,
                50, 6, 3, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
    }

    @Test
    void aMonsterWalksToThePlayerThenHitsUntilItHasNoActionPointsLeft() {
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, 200 + 3 * WIDTH, 10, 10, 3, Map.of(777, BITE)),
                target(200));

        List<MonsterTurn.Action> actions = MonsterTurn.play(fight, GRID, -1, new SplittableRandom(1));

        assertThat(actions).hasSize(3);
        assertThat(actions.getFirst()).isInstanceOf(MonsterTurn.Action.Move.class);
        assertThat(((MonsterTurn.Action.Move) actions.getFirst()).cost()).isEqualTo(2);
        assertThat(actions.subList(1, 3)).allMatch(MonsterTurn.Action.Cast.class::isInstance);
        assertThat(fight.fighter(7).orElseThrow().life()).isEqualTo(40);
        assertThat(fight.remainingActionPoints()).isZero();
    }

    @Test
    void aMonsterHealsAHurtAllyFirst() {
        Fight fight = fight(fighter(-1, FightTeam.DEFENDERS, 200, 10, 10, 3, Map.of(778, CARE)),
                fighter(-2, FightTeam.DEFENDERS, 200 + 2 * WIDTH, 3, 20, 3, Map.of()), target(100));

        List<MonsterTurn.Action> actions = MonsterTurn.play(fight, GRID, -1, new SplittableRandom(1));

        assertThat(actions.getFirst()).isInstanceOf(MonsterTurn.Action.Cast.class);
        assertThat(fight.fighter(-2).orElseThrow().life()).isEqualTo(13);
    }
}
