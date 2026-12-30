package fr.emu129.application.service.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.game.EnterGameResult;
import fr.emu129.application.port.in.game.GameEntry;
import fr.emu129.application.port.in.game.MapContents;
import fr.emu129.application.port.in.game.RollDiceResult;
import fr.emu129.application.port.in.game.SpeakCommand;
import fr.emu129.application.port.in.game.SpeakResult;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.PlayerEnteredGame;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.chat.ChatMessageSending;
import fr.emu129.domain.chat.ChatText;
import fr.emu129.domain.chat.Dice;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.scene.MapActor;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.scene.PlayerEnteredMap;
import fr.emu129.domain.scene.PlayerLeftMap;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class GameServicesTest {

    private static final int MAP_ID = 7411;
    private static final int OTHER_MAP_ID = 7412;
    private static final int START_MAP_ID = OTHER_MAP_ID;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final TestClock clock = new TestClock();
    private final Lives lives = new Lives(characters, presence, clock);
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final EnterGameService enterGame = new EnterGameService(maps,
            new Inventories(new InMemoryInventoryRepository(), characters, presence, new FixedExperience(), lives),
            presence, events,
            characters, new MapPosition(START_MAP_ID, 311));
    private final InMemoryNpcRepository npcs = new InMemoryNpcRepository();
    private final InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
    private final InMemoryTeleporters teleporters = new InMemoryTeleporters();
    private final DescribeMapService describeMap = new DescribeMapService(presence, maps,
            new MapPopulations(npcs, monsters, teleporters, new MapPopulator(new SplittableRandom(7))));
    private final LeaveGameService leaveGame = new LeaveGameService(presence, events, lives);
    private final SpeakService speak = new SpeakService(presence, events, new ChatAudience(presence,
            id -> List.of(), id -> id.value() <= 2 ? List.of(new CharacterId(1), new CharacterId(2)) : List.of()));

    GameServicesTest() {
        maps.saveAll(List.of(map(MAP_ID), map(OTHER_MAP_ID)));
    }

    private static GameMap map(int id) {
        return new GameMap(id, "0711291819", "abcd", 15, 17, new MapCoordinates(4, -19, 440), "a".repeat(4790));
    }

    private static PlayerCharacter character(long id, String name, int mapId) {
        return new PlayerCharacter(new CharacterId(id), new AccountId(id), new CharacterName(name), Breed.CRA,
                Gender.MALE, new Level(3), new Progress(2000, 10, 2), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(mapId, 311));
    }

    @Test
    void enteringGivesMapCharacteristicsAndExperienceBounds() {
        PlayerCharacter cra = character(1, "Archer", MAP_ID);

        EnterGameResult result = enterGame.enterGame(cra, new RecordingConnection());

        assertThat(result).isInstanceOf(EnterGameResult.Entered.class);
        GameEntry entry = ((EnterGameResult.Entered) result).entry();
        assertThat(entry.map().id()).isEqualTo(MAP_ID);
        assertThat(entry.sheet().characteristics().maxLife()).isEqualTo(60);
        assertThat(entry.sheet().experienceFloor()).isEqualTo(2000);
        assertThat(entry.sheet().experienceCeiling()).isEqualTo(3000);
        assertThat(events.published()).hasExactlyElementsOfTypes(PlayerEnteredGame.class, PlayerEnteredMap.class);
    }

    @Test
    void characterOnARemovedMapIsBroughtBackToTheStart() {
        EnterGameResult result = enterGame.enterGame(character(1, "Perdu", 1), new RecordingConnection());

        assertThat(result).isInstanceOfSatisfying(EnterGameResult.Entered.class, entered -> {
            assertThat(entered.entry().map().id()).isEqualTo(START_MAP_ID);
            assertThat(entered.entry().sheet().character().position()).isEqualTo(new MapPosition(START_MAP_ID, 311));
        });
        assertThat(characters.savedPosition(new CharacterId(1))).contains(new MapPosition(START_MAP_ID, 311));
    }

    /** EMU129-407 : la carte existe toujours, mais ce serveur l'a fermée. */
    @Test
    void characterOnAClosedMapIsBroughtBackToItsRefuge() {
        MapPosition refuge = new MapPosition(OTHER_MAP_ID, 250);
        enterGame.closeMaps(mapId -> mapId == MAP_ID, id -> refuge);

        EnterGameResult result = enterGame.enterGame(character(1, "Acheteur", MAP_ID), new RecordingConnection());

        assertThat(result).isInstanceOfSatisfying(EnterGameResult.Entered.class, entered ->
                assertThat(entered.entry().sheet().character().position()).isEqualTo(refuge));
        assertThat(characters.savedPosition(new CharacterId(1))).contains(refuge);
    }

    @Test
    void unknownMapIsReportedWhenTheStartMapIsMissingToo() {
        maps.remove(START_MAP_ID);

        assertThat(enterGame.enterGame(character(1, "Perdu", 1), new RecordingConnection()))
                .isEqualTo(new EnterGameResult.MapNotFound(1));
        assertThat(describeMap.describeMapOf(new CharacterId(1))).isEqualTo(MapContents.NOTHING);
    }

    @Test
    void playersOnTheSameMapSeeEachOtherComeAndGo() {
        RecordingConnection first = new RecordingConnection();
        RecordingConnection second = new RecordingConnection();
        RecordingConnection elsewhere = new RecordingConnection();
        PlayerCharacter firstCharacter = character(1, "Premier", MAP_ID);
        PlayerCharacter secondCharacter = character(2, "Second", MAP_ID);
        enterGame.enterGame(firstCharacter, first);
        enterGame.enterGame(character(3, "Ailleurs", OTHER_MAP_ID), elsewhere);
        enterGame.enterGame(secondCharacter, second);

        assertThat(first.received()).containsExactly(new MapNotification.PlayerAppeared(
                new MapActor(secondCharacter, Orientation.DEFAULT)));
        assertThat(second.received()).isEmpty();
        assertThat(elsewhere.received()).isEmpty();
        assertThat(describeMap.describeMapOf(secondCharacter.id()).players())
                .extracting(actor -> actor.character().name().value())
                .containsExactly("Premier", "Second");

        leaveGame.leaveGame(secondCharacter.id());

        assertThat(first.received()).last()
                .isEqualTo(new MapNotification.PlayerDisappeared(secondCharacter.id()));
        assertThat(events.published()).last().isEqualTo(new PlayerLeftMap(secondCharacter, MAP_ID));
        assertThat(describeMap.describeMapOf(firstCharacter.id()).players()).hasSize(1);
    }

    @Test
    void npcsAndMonstersArePlacedOnceAndStay() {
        maps.saveAll(List.of(new GameMap(MAP_ID, "0711291819", "abcd", 15, 17, new MapCoordinates(4, -19, 440),
                "HhGaeaaaaa".repeat(479))));
        npcs.saveTemplates(List.of(new NpcTemplate(100, "Garde", 9048, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0, -1)));
        npcs.saveSpawns(List.of(new NpcSpawn(100, new MapPosition(MAP_ID, 200), Orientation.SOUTH_WEST)));
        monsters.saveMonsters(List.of(new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1", List.of(2, 3))));
        monsters.saveRules(List.of(new MapMonsterRules(MAP_ID, List.of(new MonsterGrade(31, 3)), 2, 8)));
        PlayerCharacter visitor = character(1, "Visiteur", MAP_ID);
        enterGame.enterGame(visitor, new RecordingConnection());

        MapContents contents = describeMap.describeMapOf(visitor.id());

        assertThat(contents.population().npcs()).singleElement().extracting(Npc::cellId).isEqualTo(200);
        assertThat(contents.population().monsterGroups()).hasSize(2);
        assertThat(describeMap.describeMapOf(visitor.id())).isEqualTo(contents);

        describeMap.hideNpcsWith((npc, player) -> npc == 100 && player.equals(visitor.id()));
        assertThat(describeMap.describeMapOf(visitor.id()).population().npcs()).isEmpty();
        assertThat(describeMap.describeMapOf(visitor.id()).population().monsterGroups()).hasSize(2);
    }

    @Test
    void mapChatReachesEveryoneOnTheMapIncludingTheSpeaker() {
        RecordingConnection speaker = new RecordingConnection();
        RecordingConnection listener = new RecordingConnection();
        RecordingConnection elsewhere = new RecordingConnection();
        PlayerCharacter speakerCharacter = character(1, "Bavard", MAP_ID);
        enterGame.enterGame(speakerCharacter, speaker);
        enterGame.enterGame(character(2, "Oreille", MAP_ID), listener);
        enterGame.enterGame(character(3, "Sourd", OTHER_MAP_ID), elsewhere);
        speaker.received().clear();

        SpeakResult result = speak.speak(new SpeakCommand(speakerCharacter.id(), ChatChannel.MAP,
                "Salut <b>tout</b> le monde", ""));

        assertThat(result).isEqualTo(new SpeakResult.Sent(2));
        GameNotification expected = new ChatNotification.ChatMessageReceived(ChatChannel.MAP, speakerCharacter,
                new ChatText("Salut btout/b le monde"), "");
        assertThat(speaker.received()).containsExactly(expected);
        assertThat(listener.received()).last().isEqualTo(expected);
        assertThat(elsewhere.received()).isEmpty();
    }

    /** Le client d'un porteur d'Obvijevan envoie « **phrase + identifiant** » ; les autres clients la déchiffrent. */
    @Test
    void theWordsOfALivingItemReachTheMapUntouched() {
        RecordingConnection listener = new RecordingConnection();
        PlayerCharacter wearer = character(1, "Porteur", MAP_ID);
        enterGame.enterGame(wearer, new RecordingConnection());
        enterGame.enterGame(character(2, "Oreille", MAP_ID), listener);
        String words = "**" + (24 + wearer.id().value()) + "**";

        speak.speak(new SpeakCommand(wearer.id(), ChatChannel.MAP, words, ""));

        assertThat(listener.received()).last().isEqualTo(new ChatNotification.ChatMessageReceived(ChatChannel.MAP,
                wearer, new ChatText(words), ""));
    }

    @Test
    void chatCanBeVetoedOrRejected() {
        PlayerCharacter speakerCharacter = character(1, "Bavard", MAP_ID);
        RecordingConnection speaker = new RecordingConnection();
        enterGame.enterGame(speakerCharacter, speaker);
        events.onEvent(ChatMessageSending.class, event -> {
            if (event.text().value().startsWith(".")) {
                event.veto("command");
            }
        });

        assertThat(speak.speak(new SpeakCommand(speakerCharacter.id(), ChatChannel.MAP, ".start", "")))
                .isEqualTo(new SpeakResult.Vetoed("command"));
        assertThat(speak.speak(new SpeakCommand(speakerCharacter.id(), ChatChannel.MAP, "  ", "")))
                .isInstanceOf(SpeakResult.Rejected.class);
        assertThat(speak.speak(new SpeakCommand(new CharacterId(99), ChatChannel.MAP, "hé", "")))
                .isInstanceOf(SpeakResult.Rejected.class);
        assertThat(speaker.received()).isEmpty();
    }

    @Test
    void tradeAndRecruitmentReachEveryoneOnline() {
        RecordingConnection speaker = new RecordingConnection();
        RecordingConnection elsewhere = new RecordingConnection();
        PlayerCharacter speakerCharacter = character(1, "Marchand", MAP_ID);
        enterGame.enterGame(speakerCharacter, speaker);
        enterGame.enterGame(character(2, "Client", OTHER_MAP_ID), elsewhere);

        assertThat(speak.speak(new SpeakCommand(speakerCharacter.id(), ChatChannel.TRADE, "Vends bouftou", "")))
                .isEqualTo(new SpeakResult.Sent(2));
        assertThat(elsewhere.received()).last().isEqualTo(new ChatNotification.ChatMessageReceived(
                ChatChannel.TRADE, speakerCharacter, new ChatText("Vends bouftou"), ""));
    }

    @Test
    void privateMessageReachesOnlyTheRecipientWhateverTheCase() {
        RecordingConnection speaker = new RecordingConnection();
        RecordingConnection recipient = new RecordingConnection();
        PlayerCharacter speakerCharacter = character(1, "Bavard", MAP_ID);
        PlayerCharacter recipientCharacter = character(2, "Discret", OTHER_MAP_ID);
        enterGame.enterGame(speakerCharacter, speaker);
        enterGame.enterGame(recipientCharacter, recipient);
        speaker.received().clear();

        SpeakResult result = speak.speak(SpeakCommand.whisper(speakerCharacter.id(), "discret", "psst", ""));

        assertThat(result).isEqualTo(new SpeakResult.Whispered(recipientCharacter, new ChatText("psst"), ""));
        assertThat(recipient.received()).last().isEqualTo(new ChatNotification.ChatMessageReceived(
                ChatChannel.PRIVATE, speakerCharacter, new ChatText("psst"), ""));
        assertThat(speaker.received()).isEmpty();
        assertThat(speak.speak(SpeakCommand.whisper(speakerCharacter.id(), "Absent", "psst", "")))
                .isEqualTo(new SpeakResult.RecipientNotFound("Absent"));
    }

    @Test
    void adminChannelIsReservedToGameMasters() {
        RecordingConnection admin = new RecordingConnection();
        RecordingConnection player = new RecordingConnection();
        PlayerCharacter adminCharacter = character(1, "Gardien", MAP_ID);
        PlayerCharacter playerCharacter = character(2, "Joueur", MAP_ID);
        enterGame.enterGame(adminCharacter, admin, true);
        enterGame.enterGame(playerCharacter, player);
        player.received().clear();

        assertThat(speak.speak(new SpeakCommand(adminCharacter.id(), ChatChannel.ADMIN, "réunion", "")))
                .isEqualTo(new SpeakResult.Sent(1));
        assertThat(player.received()).isEmpty();
        assertThat(speak.speak(new SpeakCommand(playerCharacter.id(), ChatChannel.ADMIN, "moi aussi", "")))
                .isInstanceOf(SpeakResult.Unavailable.class);
    }

    @Test
    void onlyVipsWriteInTheVipChannelButEveryoneReadsIt() {
        SpeakService vipSpeak = new SpeakService(presence, events, new ChatAudience(presence, id -> List.of(),
                id -> List.of(), player -> player.character().id().value() < 3));
        RecordingConnection other = new RecordingConnection();
        enterGame.enterGame(character(1, "Premier", MAP_ID), new RecordingConnection());
        enterGame.enterGame(character(2, "Second", OTHER_MAP_ID), new RecordingConnection());
        enterGame.enterGame(character(3, "Joueur", MAP_ID), other);
        other.received().clear();

        assertThat(vipSpeak.speak(new SpeakCommand(new CharacterId(1), ChatChannel.VIP, "entre nous", "")))
                .isEqualTo(new SpeakResult.Sent(3));
        assertThat(other.received()).hasSize(1);
        other.received().clear();
        assertThat(vipSpeak.speak(new SpeakCommand(new CharacterId(3), ChatChannel.VIP, "moi aussi", "")))
                .isInstanceOf(SpeakResult.Unavailable.class);
        assertThat(other.received()).isEmpty();
    }

    @Test
    void channelsOfGroupsThatDoNotExistYetAreUnavailable() {
        PlayerCharacter speakerCharacter = character(1, "Seul", MAP_ID);
        enterGame.enterGame(speakerCharacter, new RecordingConnection());

        assertThat(speak.speak(new SpeakCommand(speakerCharacter.id(), ChatChannel.GUILD, "allo ?", "")))
                .isInstanceOf(SpeakResult.Unavailable.class);
    }

    @Test
    void theTeamChannelReachesOnlyTheFightersOfTheTeam() {
        RecordingConnection teammate = new RecordingConnection();
        RecordingConnection opponent = new RecordingConnection();
        PlayerCharacter speakerCharacter = character(1, "Meneur", MAP_ID);
        enterGame.enterGame(speakerCharacter, new RecordingConnection());
        enterGame.enterGame(character(2, "Allie", MAP_ID), teammate);
        PlayerCharacter opponentCharacter = character(3, "Rival", MAP_ID);
        enterGame.enterGame(opponentCharacter, opponent);
        opponent.received().clear();

        assertThat(speak.speak(new SpeakCommand(speakerCharacter.id(), ChatChannel.TEAM, "à gauche", "")))
                .isEqualTo(new SpeakResult.Sent(2));
        assertThat(teammate.received()).last().isEqualTo(new ChatNotification.ChatMessageReceived(
                ChatChannel.TEAM, speakerCharacter, new ChatText("à gauche"), ""));
        assertThat(opponent.received()).isEmpty();
        assertThat(speak.speak(new SpeakCommand(opponentCharacter.id(), ChatChannel.TEAM, "seul", "")))
                .as("not fighting").isInstanceOf(SpeakResult.Unavailable.class);
    }

    @Test
    void diceAreShownToTheChannelOneRollAtATime() {
        RecordingConnection neighbour = new RecordingConnection();
        PlayerCharacter roller = character(1, "Joueur", MAP_ID);
        enterGame.enterGame(roller, new RecordingConnection());
        enterGame.enterGame(character(2, "Voisin", MAP_ID), neighbour);
        RollDiceService dice = new RollDiceService(presence, new ChatAudience(presence, id -> List.of(),
                id -> List.of()), new SplittableRandom(7), clock);

        RollDiceResult result = dice.rollDice(roller.id(), ChatChannel.MAP, 2, 6);

        assertThat(result).isInstanceOfSatisfying(RollDiceResult.Rolled.class, rolled -> {
            assertThat(rolled.total()).isBetween(2, 12);
            assertThat(neighbour.received()).last().isEqualTo(
                    new ChatNotification.DiceRolled(ChatChannel.MAP, roller, new Dice(2, 6), rolled.total()));
        });
        clock.advance(Duration.ofSeconds(1));
        assertThat(dice.rollDice(roller.id(), ChatChannel.MAP, 1, 6))
                .isEqualTo(new RollDiceResult.Refused(RollDiceResult.Reason.TOO_SOON, 2));
        clock.advance(RollDiceService.DELAY);
        assertThat(dice.rollDice(roller.id(), ChatChannel.MAP, 1, 6)).isInstanceOf(RollDiceResult.Rolled.class);
        assertThat(dice.rollDice(roller.id(), ChatChannel.MAP, 0, 6))
                .isEqualTo(new RollDiceResult.Refused(RollDiceResult.Reason.TOO_FEW_DICE, 1));
        assertThat(dice.rollDice(roller.id(), ChatChannel.MAP, 1, 1001))
                .isEqualTo(new RollDiceResult.Refused(RollDiceResult.Reason.TOO_MANY_FACES, 1000));
        clock.advance(RollDiceService.DELAY);
        assertThat(dice.rollDice(roller.id(), ChatChannel.GUILD, 1, 6)).isEqualTo(new RollDiceResult.Unavailable());
    }
}
