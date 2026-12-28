package fr.emu129.application.service.mount;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import fr.emu129.application.port.in.mount.MountUseCase;
import fr.emu129.application.port.out.AuctionRepository;
import fr.emu129.application.port.out.BankRepository;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MountBagRepository;
import fr.emu129.application.port.out.MountCatalog;
import fr.emu129.application.port.out.MountMessage;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.port.out.MountRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.deed.DeedAnnouncer;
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
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.Wearer;
import fr.emu129.domain.mount.Ancestry;
import fr.emu129.domain.mount.Breeding;
import fr.emu129.domain.mount.BreedingItem;
import fr.emu129.domain.mount.ExperienceShare;
import fr.emu129.domain.mount.Heredity;
import fr.emu129.domain.mount.LaidObject;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountAbility;
import fr.emu129.domain.mount.MountFood;
import fr.emu129.domain.mount.MountGauges;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountLook;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountParent;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.mount.MountStorageCounts;
import fr.emu129.domain.mount.Pregnancy;
import fr.emu129.domain.mount.WildMount;

/**
 * Dragodindes comme en 1.29 : un enclos garde à l'étable les dragodindes de chacun, les range dans des
 * certificats (des objets qui s'échangent) et les équipe ; la dragodinde équipée se monte dès le niveau 60 et
 * donne alors ses bonus, et elle prend une part de l'expérience de combat de son cavalier. En liberté dans l'enclos,
 * elle s'élève avec les objets qui s'y trouvent (voir {@link Paddocks}).
 *
 * <p>Une étable est propre à son enclos. Quand un enclos de guilde se ferme à un joueur, celles de ses dragodindes qui
 * y sont restées le rejoignent à la prochaine étable qu'il ouvre.
 */
public final class MountService implements MountUseCase {

    /** Effet d'un certificat : la dragodinde qu'il contient (« voir la monture » dans le client). */
    public static final int CERTIFICATE_MOUNT_EFFECT = 995;

    /** Type des certificats de monture (fichier items). */
    private static final int CERTIFICATE_TYPE = 97;
    /** Type des filets de capture, qui se portent comme une arme. */
    private static final int NET_TYPE = 99;
    /** Pour cent de chances de capture qu'apporte un filet. */
    private static final int NET_CHANCE_EFFECT = 706;
    private static final int PERCENT = 100;

    /** Démonteur : il récupère un objet d'élevage posé, et sert autant de fois qu'on veut. */
    private static final int DISMANTLER = 8010;

    private final PresenceRegistry presence;
    private final MountRepository mounts;
    private final MountCatalog catalog;
    private final ItemTemplateRepository templates;
    private final Inventories inventories;
    private final BankRepository bank;
    private final AuctionRepository auctions;
    private final MountBagRepository bags;
    private final RandomGenerator random;
    private final Paddocks paddocks;
    private final ParkAccess access;
    private final Clock clock;
    private final DeedAnnouncer deeds = new DeedAnnouncer();
    /** Étable ouverte par chaque personnage : la carte de son enclos. */
    private final Map<CharacterId, Integer> openParks = new HashMap<>();

    public MountService(PresenceRegistry presence, MountRepository mounts, MountCatalog catalog,
                        ItemTemplateRepository templates, Inventories inventories, BankRepository bank,
                        AuctionRepository auctions, MountBagRepository bags, RandomGenerator random,
                        Paddocks paddocks, ParkAccess access, Clock clock) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.mounts = Objects.requireNonNull(mounts, "mounts");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.bank = Objects.requireNonNull(bank, "bank");
        this.auctions = Objects.requireNonNull(auctions, "auctions");
        this.bags = Objects.requireNonNull(bags, "bags");
        this.random = Objects.requireNonNull(random, "random");
        this.paddocks = Objects.requireNonNull(paddocks, "paddocks");
        this.access = Objects.requireNonNull(access, "access");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Prévient listener de ce que font les personnages, pour leurs succès. */
    public void onDeed(BiConsumer<CharacterId, Deed> listener) {
        deeds.listen(listener);
        paddocks.onDeed(listener);
    }

    @Override
    public Status status(CharacterId characterId) {
        return new Status(mounts.findEquipped(characterId).map(this::sheet), mounts.experienceShare(characterId));
    }

    @Override
    public boolean standsInPark(CharacterId characterId) {
        return presence.find(characterId).filter(player -> catalog.findPark(player.mapId())
                .filter(park -> paddocks.encloses(park, player.cellId())).isPresent()).isPresent();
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
            return new ParkOpening.Refused("no mount park on map " + mapId);
        }
        Optional<MountMessage> refusal = access.refusal(characterId, park.get());
        if (refusal.isPresent()) {
            notify(characterId, new MountNotice.Told(refusal.get()));
            return new ParkOpening.Refused("mount park " + mapId + " refused: " + refusal.get());
        }
        gatherStranded(characterId, park.get());
        openParks.put(characterId, mapId);
        assistBirths(characterId, park.get(), Stream.concat(mounts.findStabled(characterId, mapId).stream(),
                parked(characterId, mapId).stream()).toList());
        fillBlankCertificates(characterId);
        return new ParkOpening.Opened(park.get(), sheets(mounts.findStabled(characterId, mapId)),
                sheets(shownParked(characterId, park.get())), sheets(certified(characterId)),
                count(found.get(), park.get()));
    }

    /** Ses dragodindes restées dans des enclos qui lui sont fermés le rejoignent à l'étable qu'il ouvre. */
    private void gatherStranded(CharacterId owner, MountPark opened) {
        List<Mount> stranded = mounts.findLeftInParks(owner).stream()
                .filter(mount -> mount.parkMapId().orElseThrow() != opened.mapId() && isStranded(mount)).toList();
        stranded.forEach(mount -> returnToStable(mount, opened));
        if (!stranded.isEmpty()) {
            inform(owner, stranded.size() == 1
                    ? "La dragodinde que tu avais laissée dans un enclos de guilde t'attend dans cette étable."
                    : "Les " + stranded.size() + " dragodindes que tu avais laissées dans des enclos de guilde "
                            + "t'attendent dans cette étable.");
        }
    }

    /** Elle est dans un enclos dont son propriétaire ne peut plus ouvrir l'étable. */
    private boolean isStranded(Mount mount) {
        return catalog.findPark(mount.parkMapId().orElseThrow())
                .filter(park -> access.opensTo(mount.owner(), park)).isEmpty();
    }

    private Mount returnToStable(Mount mount, MountPark park) {
        if (mount.place() == MountPlace.PARK) {
            paddocks.release(mount);
        }
        Mount stabled = mount.stabledIn(park.mapId(), mount.owner());
        mounts.update(stabled);
        return stabled;
    }

    /** L'enclos change de guilde : les dragodindes en liberté rentrent à l'étable, et leurs propriétaires le savent. */
    synchronized void empty(MountPark park) {
        mounts.findParked(park.mapId()).forEach(mount -> {
            returnToStable(mount, park);
            notify(mount.owner(), new MountNotice.Told(MountMessage.STABLED_BY_SALE, mount.name()));
        });
    }

    /** Il a quitté sa guilde : ses dragodindes ne restent pas en liberté dans les enclos qu'elle garde. */
    synchronized void leaveGuildParks(CharacterId owner) {
        List<Mount> leaving = mounts.findLeftInParks(owner).stream()
                .filter(mount -> mount.place() == MountPlace.PARK && isStranded(mount)).toList();
        leaving.forEach(mount -> catalog.findPark(mount.parkMapId().orElseThrow())
                .ifPresent(park -> returnToStable(mount, park)));
        if (!leaving.isEmpty()) {
            inform(owner, "Tes dragodindes ont quitté les enclos de la guilde : tu les retrouveras dans la prochaine "
                    + "étable que tu ouvriras.");
        }
    }

    /**
     * Les femelles à terme mettent bas devant leur propriétaire, dans l'étable ou l'enclos ; s'il a trop tardé, leurs
     * petits n'ont pas survécu.
     *
     * @return les petits, à l'étable
     */
    private List<Mount> assistBirths(CharacterId owner, MountPark park, List<Mount> mothers) {
        List<Mount> born = new ArrayList<>();
        mothers.forEach(mother -> mother.pregnancyAt(clock.instant()).ifPresent(stage -> {
                    if (stage == Pregnancy.Stage.DUE) {
                        born.addAll(deliver(owner, mother, park));
                    } else if (stage == Pregnancy.Stage.TOO_LATE) {
                        mounts.update(mother.delivered());
                        notify(owner, new MountNotice.Told(MountMessage.LITTER_LOST));
                    }
                }));
        if (!born.isEmpty() && mounts.findStabled(owner, park.mapId()).size() > MountPark.STABLE_CAPACITY) {
            tellFull(owner, MountMessage.STABLE_FULL);
        }
        return born;
    }

    private List<Mount> deliver(CharacterId owner, Mount mother, MountPark park) {
        MountParent father = mother.breeding().pregnancy().orElseThrow().father();
        MountParent parent = MountParent.of(mother);
        int litter = Heredity.drawLitter(father, parent, random);
        List<Mount> born = new ArrayList<>();
        for (int i = 0; i < litter; i++) {
            born.add(giveBirth(owner, father, parent, park));
        }
        notify(owner, litter == 1 ? new MountNotice.Told(MountMessage.ONE_BIRTH)
                : new MountNotice.Told(MountMessage.SEVERAL_BIRTHS, String.valueOf(litter)));
        if (mother.model().wild()) {
            if (mother.place() == MountPlace.PARK) {
                paddocks.release(mother);
            }
            mounts.delete(mother.id());
            notify(owner, new MountNotice.Told(MountMessage.WILD_FEMALE_FLED, " " + mother.name()));
        } else {
            mounts.update(mother.delivered());
        }
        born.forEach(baby -> deeds.announce(owner, new Deed.MountBorn(baby.model().id())));
        return born;
    }

    private Mount giveBirth(CharacterId owner, MountParent father, MountParent mother, MountPark park) {
        int race = catalog.crossings().drawChild(father, mother, random);
        MountModel model = catalog.findModel(race).or(() -> catalog.findModel(mother.race())).orElseThrow();
        Gender gender = random.nextBoolean() ? Gender.MALE : Gender.FEMALE;
        int serenity = random.nextInt(MountGauges.MIN_SERENITY, MountGauges.MAX_SERENITY + 1);
        Mount baby = mounts.create(owner, model, gender, MountPlace.CERTIFICATE)
                .stabledIn(park.mapId(), owner)
                .withAbilities(Heredity.drawAbilities(father, mother, random))
                .with(MountGauges.newborn(serenity))
                .with(Breeding.newborn(Ancestry.ofChild(father, mother)));
        mounts.update(baby);
        return baby;
    }

    @Override
    public synchronized boolean castrate(CharacterId characterId) {
        Optional<Mount> equipped = mounts.findEquipped(characterId).filter(mount -> !mount.breeding().castrated());
        equipped.ifPresent(mount -> notify(characterId, new MountNotice.Equipped(sheet(castrate(mount)))));
        return equipped.isPresent();
    }

    @Override
    public synchronized boolean castrateIn(CharacterId characterId, MountPlace place, MountId mountId) {
        Optional<Mount> found = inOpenPark(characterId).flatMap(player -> findIn(characterId, place, mountId))
                .filter(mount -> !mount.breeding().castrated());
        found.ifPresent(mount -> {
            Mount castrated = castrate(mount);
            if (place == MountPlace.EQUIPPED) {
                notify(characterId, new MountNotice.Equipped(sheet(castrated)));
            } else {
                showAgain(characterId, castrated);
            }
        });
        return found.isPresent();
    }

    private Mount castrate(Mount mount) {
        Mount castrated = mount.castrated();
        mounts.update(castrated);
        deeds.announce(mount.owner(), new Deed.MountCastrated());
        return castrated;
    }

    /** Ses dragodindes en liberté dans cet enclos. */
    private List<Mount> parked(CharacterId owner, int mapId) {
        return mounts.findParked(mapId).stream().filter(mount -> mount.owner().equals(owner)).toList();
    }

    /** Celles qu'il voit dans l'enclos depuis l'étable : les siennes, et toutes s'il s'occupe de celles des autres. */
    private List<Mount> shownParked(CharacterId viewer, MountPark park) {
        return access.managesOthersIn(viewer, park) ? mounts.findParked(park.mapId()) : parked(viewer, park.mapId());
    }

    /** Les places prises dans l'enclos : chacun a les siennes dans un enclos public, une guilde se les partage. */
    private int placesTakenIn(CharacterId owner, MountPark park) {
        return park.isPublic() ? parked(owner, park.mapId()).size() : mounts.findParked(park.mapId()).size();
    }

    /** Ce qui se trouve dans un enclos, où que soit celui qui regarde. */
    synchronized ParkView lookAt(MountPark park) {
        return new ParkView(paddocks.mountsOn(park.mapId()), paddocks.objectsOn(park.mapId()));
    }

    @Override
    public synchronized ParkView lookAtPark(CharacterId characterId) {
        return presence.find(characterId)
                .map(player -> new ParkView(paddocks.mountsOn(player.mapId()), paddocks.objectsOn(player.mapId())))
                .orElse(ParkView.EMPTY);
    }

    @Override
    public synchronized int stirParkedMounts() {
        return paddocks.stir();
    }

    @Override
    public synchronized void callParkedMount(CharacterId characterId, int emoteId) {
        presence.find(characterId).filter(player -> !player.fighting())
                .ifPresent(player -> paddocks.call(player, emoteId));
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
        Optional<OnlinePlayer> player = inOpenPark(characterId);
        Optional<Mount> others = from == MountPlace.PARK && to == MountPlace.STABLE
                ? player.flatMap(manager -> mountOfAnother(manager, mountId)) : Optional.empty();
        if (others.isPresent()) {
            return stableForOwner(player.orElseThrow(), others.get());
        }
        Optional<Mount> found = player.flatMap(present -> findIn(characterId, from, mountId));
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
        if (to == MountPlace.PARK) {
            Mount parked = paddocks.admit(mount, catalog.findPark(parkMapId).orElseThrow(), characterId);
            notify(characterId, new MountNotice.Arrived(to, sheet(parked)));
            tellCounts(characterId);
            return MoveResult.MOVED;
        }
        Mount moved = switch (to) {
            case EQUIPPED -> mount.equippedBy(characterId);
            case STABLE -> mount.stabledIn(parkMapId, characterId);
            case CERTIFICATE -> mount.certified();
            case PARK -> throw new IllegalStateException("Handled above");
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
        if (to == MountPlace.STABLE && moved.pregnancyAt(clock.instant()).isPresent()) {
            assistBirths(characterId, catalog.findPark(parkMapId).orElseThrow(), List.of(moved))
                    .forEach(baby -> notify(characterId, new MountNotice.Arrived(to, sheet(baby))));
            mounts.findById(mountId).ifPresentOrElse(mother -> showAgain(characterId, mother),
                    () -> notify(characterId, new MountNotice.Left(to, mountId)));
        }
        tellCounts(characterId);
        return MoveResult.MOVED;
    }

    /** Une dragodinde en liberté sur sa carte, que sa guilde lui permet de gérer sans qu'elle soit à lui. */
    private Optional<Mount> mountOfAnother(OnlinePlayer manager, MountId mountId) {
        CharacterId managerId = manager.character().id();
        return catalog.findPark(manager.mapId()).filter(park -> access.managesOthersIn(managerId, park))
                .flatMap(park -> mounts.findById(mountId))
                .filter(mount -> mount.isParkedIn(manager.mapId()) && !mount.owner().equals(managerId));
    }

    /** Il remet la dragodinde d'un autre membre à l'étable de son propriétaire, qui en est prévenu. */
    private MoveResult stableForOwner(OnlinePlayer manager, Mount mount) {
        CharacterId managerId = manager.character().id();
        CharacterId owner = mount.owner();
        MountPark park = catalog.findPark(manager.mapId()).orElseThrow();
        if (mounts.findStabled(owner, park.mapId()).size() >= MountPark.STABLE_CAPACITY) {
            tellFull(managerId, MountMessage.STABLE_FULL);
            return MoveResult.REFUSED;
        }
        Mount stabled = returnToStable(mount, park);
        notify(managerId, new MountNotice.Left(MountPlace.PARK, mount.id()));
        tellCounts(managerId);
        notify(owner, new MountNotice.Told(MountMessage.STABLED_BY_GUILDMATE, mount.name(), paddocks.placeOf(park),
                manager.character().name().value()));
        if (inOpenPark(owner).filter(present -> present.mapId() == park.mapId()).isPresent()) {
            notify(owner, new MountNotice.Left(MountPlace.PARK, mount.id()));
            notify(owner, new MountNotice.Arrived(MountPlace.STABLE, sheet(stabled)));
            tellCounts(owner);
        }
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
            case STABLE -> mounts.findStabled(owner, parkMapId).size() < MountPark.STABLE_CAPACITY
                    || tellFull(owner, MountMessage.STABLE_FULL);
            case PARK -> catalog.findPark(parkMapId).filter(park -> placesTakenIn(owner, park) < park.size()).isPresent()
                    || tellFull(owner, MountMessage.PARK_FULL);
            case CERTIFICATE -> templates.findById(mount.model().certificateTemplateId()).isPresent();
        };
    }

    private boolean tellFull(CharacterId owner, MountMessage message) {
        notify(owner, new MountNotice.Told(message));
        return false;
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
        showAgain(characterId, renamed);
        if (place == MountPlace.PARK) {
            paddocks.redraw(renamed);
        }
        return true;
    }

    /** L'étable ouverte montre la dragodinde telle qu'elle est devenue. */
    private void showAgain(CharacterId characterId, Mount changed) {
        notify(characterId, new MountNotice.Left(changed.place(), changed.id()));
        notify(characterId, new MountNotice.Arrived(changed.place(), sheet(changed)));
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

    /** Le personnage, s'il est encore devant l'enclos dont il a ouvert l'étable et qu'elle ne s'est pas fermée à lui. */
    private Optional<OnlinePlayer> inOpenPark(CharacterId characterId) {
        Integer parkMapId = openParks.get(characterId);
        return presence.find(characterId).filter(player -> parkMapId != null && player.mapId() == parkMapId)
                .filter(player -> catalog.findPark(parkMapId).filter(park -> access.opensTo(characterId, park))
                        .isPresent());
    }

    private Optional<Mount> findIn(CharacterId owner, MountPlace place, MountId mountId) {
        return switch (place) {
            case EQUIPPED -> mounts.findEquipped(owner).filter(mount -> mount.id().equals(mountId));
            case STABLE -> stabledMount(owner, openParks.get(owner), mountId);
            case PARK -> parkedMount(owner, openParks.get(owner), mountId);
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
        if (mount.place() == MountPlace.PARK) {
            paddocks.release(mount);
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
        return new MountStorageCounts(mounts.findStabled(characterId, park.mapId()).size(),
                placesTakenIn(characterId, park), park.size(),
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

    private Optional<Mount> parkedMount(CharacterId owner, int parkMapId, MountId mountId) {
        return mounts.findById(mountId)
                .filter(mount -> mount.owner().equals(owner) && mount.isParkedIn(parkMapId));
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

    @Override
    public Optional<MountSheet> describeParked(CharacterId characterId, MountId mountId) {
        return presence.find(characterId).flatMap(player -> parkedMount(characterId, player.mapId(), mountId)
                        .or(() -> mountOfAnother(player, mountId)))
                .map(this::sheet);
    }

    private MountSheet sheet(Mount mount) {
        return MountSheet.of(mount.restedAt(clock.instant()), catalog.experience())
                .carrying(bags.load(mount.id()).usedPods()).at(clock.instant());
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
        if (player.get().character().level().value() < Mount.RIDER_MIN_LEVEL
                || player.get().appearance().incarnated()) {
            return RideResult.REFUSED;
        }
        Mount rested = equipped.get().restedAt(clock.instant());
        if (rested.model().wild()) {
            inform(characterId, "Une dragodinde sauvage ne se laisse pas monter.");
            return RideResult.UNFIT;
        }
        if (!rested.mountable()) {
            notify(characterId, new MountNotice.Told(rested.adult() ? MountMessage.EXHAUSTED
                    : MountMessage.TOO_YOUNG_TO_RIDE));
            return RideResult.UNFIT;
        }
        // On ne chevauche pas avec un familier : il retourne dans le sac.
        Inventory inventory = inventories.of(characterId);
        inventory.equippedIn(EquipmentSlot.PET).ifPresent(pet -> {
            if (inventory.move(pet.id(), Optional.empty(), Wearer.of(player.get().character()))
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

    /** Il descend de sa dragodinde, s'il en chevauchait une. */
    public synchronized void dismount(CharacterId characterId) {
        mounts.findEquipped(characterId).filter(Mount::ridden).ifPresent(ridden -> dismount(characterId, ridden));
    }

    /** Un cavalier change de carte : sa dragodinde s'épuise d'un point, et le dépose quand elle n'en a plus. */
    public synchronized void rideToAnotherMap(CharacterId characterId) {
        mounts.findEquipped(characterId).filter(Mount::ridden).ifPresent(ridden -> {
            Mount tired = ridden.afterOneMap();
            mounts.update(tired);
            if (tired.gauges().energy() > 0) {
                notify(characterId, new MountNotice.Equipped(sheet(tired)));
                return;
            }
            dismount(characterId, tired);
            notify(characterId, new MountNotice.Told(MountMessage.REFUSES_TO_CARRY));
        });
    }

    @Override
    public synchronized boolean feedEquipped(CharacterId characterId, long foodId, int quantity) {
        Optional<Mount> equipped = mounts.findEquipped(characterId);
        return equipped.isPresent() && feed(characterId, equipped.get(), foodId, quantity);
    }

    @Override
    public synchronized boolean feedIn(CharacterId characterId, MountPlace place, MountId mountId, long foodId,
                                       int quantity) {
        Optional<Mount> found = inOpenPark(characterId).flatMap(player -> findIn(characterId, place, mountId));
        return found.isPresent() && feed(characterId, found.get(), foodId, quantity);
    }

    private boolean feed(CharacterId characterId, Mount mount, long foodId, int quantity) {
        Inventory inventory = inventories.of(characterId);
        Optional<Item> food = foodId <= 0 || presence.find(characterId).filter(player -> !player.fighting()).isEmpty()
                ? Optional.empty() : inventory.find(new ItemId(foodId)).filter(item -> !item.isEquipped());
        if (food.isEmpty()) {
            return false;
        }
        if (!MountFood.accepts(food.get().template())) {
            notify(characterId, new MountNotice.Told(MountMessage.REFUSES_FOOD));
            return true;
        }
        int eaten = Math.min(MountFood.neededBy(mount), Math.clamp(quantity, 1, food.get().quantity()));
        if (eaten == 0) {
            return false;
        }
        inventories.apply(characterId, inventory, inventory.remove(food.get().id(), eaten).orElseThrow());
        Mount fed = mount.fed(eaten * MountFood.ENERGY);
        mounts.update(fed);
        if (fed.place() == MountPlace.EQUIPPED) {
            notify(characterId, new MountNotice.Equipped(sheet(fed)));
        } else {
            showAgain(characterId, fed);
        }
        notify(characterId, new MountNotice.Told(MountMessage.ENJOYED_MEAL));
        return true;
    }

    @Override
    public synchronized boolean useBreedingItem(CharacterId characterId, long itemId, OptionalInt cellId) {
        Optional<Item> item = itemId <= 0 ? Optional.empty()
                : inventories.of(characterId).find(new ItemId(itemId)).filter(found -> !found.isEquipped());
        Optional<BreedingItem> breedingItem = item.flatMap(found -> catalog.findBreedingItem(found.template().id()));
        boolean dismantler = item.filter(found -> found.template().id() == DISMANTLER).isPresent();
        if (breedingItem.isEmpty() && !dismantler) {
            return false;
        }
        Optional<MountPark> park = presence.find(characterId).filter(player -> !player.fighting())
                .flatMap(player -> catalog.findPark(player.mapId()));
        if (park.isEmpty() || cellId.isEmpty()) {
            inform(characterId, "Cet objet s'utilise sur une case d'un enclos.");
        } else if (dismantler) {
            pickUp(characterId, park.get(), cellId.getAsInt());
        } else {
            lay(characterId, park.get(), item.get(), breedingItem.get(), cellId.getAsInt());
        }
        return true;
    }

    @Override
    public synchronized void removeLaidObject(CharacterId characterId, int cellId) {
        presence.find(characterId).filter(player -> !player.fighting())
                .flatMap(player -> catalog.findPark(player.mapId())).ifPresent(park -> {
                    if (park.isPublic()) {
                        notify(characterId, new MountNotice.Told(MountMessage.PUBLIC_PARK_UNCHANGEABLE));
                    } else {
                        pickUp(characterId, park, cellId);
                    }
                });
    }

    /** Vrai, et il en est prévenu, s'il n'a pas le droit d'arranger cet enclos de guilde. */
    private boolean isArrangingRefused(CharacterId characterId, MountPark park) {
        Optional<MountMessage> refusal = park.isPublic() ? Optional.empty()
                : access.arrangingRefusal(characterId, park);
        refusal.ifPresent(message -> notify(characterId, new MountNotice.Told(message)));
        return refusal.isPresent();
    }

    /** Vrai, et il en est prévenu, s'il ne peut plus poser d'objet dans cet enclos. */
    private boolean isFullyArranged(CharacterId characterId, MountPark park) {
        if (park.isPublic() && paddocks.countObjectsOf(characterId, park) >= MountPark.LAID_OBJECTS_PER_PLAYER) {
            inform(characterId, "Tu as déjà posé " + MountPark.LAID_OBJECTS_PER_PLAYER
                    + " objets d'élevage dans cet enclos.");
            return true;
        }
        if (!park.isPublic() && paddocks.countLaidObjects(park) >= park.maxLaidObjects()) {
            inform(characterId, "Cet enclos contient déjà ses " + park.maxLaidObjects() + " objets d'élevage.");
            return true;
        }
        return false;
    }

    private void lay(CharacterId characterId, MountPark park, Item item, BreedingItem breedingItem, int cellId) {
        if (isArrangingRefused(characterId, park)) {
            return;
        }
        if (!paddocks.hasRoomAt(park, cellId)) {
            inform(characterId, "Impossible de poser cet objet ici : choisis une case libre de l'enclos.");
            return;
        }
        if (isFullyArranged(characterId, park)) {
            return;
        }
        Inventory inventory = inventories.of(characterId);
        inventories.apply(characterId, inventory, inventory.remove(item.id(), 1).orElseThrow());
        int durability = item.effects().stream()
                .filter(effect -> effect.effectId() == BreedingItem.DURABILITY_EFFECT)
                .mapToInt(ItemEffect::min).findFirst().orElse(breedingItem.durability());
        paddocks.put(park, new LaidObject(cellId, breedingItem, Optional.of(characterId),
                Math.clamp(durability, 1, breedingItem.durability())));
    }

    private void pickUp(CharacterId characterId, MountPark park, int cellId) {
        if (isArrangingRefused(characterId, park)) {
            return;
        }
        Optional<LaidObject> object = paddocks.objectAt(park, cellId);
        if (object.isEmpty()) {
            inform(characterId, "Il n'y a pas d'objet d'élevage sur cette case.");
        } else if (object.get().owner().isEmpty()) {
            notify(characterId, new MountNotice.Told(MountMessage.PUBLIC_PARK_UNCHANGEABLE));
        } else if (park.isPublic() && !object.get().belongsTo(characterId)) {
            inform(characterId, "Cet objet d'élevage n'est pas à toi.");
        } else {
            ItemTemplate template = templates.findById(object.get().item().templateId()).orElseThrow();
            paddocks.remove(park, cellId);
            inventories.give(characterId, template, 1, wornEffects(template, object.get()));
        }
    }

    /** Les effets du modèle, avec la résistance qui reste (minimum) sur celle d'origine (maximum). */
    private static List<ItemEffect> wornEffects(ItemTemplate template, LaidObject object) {
        return template.effects().stream()
                .map(effect -> effect.effectId() == BreedingItem.DURABILITY_EFFECT
                        ? new ItemEffect(effect.effectId(), object.durability(), object.item().durability()) : effect)
                .toList();
    }

    private void inform(CharacterId characterId, String text) {
        presence.find(characterId).ifPresent(player -> player.connection()
                .notify(new ChatNotification.Information(text)));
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
                GameNotification changed = new CharacterNotification.MountChanged(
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

    /** Vrai s'il a une dragodinde équipée qui n'a pas encore le gène Caméléon. */
    public boolean canBecomeChameleon(CharacterId characterId) {
        return mounts.findEquipped(characterId).filter(mount -> !mount.has(MountAbility.CHAMELEON)).isPresent();
    }

    /** Donne le gène Caméléon à sa dragodinde équipée. */
    public void makeChameleon(CharacterId characterId) {
        changeAbility(characterId, MountAbility.CHAMELEON, true);
    }

    /**
     * Donne une capacité à la dragodinde équipée, ou la lui retire (maître du jeu). Si son cavalier la chevauche,
     * toute la carte le redessine aussitôt : une caméléone prend ses couleurs.
     *
     * @return la dragodinde changée ; vide sans dragodinde équipée
     */
    public synchronized Optional<Mount> changeAbility(CharacterId characterId, MountAbility ability,
                                                      boolean owned) {
        Optional<Mount> equipped = mounts.findEquipped(characterId);
        if (equipped.isEmpty()) {
            return Optional.empty();
        }
        Mount changed = equipped.get().withAbility(ability, owned);
        mounts.update(changed);
        notify(characterId, new MountNotice.Equipped(sheet(changed)));
        if (changed.ridden()) {
            showRider(characterId, Optional.of(MountLook.of(changed)));
        }
        return Optional.of(changed);
    }

    /**
     * Change les jauges de la dragodinde équipée (maître du jeu).
     *
     * @return la dragodinde changée ; vide sans dragodinde équipée
     */
    public synchronized Optional<Mount> changeGauges(CharacterId characterId, UnaryOperator<MountGauges> change) {
        return mounts.findEquipped(characterId).map(equipped -> {
            Mount changed = equipped.with(change.apply(equipped.gauges().restedAt(clock.instant())));
            mounts.update(changed);
            notify(characterId, new MountNotice.Equipped(sheet(changed)));
            return changed;
        });
    }

    /**
     * Mène aussitôt à terme la gestation de la dragodinde équipée (maître du jeu).
     *
     * @return la dragodinde ; vide sans dragodinde équipée et pleine
     */
    public synchronized Optional<Mount> endGestation(CharacterId characterId) {
        return mounts.findEquipped(characterId).filter(mount -> mount.breeding().pregnancy().isPresent())
                .map(pregnant -> {
                    Mount ready = pregnant.readyToDeliver(clock.instant());
                    mounts.update(ready);
                    notify(characterId, new MountNotice.Equipped(sheet(ready)));
                    return ready;
                });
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
     * @param taming pour cent d'expérience en plus pour elle, sans rien prendre à son cavalier
     * @return l'expérience qui reste au personnage
     */
    public synchronized long shareFightExperience(CharacterId characterId, int riderLevel, long won, int taming) {
        Optional<Mount> ridden = mounts.findEquipped(characterId).filter(Mount::ridden);
        if (ridden.isEmpty() || won <= 0) {
            return won;
        }
        ExperienceShare.Split split = mounts.experienceShare(characterId)
                .split(won, riderLevel, ridden.get().level());
        Mount grown = ridden.get().gainingExperience(split.mountGain() * (PERCENT + taming) / PERCENT,
                catalog.experience());
        mounts.update(grown);
        notify(characterId, new MountNotice.Equipped(sheet(grown)));
        if (grown.level() != ridden.get().level()) {
            inventories.showSheet(characterId);
        }
        return split.kept();
    }

    /**
     * Un vainqueur tente de capturer une des dragodindes sauvages du combat : il lui faut un filet en main, et une
     * réussite le consomme.
     */
    public synchronized Optional<Integer> capture(CharacterId hunter, int taming, Set<Integer> monsters,
                                                  RandomGenerator dice) {
        List<WildMount> preys = WildMount.among(monsters);
        Inventory inventory = inventories.of(hunter);
        Optional<Item> net = inventory.equippedIn(EquipmentSlot.WEAPON)
                .filter(item -> item.template().typeId() == NET_TYPE);
        if (preys.isEmpty() || net.isEmpty()) {
            return Optional.empty();
        }
        WildMount prey = preys.get(dice.nextInt(preys.size()));
        int netChance = net.get().effects().stream().filter(effect -> effect.effectId() == NET_CHANCE_EFFECT)
                .mapToInt(ItemEffect::min).sum();
        Optional<MountModel> model = catalog.findModel(prey.modelId());
        if (model.isEmpty() || dice.nextInt(PERCENT) >= taming + netChance + prey.captureChance()) {
            return Optional.empty();
        }
        inventories.apply(hunter, inventory, inventory.remove(net.get().id(), 1).orElseThrow());
        inventories.showSheet(hunter);
        deeds.announce(hunter, new Deed.MountCaptured(prey.modelId()));
        return Optional.of(model.get().certificateTemplateId());
    }

    private void notify(CharacterId characterId, MountNotice notice) {
        presence.find(characterId).ifPresent(player -> player.connection()
                .notify(new CharacterNotification.MountChanged(notice)));
    }
}
