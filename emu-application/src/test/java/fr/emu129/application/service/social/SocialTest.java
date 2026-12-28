package fr.emu129.application.service.social;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryContactRepository;
import fr.emu129.application.fake.InMemoryEmoteRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.game.SpeakCommand;
import fr.emu129.application.port.in.game.SpeakResult;
import fr.emu129.application.port.in.social.AddContactResult;
import fr.emu129.application.port.in.social.AvailabilityUseCase;
import fr.emu129.application.port.in.social.Contact;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.ChatAudience;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.FloodGuard;
import fr.emu129.application.service.game.SpeakService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.social.ContactKind;
import fr.emu129.domain.social.ContactNote;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.Orientation;

class SocialTest {

    private static final int MAP = 7411;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final Lives lives = new Lives(characters, presence, clock);
    private final InMemoryContactRepository contacts = new InMemoryContactRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), lives);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(MAP, 311));
    private final ManageContactsService social = new ManageContactsService(presence, accounts, characters, contacts);
    private final ExpressService express = new ExpressService(presence, lives,
            new KnownEmotes(presence, new InMemoryEmoteRepository(), inventories, List.of()));
    private final RecordingConnection aliceConnection = new RecordingConnection();
    private final RecordingConnection bobConnection = new RecordingConnection();
    private final PlayerCharacter alice;
    private final PlayerCharacter bob;

    SocialTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
        alice = character(account("AliceCompte"), "Alice");
        bob = character(account("Bobby"), "Bob");
        character(account("Absent"), "Carl");
        enterGame.enterGame(alice, aliceConnection);
        enterGame.enterGame(bob, bobConnection);
        aliceConnection.received().clear();
        bobConnection.received().clear();
    }

    private Account account(String nickname) {
        return accounts.add(new AccountDraft(new Username(nickname.toLowerCase()), new PasswordHash("x"), nickname,
                new SecretChallenge("q", "r"), 0));
    }

    private PlayerCharacter character(Account account, String name) {
        return characters.add(new CharacterDraft(account.id(), new CharacterName(name), Breed.IOP, Gender.FEMALE,
                new Level(12), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(MAP, 100)));
    }

    @Test
    void friendsLearnThatAPlayerArrivesUnlessTheyDeclined() {
        GameNotification arrival = new ChatNotification.FriendArrived("Bobby", "Bob");
        social.announceArrival(bob.id());
        assertThat(aliceConnection.received()).as("a stranger").isEmpty();

        social.add(alice.id(), ContactKind.FRIEND, "Bob");
        social.announceArrival(bob.id());
        assertThat(aliceConnection.received()).containsExactly(arrival);
        assertThat(bobConnection.received()).isEmpty();

        aliceConnection.received().clear();
        social.changeFriendAlerts(alice.id(), false);
        assertThat(social.wantsFriendAlerts(alice.accountId())).isFalse();
        social.announceArrival(bob.id());
        assertThat(aliceConnection.received()).as("alerts declined").isEmpty();
    }

    @Test
    void announcementsAreSpacedOutAndNothingIsRepeated() {
        SpeakService speak = new SpeakService(presence, new RecordingEventPublisher(),
                new ChatAudience(presence, id -> List.of(), id -> List.of()), (speaker, recipient) -> true,
                new FloodGuard(clock));
        SpeakCommand offer = new SpeakCommand(alice.id(), ChatChannel.TRADE, "Vends arc", "");

        assertThat(speak.speak(offer)).isInstanceOf(SpeakResult.Sent.class);
        assertThat(speak.speak(new SpeakCommand(alice.id(), ChatChannel.RECRUITMENT, "Cherche groupe", "")))
                .as("each channel has its own delay").isInstanceOf(SpeakResult.Sent.class);
        clock.advance(Duration.ofMillis(9_500));
        assertThat(speak.speak(new SpeakCommand(alice.id(), ChatChannel.TRADE, "Vends arc !", "")))
                .isEqualTo(new SpeakResult.TooSoon(21));
        clock.advance(Duration.ofSeconds(21));
        assertThat(speak.speak(offer)).isEqualTo(new SpeakResult.Repeated());
        assertThat(speak.speak(new SpeakCommand(alice.id(), ChatChannel.TRADE, "Vends arc !", "")))
                .isInstanceOf(SpeakResult.Sent.class);

        SpeakCommand hello = new SpeakCommand(alice.id(), ChatChannel.MAP, "Salut", "");
        assertThat(speak.speak(hello)).isInstanceOf(SpeakResult.Sent.class);
        assertThat(speak.speak(hello)).isEqualTo(new SpeakResult.Repeated());
        assertThat(speak.speak(new SpeakCommand(alice.id(), ChatChannel.MAP, "Ca va ?", "")))
                .as("no delay on the map").isInstanceOf(SpeakResult.Sent.class);
    }

    @Test
    void anAwayPlayerIsReachedByNobodyAndAnInvisibleOneByFriendsOnly() {
        AvailabilityService availability = new AvailabilityService(presence, accounts, contacts, maps);
        SpeakService speak = new SpeakService(presence, new RecordingEventPublisher(),
                new ChatAudience(presence, id -> List.of(), id -> List.of()), availability::reaches);
        SpeakCommand whisper = SpeakCommand.whisper(alice.id(), "Bob", "Salut", "");

        assertThat(availability.toggleAway(bob.id())).isTrue();
        assertThat(speak.speak(whisper)).isEqualTo(new SpeakResult.RecipientUnreachable("Bob"));
        assertThat(bobConnection.received()).isEmpty();
        assertThat(availability.isAway(bob.id())).isTrue();
        assertThat(availability.toggleAway(bob.id())).isFalse();
        assertThat(speak.speak(whisper)).isInstanceOf(SpeakResult.Whispered.class);

        ManageContactsService lists = new ManageContactsService(presence, accounts, characters, contacts,
                availability::seenBy);
        assertThat(availability.toggleInvisible(bob.id())).isTrue();
        assertThat(speak.speak(whisper)).isEqualTo(new SpeakResult.RecipientUnreachable("Bob"));
        assertThat(availability.whoIs(alice.id(), "Bob")).isEmpty();
        lists.add(alice.id(), ContactKind.FRIEND, "Bob");
        assertThat(lists.list(alice.id(), ContactKind.FRIEND).getFirst().online()).isEmpty();

        lists.add(bob.id(), ContactKind.FRIEND, "Alice");
        assertThat(lists.list(alice.id(), ContactKind.FRIEND).getFirst().online()).isPresent();
        assertThat(speak.speak(whisper)).isInstanceOf(SpeakResult.Whispered.class);

        // Une nouvelle connexion repart visible.
        enterGame.enterGame(bob, new RecordingConnection());
        assertThat(availability.toggleInvisible(bob.id())).isTrue();
    }

    @Test
    void onlyMutualFriendsLearnWhereSomeoneIs() {
        AvailabilityService availability = new AvailabilityService(presence, accounts, contacts, maps);
        assertThat(availability.whoIs(alice.id(), "")).contains(new AvailabilityUseCase.Whereabouts("AliceCompte",
                "Alice", false, OptionalInt.of(0)));
        assertThat(availability.whoIs(alice.id(), "*bobby")).contains(new AvailabilityUseCase.Whereabouts("Bobby",
                "Bob", false, OptionalInt.empty()));
        assertThat(availability.whoIs(alice.id(), "Carl")).as("offline").isEmpty();

        social.add(alice.id(), ContactKind.FRIEND, "Bob");
        social.add(bob.id(), ContactKind.FRIEND, "Alice");
        assertThat(availability.whoIs(alice.id(), "Bob").orElseThrow().areaId()).hasValue(0);
    }

    @Test
    void friendsAreFoundByCharacterOrAccountAndShowOnlineDetailsOnlyWhenMutual() {
        AddContactResult added = social.add(alice.id(), ContactKind.FRIEND, "%Bob");

        assertThat(added).isInstanceOfSatisfying(AddContactResult.Added.class, result -> {
            assertThat(result.contact().accountNickname()).isEqualTo("Bobby");
            assertThat(result.contact().online()).hasValueSatisfying(
                    character -> assertThat(character.name().value()).isEqualTo("Bob"));
            assertThat(result.contact().mutual()).isFalse();
        });
        social.add(bob.id(), ContactKind.FRIEND, "*alicecompte");
        assertThat(social.list(alice.id(), ContactKind.FRIEND)).singleElement().extracting(Contact::mutual)
                .isEqualTo(true);

        assertThat(social.add(alice.id(), ContactKind.FRIEND, "Carl")).isInstanceOfSatisfying(
                AddContactResult.Added.class, result -> assertThat(result.contact().online()).isEmpty());
        assertThat(social.list(alice.id(), ContactKind.FRIEND)).extracting(Contact::accountNickname)
                .containsExactly("Bobby", "Absent");
        assertThat(social.list(alice.id(), ContactKind.ENEMY)).isEmpty();
    }

    @Test
    void aNoteIsPersonalAndCleanedAndAFightIsSeen() {
        social.add(alice.id(), ContactKind.FRIEND, "Bob");
        social.writeNote(alice.id(), ContactKind.FRIEND, "Bobby", "Vend|des;épées ! " + "x".repeat(60));
        social.writeNote(alice.id(), ContactKind.ENEMY, "Bobby", "pas dans la liste");
        social.writeNote(alice.id(), ContactKind.FRIEND, "Personne", "inconnu");
        presence.place(presence.find(bob.id()).orElseThrow().inFight(true));

        assertThat(social.list(alice.id(), ContactKind.FRIEND)).singleElement().satisfies(contact -> {
            assertThat(contact.note().text()).startsWith("Venddesépées ! x").hasSize(ContactNote.MAX_LENGTH);
            assertThat(contact.fighting()).isTrue();
        });
        social.writeNote(alice.id(), ContactKind.FRIEND, "Bobby", "");
        assertThat(social.list(alice.id(), ContactKind.FRIEND)).singleElement().extracting(Contact::note)
                .isEqualTo(ContactNote.NONE);
        social.add(bob.id(), ContactKind.FRIEND, "Alice");
        assertThat(social.list(bob.id(), ContactKind.FRIEND)).singleElement().extracting(Contact::note)
                .isEqualTo(ContactNote.NONE);
        assertThatThrownBy(() -> new ContactNote("a|b")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refusalsAreExplained() {
        assertThat(social.add(alice.id(), ContactKind.ENEMY, "Personne")).isInstanceOf(AddContactResult.NotFound.class);
        assertThat(social.add(alice.id(), ContactKind.ENEMY, "Alice")).isInstanceOf(AddContactResult.Self.class);
        social.add(alice.id(), ContactKind.ENEMY, "Bob");
        assertThat(social.add(alice.id(), ContactKind.ENEMY, "%bob")).isInstanceOf(AddContactResult.AlreadyListed.class);
    }

    @Test
    void contactsAreRemovedByCharacterNameOrNickname() {
        social.add(alice.id(), ContactKind.FRIEND, "Bob");
        social.add(alice.id(), ContactKind.FRIEND, "Carl");

        assertThat(social.remove(alice.id(), ContactKind.FRIEND, "Bob")).isTrue();
        assertThat(social.remove(alice.id(), ContactKind.FRIEND, "Absent")).isTrue();
        assertThat(social.remove(alice.id(), ContactKind.FRIEND, "Absent")).isFalse();
        assertThat(social.list(alice.id(), ContactKind.FRIEND)).isEmpty();
    }

    @Test
    void emotesAreSeenByTheWholeMapAndTheSameEmoteStopsIt() {
        assertThat(express.useEmote(alice.id(), 1)).isTrue();
        assertThat(express.useEmote(alice.id(), 1)).isTrue();
        assertThat(express.useEmote(alice.id(), 2)).as("not learned yet").isFalse();
        assertThat(express.useEmote(alice.id(), 64)).isFalse();

        assertThat(bobConnection.received()).containsExactly(
                new ChatNotification.EmotePlayed(alice.id(), OptionalInt.of(1)),
                new ChatNotification.EmotePlayed(alice.id(), OptionalInt.empty()));
        // S'asseoir fait remonter la vie deux fois plus vite ; se relever remet le rythme normal.
        assertThat(aliceConnection.received()).containsExactly(
                new CharacterNotification.LifeRegenerationChanged(1000),
                new ChatNotification.EmotePlayed(alice.id(), OptionalInt.of(1)),
                new CharacterNotification.LifeRegenerationChanged(2000),
                new ChatNotification.EmotePlayed(alice.id(), OptionalInt.empty()));
    }

    @Test
    void smileysAndDirectionsAreSeenByTheWholeMap() {
        express.showSmiley(bob.id(), 3);
        express.showSmiley(bob.id(), 99);
        express.turn(bob.id(), 4);
        express.turn(bob.id(), 12);

        assertThat(aliceConnection.received()).containsExactly(new ChatNotification.SmileyShown(bob.id(), 3),
                new MapNotification.DirectionChanged(bob.id(), Orientation.WEST));
        assertThat(presence.find(bob.id()).orElseThrow().orientation()).isEqualTo(Orientation.WEST);
    }
}
