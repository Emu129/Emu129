package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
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
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.Mark;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.FightFlagResponse;
import fr.emu129.protocol.outgoing.FightResponse;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.ServerMessage;

/** Le déroulé d'un combat vu du client : épées, tours, invocations, pièges, et le départ vers une autre carte. */
class FightFlowTranslationTest {

    private static final PlayerCharacter CRA = new PlayerCharacter(new CharacterId(9), new AccountId(1),
            new CharacterName("Archer"), Breed.CRA, Gender.MALE, new Level(1), new Progress(0, 0, 0),
            Colors.DEFAULT, Kamas.ZERO, new MapPosition(7411, 311));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1", List.of(2));
    private static final Fighter PLAYER = new Fighter(9, FightTeam.CHALLENGERS,
            new Combatant.Player(CRA, Accessories.NONE), 7, 228, 50, 55, 6, 3, 10, Resistances.NONE,
            FighterStats.NONE, Map.of(), false, false);
    private static final Fighter MONSTER = new Fighter(-1, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2,
            354, 12, 12, 4, 2, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);

    private final RecordingSink sink = new RecordingSink();
    private final SessionPlayerConnection connection = new SessionPlayerConnection(sink, () -> { }, Clock.systemUTC());

    private static List<String> encoded(ServerMessage... messages) {
        return List.of(messages).stream().map(ServerMessage::encode).toList();
    }

    private List<String> after(GameNotification notification) {
        int before = sink.sent().size();
        connection.notify(notification);
        return List.copyOf(sink.sent().subList(before, sink.sent().size()));
    }

    @Test
    void aTurnStartsThenEndsWithTheStateOfEveryFighter() {
        assertThat(after(new FightNotification.TurnStarted(9, 30_000, 2)))
                .isEqualTo(encoded(new FightResponse.TurnStarted(9, 30_000, 2)));
        assertThat(after(new FightNotification.TurnEnded(9, List.of(PLAYER, MONSTER)))).isEqualTo(encoded(
                new FightResponse.TurnEnded(9), InGameMapper.toFightersState(List.of(PLAYER, MONSTER)),
                new FightResponse.TurnReady(9)));
    }

    @Test
    void theSwordsShowEachTeamWithItsMembers() {
        FightFlagNotification.FightFlag challengers = new FightFlagNotification.FightFlag(9, 228, false,
                Optional.of(Alignment.BONTA), List.of(PLAYER));
        FightFlagNotification.FightFlag monsters = new FightFlagNotification.FightFlag(-1, 354, true, Optional.empty(),
                List.of(MONSTER));

        assertThat(after(new FightFlagNotification.FightFlagShown(5, FightType.PVM, List.of(challengers, monsters))))
                .isEqualTo(encoded(
                        new FightFlagResponse.FightFlagShown(5, FightType.PVM.code(), List.of(
                                new FightFlagResponse.FightFlagShown.Flag(9, 228, FightFlagResponse.FightFlagShown.Side.PLAYERS,
                                        OptionalInt.of(Alignment.BONTA.id())),
                                new FightFlagResponse.FightFlagShown.Flag(-1, 354,
                                        FightFlagResponse.FightFlagShown.Side.MONSTERS, OptionalInt.empty()))),
                        new FightFlagResponse.FightTeamChanged(9,
                                List.of(new FightFlagResponse.FightTeamChanged.Member(9, "Archer", 7)), List.of()),
                        new FightFlagResponse.FightTeamChanged(-1,
                                List.of(new FightFlagResponse.FightTeamChanged.Member(-1, "31", 2)), List.of())));
        assertThat(after(new FightFlagNotification.FightTeamChanged(9, List.of(MONSTER), List.of(4L))))
                .isEqualTo(encoded(new FightFlagResponse.FightTeamChanged(9,
                        List.of(new FightFlagResponse.FightTeamChanged.Member(-1, "31", 2)), List.of(4L))));
    }

    @Test
    void aSummonOrARevivedFighterComesWithTheNewTurnOrder() {
        assertThat(after(new FightNotification.LastingEffectsTriggered(9,
                List.of(new SpellCasting.Event.Summoned(9, MONSTER, List.of(9L, -1L)))))).isEqualTo(encoded(
                new FightResponse.FighterSummoned(9, InGameMapper.toFighter(MONSTER)),
                new FightResponse.TurnOrder(List.of(9L, -1L))));
        assertThat(after(new FightNotification.LastingEffectsTriggered(4,
                List.of(new SpellCasting.Event.Revived(9, MONSTER, List.of(-1L, 9L)))))).isEqualTo(encoded(
                new FightResponse.FighterSummoned(9, InGameMapper.toFighter(MONSTER)),
                new FightResponse.TurnOrder(List.of(-1L, 9L))));
    }

    @Test
    void aTrapThatGoesOffShowsItsSpellAndItsEffectsFromItsOwner() {
        SpellLevel spell = new SpellLevel(900, 3, 0, 0, new SpellLevel.CastRange(0, 0, false, false, false, false), 0,
                0, false, SpellLevel.CastLimits.NONE, List.of(), List.of(), Set.of(), Set.of());
        Mark trap = new Mark(9, FightTeam.CHALLENGERS, 300, Set.of(300), 0, 7, spell, true, 1);

        assertThat(after(new FightNotification.TrapTriggered(new SpellCasting.TrapTriggered(-1, trap,
                List.of(new SpellCasting.Event.Died(-1)))))).isEqualTo(encoded(
                new FightResponse.TrapTriggered(-1, 900, 300, 3, 9), new FightResponse.FighterDied(9, -1)));
    }

    @Test
    void aPlayerTakenAwayLoadsTheOtherMap() {
        GameMap map = new GameMap(7412, "0711291819", "6b6579", 15, 17, MapCoordinates.UNKNOWN, "");

        assertThat(after(new MapNotification.TeleportedAway(new CharacterId(9), map))).isEqualTo(encoded(
                new MapResponse.MapChangeStarted(9), new MapResponse.MapData(7412, "0711291819", "6b6579"),
                new FightFlagResponse.FightCount(0)));
    }

    @Test
    void freedHandsNameTheWeaponOrTheShield() {
        assertThat(after(new ItemNotification.HandsFreed(ItemSuperType.SHIELD)))
                .isEqualTo(encoded(new ChatResponse.InfoMessage(ItemNotificationTranslator.SHIELD_RELEASED, "")));
        assertThat(after(new ItemNotification.HandsFreed(ItemSuperType.WEAPON)))
                .isEqualTo(encoded(new ChatResponse.InfoMessage(ItemNotificationTranslator.WEAPON_RELEASED, "")));
        assertThat(ItemNotificationTranslator.SHIELD_RELEASED).isNotEqualTo(ItemNotificationTranslator.WEAPON_RELEASED);
    }
}
