package fr.emu129.application.service.mount;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMountCatalog;
import fr.emu129.application.fake.InMemoryMountRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.mount.MountUseCase.ParkMove;
import fr.emu129.application.port.in.mount.MountUseCase.ParkOpening;
import fr.emu129.application.port.in.mount.MountUseCase.RideResult;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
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
import fr.emu129.domain.item.Stat;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountLook;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

/** L'enclos public de Bonta, un cavalier de niveau 60 et un débutant. */
class MountServiceTest {

    private static final int PARK_MAP = 8743;
    private static final int ELSEWHERE = 7411;
    private static final ItemTemplate EBONY_CERTIFICATE = new ItemTemplate(7808, "Dragodinde Ebène", 97,
            ItemSuperType.MOUNT, 60, 1, 1, List.of(new ItemEffect(125, 1, 50), new ItemEffect(119, 1, 80)));
    private static final MountModel EBONY = new MountModel(3, "Dragodinde Ebène", 7808,
            EBONY_CERTIFICATE.effects());
    private static final ItemTemplate PET = new ItemTemplate(8000, "Bwak", 18, ItemSuperType.PET, 1, 1, 1,
            List.of());

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Lives lives = new Lives(characters, presence, new TestClock());
    private final InMemoryInventoryRepository inventoryRepository = new InMemoryInventoryRepository();
    private final InMemoryMountRepository mountRepository = new InMemoryMountRepository();
    private final InMemoryMountCatalog catalog = new InMemoryMountCatalog().with(EBONY)
            .with(new MountPark(PARK_MAP, 605, 5));
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence,
            new FixedExperience(), lives, mountRepository);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(PARK_MAP, 311));
    private final MountService mounts = new MountService(presence, mountRepository, catalog,
            new InMemoryItemTemplates().save(EBONY_CERTIFICATE, PET), inventories, new SplittableRandom(3));
    private final RecordingConnection riderConnection = new RecordingConnection();
    private final RecordingConnection neighbourConnection = new RecordingConnection();
    private final PlayerCharacter rider;
    private final PlayerCharacter beginner;

    MountServiceTest() {
        maps.saveAll(List.of(map(PARK_MAP), map(ELSEWHERE)));
        rider = character("Cavalier", 60, PARK_MAP);
        beginner = character("Debutant", 20, PARK_MAP);
        enterGame.enterGame(rider, riderConnection);
        enterGame.enterGame(beginner, neighbourConnection);
        riderConnection.received().clear();
        neighbourConnection.received().clear();
    }

    private static GameMap map(int id) {
        return new GameMap(id, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479));
    }

    private PlayerCharacter character(String name, int level, int mapId) {
        return characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(level), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(0), new MapPosition(mapId, 100)));
    }

    private Item giveBlankCertificate(PlayerCharacter owner) {
        return inventoryRepository.add(owner.id(), new ItemDraft(EBONY_CERTIFICATE, 1, Optional.empty(),
                List.of()));
    }

    private List<Item> itemsOf(PlayerCharacter owner) {
        return inventoryRepository.load(owner.id()).items();
    }

    /** Une dragodinde neuve, laissée à l'étable puis équipée. */
    private Mount equipNewMount(PlayerCharacter owner) {
        Item certificate = giveBlankCertificate(owner);
        mounts.openPark(owner.id());
        assertThat(mounts.moveInPark(owner.id(), ParkMove.CERTIFICATE_TO_STABLE, certificate.id().value())).isTrue();
        Mount stabled = mountRepository.all().getLast();
        assertThat(mounts.moveInPark(owner.id(), ParkMove.STABLE_TO_EQUIPPED, stabled.id().value())).isTrue();
        return mountRepository.findEquipped(owner.id()).orElseThrow();
    }

    @Test
    void theParkOpensOnlyOnAMapThatHasOne() {
        assertThat(mounts.parkHere(rider.id())).contains(new MountPark(PARK_MAP, 605, 5));
        assertThat(mounts.openPark(rider.id())).isEqualTo(new ParkOpening.Opened(new MountPark(PARK_MAP, 605, 5),
                List.of()));

        PlayerCharacter away = character("Ailleurs", 60, ELSEWHERE);
        enterGame.enterGame(away, new RecordingConnection());
        assertThat(mounts.parkHere(away.id())).isEmpty();
        assertThat(mounts.openPark(away.id())).isInstanceOf(ParkOpening.Refused.class);
        assertThat(mounts.moveInPark(away.id(), ParkMove.STABLE_TO_EQUIPPED, 1)).isFalse();
    }

    @Test
    void aBlankCertificateGivesANewMountInTheStable() {
        Item certificate = giveBlankCertificate(rider);
        assertThat(mounts.moveInPark(rider.id(), ParkMove.CERTIFICATE_TO_STABLE, certificate.id().value()))
                .as("the stable must be open").isFalse();
        mounts.openPark(rider.id());

        assertThat(mounts.moveInPark(rider.id(), ParkMove.CERTIFICATE_TO_STABLE, certificate.id().value())).isTrue();

        assertThat(itemsOf(rider)).isEmpty();
        Mount mount = mountRepository.all().getFirst();
        assertThat(mount.model()).isEqualTo(EBONY);
        assertThat(mount.level()).isEqualTo(1);
        assertThat(mount.isStabledIn(PARK_MAP)).isTrue();
        assertThat(riderConnection.received()).contains(new GameNotification.ItemRemoved(certificate.id()),
                new GameNotification.MountChanged(new MountNotice.StableAdded(
                        MountSheet.of(mount, catalog.experience()))));
        assertThat(mounts.openPark(rider.id())).isInstanceOfSatisfying(ParkOpening.Opened.class,
                opened -> assertThat(opened.stable()).extracting(MountSheet::mount).containsExactly(mount));
        assertThat(mounts.openPark(beginner.id())).isInstanceOfSatisfying(ParkOpening.Opened.class,
                opened -> assertThat(opened.stable()).as("each one sees only his mounts").isEmpty());
    }

    @Test
    void aMountGoesBackIntoACertificateThatKeepsIt() {
        Mount mount = equipNewMount(rider);
        mountRepository.update(mount.named("Fulgur"));
        assertThat(mounts.moveInPark(rider.id(), ParkMove.EQUIPPED_TO_STABLE, mount.id().value())).isTrue();
        assertThat(mounts.moveInPark(rider.id(), ParkMove.STABLE_TO_CERTIFICATE, mount.id().value())).isTrue();

        Item certificate = itemsOf(rider).getFirst();
        assertThat(certificate.template()).isEqualTo(EBONY_CERTIFICATE);
        assertThat(certificate.effects()).containsExactly(ItemEffect.fixed(995, (int) mount.id().value()));
        assertThat(mountRepository.findById(mount.id()).orElseThrow().place()).isEqualTo(MountPlace.CERTIFICATE);

        // Le certificat passe à un autre joueur, qui retrouve la même dragodinde à son étable.
        inventoryRepository.delete(certificate.id());
        Item traded = inventoryRepository.add(beginner.id(), new ItemDraft(EBONY_CERTIFICATE, 1, Optional.empty(),
                certificate.effects()));
        mounts.openPark(beginner.id());
        assertThat(mounts.moveInPark(beginner.id(), ParkMove.CERTIFICATE_TO_STABLE, traded.id().value())).isTrue();
        Mount received = mountRepository.findById(mount.id()).orElseThrow();
        assertThat(received.owner()).isEqualTo(beginner.id());
        assertThat(received.name()).isEqualTo("Fulgur");
        assertThat(mountRepository.all()).hasSize(1);
    }

    @Test
    void onlyOneMountIsEquippedAndOnlyItsOwnerTakesIt() {
        Mount first = equipNewMount(rider);
        Item certificate = giveBlankCertificate(rider);
        mounts.moveInPark(rider.id(), ParkMove.CERTIFICATE_TO_STABLE, certificate.id().value());
        Mount second = mountRepository.all().getLast();

        assertThat(mounts.moveInPark(rider.id(), ParkMove.STABLE_TO_EQUIPPED, second.id().value())).isFalse();
        mounts.openPark(beginner.id());
        assertThat(mounts.moveInPark(beginner.id(), ParkMove.STABLE_TO_EQUIPPED, second.id().value())).isFalse();
        assertThat(mounts.moveInPark(beginner.id(), ParkMove.EQUIPPED_TO_STABLE, first.id().value())).isFalse();
        assertThat(riderConnection.received()).contains(new GameNotification.MountChanged(new MountNotice.Equipped(
                MountSheet.of(first, catalog.experience()))));

        mounts.leavePark(rider.id());
        assertThat(mounts.moveInPark(rider.id(), ParkMove.EQUIPPED_TO_STABLE, first.id().value())).isFalse();
    }

    @Test
    void ridingGivesTheBonusesAndChangesTheLookForEveryone() {
        Mount mount = equipNewMount(rider);
        mountRepository.update(new Mount(mount.id(), mount.owner(), mount.model(), mount.name(), mount.gender(), 100,
                9_900, MountPlace.EQUIPPED, OptionalInt.empty(), false, false));
        Item pet = inventoryRepository.add(rider.id(), new ItemDraft(PET, 1, Optional.of(EquipmentSlot.PET),
                List.of()));
        int vitalityBefore = inventories.sheetOf(rider, inventories.of(rider.id())).characteristics()
                .total(Stat.VITALITY);
        riderConnection.received().clear();

        assertThat(mounts.toggleRide(rider.id())).isEqualTo(RideResult.MOUNTED);

        assertThat(presence.find(rider.id()).orElseThrow().mount()).hasValue(new MountLook(3, false));
        assertThat(inventories.sheetOf(rider, inventories.of(rider.id())).characteristics().total(Stat.VITALITY))
                .isEqualTo(vitalityBefore + 50);
        assertThat(inventoryRepository.load(rider.id()).find(pet.id()).orElseThrow().isEquipped())
                .as("no pet while riding").isFalse();
        assertThat(riderConnection.received()).contains(
                new GameNotification.MountChanged(new MountNotice.RidingChanged(true)))
                .hasAtLeastOneElementOfType(GameNotification.CharacteristicsChanged.class);
        assertThat(neighbourConnection.received()).hasAtLeastOneElementOfType(GameNotification.AccessoriesChanged.class)
                .filteredOn(GameNotification.MountChanged.class::isInstance).singleElement().isInstanceOfSatisfying(
                GameNotification.MountChanged.class, changed -> assertThat(changed.notice())
                        .isInstanceOfSatisfying(MountNotice.RiderChanged.class,
                                rider -> assertThat(rider.actor().mount())
                                        .hasValue(new MountLook(3, false))));

        assertThat(mounts.toggleRide(rider.id())).isEqualTo(RideResult.DISMOUNTED);
        assertThat(presence.find(rider.id()).orElseThrow().mount()).isEmpty();
        assertThat(inventories.sheetOf(rider, inventories.of(rider.id())).characteristics().total(Stat.VITALITY))
                .isEqualTo(vitalityBefore);
    }

    @Test
    void ridingNeedsAnEquippedMountAndLevelSixty() {
        assertThat(mounts.toggleRide(rider.id())).isEqualTo(RideResult.REFUSED);
        Mount mount = equipNewMount(rider);
        mountRepository.update(mount.equippedBy(beginner.id()));
        assertThat(mounts.toggleRide(beginner.id())).isEqualTo(RideResult.REFUSED);
    }

    @Test
    void stablingARiddenMountDismountsFirst() {
        Mount mount = equipNewMount(rider);
        mounts.toggleRide(rider.id());

        assertThat(mounts.moveInPark(rider.id(), ParkMove.EQUIPPED_TO_STABLE, mount.id().value())).isTrue();

        assertThat(presence.find(rider.id()).orElseThrow().mount()).isEmpty();
        assertThat(mountRepository.findById(mount.id()).orElseThrow().ridden()).isFalse();
        assertThat(riderConnection.received()).contains(
                new GameNotification.MountChanged(new MountNotice.RidingChanged(false)),
                new GameNotification.MountChanged(new MountNotice.Unequipped()));
    }

    @Test
    void theRiddenMountTakesItsShareOfFightExperience() {
        Mount mount = equipNewMount(rider);
        mounts.changeExperienceShare(rider.id(), 50);
        assertThat(mounts.shareFightExperience(rider.id(), 60, 10_000)).as("not ridden").isEqualTo(10_000);

        mounts.toggleRide(rider.id());
        long kept = mounts.shareFightExperience(rider.id(), 60, 10_000);

        // 50 % donnés ; la dragodinde (niveau 1, 59 niveaux d'écart) reçoit 10 000 × 70 % × 0,02.
        assertThat(kept).isEqualTo(5_000);
        Mount grown = mountRepository.findById(mount.id()).orElseThrow();
        assertThat(grown.experience()).isEqualTo(140);
        assertThat(grown.level()).isEqualTo(2);
        assertThat(mounts.changeExperienceShare(rider.id(), 200).percent()).isEqualTo(90);
        assertThat(riderConnection.received()).contains(
                new GameNotification.MountChanged(new MountNotice.ExperienceShareChanged(90)));
    }

    @Test
    void theEquippedMountCanBePutAtAnyLevel() {
        assertThat(mounts.changeLevel(rider.id(), 50)).as("no mount").isEmpty();
        Mount mount = equipNewMount(rider);
        mounts.toggleRide(rider.id());
        riderConnection.received().clear();

        MountService.LevelChange change = mounts.changeLevel(rider.id(), 50).orElseThrow();

        assertThat(change.before().level()).isEqualTo(1);
        Mount grown = mountRepository.findById(mount.id()).orElseThrow();
        assertThat(grown.level()).isEqualTo(50);
        assertThat(grown.experience()).isEqualTo(4_900);
        assertThat(grown.ridden()).isTrue();
        assertThat(riderConnection.received())
                .contains(new GameNotification.MountChanged(new MountNotice.Equipped(MountSheet.of(grown,
                        catalog.experience()))))
                .hasAtLeastOneElementOfType(GameNotification.CharacteristicsChanged.class);
        assertThat(mounts.changeLevel(rider.id(), 1).orElseThrow().after().level()).isEqualTo(1);
        assertThat(mounts.maxLevel()).isEqualTo(Mount.MAX_LEVEL);
    }

    @Test
    void aChameleonMountTakesItsRiderColoursForEveryone() {
        assertThat(mounts.changeChameleon(rider.id(), true)).as("no mount").isEmpty();
        Mount mount = equipNewMount(rider);
        mounts.toggleRide(rider.id());
        neighbourConnection.received().clear();

        Mount chameleon = mounts.changeChameleon(rider.id(), true).orElseThrow();

        assertThat(chameleon.chameleon()).isTrue();
        assertThat(mountRepository.findById(mount.id()).orElseThrow().chameleon()).isTrue();
        assertThat(presence.find(rider.id()).orElseThrow().mount()).hasValue(new MountLook(3, true));
        assertThat(riderConnection.received()).contains(new GameNotification.MountChanged(
                new MountNotice.Equipped(MountSheet.of(chameleon, catalog.experience()))));
        assertThat(neighbourConnection.received())
                .filteredOn(GameNotification.MountChanged.class::isInstance).singleElement()
                .isInstanceOfSatisfying(GameNotification.MountChanged.class, changed -> assertThat(changed.notice())
                        .isInstanceOfSatisfying(MountNotice.RiderChanged.class,
                                notice -> assertThat(notice.actor().mount()).hasValue(new MountLook(3, true))));

        mounts.toggleRide(rider.id());
        mounts.toggleRide(rider.id());
        assertThat(presence.find(rider.id()).orElseThrow().mount()).as("still chameleon once mounted again")
                .hasValue(new MountLook(3, true));
        assertThat(mounts.changeChameleon(rider.id(), false).orElseThrow().chameleon()).isFalse();
        assertThat(presence.find(rider.id()).orElseThrow().mount()).hasValue(new MountLook(3, false));
    }

    @Test
    void aMountCanBeRenamedOrFreed() {
        Mount mount = equipNewMount(rider);
        assertThat(mounts.rename(rider.id(), "  Ful:gur|  ")).isTrue();
        assertThat(mountRepository.findById(mount.id()).orElseThrow().name()).isEqualTo("Fulgur");
        assertThat(mounts.describe(mount.id()).orElseThrow().mount().name()).isEqualTo("Fulgur");

        assertThat(mounts.free(rider.id())).isTrue();
        assertThat(mountRepository.all()).isEmpty();
        assertThat(mounts.free(rider.id())).isFalse();
        assertThat(mounts.describe(new MountId(mount.id().value()))).isEmpty();
    }
}
