package fr.emu129.application.service.mount;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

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
import fr.emu129.application.fake.InMemoryMountBagRepository;
import fr.emu129.application.fake.InMemoryMountCatalog;
import fr.emu129.application.fake.InMemoryMountRepository;
import fr.emu129.application.fake.InMemoryOwnedParks;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.mount.MountUseCase.MoveResult;
import fr.emu129.application.port.in.mount.MountUseCase.ParkOpening;
import fr.emu129.application.port.in.mount.MountUseCase.RideResult;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MountMessage;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.achievement.Deed;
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
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.mount.Ancestry;
import fr.emu129.domain.mount.Breeding;
import fr.emu129.domain.mount.BreedingItem;
import fr.emu129.domain.mount.BreedingItemKind;
import fr.emu129.domain.mount.LaidObject;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountAbility;
import fr.emu129.domain.mount.MountGauges;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.Pregnancy;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

/** Un enclos où deux éleveurs laissent leurs dragodindes, avec un baffeur de la cité. */
class PaddocksTest {

    private static final int PARK_MAP = 8743;
    private static final int SPAWN = 194;
    /** À deux pas au sud-est de l'entrée : le baffeur de la cité. */
    private static final int FIXTURE_CELL = SPAWN + 2 * 15;
    private static final BreedingItem SLAPPER = new BreedingItem(7761, BreedingItemKind.SLAPPER, 1_500);
    private static final BreedingItem STROKER = new BreedingItem(7741, BreedingItemKind.STROKER, 2);
    private static final MountModel EBONY = new MountModel(3, "Dragodinde Ebène", 7808, List.of(), 3, 3_000);
    private static final MountModel WILD = new MountModel(1, "Dragodinde Amande Sauvage", 7807, List.of());
    private static final MountGauges IN_LOVE = MountGauges.ADULT.withLove(8_000).withStamina(8_000);
    private static final ItemTemplate CERTIFICATE = template(7808, 97, List.of());
    private static final ItemTemplate STROKER_ITEM = template(7741, 93, List.of(new ItemEffect(812, 2, 2),
            new ItemEffect(948, 1, 1)));
    private static final ItemTemplate DISMANTLER = template(8010, 93, List.of(new ItemEffect(946, 1, 1)));
    private static final ItemTemplate FISH = template(1782, 41, List.of());
    private static final ItemTemplate NET = new ItemTemplate(597, "Filet simple de capture", 99,
            ItemSuperType.CAPTURE, 1, 1, 10, List.of(new ItemEffect(706, 10, 10)));
    private static final ItemTemplate BREAD = template(468, 33, List.of());

    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryInventoryRepository items = new InMemoryInventoryRepository();
    private final InMemoryMountRepository mountRepository = new InMemoryMountRepository();
    private final InMemoryLaidObjectRepository laidObjects = new InMemoryLaidObjectRepository();
    private final InMemoryMountCatalog catalog = new InMemoryMountCatalog().with(EBONY).with(SLAPPER).with(STROKER)
            .with(WILD).with(new MountPark(PARK_MAP, 605, 2, SPAWN, Map.of(FIXTURE_CELL, SLAPPER)));
    private final Inventories inventories = new Inventories(items, characters, presence, new FixedExperience(),
            new Lives(characters, presence, clock), mountRepository);
    private final ParkAccess access = new ParkAccess(new InMemoryOwnedParks(),
            new GuildDirectory(new InMemoryGuildRepository(), characters, new FixedExperience(), 1));
    private final MountService mounts = service();
    private final RecordingConnection breederConnection = new RecordingConnection();
    private final RecordingConnection visitorConnection = new RecordingConnection();
    private final PlayerCharacter breeder;
    private final PlayerCharacter visitor;

    PaddocksTest() {
        // Mouvement 5 partout : toute la carte est du sol d'enclos.
        maps.saveAll(List.of(new GameMap(PARK_MAP, "v", "", 15, 17, MapCoordinates.UNKNOWN,
                "HhOaeaaaaa".repeat(479))));
        EnterGameService enterGame = new EnterGameService(maps, inventories, presence, new RecordingEventPublisher(),
                characters, new MapPosition(PARK_MAP, 311));
        // L'éleveur se tient au sud-est de l'entrée, dans l'alignement du baffeur.
        breeder = character("Eleveur", SPAWN + 6 * 15);
        visitor = character("Visiteur", 100);
        enterGame.enterGame(breeder, breederConnection);
        enterGame.enterGame(visitor, visitorConnection);
        mounts.openPark(breeder.id());
        clear();
    }

    private MountService service() {
        return new MountService(presence, mountRepository, catalog,
                new InMemoryItemTemplates().save(CERTIFICATE, STROKER_ITEM, DISMANTLER, FISH, BREAD), inventories,
                new InMemoryBankRepository(), new InMemoryAuctionRepository(), new InMemoryMountBagRepository(),
                new SplittableRandom(3), new Paddocks(presence, maps, characters, mountRepository, catalog,
                laidObjects, new SplittableRandom(4), clock), access, clock);
    }

    private static ItemTemplate template(int id, int type, List<ItemEffect> effects) {
        return new ItemTemplate(id, "Objet " + id, type, ItemSuperType.CONSUMABLE, 1, 1, 1, effects);
    }

    private PlayerCharacter character(String name, int cell) {
        return characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(100), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(0), new MapPosition(PARK_MAP, cell)));
    }

    private void clear() {
        breederConnection.received().clear();
        visitorConnection.received().clear();
    }

    private Mount stabled(PlayerCharacter owner) {
        Mount mount = mountRepository.create(owner.id(), EBONY, Gender.MALE, MountPlace.CERTIFICATE)
                .stabledIn(PARK_MAP, owner.id());
        mountRepository.update(mount);
        return mount;
    }

    private Mount parked(PlayerCharacter owner) {
        Mount mount = stabled(owner);
        assertThat(mounts.move(owner.id(), MountPlace.STABLE, MountPlace.PARK, mount.id())).isEqualTo(MoveResult.MOVED);
        clear();
        return reload(mount);
    }

    private Mount reload(Mount mount) {
        return mountRepository.findById(mount.id()).orElseThrow();
    }

    private Item give(ItemTemplate template, int quantity) {
        return items.add(breeder.id(), new ItemDraft(template, quantity, Optional.empty(), template.effects()));
    }

    private List<Item> bag() {
        return items.load(breeder.id()).items();
    }

    private static GameNotification notice(MountNotice notice) {
        return new CharacterNotification.MountChanged(notice);
    }

    private static GameNotification told(MountMessage message) {
        return notice(new MountNotice.Told(message));
    }

    @Test
    void everyoneSeesAMountEnterAndLeaveThePaddock() {
        Mount mount = stabled(breeder);

        assertThat(mounts.move(breeder.id(), MountPlace.STABLE, MountPlace.PARK, mount.id()))
                .isEqualTo(MoveResult.MOVED);

        Mount parked = reload(mount);
        assertThat(parked.isParkedIn(PARK_MAP)).isTrue();
        assertThat(visitorConnection.received()).singleElement().isInstanceOfSatisfying(
                CharacterNotification.MountChanged.class, changed -> assertThat(changed.notice())
                        .isInstanceOfSatisfying(MountNotice.ParkedMountShown.class, shown -> {
                            assertThat(shown.mount().cellId()).isEqualTo(SPAWN);
                            assertThat(shown.mount().ownerName()).isEqualTo("Eleveur");
                        }));
        ParkOpening.Opened opened = (ParkOpening.Opened) mounts.openPark(breeder.id());
        assertThat(opened.stable()).isEmpty();
        assertThat(opened.parked()).extracting(sheet -> sheet.mount().id()).containsExactly(mount.id());
        assertThat(opened.counts().parked()).isEqualTo(1);
        assertThat(((ParkOpening.Opened) mounts.openPark(visitor.id())).parked()).as("not his").isEmpty();
        assertThat(mounts.lookAtPark(visitor.id()).mounts()).as("but he sees it").hasSize(1);
        assertThat(mounts.describeParked(breeder.id(), mount.id())).isPresent();
        assertThat(mounts.describeParked(visitor.id(), mount.id())).isEmpty();

        clear();
        assertThat(mounts.move(breeder.id(), MountPlace.PARK, MountPlace.EQUIPPED, mount.id()))
                .isEqualTo(MoveResult.MOVED);
        assertThat(visitorConnection.received()).containsExactly(notice(new MountNotice.ParkedMountGone(mount.id())));
        assertThat(mounts.lookAtPark(visitor.id()).mounts()).isEmpty();
    }

    @Test
    void whoeverStandsOnItsGroundIsInsideThePaddock() {
        assertThat(mounts.standsInPark(breeder.id())).isTrue();
    }

    @Test
    void eachBreederHasALimitedNumberOfPlaces() {
        parked(breeder);
        parked(breeder);
        Mount third = stabled(breeder);
        assertThat(mounts.move(breeder.id(), MountPlace.STABLE, MountPlace.PARK, third.id()))
                .isEqualTo(MoveResult.REFUSED);
        assertThat(breederConnection.received()).contains(told(MountMessage.PARK_FULL));

        mounts.openPark(visitor.id());
        parked(visitor);
    }

    @Test
    void aCalledMountComesAndUsesTheObjectInItsWay() {
        Mount mount = parked(breeder);

        mounts.callParkedMount(breeder.id(), 10);

        assertThat(visitorConnection.received()).hasSize(2);
        assertThat(visitorConnection.received().getFirst()).isInstanceOfSatisfying(CharacterNotification.MountChanged.class,
                changed -> assertThat(changed.notice()).isInstanceOfSatisfying(MountNotice.ParkedMountMoving.class,
                        moving -> assertThat(moving.path().destination()).isEqualTo(SPAWN + 15)));
        assertThat(visitorConnection.received().getLast())
                .isEqualTo(notice(new MountNotice.LaidObjectUsed(FIXTURE_CELL)));
        Mount trained = reload(mount);
        assertThat(trained.gauges().serenity()).isEqualTo(-17);
        assertThat(trained.gauges().tiredness()).isEqualTo(1);
        assertThat(trained.parkCellId()).as("its place is kept").hasValue(SPAWN + 15);
        assertThat(mounts.lookAtPark(breeder.id()).objects()).as("the city's objects never wear out")
                .containsExactly(LaidObject.fixture(FIXTURE_CELL, SLAPPER));

        clear();
        mounts.callParkedMount(breeder.id(), 2);
        assertThat(visitorConnection.received().getFirst()).as("already in front of it: it only turns")
                .isInstanceOfSatisfying(CharacterNotification.MountChanged.class, changed -> assertThat(changed.notice())
                        .isInstanceOf(MountNotice.ParkedMountTurned.class));
        assertThat(reload(mount).gauges().serenity()).isEqualTo(-34);

        clear();
        mounts.callParkedMount(breeder.id(), 5);
        mounts.callParkedMount(visitor.id(), 10);
        assertThat(visitorConnection.received()).as("other emotes and other people leave it cold").isEmpty();
    }

    @Test
    void mountsStrollAroundOnTheirOwn() {
        Mount mount = parked(breeder);
        for (int i = 0; i < 40; i++) {
            mounts.stirParkedMounts();
        }
        assertThat(visitorConnection.received()).hasSizeGreaterThan(3);
        assertThat(mounts.lookAtPark(visitor.id()).mounts()).singleElement().satisfies(shown -> {
            assertThat(shown.mount().id()).isEqualTo(mount.id());
            assertThat(shown.cellId()).isNotEqualTo(FIXTURE_CELL);
        });
    }

    @Test
    void aLaidObjectWearsOutAndDisappears() {
        Mount mount = parked(breeder);
        Item stroker = give(STROKER_ITEM, 1);
        int cell = SPAWN + 15;

        assertThat(mounts.useBreedingItem(breeder.id(), stroker.id().value(), OptionalInt.of(cell))).isTrue();

        LaidObject laid = new LaidObject(cell, STROKER, Optional.of(breeder.id()), 2);
        assertThat(bag()).isEmpty();
        assertThat(visitorConnection.received())
                .containsExactly(notice(new MountNotice.LaidObjectsShown(List.of(laid))));
        assertThat(laidObjects.findIn(PARK_MAP)).containsExactly(laid);

        mounts.callParkedMount(breeder.id(), 2);
        assertThat(laidObjects.findIn(PARK_MAP)).containsExactly(laid.used());
        mounts.callParkedMount(breeder.id(), 2);
        assertThat(laidObjects.findIn(PARK_MAP)).isEmpty();
        assertThat(visitorConnection.received().getLast()).isEqualTo(notice(new MountNotice.LaidObjectRemoved(cell)));
        assertThat(reload(mount).gauges().tiredness()).isEqualTo(2);
    }

    @Test
    void theDismantlerGivesBackOnlyItsOwnersObjects() {
        parked(breeder);
        int cell = SPAWN + 15;
        mounts.useBreedingItem(breeder.id(), give(STROKER_ITEM, 1).id().value(), OptionalInt.of(cell));
        mounts.callParkedMount(breeder.id(), 2);
        Item dismantler = give(DISMANTLER, 1);
        Item stolen = items.add(visitor.id(), new ItemDraft(DISMANTLER, 1, Optional.empty(), List.of()));

        mounts.useBreedingItem(visitor.id(), stolen.id().value(), OptionalInt.of(cell));
        assertThat(items.load(visitor.id()).items()).hasSize(1);
        mounts.useBreedingItem(breeder.id(), dismantler.id().value(), OptionalInt.of(FIXTURE_CELL));
        assertThat(breederConnection.received()).contains(told(MountMessage.PUBLIC_PARK_UNCHANGEABLE));
        mounts.useBreedingItem(breeder.id(), dismantler.id().value(), OptionalInt.of(cell));

        assertThat(laidObjects.findIn(PARK_MAP)).isEmpty();
        Item back = bag().stream().filter(item -> item.template().equals(STROKER_ITEM)).findFirst().orElseThrow();
        assertThat(back.effects()).as("one use out of two is left").contains(new ItemEffect(812, 1, 2));
        assertThat(bag()).as("the dismantler is not consumed").contains(dismantler);

        mounts.useBreedingItem(breeder.id(), back.id().value(), OptionalInt.of(cell));
        assertThat(laidObjects.findIn(PARK_MAP)).extracting(LaidObject::durability).containsExactly(1);
    }

    @Test
    void objectsAreLaidOnFreeCellsOnlyAndInLimitedNumber() {
        parked(breeder);
        Item strokers = give(STROKER_ITEM, 12);
        for (int refused : new int[] {SPAWN, FIXTURE_CELL, 5_000}) {
            assertThat(mounts.useBreedingItem(breeder.id(), strokers.id().value(), OptionalInt.of(refused))).isTrue();
        }
        assertThat(laidObjects.findIn(PARK_MAP)).isEmpty();
        for (int i = 0; i < 12; i++) {
            mounts.useBreedingItem(breeder.id(), strokers.id().value(), OptionalInt.of(300 + i));
        }
        assertThat(laidObjects.findIn(PARK_MAP)).hasSize(MountPark.LAID_OBJECTS_PER_PLAYER);
        assertThat(bag()).singleElement().satisfies(item -> assertThat(item.quantity()).isEqualTo(2));
        assertThat(mounts.useBreedingItem(breeder.id(), give(BREAD, 1).id().value(), OptionalInt.empty()))
                .as("bread is used the usual way").isFalse();
    }

    @Test
    void aHungryMountEatsFishUpToItsMaximum() {
        Mount mount = equipped(MountGauges.ADULT.withEnergy(1_195));
        Item fish = give(FISH, 10);

        assertThat(mounts.feedEquipped(breeder.id(), fish.id().value(), 10)).isTrue();

        assertThat(reload(mount).gauges().energy()).isEqualTo(mount.maxEnergy());
        assertThat(bag()).singleElement().satisfies(item -> assertThat(item.quantity()).isEqualTo(7));
        assertThat(breederConnection.received()).contains(told(MountMessage.ENJOYED_MEAL));
        assertThat(mounts.feedEquipped(breeder.id(), fish.id().value(), 1)).as("already full").isFalse();
        assertThat(mounts.feedEquipped(breeder.id(), give(BREAD, 1).id().value(), 1)).isTrue();
        assertThat(breederConnection.received()).endsWith(told(MountMessage.REFUSES_FOOD));
    }

    private Mount equipped(MountGauges gauges) {
        Mount mount = mountRepository.create(breeder.id(), EBONY, Gender.MALE, MountPlace.EQUIPPED).with(gauges);
        mountRepository.update(mount);
        return mount;
    }

    @Test
    void ridingWearsTheMountOutUntilItRefusesToGoOn() {
        Mount mount = equipped(MountGauges.ADULT.withEnergy(2));
        mounts.rideToAnotherMap(breeder.id());
        assertThat(reload(mount).gauges().energy()).as("led on foot").isEqualTo(2);
        assertThat(mounts.toggleRide(breeder.id())).isEqualTo(RideResult.MOUNTED);

        mounts.rideToAnotherMap(breeder.id());
        assertThat(reload(mount).ridden()).isTrue();
        mounts.rideToAnotherMap(breeder.id());

        assertThat(reload(mount).ridden()).isFalse();
        assertThat(breederConnection.received()).endsWith(told(MountMessage.REFUSES_TO_CARRY));
        assertThat(mounts.toggleRide(breeder.id())).isEqualTo(RideResult.UNFIT);
        assertThat(breederConnection.received()).endsWith(told(MountMessage.EXHAUSTED));
    }

    @Test
    void aYoungMountIsNotRiddenAndATiredOneRestsWithTime() {
        Mount mount = equipped(MountGauges.ADULT.withMaturity(10));
        assertThat(mounts.toggleRide(breeder.id())).isEqualTo(RideResult.UNFIT);
        assertThat(breederConnection.received()).endsWith(told(MountMessage.TOO_YOUNG_TO_RIDE));

        mounts.changeGauges(breeder.id(), gauges -> gauges.withMaturity(3_000).withTiredness(240, clock.instant()));
        assertThat(mounts.toggleRide(breeder.id())).isEqualTo(RideResult.UNFIT);
        clock.advance(Duration.ofHours(1));
        assertThat(mounts.status(breeder.id()).equipped().orElseThrow().mount().gauges().tiredness()).isEqualTo(230);
        assertThat(mounts.toggleRide(breeder.id())).isEqualTo(RideResult.MOUNTED);
        assertThat(reload(mount).ridden()).isTrue();
    }

    @Test
    void thePaddockIsTheSameAfterARestart() {
        Mount mount = parked(breeder);
        mounts.useBreedingItem(breeder.id(), give(STROKER_ITEM, 1).id().value(), OptionalInt.of(300));
        mounts.callParkedMount(breeder.id(), 10);

        MountService restarted = service();

        assertThat(restarted.lookAtPark(visitor.id()).objects())
                .containsExactlyInAnyOrderElementsOf(mounts.lookAtPark(visitor.id()).objects()).hasSize(2);
        assertThat(restarted.lookAtPark(visitor.id()).mounts()).singleElement().satisfies(shown -> {
            assertThat(shown.mount()).isEqualTo(reload(mount));
            assertThat(shown.cellId()).isEqualTo(SPAWN + 15);
        });
    }

    /** Un mâle fécond du visiteur attend juste devant l'entrée ; la femelle de l'éleveur entre et va vers lui. */
    private Mount mate(MountModel maleModel, MountModel femaleModel) {
        Mount male = mountRepository.create(visitor.id(), maleModel, Gender.MALE, MountPlace.CERTIFICATE)
                .atLevel(5, catalog.experience()).with(IN_LOVE).parkedIn(PARK_MAP, SPAWN + 15, visitor.id());
        mountRepository.update(male);
        Mount female = mountRepository.create(breeder.id(), femaleModel, Gender.FEMALE, MountPlace.CERTIFICATE)
                .atLevel(5, catalog.experience()).with(IN_LOVE).parkedIn(PARK_MAP, SPAWN, breeder.id());
        mountRepository.update(female);
        clear();
        mounts.callParkedMount(breeder.id(), 2);
        return female;
    }

    @Test
    void twoFertileMountsMateWhenTheyMeetAndTheBabiesGoToTheStable() {
        List<Deed> breederDeeds = new ArrayList<>();
        List<Deed> visitorDeeds = new ArrayList<>();
        mounts.onDeed((who, deed) -> (who.equals(breeder.id()) ? breederDeeds : visitorDeeds).add(deed));

        Mount female = mate(EBONY, EBONY);

        Mount pregnant = reload(female);
        assertThat(pregnant.breeding().pregnancy().orElseThrow().father().race()).isEqualTo(3);
        assertThat(pregnant.gauges().love()).isEqualTo(500);
        Mount father = mountRepository.findParked(PARK_MAP).stream()
                .filter(mount -> mount.gender() == Gender.MALE).findFirst().orElseThrow();
        assertThat(father.breeding().reproductions()).isEqualTo(1);
        assertThat(visitorConnection.received()).contains(
                notice(new MountNotice.ParkedMountEmoting(female.id(), 4)),
                notice(new MountNotice.ParkedMountEmoting(father.id(), 4)));
        assertThat(breederDeeds).containsExactly(new Deed.MountMated());
        assertThat(visitorDeeds).containsExactly(new Deed.MountMated());

        clock.advance(EBONY.gestation().minusMinutes(1));
        ParkOpening.Opened early = (ParkOpening.Opened) mounts.openPark(breeder.id());
        assertThat(early.stable()).isEmpty();
        assertThat(early.parked()).singleElement()
                .satisfies(sheet -> assertThat(sheet.pregnantHours()).isEqualTo(72));

        clock.advance(Duration.ofMinutes(1));
        ParkOpening.Opened opened = (ParkOpening.Opened) mounts.openPark(breeder.id());

        assertThat(opened.stable()).isNotEmpty().allSatisfy(sheet -> {
            Mount baby = sheet.mount();
            assertThat(baby.model()).isEqualTo(EBONY);
            assertThat(baby.level()).isEqualTo(1);
            assertThat(baby.size()).isEqualTo(50);
            assertThat(baby.gauges().energy()).isZero();
            assertThat(baby.breeding().ancestry().races()).startsWith(3, 3, 0);
        });
        assertThat(breederDeeds).hasSize(1 + opened.stable().size()).endsWith(new Deed.MountBorn(3));
        assertThat(reload(female).breeding()).isEqualTo(
                new Breeding(false, 1, Ancestry.UNKNOWN, Optional.empty()));
        mounts.openPark(breeder.id());
        assertThat(mountRepository.findStabled(breeder.id(), PARK_MAP)).as("born only once")
                .hasSameSizeAs(opened.stable());
    }

    @Test
    void aMotherPutInTheStableAtTermGivesBirthAtOnce() {
        Mount female = mate(EBONY, EBONY);
        clock.advance(EBONY.gestation());
        clear();

        assertThat(mounts.move(breeder.id(), MountPlace.PARK, MountPlace.STABLE, female.id()))
                .isEqualTo(MoveResult.MOVED);

        assertThat(mountRepository.findStabled(breeder.id(), PARK_MAP)).hasSizeBetween(2, 4);
        assertThat(breederConnection.received()).anyMatch(notification ->
                notification instanceof CharacterNotification.MountChanged(MountNotice.Told(MountMessage message, var _))
                        && (message == MountMessage.ONE_BIRTH || message == MountMessage.SEVERAL_BIRTHS));
    }

    @Test
    void babiesDieWhenTheirOwnerComesTooLate() {
        Mount female = mate(EBONY, EBONY);
        clock.advance(EBONY.gestation().plusDays(7));

        ParkOpening.Opened opened = (ParkOpening.Opened) mounts.openPark(breeder.id());

        assertThat(opened.stable()).isEmpty();
        assertThat(breederConnection.received()).contains(told(MountMessage.LITTER_LOST));
        assertThat(reload(female).breeding().pregnancy()).isEmpty();
        assertThat(reload(female).breeding().reproductions()).isEqualTo(1);
    }

    @Test
    void wildParentsFleeOnceTheirPartIsDone() {
        Mount female = mate(WILD, WILD);
        assertThat(mountRepository.findParked(PARK_MAP)).extracting(Mount::id).containsExactly(female.id());
        assertThat(visitorConnection.received()).contains(notice(
                new MountNotice.Told(MountMessage.WILD_MALE_FLED, " SansNom", "0,0")));

        clock.advance(WILD.gestation());
        ParkOpening.Opened opened = (ParkOpening.Opened) mounts.openPark(breeder.id());

        assertThat(opened.parked()).isEmpty();
        assertThat(opened.stable()).isNotEmpty();
        assertThat(mountRepository.findById(female.id())).isEmpty();
        assertThat(breederConnection.received()).contains(notice(
                new MountNotice.Told(MountMessage.WILD_FEMALE_FLED, " SansNom")));
    }

    @Test
    void fertileMountsLookForEachOther() {
        Mount female = mate(EBONY, EBONY);
        mountRepository.findParked(PARK_MAP).forEach(mount -> mountRepository.update(
                mount.with(IN_LOVE).with(Breeding.NONE).parkedIn(PARK_MAP,
                        mount.id().equals(female.id()) ? 100 : 390, mount.owner())));
        MountService restarted = service();
        int stirs = 0;
        while (reload(female).breeding().pregnancy().isEmpty() && stirs < 2_000) {
            restarted.stirParkedMounts();
            stirs++;
        }
        assertThat(stirs).as("less than half an hour of game").isLessThan(450);
    }

    @Test
    void aCastratedMountStaysSo() {
        List<Deed> deeds = new ArrayList<>();
        mounts.onDeed((who, deed) -> deeds.add(deed));
        Mount equipped = equipped(IN_LOVE);
        Mount stabled = stabled(breeder);

        assertThat(mounts.castrate(breeder.id())).isTrue();
        assertThat(mounts.castrate(breeder.id())).isFalse();
        assertThat(mounts.castrateIn(breeder.id(), MountPlace.STABLE, stabled.id())).isTrue();
        assertThat(mounts.castrateIn(visitor.id(), MountPlace.STABLE, stabled.id())).isFalse();

        assertThat(reload(equipped).breeding().castrated()).isTrue();
        assertThat(reload(stabled).breeding().castrated()).isTrue();
        assertThat(deeds).containsExactly(new Deed.MountCastrated(), new Deed.MountCastrated());
    }

    @Test
    void theAbilitiesOfTheFatherAreRememberedAndTheGameMasterCanChangeThem() {
        Mount equipped = equipped(IN_LOVE);
        assertThat(mounts.changeAbility(breeder.id(), MountAbility.PROLIFIC, true).orElseThrow().abilities())
                .containsExactly(MountAbility.PROLIFIC);
        mountRepository.update(equipped.fertilizedBy(reload(equipped), clock.instant())
                .stabledIn(PARK_MAP, breeder.id()));
        clock.advance(EBONY.gestation());
        assertThat(((ParkOpening.Opened) mounts.openPark(breeder.id())).stable()).as("mother and babies")
                .hasSizeBetween(3, 5);
    }

    @Test
    void theGameMasterEndsAGestationAndAWildMountIsNotRidden() {
        Mount female = equipped(MountGauges.ADULT);
        assertThat(mounts.endGestation(breeder.id())).isEmpty();
        mountRepository.update(female.fertilizedBy(female, clock.instant()));
        assertThat(mounts.endGestation(breeder.id()).orElseThrow().pregnancyAt(clock.instant()))
                .contains(Pregnancy.Stage.DUE);

        mountRepository.delete(female.id());
        mountRepository.create(breeder.id(), WILD, Gender.MALE, MountPlace.EQUIPPED);
        assertThat(mounts.toggleRide(breeder.id())).isEqualTo(RideResult.UNFIT);
    }

    /** Dés qui donnent toujours ce résultat, ou le plus haut possible. */
    private static RandomGenerator dice(int result) {
        return new RandomGenerator() {
            @Override
            public long nextLong() {
                return 0;
            }

            @Override
            public int nextInt(int bound) {
                return Math.min(result, bound - 1);
            }
        };
    }

    @Test
    void aNetCatchesAWildMountAndIsUsedUp() {
        List<Deed> deeds = new ArrayList<>();
        mounts.onDeed((who, deed) -> deeds.add(deed));
        Set<Integer> monsters = Set.of(31, 171);
        assertThat(mounts.capture(breeder.id(), 35, monsters, dice(0))).as("no net").isEmpty();
        items.add(breeder.id(), new ItemDraft(NET, 1, Optional.of(EquipmentSlot.WEAPON), NET.effects()));

        assertThat(mounts.capture(breeder.id(), 35, Set.of(31), dice(0))).as("nothing to catch").isEmpty();
        assertThat(mounts.capture(breeder.id(), 35, monsters, dice(60))).as("35 + 10 + 15 %").isEmpty();
        assertThat(bag()).as("a failure keeps the net").hasSize(1);
        assertThat(deeds).isEmpty();

        assertThat(mounts.capture(breeder.id(), 35, monsters, dice(59))).contains(7807);
        assertThat(bag()).isEmpty();
        assertThat(deeds).containsExactly(new Deed.MountCaptured(1));
    }

    @Test
    void aTamedMountLearnsFasterAtNoCostForItsRider() {
        Mount mount = equipped(MountGauges.ADULT);
        mounts.changeExperienceShare(breeder.id(), 50);
        mounts.toggleRide(breeder.id());

        long kept = mounts.shareFightExperience(breeder.id(), 100, 1_000, 0);
        long usual = reload(mount).experience();
        mounts.shareFightExperience(breeder.id(), 100, 1_000, 35);

        assertThat(kept).isEqualTo(500);
        assertThat(usual).isPositive();
        assertThat(reload(mount).experience() - usual).isGreaterThan(usual);
    }
}
