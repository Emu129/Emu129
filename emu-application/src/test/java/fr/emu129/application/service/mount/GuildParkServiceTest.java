package fr.emu129.application.service.mount;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAuctionRepository;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryGuildRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryLaidObjectRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryMountBagRepository;
import fr.emu129.application.fake.InMemoryMountCatalog;
import fr.emu129.application.fake.InMemoryMountRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryOwnedParks;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.mount.MountUseCase.MoveResult;
import fr.emu129.application.port.in.mount.MountUseCase.ParkOpening;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MountMessage;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.port.out.ParkSign;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.exchange.EstatePayments;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.guild.GuildTravel;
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
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildLevels;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.guild.GuildRight;
import fr.emu129.domain.guild.GuildRights;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.mount.BreedingItem;
import fr.emu129.domain.mount.BreedingItemKind;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.OwnedPark;
import fr.emu129.domain.mount.ParkSale;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;

/** Deux guildes devant un enclos à vendre, et un passant sans guilde. */
class GuildParkServiceTest {

    private static final int PARK_MAP = 2209;
    private static final int SECOND_PARK_MAP = 2210;
    private static final int PUBLIC_MAP = 8743;
    private static final int FIELD = 7411;
    private static final int BARRIER = 605;
    private static final long PRICE = 590_000;
    private static final long PURSE = 1_000_000;
    private static final int LEADER = 0;
    private static final int MEMBER = 1;
    private static final int RIVAL = 2;
    private static final int PASSERBY = 3;
    private static final ItemTemplate POTION = new ItemTemplate(GuildTravel.PARK_POTION, "Potion d'enclos de Guilde",
            43, ItemSuperType.CONSUMABLE, 1, 1, 1, List.of());
    private static final ItemTemplate CERTIFICATE = new ItemTemplate(7808, "Dragodinde Ebène", 97,
            ItemSuperType.CONSUMABLE, 60, 1, 1, List.of());
    private static final ItemTemplate STROKER_ITEM = new ItemTemplate(7738, "Caresseur", 93,
            ItemSuperType.CONSUMABLE, 1, 1, 1, List.of());
    private static final BreedingItem STROKER = new BreedingItem(7738, BreedingItemKind.STROKER, 500);
    private static final MountModel EBONY = new MountModel(3, "Dragodinde Ebène", 7808, List.of());

    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryInventoryRepository items = new InMemoryInventoryRepository();
    private final InMemoryBankRepository banks = new InMemoryBankRepository();
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(POTION, CERTIFICATE, STROKER_ITEM);
    private final InMemoryMountRepository mountRepository = new InMemoryMountRepository();
    private final InMemoryMountCatalog catalog = new InMemoryMountCatalog().with(EBONY).with(STROKER)
            .with(new MountPark(PARK_MAP, BARRIER, 2, 567, PRICE, Map.of()))
            .with(new MountPark(SECOND_PARK_MAP, BARRIER, 2, 567, PRICE, Map.of()))
            .with(new MountPark(PUBLIC_MAP, BARRIER, 5, 567, Map.of()));
    private final Inventories inventories = new Inventories(items, characters, presence, new FixedExperience(),
            new Lives(characters, presence, clock), mountRepository);
    private final RecordingEventPublisher publisher = new RecordingEventPublisher();
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, publisher, characters,
            new MapPosition(PARK_MAP, 311));
    private final TeleportService teleport = new TeleportService(presence, maps, characters, publisher);
    private final InMemoryGuildRepository guilds = new InMemoryGuildRepository();
    private final GuildDirectory directory = new GuildDirectory(guilds, characters, new FixedExperience(), 1);
    private final InMemoryOwnedParks owned = new InMemoryOwnedParks();
    private final MountService mounts = new MountService(presence, mountRepository, catalog, templates, inventories,
            banks, new InMemoryAuctionRepository(), new InMemoryMountBagRepository(), new SplittableRandom(3),
            new Paddocks(presence, maps, characters, mountRepository, catalog, new InMemoryLaidObjectRepository(),
                    new SplittableRandom(4), clock), new ParkAccess(owned, directory), clock);
    private final ExchangeService exchanges = new ExchangeService(presence, maps,
            new MapPopulations(new InMemoryNpcRepository(), new InMemoryMonsterRepository(),
                    new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1))),
            templates, inventories, banks, new SplittableRandom(7));
    private final GuildParkService service = new GuildParkService(presence, catalog, owned, directory, mounts,
            new EstatePayments(exchanges, inventories), new GuildTravel(presence, maps, inventories, teleport));
    private final List<PlayerCharacter> players = new ArrayList<>();
    private final List<RecordingConnection> connections = new ArrayList<>();
    private final Guild bouftous;
    private final Guild rivals;

    GuildParkServiceTest() {
        for (int mapId : List.of(PARK_MAP, SECOND_PARK_MAP, PUBLIC_MAP, FIELD)) {
            // Mouvement 5 partout : toute la carte est du sol d'enclos.
            maps.saveAll(List.of(new GameMap(mapId, "v", "", 15, 17, new MapCoordinates(4, -7, 1),
                    "HhOaeaaaaa".repeat(479))));
        }
        for (String name : List.of("Meneur", "Membre", "Rival", "Passant")) {
            players.add(characters.add(new CharacterDraft(new AccountId(players.size() + 1), new CharacterName(name),
                    Breed.IOP, Gender.MALE, new Level(60), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(PURSE),
                    new MapPosition(PARK_MAP, 100))));
            connections.add(new RecordingConnection());
        }
        bouftous = guild("Les Bouftous", 255, 10);
        rivals = guild("Les Rivaux", 254, 10);
        guilds.addMember(bouftous.id(), GuildMember.leader(id(LEADER)));
        guilds.addMember(bouftous.id(), GuildMember.newcomer(id(MEMBER)));
        guilds.addMember(rivals.id(), GuildMember.leader(id(RIVAL)));
        for (int i = 0; i < players.size(); i++) {
            enterGame.enterGame(players.get(i), connections.get(i));
        }
        clear();
    }

    private Guild guild(String name, int color, int level) {
        Guild guild = guilds.add(new GuildName(name), new GuildEmblem(9, color, 36, 0))
                .withExperience(new GuildLevels(new FixedExperience().load()).floorOf(level));
        guilds.update(guild);
        return guild;
    }

    private CharacterId id(int index) {
        return players.get(index).id();
    }

    private void clear() {
        connections.forEach(connection -> connection.received().clear());
    }

    private List<MountNotice> news(int index) {
        List<GameNotification> received = connections.get(index).received();
        List<MountNotice> news = received.stream().filter(CharacterNotification.MountChanged.class::isInstance)
                .map(notification -> ((CharacterNotification.MountChanged) notification).notice()).toList();
        received.clear();
        return news;
    }

    private static MountNotice told(MountMessage message, String... parameters) {
        return new MountNotice.Told(message, parameters);
    }

    private long kamasOf(int index) {
        return inventories.kamasOf(id(index)).orElseThrow().amount();
    }

    private void grant(int index, GuildRight... rights) {
        int mask = 0;
        for (GuildRight right : rights) {
            mask |= right.bit();
        }
        guilds.updateMember(new GuildMember(id(index), 5, GuildRights.granted(mask), 0, 0));
    }

    private void buy(int buyer, long price) {
        service.use(id(buyer), GuildParkService.BUY);
        service.buy(id(buyer), price);
    }

    /** Les Bouftous possèdent l'enclos, dont le meneur et le membre se servent. */
    private void settle(GuildRight... memberRights) {
        owned.save(new OwnedPark(PARK_MAP, bouftous.id(), 0));
        grant(MEMBER, memberRights);
    }

    private void putOnSale(long price) {
        service.use(id(LEADER), GuildParkService.SELL);
        service.setPrice(id(LEADER), price);
        clear();
    }

    private Mount roaming(int owner) {
        Mount mount = mountRepository.create(id(owner), EBONY, Gender.MALE, MountPlace.CERTIFICATE)
                .stabledIn(PARK_MAP, id(owner)).named("Fulgur");
        mountRepository.update(mount);
        assertThat(mounts.openPark(id(owner))).isInstanceOf(ParkOpening.Opened.class);
        assertThat(mounts.move(id(owner), MountPlace.STABLE, MountPlace.PARK, mount.id())).isEqualTo(MoveResult.MOVED);
        clear();
        return mount;
    }

    private Mount reload(Mount mount) {
        return mountRepository.findById(mount.id()).orElseThrow();
    }

    // ------------------------------------------------------------------ achat et vente

    @Test
    void theLeaderBuysAFreeParkForTheGuild() {
        assertThat(service.signHere(id(PASSERBY)).orElseThrow().guild()).isEmpty();
        assertThat(service.signHere(id(PASSERBY)).orElseThrow().salePrice()).isEqualTo(PRICE);

        service.use(id(LEADER), GuildParkService.BUY);
        assertThat(news(LEADER)).containsExactly(new MountNotice.ParkSaleOpened(PARK_MAP, PRICE));
        service.buy(id(LEADER), PRICE);

        ParkSign sign = new ParkSign(catalog.findPark(PARK_MAP).orElseThrow(), Optional.of(bouftous.identity()), 0);
        assertThat(news(LEADER)).containsExactly(new MountNotice.ParkSaleClosed(), new MountNotice.ParkSignShown(sign));
        assertThat(news(PASSERBY)).as("everyone in front of it").containsExactly(new MountNotice.ParkSignShown(sign));
        assertThat(service.signHere(id(PASSERBY))).contains(sign);
        assertThat(kamasOf(LEADER)).isEqualTo(PURSE - PRICE);
        assertThat(owned.find(PARK_MAP)).contains(new OwnedPark(PARK_MAP, bouftous.id(), 0));
        assertThat(service.parksOf(id(MEMBER))).singleElement()
                .satisfies(park -> assertThat(park.park().mapId()).isEqualTo(PARK_MAP));
        assertThat(service.parksOf(id(RIVAL))).isEmpty();
    }

    @Test
    void onlyALeaderWithRoomAndKamasBuys() {
        service.use(id(PASSERBY), GuildParkService.BUY);
        assertThat(news(PASSERBY)).containsExactly(told(MountMessage.GUILD_REQUIRED));
        service.use(id(MEMBER), GuildParkService.BUY);
        assertThat(news(MEMBER)).containsExactly(told(MountMessage.LEADER_BUYS));

        owned.save(new OwnedPark(SECOND_PARK_MAP, bouftous.id(), 0));
        service.use(id(LEADER), GuildParkService.BUY);
        assertThat(news(LEADER)).as("one park every ten levels").containsExactly(told(MountMessage.PARK_LIMIT));

        inventories.setKamas(id(RIVAL), new Kamas(PRICE - 1));
        clear();
        buy(RIVAL, PRICE);
        assertThat(news(RIVAL)).contains(told(MountMessage.NOT_ENOUGH_KAMAS));
        assertThat(owned.find(PARK_MAP)).isEmpty();

        teleport.teleport(id(RIVAL), PUBLIC_MAP, OptionalInt.empty());
        clear();
        service.use(id(RIVAL), GuildParkService.BUY);
        service.use(id(RIVAL), GuildParkService.SELL);
        assertThat(news(RIVAL)).containsExactly(told(MountMessage.PUBLIC_PARK_NOT_BOUGHT),
                told(MountMessage.PUBLIC_PARK_NOT_SOLD));
    }

    @Test
    void nothingIsBoughtWithoutTheWindowNorFromElsewhere() {
        service.buy(id(LEADER), PRICE);
        assertThat(owned.find(PARK_MAP)).isEmpty();

        service.use(id(LEADER), GuildParkService.BUY);
        teleport.teleport(id(LEADER), SECOND_PARK_MAP, OptionalInt.empty());
        service.buy(id(LEADER), PRICE);
        assertThat(owned.findByGuild(bouftous.id())).isEmpty();
        assertThat(kamasOf(LEADER)).isEqualTo(PURSE);
    }

    @Test
    void anotherGuildBuysAParkOnSaleAndTheSellerIsPaidAtTheBank() {
        settle(GuildRight.USE_MOUNT_PARKS);
        service.use(id(RIVAL), GuildParkService.BUY);
        assertThat(news(RIVAL)).containsExactly(told(MountMessage.PARK_NOT_FOR_SALE));
        service.use(id(RIVAL), GuildParkService.SELL);
        assertThat(news(RIVAL)).containsExactly(told(MountMessage.PARK_NOT_YOURS_TO_SELL));
        service.use(id(MEMBER), GuildParkService.SELL);
        assertThat(news(MEMBER)).containsExactly(told(MountMessage.MISSING_RIGHT));

        Mount mount = roaming(MEMBER);
        putOnSale(700_000);
        buy(RIVAL, 600_000);
        assertThat(owned.find(PARK_MAP).orElseThrow().guildId()).as("the price he read is no longer the price")
                .isEqualTo(bouftous.id());
        clear();
        buy(RIVAL, 700_000);

        assertThat(owned.find(PARK_MAP)).contains(new OwnedPark(PARK_MAP, rivals.id(), 0));
        assertThat(kamasOf(RIVAL)).isEqualTo(PURSE - 700_000);
        assertThat(banks.load(players.get(LEADER).accountId()).kamas()).isEqualTo(new Kamas(700_000));
        assertThat(news(LEADER)).contains(new MountNotice.ParkSold(new ParkSale(700_000, "Les Rivaux")));
        assertThat(news(MEMBER)).contains(told(MountMessage.STABLED_BY_SALE, "Fulgur"));
        assertThat(reload(mount).place()).isEqualTo(MountPlace.STABLE);
        assertThat(mounts.openPark(id(MEMBER))).isInstanceOf(ParkOpening.Refused.class);
        assertThat(news(MEMBER)).containsExactly(told(MountMessage.WRONG_GUILD));

        teleport.teleport(id(MEMBER), PUBLIC_MAP, OptionalInt.empty());
        ParkOpening.Opened elsewhere = (ParkOpening.Opened) mounts.openPark(id(MEMBER));
        assertThat(elsewhere.stable()).as("it waits for him in the next stable")
                .extracting(sheet -> sheet.mount().id()).containsExactly(mount.id());
    }

    @Test
    void anAbsentLeaderLearnsTheSaleWhenHeComesBack() {
        settle();
        putOnSale(700_000);
        presence.remove(id(LEADER));
        buy(RIVAL, 700_000);

        enterGame.enterGame(players.get(LEADER), connections.get(LEADER));
        clear();
        service.welcome(id(LEADER));
        service.welcome(id(LEADER));
        assertThat(news(LEADER)).containsExactly(new MountNotice.ParkSold(new ParkSale(700_000, "Les Rivaux")));
    }

    @Test
    void theLeaderWithdrawsAParkFromSaleAndCannotAskTooMuch() {
        settle();
        putOnSale(700_000);
        assertThat(service.signHere(id(RIVAL)).orElseThrow().salePrice()).isEqualTo(700_000);

        service.use(id(LEADER), GuildParkService.CHANGE_PRICE);
        service.setPrice(id(LEADER), OwnedPark.MAX_SALE_PRICE + 1);
        assertThat(owned.find(PARK_MAP).orElseThrow().salePrice()).isEqualTo(700_000);
        putOnSale(0);
        assertThat(owned.find(PARK_MAP).orElseThrow().salePrice()).isZero();
        assertThat(owned.find(PARK_MAP).orElseThrow().guildId()).isEqualTo(bouftous.id());
    }

    // ------------------------------------------------------------------ droits

    @Test
    void theStableOpensOnlyToMembersWithTheRight() {
        settle();
        assertThat(mounts.openPark(id(MEMBER))).isInstanceOf(ParkOpening.Refused.class);
        assertThat(news(MEMBER)).containsExactly(told(MountMessage.MISSING_RIGHT));
        mounts.openPark(id(RIVAL));
        assertThat(news(RIVAL)).containsExactly(told(MountMessage.WRONG_GUILD));

        grant(MEMBER, GuildRight.USE_MOUNT_PARKS);
        assertThat(mounts.openPark(id(MEMBER))).isInstanceOf(ParkOpening.Opened.class);
        assertThat(mounts.openPark(id(LEADER))).as("the leader has every right").isInstanceOf(ParkOpening.Opened.class);
    }

    @Test
    void theGuildSharesTheRoomOfItsPark() {
        settle(GuildRight.USE_MOUNT_PARKS);
        roaming(LEADER);
        roaming(MEMBER);
        Mount third = mountRepository.create(id(MEMBER), EBONY, Gender.MALE, MountPlace.CERTIFICATE)
                .stabledIn(PARK_MAP, id(MEMBER));
        mountRepository.update(third);

        assertThat(mounts.move(id(MEMBER), MountPlace.STABLE, MountPlace.PARK, third.id()))
                .isEqualTo(MoveResult.REFUSED);
        assertThat(news(MEMBER)).contains(told(MountMessage.PARK_FULL));
    }

    @Test
    void aManagerPutsTheMountOfAnotherInHisStable() {
        settle(GuildRight.USE_MOUNT_PARKS);
        Mount leaders = roaming(LEADER);
        ParkOpening.Opened opened = (ParkOpening.Opened) mounts.openPark(id(MEMBER));
        assertThat(opened.parked()).isEmpty();
        assertThat(mounts.move(id(MEMBER), MountPlace.PARK, MountPlace.STABLE, leaders.id()))
                .isEqualTo(MoveResult.REFUSED);
        assertThat(mounts.describeParked(id(MEMBER), leaders.id())).isEmpty();

        grant(MEMBER, GuildRight.USE_MOUNT_PARKS, GuildRight.MANAGE_OTHER_MOUNTS);
        opened = (ParkOpening.Opened) mounts.openPark(id(MEMBER));
        assertThat(opened.parked()).extracting(sheet -> sheet.mount().id()).containsExactly(leaders.id());
        assertThat(mounts.describeParked(id(MEMBER), leaders.id())).isPresent();
        assertThat(mounts.move(id(MEMBER), MountPlace.PARK, MountPlace.EQUIPPED, leaders.id()))
                .as("he does not take it").isEqualTo(MoveResult.REFUSED);
        clear();
        assertThat(mounts.move(id(MEMBER), MountPlace.PARK, MountPlace.STABLE, leaders.id()))
                .isEqualTo(MoveResult.MOVED);

        assertThat(reload(leaders).place()).isEqualTo(MountPlace.STABLE);
        assertThat(reload(leaders).owner()).isEqualTo(id(LEADER));
        assertThat(news(LEADER)).contains(told(MountMessage.STABLED_BY_GUILDMATE, "Fulgur", "4,-7", "Membre"));
    }

    @Test
    void onlyThoseWhoArrangeLayAndTakeBackObjects() {
        settle(GuildRight.USE_MOUNT_PARKS);
        Item stroker = items.add(id(MEMBER), new ItemDraft(STROKER_ITEM, 3, Optional.empty(), List.of()));
        mounts.useBreedingItem(id(MEMBER), stroker.id().value(), OptionalInt.of(320));
        assertThat(news(MEMBER)).containsExactly(told(MountMessage.MISSING_RIGHT));

        grant(MEMBER, GuildRight.ARRANGE_MOUNT_PARKS);
        for (int cell : List.of(320, 350, 380)) {
            mounts.useBreedingItem(id(MEMBER), stroker.id().value(), OptionalInt.of(cell));
        }
        assertThat(service.parksOf(id(MEMBER)).getFirst().laidObjects()).as("as many as its size").isEqualTo(2);

        clear();
        mounts.removeLaidObject(id(RIVAL), 320);
        assertThat(news(RIVAL)).containsExactly(told(MountMessage.PARK_NOT_YOURS));
        mounts.removeLaidObject(id(LEADER), 320);
        assertThat(service.parksOf(id(MEMBER)).getFirst().laidObjects()).isEqualTo(1);
        assertThat(inventories.of(id(LEADER)).items()).as("whoever laid it")
                .anyMatch(item -> item.template().id() == STROKER_ITEM.id());
    }

    // ------------------------------------------------------------------ la vie de la guilde

    @Test
    void whoeverLeavesTheGuildTakesHisMountsOut() {
        settle(GuildRight.USE_MOUNT_PARKS);
        Mount mount = roaming(MEMBER);
        guilds.removeMember(id(MEMBER));
        service.leaveGuild(id(MEMBER));

        assertThat(reload(mount).place()).isEqualTo(MountPlace.STABLE);
        assertThat(mounts.lookAtPark(id(PASSERBY)).mounts()).isEmpty();
    }

    @Test
    void aGuildThatEndsLosesItsParks() {
        settle(GuildRight.USE_MOUNT_PARKS);
        Mount mount = roaming(MEMBER);
        service.release(bouftous);

        assertThat(owned.find(PARK_MAP)).isEmpty();
        assertThat(reload(mount).place()).isEqualTo(MountPlace.STABLE);
        assertThat(news(PASSERBY)).contains(new MountNotice.ParkSignShown(
                new ParkSign(catalog.findPark(PARK_MAP).orElseThrow(), Optional.empty(), PRICE)));
    }

    @Test
    void aPotionBringsAMemberToHisPark() {
        settle();
        teleport.teleport(id(MEMBER), FIELD, OptionalInt.empty());
        clear();
        service.travel(id(MEMBER), PARK_MAP);
        assertThat(news(MEMBER)).containsExactly(told(MountMessage.MISSING_RIGHT));
        grant(MEMBER, GuildRight.USE_MOUNT_PARKS);
        service.travel(id(MEMBER), PARK_MAP);
        assertThat(news(MEMBER)).containsExactly(told(MountMessage.OUT_OF_PARK_POTION));
        service.travel(id(MEMBER), SECOND_PARK_MAP);
        assertThat(news(MEMBER)).as("not a park of his guild").containsExactly(told(MountMessage.GUILD_REQUIRED));

        inventories.give(id(MEMBER), POTION, 2, List.of());
        maps.restrict(FIELD, new MapCapabilities(8));
        service.travel(id(MEMBER), PARK_MAP);
        assertThat(presence.find(id(MEMBER)).orElseThrow().mapId()).isEqualTo(FIELD);
        maps.restrict(FIELD, MapCapabilities.NONE);
        service.travel(id(MEMBER), PARK_MAP);
        service.travel(id(MEMBER), PARK_MAP);

        assertThat(presence.find(id(MEMBER)).orElseThrow().mapId()).isEqualTo(PARK_MAP);
        assertThat(inventories.of(id(MEMBER)).items()).as("already there: only one is drunk").singleElement()
                .satisfies(potion -> assertThat(potion.quantity()).isEqualTo(1));
    }
}
