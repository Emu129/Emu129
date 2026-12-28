package fr.emu129.application.service.guild;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryGuildRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.guild.GuildMemberSheet;
import fr.emu129.application.port.in.guild.GuildRequestedLook;
import fr.emu129.application.port.in.guild.GuildSheet;
import fr.emu129.application.port.in.guild.GuildUseCase.Creation;
import fr.emu129.application.port.in.guild.GuildUseCase.Departure;
import fr.emu129.application.port.in.guild.GuildUseCase.Invitation;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.ChatAudience;
import fr.emu129.application.service.game.EnterGameService;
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
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildCharacteristic;
import fr.emu129.domain.guild.GuildExperienceShare;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildRight;
import fr.emu129.domain.guild.GuildRights;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

class GuildServiceTest {

    private static final int PLAYERS = 45;
    private static final int OBJECT_CELL = 253;
    private static final String PLAIN_CELL = "HhGaeaaaaa";
    /** Une cellule qui porte l'objet interactif 1324. */
    private static final String CREATION_OBJECT = "HhGaeaacuS";
    private static final ItemTemplate GEM = new ItemTemplate(Guild.CREATION_ITEM, "Guildalogemme", 15,
            ItemSuperType.RESOURCE, 1, 1, 0, List.of());
    private static final GuildRequestedLook LOOK = new GuildRequestedLook("Les Bouftous", 9, 255, 36, 0);

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, clock));
    private final InMemoryGuildRepository repository = new InMemoryGuildRepository();
    private final GuildService guilds = new GuildService(presence, repository, characters, inventories, maps,
            new FixedExperience(), id -> 20, Runnable::run, clock);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(GuildService.CREATION_MAP, 224),
            character -> Optional.empty(), guilds::identityOf);
    private final List<PlayerCharacter> players = new ArrayList<>();
    private final List<RecordingConnection> connections = new ArrayList<>();

    GuildServiceTest() {
        String cells = PLAIN_CELL.repeat(OBJECT_CELL) + CREATION_OBJECT + PLAIN_CELL.repeat(479 - OBJECT_CELL - 1);
        maps.saveAll(List.of(new GameMap(GuildService.CREATION_MAP, "v", "", 15, 17, new MapCoordinates(1, -9, 101),
                cells)));
        for (int i = 0; i < PLAYERS; i++) {
            PlayerCharacter player = characters.add(new CharacterDraft(new AccountId(i + 1),
                    new CharacterName("Joueur" + (char) ('a' + i / 26) + (char) ('a' + i % 26)), Breed.IOP,
                    Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                    new MapPosition(GuildService.CREATION_MAP, 224)));
            players.add(player);
            connections.add(new RecordingConnection());
            enter(i);
        }
        connections.forEach(connection -> connection.received().clear());
    }

    private void enter(int index) {
        enterGame.enterGame(players.get(index), connections.get(index));
    }

    private CharacterId id(int index) {
        return players.get(index).id();
    }

    private String name(int index) {
        return players.get(index).name().value();
    }

    private List<GuildEvent> events(int index) {
        List<GuildEvent> events = connections.get(index).received().stream()
                .filter(AllegianceNotification.GuildChanged.class::isInstance)
                .map(notification -> ((AllegianceNotification.GuildChanged) notification).event()).toList();
        connections.get(index).received().clear();
        return events;
    }

    private void found() {
        assertThat(guilds.openCreationFreely(id(0))).isTrue();
        assertThat(guilds.create(id(0), LOOK)).isEqualTo(Creation.CREATED);
        connections.forEach(connection -> connection.received().clear());
    }

    private void join(int newcomer) {
        assertThat(guilds.invite(id(0), name(newcomer))).isEqualTo(Invitation.SENT);
        guilds.acceptInvitation(id(newcomer));
        connections.forEach(connection -> connection.received().clear());
    }

    private void grant(int member, GuildRight right) {
        guilds.changeMember(id(0), id(member), 5, 0, GuildRights.granted(right.bit()));
        connections.forEach(connection -> connection.received().clear());
    }

    private GuildMember member(int index) {
        return guilds.guildOf(id(index)).orElseThrow().member();
    }

    // ------------------------------------------------------------------ création

    @Test
    void theObjectOfTheTempleOpensTheCreationWindowWithAGuildalogem() {
        assertThat(guilds.openCreation(id(0), 200)).as("another cell").isFalse();
        assertThat(guilds.openCreation(id(0), OBJECT_CELL)).isTrue();
        assertThat(events(0)).containsExactly(new GuildEvent.CreationItemMissing());
        assertThat(guilds.create(id(0), LOOK)).isEqualTo(Creation.NOT_CREATING);

        inventories.give(id(0), GEM, 2, List.of());
        guilds.openCreation(id(0), OBJECT_CELL);
        assertThat(events(0)).containsExactly(new GuildEvent.CreationOpened());

        assertThat(guilds.create(id(0), LOOK)).isEqualTo(Creation.CREATED);
        assertThat(inventories.of(id(0)).items().getFirst().quantity()).as("one gem spent").isEqualTo(1);
        assertThat(events(0)).containsExactly(new GuildEvent.MembershipShown(
                guilds.identityOf(id(0)).orElseThrow(), GuildRights.LEADER));
        guilds.openCreation(id(0), OBJECT_CELL);
        assertThat(events(0)).containsExactly(new GuildEvent.AlreadyInGuild());
    }

    @Test
    void theGemMustStillBeThereWhenTheGuildIsFounded() {
        inventories.give(id(0), GEM, 1, List.of());
        guilds.openCreation(id(0), OBJECT_CELL);
        inventories.take(id(0), Guild.CREATION_ITEM, 1);

        assertThat(guilds.create(id(0), LOOK)).isEqualTo(Creation.ITEM_MISSING);
        assertThat(guilds.guildOf(id(0))).isEmpty();
    }

    @Test
    void aNameAndAnEmblemBelongToOneGuild() {
        found();
        guilds.openCreationFreely(id(1));

        assertThat(guilds.create(id(1), new GuildRequestedLook("Les bouftous", 1, 0, 1, 0)))
                .isEqualTo(Creation.NAME_REFUSED);
        assertThat(guilds.create(id(1), new GuildRequestedLook("x", 1, 0, 1, 0))).isEqualTo(Creation.NAME_REFUSED);
        assertThat(guilds.create(id(1), new GuildRequestedLook("Les Tofus", 9, 255, 36, 0)))
                .isEqualTo(Creation.EMBLEM_REFUSED);
        assertThat(guilds.create(id(1), new GuildRequestedLook("Les Tofus", 9, 254, 36, 0)))
                .as("the window stays open after a refusal").isEqualTo(Creation.CREATED);
    }

    @Test
    void everyoneOnTheMapSeesTheEmblem() {
        guilds.openCreationFreely(id(0));
        guilds.create(id(0), LOOK);

        assertThat(connections.get(1).received()).singleElement().isInstanceOfSatisfying(
                MapNotification.PlayerRedrawn.class, redrawn -> assertThat(redrawn.actor().guild())
                        .isEqualTo(guilds.identityOf(id(0))));
        presence.remove(id(0));
        enter(0);
        assertThat(presence.find(id(0)).orElseThrow().guild()).as("still there after a reconnection")
                .isEqualTo(guilds.identityOf(id(0)));
    }

    // ------------------------------------------------------------------ inviter

    @Test
    void anInvitedPlayerJoinsAsATrialMember() {
        found();
        assertThat(guilds.invite(id(0), name(1))).isEqualTo(Invitation.SENT);
        assertThat(events(0)).containsExactly(new GuildEvent.InvitationSent(name(1)));
        assertThat(events(1)).containsExactly(
                new GuildEvent.InvitationReceived(id(0).value(), name(0), "Les Bouftous"));

        guilds.acceptInvitation(id(1));

        assertThat(member(1)).isEqualTo(GuildMember.newcomer(id(1)));
        assertThat(events(1)).contains(new GuildEvent.InvitationClosed(), new GuildEvent.MembershipShown(
                guilds.identityOf(id(0)).orElseThrow(), GuildRights.NONE), new GuildEvent.Welcomed());
        assertThat(events(0)).contains(new GuildEvent.InvitationAccepted(name(1)))
                .anyMatch(GuildEvent.MemberChanged.class::isInstance);
        assertThat(guilds.membersFor(id(1))).extracting(GuildMemberSheet::presence, GuildMemberSheet::achievementScore)
                .hasSize(2).containsOnly(tuple(GuildMemberSheet.Presence.ONLINE, 20));
    }

    @Test
    void anInvitationNeedsTheRightAndAFreePlayer() {
        found();
        join(1);
        assertThat(guilds.invite(id(2), name(3))).as("no guild").isEqualTo(Invitation.NOT_ALLOWED);
        assertThat(guilds.invite(id(1), name(3))).as("no right").isEqualTo(Invitation.NOT_ALLOWED);
        assertThat(guilds.invite(id(0), "Personne")).isEqualTo(Invitation.NOT_FOUND);
        assertThat(guilds.invite(id(0), name(1))).isEqualTo(Invitation.ALREADY_IN_GUILD);
        grant(1, GuildRight.INVITE);
        assertThat(guilds.invite(id(1), name(3))).isEqualTo(Invitation.SENT);
        assertThat(guilds.invite(id(0), name(3))).isEqualTo(Invitation.BUSY);
    }

    @Test
    void anInvitationIsRefusedCancelledOrLostWithItsAuthor() {
        found();
        guilds.invite(id(0), name(1));
        guilds.refuseInvitation(id(1));
        assertThat(events(0)).contains(new GuildEvent.InvitationRefused(name(1)));

        guilds.invite(id(0), name(1));
        guilds.leaveGame(id(0));
        assertThat(events(1)).endsWith(new GuildEvent.InvitationClosed());
        guilds.acceptInvitation(id(1));
        assertThat(guilds.guildOf(id(1))).isEmpty();
    }

    @Test
    void theLevelLimitsTheNumberOfMembers() {
        found();
        for (int i = 1; i < 41; i++) {
            join(i);
        }
        assertThat(guilds.invite(id(0), name(41))).as("41 members at level 1").isEqualTo(Invitation.FULL);
        guilds.setLevel(id(0), 2);
        assertThat(guilds.invite(id(0), name(41))).isEqualTo(Invitation.SENT);
    }

    // ------------------------------------------------------------------ membres

    @Test
    void theLeaderNamesHisSuccessor() {
        found();
        join(1);
        assertThat(guilds.dismiss(id(0), name(0)).outcome()).isEqualTo(Departure.Outcome.LEADER_STAYS);

        guilds.changeMember(id(0), id(1), GuildMember.LEADER_RANK, 0, GuildRights.LEADER);

        assertThat(member(1).isLeader()).isTrue();
        assertThat(member(0)).isEqualTo(
                new GuildMember(id(0), GuildMember.SECOND_RANK, GuildRights.EVERYTHING, 0, 0));
        assertThat(events(1)).contains(new GuildEvent.MembershipShown(guilds.identityOf(id(1)).orElseThrow(),
                GuildRights.LEADER));
        assertThat(guilds.dismiss(id(0), name(0)))
                .isEqualTo(new Departure(Departure.Outcome.DONE, name(0), name(0)));
        assertThat(guilds.guildOf(id(0))).isEmpty();
        assertThat(presence.find(id(0)).orElseThrow().guild()).isEmpty();
    }

    @Test
    void aMemberIsDismissedByThoseWhoMay() {
        found();
        join(1);
        join(2);
        assertThat(guilds.dismiss(id(1), name(2)).outcome()).isEqualTo(Departure.Outcome.NOT_ALLOWED);
        assertThat(guilds.dismiss(id(1), name(5)).outcome()).isEqualTo(Departure.Outcome.NOT_A_MEMBER);
        grant(1, GuildRight.BANISH);
        assertThat(guilds.dismiss(id(1), name(0)).outcome()).as("never the leader")
                .isEqualTo(Departure.Outcome.NOT_ALLOWED);

        presence.remove(id(2));
        assertThat(guilds.dismiss(id(1), name(2)).outcome()).as("even away").isEqualTo(Departure.Outcome.DONE);
        assertThat(events(0)).containsExactly(new GuildEvent.MemberGone(id(2).value()));
        assertThat(guilds.dismiss(id(0), name(1)).outcome()).isEqualTo(Departure.Outcome.DONE);
        assertThat(events(1)).endsWith(new GuildEvent.Banished(name(0)));
    }

    @Test
    void theLastMemberEndsTheGuild() {
        found();
        guilds.dismiss(id(0), name(0));
        guilds.openCreationFreely(id(1));

        assertThat(guilds.create(id(1), LOOK)).as("name and emblem are free again").isEqualTo(Creation.CREATED);
    }

    @Test
    void aGuildWhoseLeaderIsDeletedGetsAnotherOne() {
        found();
        join(1);
        join(2);
        guilds.changeMember(id(0), id(2), GuildMember.SECOND_RANK, 0, GuildRights.NONE);
        repository.removeMember(id(0));

        assertThat(member(1).isLeader()).isFalse();
        assertThat(member(2).isLeader()).isTrue();
        assertThat(events(1)).contains(new GuildEvent.LeaderReplaced(name(2), "Les Bouftous"));

        repository.removeMember(id(1));
        repository.removeMember(id(2));
        guilds.openCreationFreely(id(3));
        assertThat(guilds.create(id(3), LOOK)).as("an empty guild keeps nothing").isEqualTo(Creation.CREATED);
    }

    @Test
    void membersOfOneGuildHearEachOther() {
        found();
        join(1);
        ChatAudience audience = new ChatAudience(presence, id -> List.of(), id -> List.of());

        assertThat(audience.listeners(ChatChannel.GUILD, presence.find(id(1)).orElseThrow()).orElseThrow())
                .extracting(OnlinePlayer::character).extracting(PlayerCharacter::id)
                .containsExactlyInAnyOrder(id(0), id(1));
        assertThat(audience.listeners(ChatChannel.GUILD, presence.find(id(2)).orElseThrow())).isEmpty();
    }

    // ------------------------------------------------------------------ textes, rangs, améliorations

    @Test
    void textsAndRankNamesFollowTheRights() {
        found();
        join(1);
        assertThat(guilds.writeNote(id(1), "Bonjour")).isFalse();
        assertThat(guilds.writeNote(id(0), "Bonjour")).isTrue();
        assertThat(guilds.writeInformation(id(0), "Donjon")).isTrue();
        Guild guild = guilds.guildOf(id(1)).orElseThrow().guild();
        assertThat(guild.note().text()).isEqualTo("Bonjour");
        assertThat(guild.note().author()).isEqualTo(name(0));
        assertThat(guild.information().text()).isEqualTo("Donjon");

        guilds.renameRanks(id(1), Map.of(2, "Chevalier"));
        assertThat(events(1)).isEmpty();
        guilds.renameRanks(id(0), Map.of(2, "Chevalier", 3, "a|b", 99, "Inconnu"));
        assertThat(events(1)).containsExactly(new GuildEvent.RanksRenamed(Map.of(2, "Chevalier")));
        guilds.resetRankNames(id(0));
        assertThat(events(1)).containsExactly(new GuildEvent.RanksRenamed(Map.of(2, "")));
        assertThat(guilds.guildOf(id(0)).orElseThrow().guild().rankNames()).isEmpty();
    }

    @Test
    void taxCollectorsImproveOnceTheGuildIsLargeEnough() {
        found();
        guilds.setLevel(id(0), 4);
        assertThat(guilds.improve(id(0), GuildCharacteristic.TAX_COLLECTORS)).as("one member").isFalse();

        guilds.waiveSize(id(0), true);
        assertThat(guilds.improve(id(0), GuildCharacteristic.TAX_COLLECTORS)).isTrue();
        assertThat(guilds.improveSpell(id(0), 451)).isTrue();
        assertThat(guilds.improve(id(0), GuildCharacteristic.WISDOM)).as("15 points spent").isFalse();
        GuildSheet sheet = guilds.guildOf(id(0)).orElseThrow();
        assertThat(sheet.boostPoints()).isZero();
        assertThat(sheet.guild().boosts().valueOf(GuildCharacteristic.TAX_COLLECTORS)).isEqualTo(1);

        join(1);
        guilds.setLevel(id(0), 10);
        assertThat(guilds.improve(id(1), GuildCharacteristic.WISDOM)).as("no right").isFalse();
    }

    // ------------------------------------------------------------------ expérience

    @Test
    void aMemberGivesTheShareHeChose() {
        found();
        assertThat(guilds.share(id(0), 1, 5000)).isEqualTo(new GuildExperienceShare(5000, 0));
        assertThat(guilds.share(id(1), 1, 5000)).as("no guild").isEqualTo(new GuildExperienceShare(5000, 0));

        guilds.changeMember(id(0), id(0), 1, 50, GuildRights.NONE);
        assertThat(guilds.share(id(0), 1, 300_000)).isEqualTo(new GuildExperienceShare(150_000, 15_000));

        GuildSheet sheet = guilds.guildOf(id(0)).orElseThrow();
        assertThat(sheet.level()).isEqualTo(2);
        assertThat(sheet.guild().experience()).isEqualTo(15_000);
        assertThat(sheet.member().experienceGiven()).isEqualTo(15_000);
    }

    @Test
    void aServerMayAskForFewerMembers() {
        found();
        GuildService lenient = new GuildService(presence, repository, characters, inventories, maps,
                new FixedExperience(), id -> 20, Runnable::run, clock, 1);

        assertThat(guilds.guildOf(id(0)).orElseThrow().valid()).as("ten of them, as in 1.29").isFalse();
        assertThat(lenient.guildOf(id(0)).orElseThrow().valid()).isTrue();
    }
}
