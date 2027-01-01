package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
import fr.emu129.domain.mount.MountLook;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;

class FightTest {

    private static final String WALKABLE = "HhGaeaaaaa";
    private static final String BLOCKED = "Hhaaeaaaaa";
    private static final MapLayout LAYOUT = MapLayout.of(
            new GameMap(1, "v", "", 15, 17, MapCoordinates.UNKNOWN, WALKABLE.repeat(479)));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final MonsterGroup GROUP = new MonsterGroup(-1, 260, Orientation.SOUTH_EAST,
            List.of(new MonsterGroup.Member(LARVA, 2), new MonsterGroup.Member(LARVA, 2)));
    private static final FightPlaces PLACES = new FightPlaces(List.of(200, 230), List.of(10, 11, 12));

    private static Fighter player(long id, int cell, int initiative) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(id), new AccountId(1),
                new CharacterName("Iop"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, cell));
        return new Fighter(id, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), 1, cell,
                55, 55, 6, 3, initiative, Resistances.NONE, FighterStats.NONE, Map.of(), false, false);
    }

    private static Fighter monster(long id, int cell, int initiative) {
        return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2, cell, 10, 10, 4, 2,
                initiative, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
    }

    private static Fight fight(int playerInitiative, int monsterInitiative) {
        return new Fight(1, 1, GROUP, PLACES, List.of(player(7, 200, playerInitiative),
                monster(-1, 10, monsterInitiative), monster(-2, 11, monsterInitiative - 1)));
    }

    @Test
    void aRiderStaysRidingForTheWholeFightEvenWhenDispelled() {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(8), new AccountId(1),
                new CharacterName("Cavalier"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, 230));
        Fighter rider = new Fighter(8, FightTeam.CHALLENGERS,
                new Combatant.Player(character, Accessories.NONE, Optional.of(new MountLook(3, false))), 1, 230, 55, 55, 6, 3, 1,
                Resistances.NONE, FighterStats.NONE, Map.of(), false, false);
        Fight fight = new Fight(1, 1, GROUP, PLACES, List.of(player(7, 200, 10), rider,
                monster(-1, 10, 5), monster(-2, 11, 4)));

        fight.start();

        assertThat(fight.states(8)).containsExactly(Fight.RIDING_STATE);
        assertThat(fight.states(7)).isEmpty();
        assertThat(fight.removeBuffs(8)).isEmpty();
        assertThat(fight.isRiding(8)).isTrue();
    }

    @Test
    void placementStaysInTheTeamCellsAndNeverOnSomeoneElse() {
        Fight fight = fight(10, 5);

        assertThat(fight.changePlace(7, 10)).isFalse();
        assertThat(fight.changePlace(7, 999)).isFalse();
        assertThat(fight.changePlace(7, 230)).isTrue();
        assertThat(fight.fighter(7).orElseThrow().cellId()).isEqualTo(230);

        fight.setReady(7, true);
        assertThat(fight.everyPlayerReady()).isTrue();
        assertThat(fight.changePlace(7, 200)).as("ready players stay put").isFalse();
    }

    @Test
    void turnsAlternateTeamsByInitiativeAndSkipTheFallen() {
        Fight fight = fight(1, 5);
        fight.start();

        assertThat(fight.order()).containsExactly(-1L, 7L, -2L);
        assertThat(fight.beginNextTurn().map(Fighter::id)).contains(-1L);
        assertThat(fight.beginNextTurn().map(Fighter::id)).contains(7L);
        assertThat(fight.remainingMovementPoints()).isEqualTo(3);

        fight.defeat(FightTeam.DEFENDERS);
        assertThat(fight.beginNextTurn().map(Fighter::id)).as("only the player is still standing").contains(7L);
    }

    @Test
    void theRoundGoesUpEachTimeTheOrderStartsOver() {
        Fight fight = fight(1, 5);
        fight.start();

        List<Integer> rounds = new ArrayList<>();
        for (int turn = 0; turn < 4; turn++) {
            fight.beginNextTurn();
            rounds.add(fight.round());
        }

        assertThat(rounds).containsExactly(1, 1, 1, 2);
    }

    @Test
    void movingCostsOneMovementPointPerCell() {
        Fight fight = fight(10, 5);
        fight.start();
        fight.beginNextTurn();

        MovementPath twoCells = MovementPath.validate(LAYOUT, 200, List.of(new PathStep(Orientation.EAST, 202)))
                .orElseThrow();
        assertThat(fight.move(7, twoCells, LAYOUT)).hasValue(2);
        assertThat(fight.moving()).isTrue();
        assertThat(fight.finishMove(7)).hasValue(2);
        assertThat(fight.fighter(7).orElseThrow().cellId()).isEqualTo(202);

        MovementPath tooFar = MovementPath.validate(LAYOUT, 202, List.of(new PathStep(Orientation.EAST, 204)))
                .orElseThrow();
        assertThat(fight.move(7, tooFar, LAYOUT)).isEmpty();
        assertThat(fight.move(-1, tooFar, LAYOUT)).as("not its turn").isEmpty();
    }

    @Test
    void aFighterBlocksThePath() {
        Fight fight = new Fight(1, 1, GROUP, PLACES, List.of(player(7, 200, 10), monster(-1, 201, 0)));
        fight.start();
        fight.beginNextTurn();
        MovementPath path = MovementPath.validate(LAYOUT, 200, List.of(new PathStep(Orientation.EAST, 202)))
                .orElseThrow();

        assertThat(fight.move(7, path, LAYOUT)).isEmpty();
    }

    @Test
    void theFightIsWonWhenTheOtherTeamHasFallen() {
        Fight fight = fight(10, 5);
        fight.start();
        assertThat(fight.winner()).isEmpty();

        fight.defeat(FightTeam.DEFENDERS);

        assertThat(fight.winner()).contains(FightTeam.CHALLENGERS);
        assertThat(fight.fighters()).filteredOn(fighter -> !fighter.isPlayer())
                .allMatch(Fighter::dead).allMatch(fighter -> fighter.life() == 0);
    }

    @Test
    void whenBothTeamsFallTheFirstOneDownHasLost() {
        Fight won = fight(10, 5);
        won.start();
        won.kill(-1);
        won.kill(-2);
        won.kill(7);
        assertThat(won.winner()).contains(FightTeam.CHALLENGERS);

        Fight lost = fight(10, 5);
        lost.start();
        lost.kill(-1);
        lost.kill(7);
        lost.kill(-2);
        assertThat(lost.winner()).contains(FightTeam.DEFENDERS);
    }

    @Test
    void aTeamRaisedAgainIsNoLongerTheFirstOneDown() {
        Fight fight = fight(10, 5);
        fight.start();
        fight.kill(7);
        assertThat(fight.revive(7, 200, 10)).isTrue();
        fight.kill(-1);
        fight.kill(-2);
        fight.kill(7);

        assertThat(fight.winner()).contains(FightTeam.CHALLENGERS);

        assertThat(fight.revive(7, 200, 10)).isTrue();
        fight.kill(7);
        assertThat(fight.winner()).as("the monsters were already down").contains(FightTeam.CHALLENGERS);
    }

    @Test
    void placesAreGeneratedAroundBothSidesOnWalkableCells() {
        StringBuilder cells = new StringBuilder();
        for (int cell = 0; cell < 479; cell++) {
            cells.append(cell == 101 ? BLOCKED : WALKABLE);
        }
        MapLayout layout = MapLayout.of(new GameMap(1, "v", "", 15, 17, MapCoordinates.UNKNOWN, cells.toString()));

        FightPlaces places = FightPlacement.around(layout, 100, 102, 8);

        assertThat(places.challengers()).hasSize(8).contains(100).doesNotContain(101, 102);
        assertThat(places.defenders()).hasSize(8).contains(102).doesNotContain(101);
        assertThat(places.fits(1, 8)).isTrue();
        assertThatThrownBy(() -> new FightPlaces(List.of(1), List.of(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aFightNeedsAPlayerAndAMonster() {
        assertThatThrownBy(() -> new Fight(1, 1, GROUP, PLACES, List.of(monster(-1, 10, 0))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(FightTeam.CHALLENGERS.opponent()).isEqualTo(FightTeam.DEFENDERS);
    }
}
