package fr.emu129.application.service.mount;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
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
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.auction.AuctionListing;
import fr.emu129.domain.auction.LotSize;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.Stat;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountAbility;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountLook;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.mount.MountStorageCounts;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;

/** L'enclos public de Bonta, un cavalier de niveau 60 et un débutant. */
class MountServiceTest {

    private static final int PARK_MAP = 8743;
    private static final int ELSEWHERE = 7411;
    private static final ItemTemplate EBONY_CERTIFICATE = new ItemTemplate(7808, "Dragodinde Ebène", 97,
            ItemSuperType.CONSUMABLE, 60, 1, 1, List.of(new ItemEffect(125, 1, 50), new ItemEffect(119, 1, 80)));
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
            .with(new MountPark(PARK_MAP, 605, 5, 567, Map.of()));
    private final InMemoryBankRepository bank = new InMemoryBankRepository();
    private final InMemoryAuctionRepository auctions = new InMemoryAuctionRepository();
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence,
            new FixedExperience(), lives, mountRepository);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(PARK_MAP, 311));
    private final InMemoryMountBagRepository bags = new InMemoryMountBagRepository();
    private final ParkAccess access = new ParkAccess(new InMemoryOwnedParks(),
            new GuildDirectory(new InMemoryGuildRepository(), characters, new FixedExperience(), 1));
    private final MountService mounts = new MountService(presence, mountRepository, catalog,
            new InMemoryItemTemplates().save(EBONY_CERTIFICATE, PET), inventories, bank, auctions, bags,
            new SplittableRandom(3), new Paddocks(presence, maps, characters, mountRepository, catalog,
            new InMemoryLaidObjectRepository(), new SplittableRandom(4), new TestClock()), access, new TestClock());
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

    /** Ouvre l'étable, qui met une dragodinde neuve dans un certificat vierge, et la rend. */
    private Mount certifyNewMount(PlayerCharacter owner) {
        giveBlankCertificate(owner);
        mounts.openPark(owner.id());
        return mountRepository.all().getLast();
    }

    private Mount equipNewMount(PlayerCharacter owner) {
        Mount certified = certifyNewMount(owner);
        assertThat(mounts.move(owner.id(), MountPlace.CERTIFICATE, MountPlace.EQUIPPED, certified.id()))
                .isEqualTo(MoveResult.MOVED);
        return mountRepository.findEquipped(owner.id()).orElseThrow();
    }

    private GameNotification counts(int stabled, int inBag, int inBank, int onSale) {
        return new CharacterNotification.MountChanged(new MountNotice.StorageCounted(
                new MountStorageCounts(stabled, 0, 5, inBag, inBank, onSale)));
    }

    @Test
    void aLoadedMountDoesNotLeaveItsRider() {
        Mount equipped = equipNewMount(rider);
        Item carried = bags.add(equipped.id(), new ItemDraft(PET, 2, Optional.empty(), List.of()));
        riderConnection.received().clear();

        assertThat(mounts.move(rider.id(), MountPlace.EQUIPPED, MountPlace.STABLE, equipped.id()))
                .isEqualTo(MoveResult.REFUSED);
        assertThat(mounts.free(rider.id())).isFalse();
        assertThat(mounts.freeIn(rider.id(), MountPlace.EQUIPPED, equipped.id())).isFalse();
        assertThat(riderConnection.received()).hasSize(3)
                .containsOnly(new CharacterNotification.MountChanged(new MountNotice.BagNotEmpty()));
        assertThat(mounts.status(rider.id()).equipped().orElseThrow().usedPods()).isEqualTo(2);

        bags.delete(carried.id());
        assertThat(mounts.move(rider.id(), MountPlace.EQUIPPED, MountPlace.STABLE, equipped.id()))
                .isEqualTo(MoveResult.MOVED);
    }

    @Test
    void theParkOpensOnlyOnAMapThatHasOne() {
        assertThat(mounts.standsInPark(rider.id())).as("in front of it, not inside").isFalse();
        assertThat(mounts.openPark(rider.id())).isEqualTo(new ParkOpening.Opened(new MountPark(PARK_MAP, 605, 5, 567,
                Map.of()), List.of(), List.of(), List.of(), new MountStorageCounts(0, 0, 5, 0, 0, 0)));

        PlayerCharacter away = character("Ailleurs", 60, ELSEWHERE);
        enterGame.enterGame(away, new RecordingConnection());
        assertThat(mounts.openPark(away.id())).isInstanceOf(ParkOpening.Refused.class);
        assertThat(mounts.move(away.id(), MountPlace.STABLE, MountPlace.EQUIPPED, new MountId(1)))
                .isEqualTo(MoveResult.REFUSED);
    }

    @Test
    void openingTheStableFillsBlankCertificatesWithNewMounts() {
        inventoryRepository.add(rider.id(), new ItemDraft(EBONY_CERTIFICATE, 2, Optional.empty(), List.of()));

        ParkOpening.Opened opened = (ParkOpening.Opened) mounts.openPark(rider.id());

        assertThat(opened.certified()).extracting(MountSheet::mount).containsExactlyElementsOf(mountRepository.all())
                .hasSize(2).allSatisfy(mount -> {
                    assertThat(mount.model()).isEqualTo(EBONY);
                    assertThat(mount.level()).isEqualTo(1);
                });
        assertThat(itemsOf(rider)).hasSize(2).allSatisfy(item -> assertThat(item.quantity()).isEqualTo(1));
        assertThat(((ParkOpening.Opened) mounts.openPark(rider.id())).certified()).as("filled only once").hasSize(2);
        assertThat(mountRepository.all()).hasSize(2);
        assertThat(((ParkOpening.Opened) mounts.openPark(beginner.id())).certified())
                .as("each one sees only his mounts").isEmpty();
    }

    @Test
    void aMountMovesFromItsCertificateToTheStable() {
        Mount mount = certifyNewMount(rider);
        ItemId certificate = itemsOf(rider).getFirst().id();
        riderConnection.received().clear();

        assertThat(mounts.move(rider.id(), MountPlace.CERTIFICATE, MountPlace.STABLE, mount.id()))
                .isEqualTo(MoveResult.MOVED);

        assertThat(itemsOf(rider)).isEmpty();
        Mount stabled = mountRepository.findById(mount.id()).orElseThrow();
        assertThat(stabled.isStabledIn(PARK_MAP)).isTrue();
        assertThat(riderConnection.received()).contains(new ItemNotification.ItemRemoved(certificate),
                new CharacterNotification.MountChanged(new MountNotice.Left(MountPlace.CERTIFICATE, mount.id())),
                new CharacterNotification.MountChanged(new MountNotice.Arrived(MountPlace.STABLE,
                        MountSheet.of(stabled, catalog.experience()))), counts(1, 0, 0, 0));
        assertThat(((ParkOpening.Opened) mounts.openPark(rider.id())).stable()).extracting(MountSheet::mount)
                .containsExactly(stabled);
        assertThat(((ParkOpening.Opened) mounts.openPark(beginner.id())).stable()).isEmpty();
    }

    @Test
    void aMountGoesBackIntoACertificateThatKeepsIt() {
        Mount mount = equipNewMount(rider);
        mountRepository.update(mount.named("Fulgur"));
        assertThat(mounts.move(rider.id(), MountPlace.EQUIPPED, MountPlace.CERTIFICATE, mount.id()))
                .isEqualTo(MoveResult.MOVED);

        Item certificate = itemsOf(rider).getFirst();
        assertThat(certificate.template()).isEqualTo(EBONY_CERTIFICATE);
        assertThat(certificate.effects()).containsExactly(ItemEffect.fixed(995, (int) mount.id().value()));
        assertThat(mountRepository.findById(mount.id()).orElseThrow().place()).isEqualTo(MountPlace.CERTIFICATE);

        // Le certificat passe à un autre joueur, qui retrouve la même dragodinde.
        inventoryRepository.delete(certificate.id());
        inventoryRepository.add(beginner.id(), new ItemDraft(EBONY_CERTIFICATE, 1, Optional.empty(),
                certificate.effects()));
        mounts.openPark(beginner.id());
        assertThat(mounts.move(rider.id(), MountPlace.CERTIFICATE, MountPlace.STABLE, mount.id()))
                .as("he no longer has the certificate").isEqualTo(MoveResult.REFUSED);
        assertThat(mounts.move(beginner.id(), MountPlace.CERTIFICATE, MountPlace.STABLE, mount.id()))
                .isEqualTo(MoveResult.MOVED);
        Mount received = mountRepository.findById(mount.id()).orElseThrow();
        assertThat(received.owner()).isEqualTo(beginner.id());
        assertThat(received.name()).isEqualTo("Fulgur");
        assertThat(mountRepository.all()).hasSize(1);
    }

    @Test
    void onlyOneMountIsEquippedAndOnlyItsOwnerTakesIt() {
        Mount first = equipNewMount(rider);
        Mount second = certifyNewMount(rider);
        mounts.move(rider.id(), MountPlace.CERTIFICATE, MountPlace.STABLE, second.id());

        assertThat(mounts.move(rider.id(), MountPlace.STABLE, MountPlace.EQUIPPED, second.id()))
                .isEqualTo(MoveResult.ALREADY_EQUIPPED);
        mounts.openPark(beginner.id());
        assertThat(mounts.move(beginner.id(), MountPlace.STABLE, MountPlace.EQUIPPED, second.id()))
                .isEqualTo(MoveResult.REFUSED);
        assertThat(mounts.move(beginner.id(), MountPlace.EQUIPPED, MountPlace.STABLE, first.id()))
                .isEqualTo(MoveResult.REFUSED);
        assertThat(riderConnection.received()).contains(new CharacterNotification.MountChanged(new MountNotice.Equipped(
                MountSheet.of(first, catalog.experience()))));

        mounts.leavePark(rider.id());
        assertThat(mounts.move(rider.id(), MountPlace.EQUIPPED, MountPlace.STABLE, first.id()))
                .isEqualTo(MoveResult.REFUSED);
    }

    @Test
    void aStoredMountCanBeRenamedOrFreed() {
        Mount mount = certifyNewMount(rider);
        riderConnection.received().clear();

        assertThat(mounts.renameIn(rider.id(), MountPlace.CERTIFICATE, mount.id(), "Foudre")).isTrue();
        Mount renamed = mountRepository.findById(mount.id()).orElseThrow();
        assertThat(renamed.name()).isEqualTo("Foudre");
        assertThat(riderConnection.received()).endsWith(
                new CharacterNotification.MountChanged(new MountNotice.Left(MountPlace.CERTIFICATE, mount.id())),
                new CharacterNotification.MountChanged(new MountNotice.Arrived(MountPlace.CERTIFICATE,
                        MountSheet.of(renamed, catalog.experience()))));
        assertThat(mounts.renameIn(rider.id(), MountPlace.STABLE, mount.id(), "Autre")).isFalse();
        assertThat(mounts.freeIn(rider.id(), MountPlace.STABLE, mount.id())).isFalse();

        assertThat(mounts.freeIn(rider.id(), MountPlace.CERTIFICATE, mount.id())).isTrue();
        assertThat(mountRepository.all()).isEmpty();
        assertThat(itemsOf(rider)).as("its certificate goes with it").isEmpty();
        assertThat(riderConnection.received()).endsWith(counts(0, 0, 0, 0));
    }

    @Test
    void certificatesInTheBankAndOnSaleAreCounted() {
        bank.add(rider.accountId(), new ItemDraft(EBONY_CERTIFICATE, 2, Optional.empty(), List.of()));
        auctions.add(new AuctionListing(0, 4287, rider.accountId(), EBONY_CERTIFICATE, List.of(), LotSize.ONE, 100,
                Instant.EPOCH));
        giveBlankCertificate(rider);

        assertThat(((ParkOpening.Opened) mounts.openPark(rider.id())).counts())
                .isEqualTo(new MountStorageCounts(0, 0, 5, 1, 2, 1));
    }

    @Test
    void ridingGivesTheBonusesAndChangesTheLookForEveryone() {
        Mount mount = equipNewMount(rider);
        mountRepository.update(new Mount(mount.id(), mount.owner(), mount.model(), mount.name(), mount.gender(), 100,
                9_900, MountPlace.EQUIPPED, OptionalInt.empty(), false));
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
                new CharacterNotification.MountChanged(new MountNotice.RidingChanged(true)))
                .hasAtLeastOneElementOfType(CharacterNotification.CharacteristicsChanged.class);
        assertThat(neighbourConnection.received()).hasAtLeastOneElementOfType(MapNotification.AccessoriesChanged.class)
                .filteredOn(CharacterNotification.MountChanged.class::isInstance).singleElement().isInstanceOfSatisfying(
                CharacterNotification.MountChanged.class, changed -> assertThat(changed.notice())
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

        assertThat(mounts.move(rider.id(), MountPlace.EQUIPPED, MountPlace.STABLE, mount.id()))
                .isEqualTo(MoveResult.MOVED);

        assertThat(presence.find(rider.id()).orElseThrow().mount()).isEmpty();
        assertThat(mountRepository.findById(mount.id()).orElseThrow().ridden()).isFalse();
        assertThat(riderConnection.received()).contains(
                new CharacterNotification.MountChanged(new MountNotice.RidingChanged(false)),
                new CharacterNotification.MountChanged(new MountNotice.Unequipped()));
    }

    @Test
    void theRiddenMountTakesItsShareOfFightExperience() {
        Mount mount = equipNewMount(rider);
        mounts.changeExperienceShare(rider.id(), 50);
        assertThat(mounts.shareFightExperience(rider.id(), 60, 10_000, 0)).as("not ridden").isEqualTo(10_000);

        mounts.toggleRide(rider.id());
        long kept = mounts.shareFightExperience(rider.id(), 60, 10_000, 0);

        // 50 % donnés ; la dragodinde (niveau 1, 59 niveaux d'écart) reçoit 10 000 × 70 % × 0,02.
        assertThat(kept).isEqualTo(5_000);
        Mount grown = mountRepository.findById(mount.id()).orElseThrow();
        assertThat(grown.experience()).isEqualTo(140);
        assertThat(grown.level()).isEqualTo(2);
        assertThat(mounts.changeExperienceShare(rider.id(), 200).percent()).isEqualTo(90);
        assertThat(riderConnection.received()).contains(
                new CharacterNotification.MountChanged(new MountNotice.ExperienceShareChanged(90)));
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
                .contains(new CharacterNotification.MountChanged(new MountNotice.Equipped(MountSheet.of(grown,
                        catalog.experience()))))
                .hasAtLeastOneElementOfType(CharacterNotification.CharacteristicsChanged.class);
        assertThat(mounts.changeLevel(rider.id(), 1).orElseThrow().after().level()).isEqualTo(1);
        assertThat(mounts.maxLevel()).isEqualTo(Mount.MAX_LEVEL);
    }

    @Test
    void aChameleonMountTakesItsRiderColoursForEveryone() {
        assertThat(mounts.changeAbility(rider.id(), MountAbility.CHAMELEON, true)).as("no mount").isEmpty();
        Mount mount = equipNewMount(rider);
        mounts.toggleRide(rider.id());
        neighbourConnection.received().clear();

        Mount chameleon = mounts.changeAbility(rider.id(), MountAbility.CHAMELEON, true).orElseThrow();

        assertThat(chameleon.has(MountAbility.CHAMELEON)).isTrue();
        assertThat(mountRepository.findById(mount.id()).orElseThrow().has(MountAbility.CHAMELEON)).isTrue();
        assertThat(presence.find(rider.id()).orElseThrow().mount()).hasValue(new MountLook(3, true));
        assertThat(riderConnection.received()).contains(new CharacterNotification.MountChanged(
                new MountNotice.Equipped(MountSheet.of(chameleon, catalog.experience()))));
        assertThat(neighbourConnection.received())
                .filteredOn(CharacterNotification.MountChanged.class::isInstance).singleElement()
                .isInstanceOfSatisfying(CharacterNotification.MountChanged.class, changed -> assertThat(changed.notice())
                        .isInstanceOfSatisfying(MountNotice.RiderChanged.class,
                                notice -> assertThat(notice.actor().mount()).hasValue(new MountLook(3, true))));

        mounts.toggleRide(rider.id());
        mounts.toggleRide(rider.id());
        assertThat(presence.find(rider.id()).orElseThrow().mount()).as("still chameleon once mounted again")
                .hasValue(new MountLook(3, true));
        assertThat(mounts.changeAbility(rider.id(), MountAbility.CHAMELEON, false).orElseThrow()
                .has(MountAbility.CHAMELEON)).isFalse();
        assertThat(presence.find(rider.id()).orElseThrow().mount()).hasValue(new MountLook(3, false));
    }

    @Test
    void aChameleonPotionChangesTheEquippedMountOnce() {
        assertThat(mounts.canBecomeChameleon(rider.id())).as("no mount").isFalse();
        Mount mount = equipNewMount(rider);
        assertThat(mounts.canBecomeChameleon(rider.id())).isTrue();

        mounts.makeChameleon(rider.id());

        assertThat(mountRepository.findById(mount.id()).orElseThrow().has(MountAbility.CHAMELEON)).isTrue();
        assertThat(mounts.canBecomeChameleon(rider.id())).isFalse();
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
