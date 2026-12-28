package fr.emu129.application.service.social;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.game.SpeakCommand;
import fr.emu129.application.port.in.game.SpeakResult;
import fr.emu129.application.port.in.social.PartyUseCase.Invitation;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.PartyNotification;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.ChatAudience;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.SpeakService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.party.Party;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.Orientation;

class PartyServiceTest {

    private static final int MAP = 7411;
    private static final int NEXT_MAP = 7412;
    private static final MapCoordinates PLACE = new MapCoordinates(-3, 5, 1);
    private static final MapCoordinates NEXT_PLACE = new MapCoordinates(-2, 5, 1);

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, new TestClock()));
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(MAP, 311));
    private final PartyService parties = new PartyService(presence, inventories, maps);
    private final List<PlayerCharacter> players = new ArrayList<>();
    private final List<RecordingConnection> connections = new ArrayList<>();

    PartyServiceTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, PLACE, "HhGaeaaaaa".repeat(479)),
                new GameMap(NEXT_MAP, "v", "", 15, 17, NEXT_PLACE, "HhGaeaaaaa".repeat(479))));
        for (int i = 0; i < Party.MAX_MEMBERS + 1; i++) {
            PlayerCharacter player = characters.add(new CharacterDraft(new AccountId(i + 1),
                    new CharacterName("Joueur" + (char) ('a' + i)), Breed.IOP, Gender.MALE, new Level(1),
                    new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(MAP, 200 + i)));
            RecordingConnection connection = new RecordingConnection();
            enterGame.enterGame(player, connection);
            connection.received().clear();
            players.add(player);
            connections.add(connection);
        }
    }

    private CharacterId id(int index) {
        return players.get(index).id();
    }

    private String name(int index) {
        return players.get(index).name().value();
    }

    private <T extends GameNotification> List<T> received(int index, Class<T> type) {
        return connections.get(index).received().stream().filter(type::isInstance).map(type::cast).toList();
    }

    private void join(int leader, int newcomer) {
        assertThat(parties.invite(id(leader), name(newcomer))).isEqualTo(Invitation.SENT);
        parties.accept(id(newcomer));
    }

    @Test
    void anAcceptedInvitationFormsAPartyLedByTheOneWhoInvited() {
        assertThat(parties.invite(id(0), name(1))).isEqualTo(Invitation.SENT);
        assertThat(received(1, PartyNotification.PartyInvited.class))
                .containsExactly(new PartyNotification.PartyInvited(name(0), name(1)));
        assertThat(received(0, PartyNotification.PartyInvited.class)).hasSize(1);

        parties.accept(id(1));

        assertThat(parties.partyOf(id(0))).containsExactly(id(0), id(1));
        assertThat(parties.leaderOf(id(1))).isEqualTo(id(0));
        for (int player : new int[] {0, 1}) {
            PartyNotification.PartyJoined joined = received(player, PartyNotification.PartyJoined.class).getFirst();
            assertThat(joined.leaderName()).isEqualTo(name(0));
            assertThat(joined.members()).extracting(member -> member.character().id()).containsExactly(id(0), id(1));
            assertThat(joined.members().getFirst().maxLife()).isPositive();
        }
        assertThat(received(0, PartyNotification.PartyInvitationClosed.class)).hasSize(1);
    }

    @Test
    void aThirdMemberIsAnnouncedToTheOthers() {
        join(0, 1);
        join(1, 2);

        assertThat(parties.partyOf(id(2))).containsExactly(id(0), id(1), id(2));
        assertThat(received(0, PartyNotification.PartyMemberJoined.class))
                .extracting(joined -> joined.member().character().id()).containsExactly(id(2));
        assertThat(received(2, PartyNotification.PartyJoined.class).getFirst().members()).hasSize(3);
    }

    @Test
    void invitationsAreRefusedWhenTheyCannotWork() {
        assertThat(parties.invite(id(0), "Personne")).isEqualTo(Invitation.NOT_FOUND);
        assertThat(parties.invite(id(0), name(0))).isEqualTo(Invitation.NOT_FOUND);
        join(0, 1);
        assertThat(parties.invite(id(2), name(1))).isEqualTo(Invitation.ALREADY_IN_PARTY);
        assertThat(parties.invite(id(0), name(2))).isEqualTo(Invitation.SENT);
        assertThat(parties.invite(id(3), name(2))).as("already invited").isEqualTo(Invitation.ALREADY_IN_PARTY);
        parties.accept(id(2));
        for (int i = 3; i < Party.MAX_MEMBERS; i++) {
            join(0, i);
        }
        assertThat(parties.invite(id(0), name(Party.MAX_MEMBERS))).isEqualTo(Invitation.FULL);
    }

    @Test
    void refusingOrCancellingClosesTheInvitationOnBothSides() {
        parties.invite(id(0), name(1));
        parties.refuse(id(1));
        parties.invite(id(0), name(1));
        parties.refuse(id(0));

        assertThat(received(0, PartyNotification.PartyInvitationClosed.class)).hasSize(2);
        assertThat(received(1, PartyNotification.PartyInvitationClosed.class)).hasSize(2);
        parties.accept(id(1));
        assertThat(parties.partyOf(id(1))).isEmpty();
    }

    @Test
    void whenTheLeaderLeavesTheOldestMemberLeadsAndAPartyOfOneIsDissolved() {
        join(0, 1);
        join(0, 2);

        parties.leave(id(0));

        assertThat(received(0, PartyNotification.PartyLeft.class))
                .containsExactly(new PartyNotification.PartyLeft(OptionalLong.empty()));
        assertThat(received(2, PartyNotification.PartyMemberLeft.class))
                .containsExactly(new PartyNotification.PartyMemberLeft(id(0).value()));
        assertThat(received(2, PartyNotification.PartyLeaderChanged.class))
                .containsExactly(new PartyNotification.PartyLeaderChanged(id(1).value()));
        assertThat(parties.leaderOf(id(2))).isEqualTo(id(1));

        parties.leave(id(2));

        assertThat(parties.partyOf(id(1))).isEmpty();
        assertThat(received(1, PartyNotification.PartyLeft.class)).hasSize(1);
    }

    @Test
    void onlyTheLeaderKicks() {
        join(0, 1);
        join(0, 2);

        assertThat(parties.kick(id(1), id(2))).isFalse();
        assertThat(parties.kick(id(0), id(3))).isFalse();
        assertThat(parties.kick(id(0), id(2))).isTrue();

        assertThat(received(2, PartyNotification.PartyLeft.class))
                .containsExactly(new PartyNotification.PartyLeft(OptionalLong.of(id(0).value())));
        assertThat(parties.partyOf(id(0))).containsExactly(id(0), id(1));
    }

    @Test
    void theLeaderHandsOverToAnotherMember() {
        join(0, 1);
        join(0, 2);

        assertThat(parties.promote(id(1), id(2))).as("not the leader").isFalse();
        assertThat(parties.promote(id(0), id(0))).as("already the leader").isFalse();
        assertThat(parties.promote(id(0), id(3))).as("not in the party").isFalse();
        assertThat(parties.promote(id(3), id(0))).as("no party").isFalse();
        assertThat(parties.promote(id(0), id(2))).isTrue();

        assertThat(parties.leaderOf(id(0))).isEqualTo(id(2));
        assertThat(parties.kick(id(2), id(0))).isTrue();
        for (int player : new int[] {0, 1, 2}) {
            assertThat(received(player, PartyNotification.PartyLeaderChanged.class))
                    .containsExactly(new PartyNotification.PartyLeaderChanged(id(2).value()));
        }
    }

    @Test
    void aMemberIsFollowedFromMapToMap() {
        join(0, 1);
        join(0, 2);

        parties.follow(id(1), id(0), true);
        parties.follow(id(1), id(3), true);
        parties.follow(id(1), id(1), true);
        move(0);
        move(2);
        parties.follow(id(1), id(0), false);
        parties.follow(id(1), id(0), false);
        parties.arrived(id(0));

        assertThat(connections.get(1).received()).filteredOn(notification ->
                notification instanceof PartyNotification.PartyMemberFollowed
                        || notification instanceof PartyNotification.FollowedMemberMoved).containsExactly(
                new PartyNotification.PartyMemberFollowed(OptionalLong.of(id(0).value()), Optional.of(PLACE)),
                new PartyNotification.FollowedMemberMoved(NEXT_PLACE),
                new PartyNotification.PartyMemberFollowed(OptionalLong.empty(), Optional.empty()));
    }

    @Test
    void theLeaderMakesEveryoneFollowAndNobodyFollowsAMemberWhoLeft() {
        join(0, 1);
        join(0, 2);

        parties.followAll(id(1), id(1), true);
        parties.followAll(id(0), id(0), true);
        assertThat(received(0, PartyNotification.PartyMemberFollowed.class)).isEmpty();
        assertThat(received(1, PartyNotification.PartyMemberFollowed.class)).hasSize(1);
        assertThat(received(2, PartyNotification.PartyMemberFollowed.class)).hasSize(1);

        parties.leave(id(0));
        move(0);
        assertThat(received(1, PartyNotification.FollowedMemberMoved.class)).isEmpty();
    }

    @Test
    void membersAreLocatedAndTheirSheetIsKeptUpToDate() {
        parties.locate(id(0));
        assertThat(received(0, PartyNotification.PartyLocated.class)).as("no party").isEmpty();
        join(0, 1);
        move(1);

        parties.locate(id(0));
        inventories.showSheet(id(1));
        inventories.showSheet(id(3));

        assertThat(received(0, PartyNotification.PartyLocated.class)).singleElement()
                .extracting(PartyNotification.PartyLocated::members).isEqualTo(List.of(
                        new PartyNotification.MemberLocation(id(0).value(), name(0), MAP, PLACE),
                        new PartyNotification.MemberLocation(id(1).value(), name(1), NEXT_MAP, NEXT_PLACE)));
        assertThat(received(0, PartyNotification.PartyMemberChanged.class))
                .extracting(changed -> changed.member().character().id()).containsExactly(id(1));
    }

    private void move(int index) {
        presence.place(presence.find(id(index)).orElseThrow().standingAt(new MapPosition(NEXT_MAP, 100),
                Orientation.DEFAULT));
        parties.arrived(id(index));
    }

    @Test
    void thePartyChannelReachesOnlyTheMembers() {
        SpeakService speak = new SpeakService(presence, new RecordingEventPublisher(),
                new ChatAudience(presence, parties::partyOf, id -> List.of()));
        assertThat(speak.speak(new SpeakCommand(id(0), ChatChannel.PARTY, "", "salut", "")))
                .as("no party yet").isInstanceOf(SpeakResult.Unavailable.class);
        join(0, 1);
        connections.forEach(connection -> connection.received().clear());

        assertThat(speak.speak(new SpeakCommand(id(0), ChatChannel.PARTY, "", "salut", "")))
                .isEqualTo(new SpeakResult.Sent(2));
        assertThat(received(1, ChatNotification.ChatMessageReceived.class)).hasSize(1);
        assertThat(received(2, ChatNotification.ChatMessageReceived.class)).isEmpty();
    }
}
