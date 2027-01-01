package fr.emu129.application.service.fight;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.port.out.PresenceRegistry;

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
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.challenge.ChallengeType;
import fr.emu129.domain.fight.challenge.FightChallenges;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class ChallengeRefereeTest {

    private static final GameMap MAP = new GameMap(1, "v", "", 15, 17, MapCoordinates.UNKNOWN,
            "HhGaeaaaaa".repeat(479));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final long BOT = CharacterId.FIRST_BOT + 1;
    private static final long PLAYER = 7;

    private static Fighter player(long id, int cell) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(id), new AccountId(1),
                new CharacterName("Combattant"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, cell));
        return new Fighter(id, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), 1, cell,
                50, 50, 6, 3, 100, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
    }

    private static Fighter creature(long id, FightTeam team, int cell) {
        return new Fighter(id, team, new Combatant.Monster(LARVA, 1), 2, cell, 30, 30, 4, 2, 0, Resistances.NONE,
                FighterStats.NONE, Map.of(), true, false);
    }

    @Test
    void onlyBotsAndTheirSummonsRespectTheChallenges() {
        Fight fight = new Fight(1, 1, new MonsterGroup(-1, 1, Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(LARVA, 2))), new FightPlaces(List.of(1), List.of(2)),
                List.of(player(BOT, 200), player(PLAYER, 202), creature(-1, FightTeam.DEFENDERS, 260)));
        fight.start();
        fight.beginNextTurn();
        fight.addSummon(creature(-2, FightTeam.CHALLENGERS, 204), BOT, true);
        fight.addSummon(creature(-3, FightTeam.CHALLENGERS, 206), PLAYER, true);
        RunningFight running = new RunningFight(fight, MAP, new FightGrid(MapLayout.of(MAP)), PLAYER, Instant.EPOCH);
        PresenceRegistry presence = new InMemoryPresence();
        ChallengeReferee referee = new ChallengeReferee(
                new RunningFights(presence, new FightSpectators(presence, Map.of()), Map.of()), Optional.empty(),
                new SplittableRandom(1));
        assertThat(referee.disciplineOf(running, BOT).free()).as("no challenge yet").isTrue();

        running.challenges(FightChallenges.of(fight, List.of(ChallengeType.STATUE), new SplittableRandom(1)));

        assertThat(referee.disciplineOf(running, BOT).free()).isFalse();
        assertThat(referee.disciplineOf(running, -2).free()).isFalse();
        for (long other : List.of(PLAYER, -1L, -3L)) {
            assertThat(referee.disciplineOf(running, other).free()).as("fighter %d", other).isTrue();
        }
    }
}
