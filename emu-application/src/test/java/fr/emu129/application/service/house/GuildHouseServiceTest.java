package fr.emu129.application.service.house;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryGuildRepository;
import fr.emu129.application.fake.InMemoryHouseChests;
import fr.emu129.application.fake.InMemoryHouses;
import fr.emu129.application.fake.InMemoryInteractiveObjects;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryOwnedHouses;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.SceneryMaps;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.house.GuildHouseUseCase;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.HouseEvent;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.exchange.HouseChests;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.guild.GuildTravel;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.world.Scenery;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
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
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.guild.GuildLevels;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.house.AccessCode;
import fr.emu129.domain.house.GuildShare;
import fr.emu129.domain.house.House;
import fr.emu129.domain.house.HouseChest;
import fr.emu129.domain.house.HouseRight;
import fr.emu129.domain.house.HouseRights;
import fr.emu129.domain.house.OwnedHouse;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.HouseDoor;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;
import fr.emu129.domain.world.Skill;

/** Une maison verrouillée et son propriétaire, un compagnon de sa guilde et un étranger devant la porte. */
class GuildHouseServiceTest {

    private static final int STREET = 30;
    private static final int HALL = 1524;
    private static final int OTHER_HALL = 1600;
    private static final int TAVERN = 1700;
    private static final int HOUSE = 68;
    private static final int OTHER_HOUSE = 69;
    private static final int DOOR = 309;
    private static final int CHEST = 200;
    private static final int INSIDE = 370;
    private static final int WORKSHOP_SKILL = 24;
    private static final AccessCode CODE = new AccessCode("12______");
    private static final int OWNER = 0;
    private static final int GUILDMATE = 1;
    private static final int STRANGER = 2;
    private static final ItemTemplate POTION = new ItemTemplate(GuildTravel.HOUSE_POTION, "Potion de Foyer de Guilde",
            43, ItemSuperType.CONSUMABLE, 1, 1, 1, List.of());

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, new TestClock()));
    private final ExchangeService exchanges = new ExchangeService(presence, maps,
            new MapPopulations(new InMemoryNpcRepository(), new InMemoryMonsterRepository(),
                    new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1))),
            new InMemoryItemTemplates().save(POTION), inventories, new InMemoryBankRepository(),
            new SplittableRandom(7));
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events, characters,
            new MapPosition(STREET, 100));
    private final InMemoryHouses houses = new InMemoryHouses()
            .house(new House(HOUSE, 100_000), HALL).house(new House(OTHER_HOUSE, 100_000), OTHER_HALL)
            .door(new HouseDoor(new MapPosition(STREET, DOOR), HOUSE, Optional.of(new MapPosition(HALL, INSIDE))));
    private final InMemoryOwnedHouses owned = new InMemoryOwnedHouses();
    private final InMemoryHouseChests chests = new InMemoryHouseChests();
    private final TeleportService teleport = new TeleportService(presence, maps, characters, events);
    private final InMemoryGuildRepository guilds = new InMemoryGuildRepository();
    private final GuildDirectory directory = new GuildDirectory(guilds, characters, new FixedExperience(), 2);
    private final Scenery scenery = new Scenery(maps, new InMemoryInteractiveObjects().graphic(6700, 70)
            .graphic(7350, 85).graphic(7000, 13).skill(new Skill(84, 70, Skill.BASIC_JOB_ID))
            .skill(new Skill(104, 85, Skill.BASIC_JOB_ID)).skill(new Skill(WORKSHOP_SKILL, 13, 11)));
    private final HouseService doors = new HouseService(presence, accounts, houses, owned, chests,
            new HouseChests(exchanges, chests, inventories), scenery, teleport, directory);
    private final GuildHouseService service = new GuildHouseService(doors, houses, owned, directory,
            new GuildTravel(presence, maps, inventories, teleport), maps, scenery);
    private final HouseRest rest = new HouseRest(mapId -> mapId == HALL || mapId == TAVERN, houses, owned, directory);
    private final List<PlayerCharacter> players = new ArrayList<>();
    private final List<RecordingConnection> connections = new ArrayList<>();
    private final Guild bouftous;

    GuildHouseServiceTest() {
        maps.saveAll(List.of(map(STREET, 6700, DOOR), map(HALL, 7350, CHEST), map(OTHER_HALL, 7000, CHEST),
                map(TAVERN, 7350, CHEST)));
        bouftous = guilds.add(new GuildName("Les Bouftous"), new GuildEmblem(9, 255, 36, 0))
                .withExperience(new GuildLevels(new FixedExperience().load()).floorOf(10));
        guilds.update(bouftous);
        for (String name : List.of("Proprio", "Compagnon", "Etranger")) {
            enter(name);
        }
        guilds.addMember(bouftous.id(), GuildMember.leader(id(OWNER)));
        guilds.addMember(bouftous.id(), GuildMember.newcomer(id(GUILDMATE)));
        owned.save(OwnedHouse.boughtBy(players.get(OWNER).accountId(), HOUSE).withCode(CODE));
        move(OWNER, HALL);
        clear();
    }

    private static GameMap map(int id, int gfxId, int cell) {
        StringBuilder cells = new StringBuilder("HhGaeaaaaa".repeat(479));
        SceneryMaps.placeObject(cells, cell, gfxId);
        return new GameMap(id, "v", "", 15, 17, new MapCoordinates(4, -7, 1), cells.toString());
    }

    private void enter(String name) {
        AccountId account = accounts.add(new AccountDraft(new Username(name.toLowerCase()), new PasswordHash("hash"),
                name + "-compte", new SecretChallenge("Qui ?", "moi"), 0)).id();
        players.add(characters.add(new CharacterDraft(account, new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(20), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(STREET, 100))));
        connections.add(new RecordingConnection());
        enterGame.enterGame(players.getLast(), connections.getLast());
    }

    private CharacterId id(int index) {
        return players.get(index).id();
    }

    private void move(int index, int mapId) {
        teleport.teleport(id(index), mapId, OptionalInt.empty());
    }

    private int mapOf(int index) {
        return presence.find(id(index)).orElseThrow().mapId();
    }

    private void clear() {
        connections.forEach(connection -> connection.received().clear());
    }

    private List<HouseEvent> news(int index) {
        List<GameNotification> received = connections.get(index).received();
        List<HouseEvent> news = received.stream().filter(CharacterNotification.HouseChanged.class::isInstance)
                .map(notification -> ((CharacterNotification.HouseChanged) notification).event()).toList();
        received.clear();
        return news;
    }

    private static HouseRights rights(HouseRight... rights) {
        int mask = 0;
        for (HouseRight right : rights) {
            mask |= right.bit();
        }
        return new HouseRights(mask);
    }

    private void shareWith(HouseRight... rights) {
        service.share(id(OWNER));
        service.grant(id(OWNER), rights(rights));
        clear();
    }

    private Optional<GuildIdentity> emblemSeenBy(int index) {
        return doors.signsAround(id(index)).getFirst().guild();
    }

    // ------------------------------------------------------------------ partager

    @Test
    void theOwnerSharesHisHouseFromInside() {
        service.showShare(id(OWNER));
        service.share(id(OWNER));
        service.grant(id(OWNER), rights(HouseRight.REST));
        service.unshare(id(OWNER));

        assertThat(news(OWNER)).containsExactly(
                new HouseEvent.GuildShareShown(HOUSE, Optional.empty(), HouseRights.NONE),
                new HouseEvent.GuildShareShown(HOUSE, Optional.of(bouftous.identity()), HouseRights.NONE),
                new HouseEvent.GuildShareShown(HOUSE, Optional.of(bouftous.identity()), rights(HouseRight.REST)),
                new HouseEvent.GuildShareShown(HOUSE, Optional.empty(), HouseRights.NONE));
        assertThat(owned.find(HOUSE).orElseThrow().code()).as("its code stays").isEqualTo(CODE);
    }

    @Test
    void nobodyElseSharesIt() {
        move(GUILDMATE, HALL);
        clear();
        service.share(id(GUILDMATE));
        service.showShare(id(GUILDMATE));
        assertThat(news(GUILDMATE)).isEmpty();

        move(OWNER, STREET);
        clear();
        service.share(id(OWNER));
        assertThat(news(OWNER)).as("only from inside").isEmpty();
        assertThat(owned.find(HOUSE).orElseThrow().share()).isEmpty();
    }

    @Test
    void sharingNeedsAValidGuildWithRoom() {
        owned.save(OwnedHouse.boughtBy(players.get(GUILDMATE).accountId(), OTHER_HOUSE)
                .withShare(Optional.of(new GuildShare(bouftous.id(), HouseRights.NONE))));
        service.share(id(OWNER));
        assertThat(news(OWNER)).as("one house every ten levels, and the window shows the truth").containsExactly(
                new HouseEvent.GuildHouseLimitReached(),
                new HouseEvent.GuildShareShown(HOUSE, Optional.empty(), HouseRights.NONE));

        guilds.removeMember(id(GUILDMATE));
        service.share(id(OWNER));
        assertThat(news(OWNER)).as("too few members").contains(new HouseEvent.GuildRequired());
        assertThat(owned.find(HOUSE).orElseThrow().share()).isEmpty();
    }

    // ------------------------------------------------------------------ ce que la guilde y fait

    @Test
    void theEmblemShowsToWhomTheOwnerChose() {
        shareWith();
        assertThat(emblemSeenBy(GUILDMATE)).isEmpty();
        service.grant(id(OWNER), rights(HouseRight.EMBLEM_FOR_GUILD));

        assertThat(news(GUILDMATE)).containsExactly(new HouseEvent.SignShown(HOUSE, Optional.of("Proprio-compte"),
                false, Optional.of(bouftous.identity())));
        assertThat(news(STRANGER)).containsExactly(new HouseEvent.SignShown(HOUSE, Optional.of("Proprio-compte"),
                false, Optional.empty()));
        service.grant(id(OWNER), rights(HouseRight.EMBLEM_FOR_OTHERS));
        assertThat(emblemSeenBy(GUILDMATE)).isEmpty();
        assertThat(emblemSeenBy(STRANGER)).contains(bouftous.identity());
    }

    @Test
    void theDoorOpensToTheGuildAndClosesToOthers() {
        shareWith();
        doors.use(id(GUILDMATE), DOOR, HouseService.ENTER);
        assertThat(news(GUILDMATE)).as("the code still holds").containsExactly(new HouseEvent.CodeRequested(false));

        service.grant(id(OWNER), rights(HouseRight.ENTER_WITHOUT_CODE));
        clear();
        doors.use(id(STRANGER), DOOR, HouseService.ENTER);
        assertThat(news(STRANGER)).containsExactly(new HouseEvent.CodeRequested(false));
        service.grant(id(OWNER), rights(HouseRight.ENTER_WITHOUT_CODE, HouseRight.OTHERS_KEPT_OUT));
        clear();
        doors.enterCode(id(STRANGER), "12______");
        assertThat(news(STRANGER)).as("even with the code").contains(new HouseEvent.AccessDenied());
        doors.use(id(STRANGER), DOOR, HouseService.ENTER);
        assertThat(news(STRANGER)).containsExactly(new HouseEvent.AccessDenied());
        assertThat(mapOf(STRANGER)).isEqualTo(STREET);

        doors.use(id(GUILDMATE), DOOR, HouseService.ENTER);
        assertThat(mapOf(GUILDMATE)).isEqualTo(HALL);
    }

    @Test
    void theChestsFollowTheirOwnRights() {
        shareWith(HouseRight.CHESTS_CLOSED_TO_OTHERS);
        move(GUILDMATE, HALL);
        move(STRANGER, HALL);
        clear();
        doors.use(id(STRANGER), CHEST, HouseService.OPEN_CHEST);
        assertThat(news(STRANGER)).containsExactly(new HouseEvent.AccessDenied());

        HouseChest chest = chests.find(new MapPosition(HALL, CHEST)).orElseThrow();
        chests.updateCode(chest.id(), CODE);
        doors.use(id(GUILDMATE), CHEST, HouseService.OPEN_CHEST);
        assertThat(news(GUILDMATE)).containsExactly(new HouseEvent.CodeRequested(false));
        service.grant(id(OWNER), rights(HouseRight.OPEN_CHESTS_WITHOUT_CODE));
        clear();
        doors.use(id(GUILDMATE), CHEST, HouseService.OPEN_CHEST);
        assertThat(news(GUILDMATE)).singleElement().isInstanceOf(HouseEvent.ChestOpened.class);
    }

    @Test
    void itRestsOnlyThoseItWelcomes() {
        shareWith();
        assertThat(rest.isComfortableFor(at(OWNER, HALL))).isTrue();
        assertThat(rest.isComfortableFor(at(GUILDMATE, HALL))).isFalse();
        service.grant(id(OWNER), rights(HouseRight.REST));
        assertThat(rest.isComfortableFor(at(GUILDMATE, HALL))).isTrue();
        assertThat(rest.isComfortableFor(at(STRANGER, HALL))).isFalse();
        assertThat(rest.isComfortableFor(at(STRANGER, TAVERN))).as("a tavern welcomes everyone").isTrue();
        assertThat(rest.isComfortableFor(at(STRANGER, STREET))).isFalse();
    }

    private PlayerCharacter at(int index, int mapId) {
        return players.get(index).movedTo(new MapPosition(mapId, 100));
    }

    @Test
    void aPotionBringsTheGuildInside() {
        shareWith();
        service.travel(id(GUILDMATE), HOUSE);
        assertThat(news(GUILDMATE)).containsExactly(new HouseEvent.TravelForbidden());
        service.travel(id(STRANGER), HOUSE);
        assertThat(news(STRANGER)).containsExactly(new HouseEvent.GuildRequired());
        service.grant(id(OWNER), rights(HouseRight.TELEPORT));
        clear();
        service.travel(id(GUILDMATE), HOUSE);
        assertThat(news(GUILDMATE)).containsExactly(new HouseEvent.OutOfHousePotion());

        inventories.give(id(GUILDMATE), POTION, 1, List.of());
        service.travel(id(GUILDMATE), HOUSE);
        assertThat(mapOf(GUILDMATE)).isEqualTo(HALL);
        assertThat(inventories.of(id(GUILDMATE)).items()).isEmpty();
    }

    // ------------------------------------------------------------------ la vie de la guilde

    @Test
    void theGuildWindowListsItsHousesAndTheirWorkshops() {
        shareWith(HouseRight.REST);
        guilds.update(bouftous.withExperience(new GuildLevels(new FixedExperience().load()).floorOf(20)));
        owned.save(OwnedHouse.boughtBy(players.get(GUILDMATE).accountId(), OTHER_HOUSE)
                .withShare(Optional.of(new GuildShare(bouftous.id(), HouseRights.NONE))));

        assertThat(service.housesOf(id(GUILDMATE))).containsExactlyInAnyOrder(
                new GuildHouseUseCase.GuildHouse(HOUSE, "Proprio-compte", new MapCoordinates(4, -7, 1), List.of(),
                        rights(HouseRight.REST)),
                new GuildHouseUseCase.GuildHouse(OTHER_HOUSE, "Compagnon-compte", MapCoordinates.UNKNOWN, List.of(WORKSHOP_SKILL),
                        HouseRights.NONE));
        assertThat(service.housesOf(id(STRANGER))).isEmpty();
    }

    @Test
    void theShareEndsWithTheOwnersMembership() {
        shareWith(HouseRight.EMBLEM_FOR_OTHERS);
        guilds.removeMember(id(GUILDMATE));
        service.leaveGuild(bouftous.id());
        assertThat(owned.find(HOUSE).orElseThrow().share()).as("someone else left").isPresent();

        guilds.removeMember(id(OWNER));
        service.leaveGuild(bouftous.id());
        assertThat(owned.find(HOUSE).orElseThrow().share()).isEmpty();
        assertThat(emblemSeenBy(STRANGER)).isEmpty();
    }

    @Test
    void theShareEndsWithTheGuild() {
        shareWith(HouseRight.EMBLEM_FOR_OTHERS);
        service.release(bouftous);
        assertThat(owned.find(HOUSE).orElseThrow().share()).isEmpty();
        assertThat(news(STRANGER)).containsExactly(new HouseEvent.SignShown(HOUSE, Optional.of("Proprio-compte"),
                false, Optional.empty()));
    }
}
