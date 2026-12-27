package fr.emu129.application.service.mount;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiConsumer;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import fr.emu129.application.port.in.mount.MountUseCase;
import fr.emu129.application.port.out.AuctionRepository;
import fr.emu129.application.port.out.BankRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MountBagRepository;
import fr.emu129.application.port.out.MountCatalog;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.port.out.MountRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.achievement.DeedAnnouncer;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.mount.ExperienceShare;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountLook;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.mount.MountStorageCounts;

/**
 * Dragodindes comme en 1.29 : l'enclos public garde à l'étable les dragodindes de chacun, les range dans des
 * certificats (des objets qui s'échangent) et les équipe ; la dragodinde équipée se monte dès le niveau 60 et
 * donne alors ses bonus, et elle prend une part de l'expérience de combat de son cavalier.
 */
public final class MountService implements MountUseCase {

    /** Effet d'un certificat : la dragodinde qu'il contient (« voir la monture » dans le client). */
    public static final int CERTIFICATE_MOUNT_EFFECT = 995;

    /** Type des certificats de monture (fichier items). */
    private static final int CERTIFICATE_TYPE = 97;

    private final PresenceRegistry presence;
    private final MountRepository mounts;
    private final MountCatalog catalog;
    private final ItemTemplateRepository templates;
    private final Inventories inventories;
    private final BankRepository bank;
    private final AuctionRepository auctions;
    private final MountBagRepository bags;
    private final RandomGenerator random;
    private final DeedAnnouncer deeds = new DeedAnnouncer();
    /** Étable ouverte par chaque personnage : la carte de son enclos. */
    private final Map<CharacterId, Integer> openParks = new HashMap<>();

    public MountService(PresenceRegistry presence, MountRepository mounts, MountCatalog catalog,
                        ItemTemplateRepository templates, Inventories inventories, BankRepository bank,
                        AuctionRepository auctions, MountBagRepository bags, RandomGenerator random) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.mounts = Objects.requireNonNull(mounts, "mounts");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.bank = Objects.requireNonNull(bank, "bank");
        this.auctions = Objects.requireNonNull(auctions, "auctions");
        this.bags = Objects.requireNonNull(bags, "bags");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** Prévient listener de ce que font les personnages, pour leurs succès. */
    public void onDeed(BiConsumer<CharacterId, Deed> listener) {
        deeds.listen(listener);
    }

    @Override
    public Status status(CharacterId characterId) {
        return new Status(mounts.findEquipped(characterId).map(this::sheet), mounts.experienceShare(characterId));
    }

    @Override
    public Optional<MountPark> parkHere(CharacterId characterId) {
        return presence.find(characterId).flatMap(player -> catalog.findPark(player.mapId()));
    }

    @Override
    public synchronized ParkOpening openPark(CharacterId characterId) {
        Optional<OnlinePlayer> found = presence.find(characterId);
        if (found.isEmpty() || found.get().fighting()) {
            return new ParkOpening.Refused("not in game or fighting");
        }
        int mapId = found.get().mapId();
        Optional<MountPark> park = catalog.findPark(mapId);
        if (park.isEmpty()) {
            return new ParkOpening.Refused("no public mount park on map " + mapId);
        }
        openParks.put(characterId, mapId);
        fillBlankCertificates(characterId);
        return new ParkOpening.Opened(park.get(), sheets(mounts.findStabled(characterId, mapId)),
                sheets(certified(characterId)), count(found.get(), park.get()));
    }

    private List<MountSheet> sheets(List<Mount> found) {
        return found.stream().map(this::sheet).toList();
    }

    @Override
    public synchronized void leavePark(CharacterId characterId) {
        openParks.remove(characterId);
    }

    @Override
    public synchronized MoveResult move(CharacterId characterId, MountPlace from, MountPlace to, MountId mountId) {
        Optional<Mount> found = inOpenPark(characterId).flatMap(player -> findIn(characterId, from, mountId));
        if (found.isEmpty() || from == to) {
            return MoveResult.REFUSED;
        }
        int parkMapId = openParks.get(characterId);
        Mount mount = found.get();
        if (isLoaded(characterId, mount)) {
            return MoveResult.REFUSED;
        }
        if (to == MountPlace.EQUIPPED && mounts.findEquipped(characterId).isPresent()) {
            return MoveResult.ALREADY_EQUIPPED;
        }
        if (!hasRoom(characterId, to, parkMapId, mount)) {
            return MoveResult.REFUSED;
        }
        takeOut(characterId, mount);
        Mount moved = switch (to) {
            case EQUIPPED -> mount.equippedBy(characterId);
            case STABLE -> mount.stabledIn(parkMapId, characterId);
            case CERTIFICATE -> mount.certified();
        };
        mounts.update(moved);
        if (to == MountPlace.EQUIPPED) {
            notify(characterId, new MountNotice.Equipped(sheet(moved)));
            notify(characterId, new MountNotice.ExperienceShareChanged(mounts.experienceShare(characterId).percent()));
        } else {
            if (to == MountPlace.CERTIFICATE) {
                giveCertificate(characterId, moved);
            }
            notify(characterId, new MountNotice.Arrived(to, sheet(moved)));
        }
        tellCounts(characterId);
        return MoveResult.MOVED;
    }

    /** Une dragodinde chargée ne quitte pas son cavalier ; il en est prévenu. */
    private boolean isLoaded(CharacterId owner, Mount mount) {
        if (bags.load(mount.id()).items().isEmpty()) {
            return false;
        }
        notify(owner, new MountNotice.BagNotEmpty());
        return true;
    }

    private boolean hasRoom(CharacterId owner, MountPlace place, int parkMapId, Mount mount) {
        return switch (place) {
            case EQUIPPED -> true;
            case STABLE -> mounts.findStabled(owner, parkMapId).size() < MountPark.STABLE_CAPACITY;
            case CERTIFICATE -> templates.findById(mount.model().certificateTemplateId()).isPresent();
        };
    }

    @Override
    public synchronized boolean renameIn(CharacterId characterId, MountPlace place, MountId mountId, String name) {
        Optional<Mount> found = inOpenPark(characterId).flatMap(player -> findIn(characterId, place, mountId));
        if (found.isEmpty()) {
            return false;
        }
        if (place == MountPlace.EQUIPPED) {
            return rename(characterId, name);
        }
        Mount renamed = found.get().named(name);
        mounts.update(renamed);
        notify(characterId, new MountNotice.Left(place, mountId));
        notify(characterId, new MountNotice.Arrived(place, sheet(renamed)));
        return true;
    }

    @Override
    public synchronized boolean freeIn(CharacterId characterId, MountPlace place, MountId mountId) {
        Optional<Mount> found = inOpenPark(characterId).flatMap(player -> findIn(characterId, place, mountId));
        if (found.isEmpty() || isLoaded(characterId, found.get())) {
            return false;
        }
        takeOut(characterId, found.get());
        mounts.delete(mountId);
        tellCounts(characterId);
        deeds.announce(characterId, new Deed.MountFreed());
        return true;
    }

    /** Le personnage, s'il est encore devant l'enclos dont il a ouvert l'étable. */
    private Optional<OnlinePlayer> inOpenPark(CharacterId characterId) {
        Integer parkMapId = openParks.get(characterId);
        return presence.find(characterId).filter(player -> parkMapId != null && player.mapId() == parkMapId);
    }

    private Optional<Mount> findIn(CharacterId owner, MountPlace place, MountId mountId) {
        return switch (place) {
            case EQUIPPED -> mounts.findEquipped(owner).filter(mount -> mount.id().equals(mountId));
            case STABLE -> stabledMount(owner, openParks.get(owner), mountId);
            case CERTIFICATE -> certified(owner).stream().filter(mount -> mount.id().equals(mountId)).findFirst();
        };
    }

    /** Retire la dragodinde de là où elle est : elle est démontée, ou son certificat disparaît. */
    private void takeOut(CharacterId owner, Mount mount) {
        if (mount.place() == MountPlace.EQUIPPED) {
            if (mount.ridden()) {
                dismount(owner, mount);
            }
            notify(owner, new MountNotice.Unequipped());
            return;
        }
        if (mount.place() == MountPlace.CERTIFICATE) {
            Inventory inventory = inventories.of(owner);
            certificatesIn(inventory).filter(item -> contains(item, mount.id())).findFirst()
                    .flatMap(item -> inventory.remove(item.id(), item.quantity()))
                    .ifPresent(removal -> inventories.apply(owner, inventory, removal));
        }
        notify(owner, new MountNotice.Left(mount.place(), mount.id()));
    }

    /** Un certificat vierge (donné par un maître du jeu, acheté…) reçoit une dragodinde neuve de sa race. */
    private void fillBlankCertificates(CharacterId owner) {
        List<Item> blanks = certificatesIn(inventories.of(owner)).filter(item -> mountIdOf(item).isEmpty()).toList();
        for (Item blank : blanks) {
            Optional<MountModel> model = catalog.findModelByCertificate(blank.template().id());
            Inventory inventory = inventories.of(owner);
            Optional<List<InventoryChange>> removal = inventory.remove(blank.id(), blank.quantity());
            if (model.isEmpty() || removal.isEmpty()) {
                continue;
            }
            inventories.apply(owner, inventory, removal.get());
            for (int i = 0; i < blank.quantity(); i++) {
                Gender gender = random.nextBoolean() ? Gender.MALE : Gender.FEMALE;
                giveCertificate(owner, mounts.create(owner, model.get(), gender, MountPlace.CERTIFICATE));
            }
        }
    }

    private void giveCertificate(CharacterId owner, Mount mount) {
        templates.findById(mount.model().certificateTemplateId()).ifPresent(template -> {
            Inventory inventory = inventories.of(owner);
            inventories.apply(owner, inventory, inventory.add(template, 1,
                    List.of(ItemEffect.fixed(CERTIFICATE_MOUNT_EFFECT, Math.toIntExact(mount.id().value())))));
        });
    }

    /** Les dragodindes rangées dans les certificats de son sac. */
    private List<Mount> certified(CharacterId owner) {
        return certificatesIn(inventories.of(owner))
                .flatMap(item -> mountIdOf(item).stream().boxed())
                .flatMap(id -> mounts.findById(new MountId(id)).stream())
                .filter(mount -> mount.place() == MountPlace.CERTIFICATE)
                .toList();
    }

    private static Stream<Item> certificatesIn(Inventory inventory) {
        return inventory.items().stream()
                .filter(item -> !item.isEquipped() && item.template().typeId() == CERTIFICATE_TYPE);
    }

    private static boolean contains(Item certificate, MountId mountId) {
        OptionalInt contained = mountIdOf(certificate);
        return contained.isPresent() && contained.getAsInt() == mountId.value();
    }

    private void tellCounts(CharacterId characterId) {
        presence.find(characterId).ifPresent(player -> catalog.findPark(player.mapId()).ifPresent(park ->
                notify(characterId, new MountNotice.StorageCounted(count(player, park)))));
    }

    private MountStorageCounts count(OnlinePlayer player, MountPark park) {
        CharacterId characterId = player.character().id();
        AccountId accountId = player.character().accountId();
        return new MountStorageCounts(mounts.findStabled(characterId, park.mapId()).size(), park.size(),
                countCertificates(inventories.of(characterId)), countCertificates(bank.load(accountId).items()),
                Math.toIntExact(auctions.findBySeller(accountId).stream()
                        .filter(listing -> listing.template().typeId() == CERTIFICATE_TYPE).count()));
    }

    private static int countCertificates(Inventory inventory) {
        return certificatesIn(inventory).mapToInt(Item::quantity).sum();
    }

    private Optional<Mount> stabledMount(CharacterId owner, int parkMapId, MountId mountId) {
        return mounts.findById(mountId)
                .filter(mount -> mount.owner().equals(owner) && mount.isStabledIn(parkMapId));
    }

    private static OptionalInt mountIdOf(Item certificate) {
        return certificate.effects().stream()
                .filter(effect -> effect.effectId() == CERTIFICATE_MOUNT_EFFECT && effect.min() > 0)
                .mapToInt(ItemEffect::min)
                .findFirst();
    }

    @Override
    public Optional<MountSheet> describe(MountId mountId) {
        return mounts.findById(mountId).map(this::sheet);
    }

    private MountSheet sheet(Mount mount) {
        return MountSheet.of(mount, catalog.experience()).carrying(bags.load(mount.id()).usedPods());
    }

    @Override
    public synchronized boolean rename(CharacterId characterId, String name) {
        Optional<Mount> equipped = mounts.findEquipped(characterId);
        if (equipped.isEmpty()) {
            return false;
        }
        Mount renamed = equipped.get().named(name);
        mounts.update(renamed);
        notify(characterId, new MountNotice.Renamed(renamed.name()));
        return true;
    }

    @Override
    public synchronized RideResult toggleRide(CharacterId characterId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        Optional<Mount> equipped = mounts.findEquipped(characterId);
        if (player.isEmpty() || equipped.isEmpty() || player.get().fighting()) {
            return RideResult.REFUSED;
        }
        if (equipped.get().ridden()) {
            dismount(characterId, equipped.get());
            return RideResult.DISMOUNTED;
        }
        if (player.get().character().level().value() < Mount.RIDER_MIN_LEVEL) {
            return RideResult.REFUSED;
        }
        // On ne chevauche pas avec un familier : il retourne dans le sac.
        Inventory inventory = inventories.of(characterId);
        inventory.equippedIn(EquipmentSlot.PET).ifPresent(pet -> {
            if (inventory.move(pet.id(), Optional.empty(), player.get().character().wearer())
                    instanceof Inventory.MoveResult.Moved moved) {
                inventories.apply(characterId, inventory, moved.changes());
            }
        });
        Mount ridden = equipped.get().riding(true);
        mounts.update(ridden);
        showRider(characterId, Optional.of(MountLook.of(ridden)));
        notify(characterId, new MountNotice.Equipped(sheet(ridden)));
        notify(characterId, new MountNotice.RidingChanged(true));
        inventories.showSheet(characterId);
        return RideResult.MOUNTED;
    }

    private void dismount(CharacterId characterId, Mount ridden) {
        Mount walking = ridden.riding(false);
        mounts.update(walking);
        showRider(characterId, Optional.empty());
        notify(characterId, new MountNotice.Equipped(sheet(walking)));
        notify(characterId, new MountNotice.RidingChanged(false));
        inventories.showSheet(characterId);
    }

    /** Le cavalier change d'allure : tous les joueurs de sa carte, lui compris, le redessinent. */
    private void showRider(CharacterId characterId, Optional<MountLook> look) {
        presence.find(characterId).ifPresent(player -> {
            OnlinePlayer updated = player.riding(look);
            presence.place(updated);
            if (!updated.fighting()) {
                GameNotification changed = new GameNotification.MountChanged(
                        new MountNotice.RiderChanged(updated.toActor()));
                presence.playersOn(updated.mapId()).forEach(other -> other.connection().notify(changed));
            }
        });
    }

    @Override
    public synchronized ExperienceShare changeExperienceShare(CharacterId characterId, int percent) {
        ExperienceShare share = ExperienceShare.clamped(percent);
        mounts.saveExperienceShare(characterId, share);
        notify(characterId, new MountNotice.ExperienceShareChanged(share.percent()));
        return share;
    }

    @Override
    public synchronized boolean free(CharacterId characterId) {
        Optional<Mount> equipped = mounts.findEquipped(characterId);
        if (equipped.isEmpty() || isLoaded(characterId, equipped.get())) {
            return false;
        }
        if (equipped.get().ridden()) {
            dismount(characterId, equipped.get());
        }
        mounts.delete(equipped.get().id());
        notify(characterId, new MountNotice.Unequipped());
        deeds.announce(characterId, new Deed.MountFreed());
        return true;
    }

    /**
     * Place la dragodinde équipée du personnage à ce niveau, au début de son expérience (maître du jeu). S'il la
     * chevauche, ses bonus suivent aussitôt.
     *
     * @return la dragodinde avant et après ; vide s'il n'en a pas d'équipée
     */
    public synchronized Optional<LevelChange> changeLevel(CharacterId characterId, int level) {
        if (level < 1 || level > maxLevel()) {
            throw new IllegalArgumentException("Invalid mount level " + level);
        }
        Optional<Mount> equipped = mounts.findEquipped(characterId);
        if (equipped.isEmpty()) {
            return Optional.empty();
        }
        Mount changed = equipped.get().atLevel(level, catalog.experience());
        mounts.update(changed);
        notify(characterId, new MountNotice.Equipped(sheet(changed)));
        if (changed.ridden()) {
            inventories.showSheet(characterId);
        }
        return Optional.of(new LevelChange(equipped.get(), changed));
    }

    /**
     * Rend caméléone la dragodinde équipée, ou lui rend ses propres couleurs (maître du jeu). Si son cavalier la
     * chevauche, toute la carte le redessine aussitôt.
     *
     * @return la dragodinde changée ; vide sans dragodinde équipée
     */
    public synchronized Optional<Mount> changeChameleon(CharacterId characterId, boolean chameleon) {
        Optional<Mount> equipped = mounts.findEquipped(characterId);
        if (equipped.isEmpty()) {
            return Optional.empty();
        }
        Mount changed = equipped.get().withChameleon(chameleon);
        mounts.update(changed);
        notify(characterId, new MountNotice.Equipped(sheet(changed)));
        if (changed.ridden()) {
            showRider(characterId, Optional.of(MountLook.of(changed)));
        }
        return Optional.of(changed);
    }

    /** Niveau maximal d'une dragodinde, borné par les paliers d'expérience connus. */
    public int maxLevel() {
        int known = catalog.experience().size();
        return known == 0 ? Mount.MAX_LEVEL : Math.min(Mount.MAX_LEVEL, known);
    }

    /** Un changement de niveau d'une dragodinde. */
    public record LevelChange(Mount before, Mount after) {
        public LevelChange {
            Objects.requireNonNull(before, "before");
            Objects.requireNonNull(after, "after");
        }
    }

    /**
     * Expérience de combat d'un vainqueur : s'il chevauche sa dragodinde, elle en prend sa part.
     *
     * @return l'expérience qui reste au personnage
     */
    public synchronized long shareFightExperience(CharacterId characterId, int riderLevel, long won) {
        Optional<Mount> ridden = mounts.findEquipped(characterId).filter(Mount::ridden);
        if (ridden.isEmpty() || won <= 0) {
            return won;
        }
        ExperienceShare.Split split = mounts.experienceShare(characterId)
                .split(won, riderLevel, ridden.get().level());
        Mount grown = ridden.get().gainingExperience(split.mountGain(), catalog.experience());
        mounts.update(grown);
        notify(characterId, new MountNotice.Equipped(sheet(grown)));
        if (grown.level() != ridden.get().level()) {
            inventories.showSheet(characterId);
        }
        return split.kept();
    }

    private void notify(CharacterId characterId, MountNotice notice) {
        presence.find(characterId).ifPresent(player -> player.connection()
                .notify(new GameNotification.MountChanged(notice)));
    }
}
