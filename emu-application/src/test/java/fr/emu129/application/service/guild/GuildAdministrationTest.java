package fr.emu129.application.service.guild;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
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
import fr.emu129.application.port.in.guild.AdministerGuildsUseCase.GuildFile;
import fr.emu129.application.port.in.guild.AdministerGuildsUseCase.Outcome;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.application.service.character.Lives;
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
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildRights;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

class GuildAdministrationTest {

    private static final int MAP = 7411;
    private static final int PLAYERS = 43;
    private static final CharacterId NOBODY = new CharacterId(9999);

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, clock));
    private final InMemoryGuildRepository repository = new InMemoryGuildRepository();
    private final GuildService service = new GuildService(presence, repository, characters, inventories, maps,
            new FixedExperience(), id -> 0, Runnable::run, clock);
    private final GuildAdministration administration = new GuildAdministration(service, repository, characters,
            Runnable::run);
    private final List<PlayerCharacter> players = new ArrayList<>();
    private final List<RecordingConnection> connections = new ArrayList<>();

    /** Le dernier joueur n'est pas en jeu. */
    GuildAdministrationTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, new MapCoordinates(0, 0, 0),
                "HhGaeaaaaa".repeat(479))));
        EnterGameService enterGame = new EnterGameService(maps, inventories, presence, new RecordingEventPublisher(),
                characters, new MapPosition(MAP, 224), character -> Optional.empty(), service::identityOf);
        for (int i = 0; i < PLAYERS; i++) {
            players.add(characters.add(new CharacterDraft(new AccountId(i + 1),
                    new CharacterName("Joueur" + (char) ('a' + i / 26) + (char) ('a' + i % 26)), Breed.IOP,
                    Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                    new MapPosition(MAP, 224))));
            connections.add(new RecordingConnection());
            if (i < PLAYERS - 1) {
                enterGame.enterGame(players.get(i), connections.get(i));
            }
        }
        connections.forEach(connection -> connection.received().clear());
    }

    private CharacterId id(int index) {
        return players.get(index).id();
    }

    private List<GuildEvent> events(int index) {
        List<GuildEvent> events = connections.get(index).received().stream()
                .filter(AllegianceNotification.GuildChanged.class::isInstance)
                .map(notification -> ((AllegianceNotification.GuildChanged) notification).event()).toList();
        connections.get(index).received().clear();
        return events;
    }

    private GuildId found(String name, int leader) {
        assertThat(administration.found(name, id(leader))).isEqualTo(Outcome.DONE);
        return administration.guildOf(id(leader)).orElseThrow().guild().id();
    }

    private GuildMember member(int index) {
        return service.guildOf(id(index)).orElseThrow().member();
    }

    @Test
    void aGuildIsFoundedWithoutWindowNorGem() {
        found("Les Bouftous", 0);

        assertThat(member(0).isLeader()).isTrue();
        assertThat(events(0)).containsExactly(new GuildEvent.MembershipShown(
                service.identityOf(id(0)).orElseThrow(), GuildRights.LEADER));
        assertThat(presence.find(id(0)).orElseThrow().guild()).isEqualTo(service.identityOf(id(0)));
        assertThat(administration.found("Les Tofus", id(0))).isEqualTo(Outcome.ALREADY_IN_GUILD);
        assertThat(administration.found("les tofus", id(1))).isEqualTo(Outcome.INVALID_NAME);
        assertThat(administration.found("Les Bouftous", id(1))).isEqualTo(Outcome.NAME_TAKEN);
        assertThat(administration.found("Les Tofus", NOBODY)).isEqualTo(Outcome.CHARACTER_NOT_FOUND);
    }

    @Test
    void everyFoundedGuildGetsItsOwnEmblem() {
        for (int i = 0; i < 30; i++) {
            found("Guilde " + (char) ('A' + i / 26) + (char) ('a' + i % 26), i);
        }

        assertThat(administration.list()).extracting(file -> file.guild().emblem()).hasSize(30).doesNotHaveDuplicates();
    }

    @Test
    void aPlayerEntersWithoutInvitationEvenAway() {
        GuildId guild = found("Les Bouftous", 0);
        int away = PLAYERS - 1;

        assertThat(administration.addMember(guild, id(1))).isEqualTo(Outcome.DONE);
        assertThat(administration.addMember(guild, id(away))).isEqualTo(Outcome.DONE);

        assertThat(events(1)).contains(new GuildEvent.Welcomed());
        assertThat(member(away)).isEqualTo(GuildMember.newcomer(id(away)));
        assertThat(administration.addMember(guild, id(1))).isEqualTo(Outcome.ALREADY_IN_GUILD);
        assertThat(administration.addMember(guild, NOBODY)).isEqualTo(Outcome.CHARACTER_NOT_FOUND);
        assertThat(administration.addMember(new GuildId(99), id(2))).isEqualTo(Outcome.GUILD_NOT_FOUND);
    }

    @Test
    void theLevelStillLimitsTheNumberOfMembers() {
        GuildId guild = found("Les Bouftous", 0);
        for (int i = 1; i < 41; i++) {
            assertThat(administration.addMember(guild, id(i))).isEqualTo(Outcome.DONE);
        }

        assertThat(administration.addMember(guild, id(41))).isEqualTo(Outcome.FULL);
        assertThat(administration.changeLevel(guild, 2)).isEqualTo(Outcome.DONE);
        assertThat(administration.addMember(guild, id(41))).isEqualTo(Outcome.DONE);
        assertThat(administration.changeLevel(guild, 201)).isEqualTo(Outcome.INVALID_LEVEL);
    }

    @Test
    void aRankKeepsTheRightsAndTheFirstOneCrowns() {
        GuildId guild = found("Les Bouftous", 0);
        administration.addMember(guild, id(1));

        assertThat(administration.changeRights(id(1), GuildRights.EVERYTHING)).isEqualTo(Outcome.DONE);
        assertThat(administration.changeRank(id(1), 3)).isEqualTo(Outcome.DONE);
        assertThat(member(1)).isEqualTo(new GuildMember(id(1), 3, GuildRights.EVERYTHING, 0, 0));
        assertThat(administration.changeRank(id(0), 3)).isEqualTo(Outcome.LEADER_STAYS);
        assertThat(administration.changeRights(id(0), GuildRights.NONE)).isEqualTo(Outcome.LEADER_STAYS);
        assertThat(administration.changeRank(id(1), 36)).isEqualTo(Outcome.INVALID_RANK);
        assertThat(administration.changeRank(id(2), 3)).isEqualTo(Outcome.NOT_A_MEMBER);

        events(1);
        assertThat(administration.changeRank(id(1), GuildMember.LEADER_RANK)).isEqualTo(Outcome.DONE);
        assertThat(member(1).isLeader()).isTrue();
        assertThat(member(0).rank()).isEqualTo(GuildMember.SECOND_RANK);
        assertThat(events(1)).contains(new GuildEvent.MembershipShown(service.identityOf(id(1)).orElseThrow(),
                GuildRights.LEADER));
        assertThat(administration.guildOf(id(0)).orElseThrow().members().getFirst().member().id())
                .as("the leader comes first").isEqualTo(id(1));
    }

    @Test
    void theLeaderCanBeRemovedAndTheLastMemberEndsTheGuild() {
        GuildId guild = found("Les Bouftous", 0);
        administration.addMember(guild, id(1));

        assertThat(administration.removeMember(id(0))).isEqualTo(Outcome.DONE);

        assertThat(member(1).isLeader()).isTrue();
        assertThat(events(0)).endsWith(new GuildEvent.Banished(GuildAdministration.AUTHOR));
        assertThat(events(1)).contains(new GuildEvent.MemberGone(id(0).value()));
        assertThat(presence.find(id(0)).orElseThrow().guild()).isEmpty();
        assertThat(administration.removeMember(id(0))).isEqualTo(Outcome.NOT_A_MEMBER);
        administration.removeMember(id(1));
        assertThat(administration.list()).isEmpty();
    }

    @Test
    void aGuildIsRenamedThenDissolved() {
        GuildId guild = found("Les Bouftous", 0);
        found("Les Tofus", 2);
        administration.addMember(guild, id(1));
        events(1);

        assertThat(administration.rename(guild, "Les Tofus")).isEqualTo(Outcome.NAME_TAKEN);
        assertThat(administration.rename(guild, "x")).isEqualTo(Outcome.INVALID_NAME);
        assertThat(administration.rename(guild, "Les Larves")).isEqualTo(Outcome.DONE);
        assertThat(events(1)).containsExactly(new GuildEvent.MembershipShown(
                service.identityOf(id(1)).orElseThrow(), GuildRights.NONE));
        assertThat(administration.findByName("les larves")).isPresent();

        List<String> disbanded = new ArrayList<>();
        service.onDisbanded(ended -> disbanded.add(ended.name().value()));
        assertThat(administration.dissolve(guild)).isEqualTo(Outcome.DONE);
        assertThat(disbanded).containsExactly("Les Larves");
        assertThat(events(1)).containsExactly(new GuildEvent.Banished(GuildAdministration.AUTHOR));
        assertThat(presence.find(id(1)).orElseThrow().guild()).isEmpty();
        assertThat(administration.list()).extracting((GuildFile file) -> file.guild().name().value())
                .containsExactly("Les Tofus");
        assertThat(administration.dissolve(guild)).isEqualTo(Outcome.GUILD_NOT_FOUND);
    }
}
