package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.HonourGrades;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.Title;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.protocol.outgoing.FightFlagResponse;
import fr.emu129.protocol.outgoing.FightResponse;

/** Le tableau de fin de combat (expérience ou honneur), les épées et les titres, tels que le client les lit. */
class FightEndMappingTest {

    private static final PlayerCharacter CRA = new PlayerCharacter(new CharacterId(9), new AccountId(1),
            new CharacterName("Archer"), Breed.CRA, Gender.MALE, new Level(1), new Progress(0, 0, 0),
            Colors.DEFAULT, Kamas.ZERO, new MapPosition(7411, 311));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1", List.of(2));
    private static final Fighter PLAYER = new Fighter(9, FightTeam.CHALLENGERS,
            new Combatant.Player(CRA, Accessories.NONE), 7, 228, 50, 55, 6, 3, 10, Resistances.NONE,
            FighterStats.NONE, Map.of(), false, false);
    private static final Fighter MONSTER = new Fighter(-1, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2,
            354, 0, 12, 4, 2, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, true);
    private static final FightRewards.Reward REWARD = new FightRewards.Reward(120, 30, 12, 45, Map.of(289, 2));

    private static FightNotification.FightResult result(Fighter fighter, boolean winner,
                                                       Optional<FightNotification.HonourResult> honour) {
        return new FightNotification.FightResult(fighter, winner, 1000, 1500, 2000, true, REWARD, honour);
    }

    private static FightNotification.FightEnded ended(FightType type, FightNotification.FightResult... results) {
        return new FightNotification.FightEnded(60_000, 25, 8, 9, type, List.of(results),
                Optional.of(result(MONSTER, false, Optional.empty())), true);
    }

    @Test
    void anOrdinaryFightEndsWithExperienceAndLoot() {
        FightResponse.FightEnded.FightResultLine winner = new FightResponse.FightEnded.FightResultLine(true, 9,
                "Archer", 7, false, 1000, 1500, 2000, 120, 12, 30, "289~2", 45, CRA.skin(), true);
        FightResponse.FightEnded.FightResultLine loser = new FightResponse.FightEnded.FightResultLine(false, -1,
                "31", 2, true, 1000, 1500, 2000, 120, 12, 30, "289~2", 45, 1563, true);

        assertThat(InGameMapper.toResultLine(result(PLAYER, true, Optional.empty()))).isEqualTo(winner);
        assertThat(InGameMapper.toFightEnd(ended(FightType.PVM, result(PLAYER, true, Optional.empty()),
                result(MONSTER, false, Optional.empty()))))
                .isEqualTo(new FightResponse.FightEnded(60_000, 25, 8, 9, List.of(winner, loser),
                        Optional.of(loser)));
        assertThat(InGameMapper.toFightEnd(ended(FightType.CHALLENGE)))
                .isInstanceOf(FightResponse.FightEnded.class);
    }

    @Test
    void anAggressionEndsWithHonour() {
        Allegiance graded = Allegiance.joining(Alignment.BONTA).gainingHonour(1000).gainingDisgrace(1);
        int grade = graded.grade();
        assertThat(grade).isGreaterThan(1);
        FightNotification.FightResult honoured = result(PLAYER, true,
                Optional.of(new FightNotification.HonourResult(graded, 150, 1)));

        FightResponse end = InGameMapper.toFightEnd(ended(FightType.AGGRESSION, honoured,
                result(MONSTER, false, Optional.empty())));

        assertThat(end).isEqualTo(new FightResponse.AggressionEnded(60_000, 8, 9, List.of(
                new FightResponse.AggressionEnded.Line(true, 9, "Archer", 7, false, HonourGrades.floorOf(grade),
                        graded.honour(), HonourGrades.ceilingOf(grade), 150, grade, graded.disgrace(), 1, "289~2", 45,
                        1000, 1500, 2000, 120, CRA.skin(), true, Alignment.BONTA.id()),
                new FightResponse.AggressionEnded.Line(false, -1, "31", 2, true, 0, 0, 0, 0, 0, 0, 0, "289~2", 45,
                        1000, 1500, 2000, 120, 1563, true, Alignment.NEUTRAL.id()))));
        assertThat(InGameMapper.toFightEnd(ended(FightType.PRISM, honoured)))
                .isInstanceOf(FightResponse.AggressionEnded.class);
    }

    @Test
    void theSwordsTellWhoFights() {
        assertThat(InGameMapper.toSide(new FightFlagNotification.FightFlag(9, 228, false, Optional.empty(),
                List.of(PLAYER)))).isEqualTo(FightFlagResponse.FightFlagShown.Side.PLAYERS);
        assertThat(InGameMapper.toSide(new FightFlagNotification.FightFlag(-1, 354, true, Optional.empty(),
                List.of(MONSTER)))).isEqualTo(FightFlagResponse.FightFlagShown.Side.MONSTERS);
        assertThat(InGameMapper.toTeamMember(PLAYER))
                .isEqualTo(new FightFlagResponse.FightTeamChanged.Member(9, "Archer", 7));
        assertThat(InGameMapper.toTeamMember(MONSTER))
                .isEqualTo(new FightFlagResponse.FightTeamChanged.Member(-1, "31", 2));
    }

    @Test
    void aTitleCarriesItsParameterOnlyWhenItHasOne() {
        assertThat(InGameMapper.toTitle(new Title(12, ""))).isEqualTo("12");
        assertThat(InGameMapper.toTitle(new Title(12, "Tofu"))).isEqualTo("12*Tofu");
    }
}
