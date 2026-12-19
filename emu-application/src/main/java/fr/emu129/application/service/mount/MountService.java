package fr.emu129.application.service.mount;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.mount.MountUseCase;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MountCatalog;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.port.out.MountRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.mount.ExperienceShare;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountLook;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;

/**
 * Dragodindes comme en 1.29 : l'enclos public garde à l'étable les dragodindes de chacun, les range dans des
 * certificats (des objets qui s'échangent) et les équipe ; la dragodinde équipée se monte dès le niveau 60 et
 * donne alors ses bonus, et elle prend une part de l'expérience de combat de son cavalier.
 */
public final class MountService implements MountUseCase {

    /** Effet d'un certificat : la dragodinde qu'il contient (« voir la monture » dans le client). */
    public static final int CERTIFICATE_MOUNT_EFFECT = 995;

    private final PresenceRegistry presence;
    private final MountRepository mounts;
    private final MountCatalog catalog;
    private final ItemTemplateRepository templates;
    private final Inventories inventories;
    private final RandomGenerator random;
    /** Étable ouverte par chaque personnage : la carte de son enclos. */
    private final Map<CharacterId, Integer> openParks = new HashMap<>();

    public MountService(PresenceRegistry presence, MountRepository mounts, MountCatalog catalog,
                        ItemTemplateRepository templates, Inventories inventories, RandomGenerator random) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.mounts = Objects.requireNonNull(mounts, "mounts");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.random = Objects.requireNonNull(random, "random");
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
        return new ParkOpening.Opened(park.get(), mounts.findStabled(characterId, mapId).stream().map(this::sheet).toList());
    }

    @Override
    public synchronized void leavePark(CharacterId characterId) {
        openParks.remove(characterId);
    }

    @Override
    public synchronized boolean moveInPark(CharacterId characterId, ParkMove move, long id) {
        Integer parkMapId = openParks.get(characterId);
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (parkMapId == null || player.isEmpty() || player.get().mapId() != parkMapId || id <= 0) {
            return false;
        }
        return switch (move) {
            case CERTIFICATE_TO_STABLE -> storeCertificate(characterId, parkMapId, new ItemId(id));
            case STABLE_TO_CERTIFICATE -> certify(characterId, parkMapId, new MountId(id));
            case STABLE_TO_EQUIPPED -> equipFromStable(characterId, parkMapId, new MountId(id));
            case EQUIPPED_TO_STABLE -> stableEquipped(characterId, parkMapId, new MountId(id));
        };
    }

    private boolean storeCertificate(CharacterId owner, int parkMapId, ItemId itemId) {
        Inventory inventory = inventories.of(owner);
        Optional<Item> certificate = inventory.find(itemId).filter(item -> !item.isEquipped());
        Optional<MountModel> model = certificate.flatMap(item -> catalog.findModelByCertificate(item.template().id()));
        if (model.isEmpty() || stableIsFull(owner, parkMapId)) {
            return false;
        }
        Optional<List<InventoryChange>> removal = inventory.remove(itemId, 1);
        if (removal.isEmpty()) {
            return false;
        }
        OptionalInt containedId = mountIdOf(certificate.get());
        Mount mount;
        if (containedId.isPresent()) {
            Optional<Mount> contained = mounts.findById(new MountId(containedId.getAsInt()))
                    .filter(found -> found.place() == MountPlace.CERTIFICATE);
            if (contained.isEmpty()) {
                return false;
            }
            mount = contained.get();
        } else {
            // Certificat vierge (donné par un maître du jeu, acheté…) : il donne une dragodinde neuve de sa race.
            Gender gender = random.nextBoolean() ? Gender.MALE : Gender.FEMALE;
            mount = mounts.create(owner, model.get(), gender, MountPlace.CERTIFICATE);
        }
        inventories.apply(owner, inventory, removal.get());
        Mount stabled = mount.stabledIn(parkMapId, owner);
        mounts.update(stabled);
        notify(owner, new MountNotice.StableAdded(sheet(stabled)));
        return true;
    }

    private boolean certify(CharacterId owner, int parkMapId, MountId mountId) {
        Optional<Mount> stabled = stabledMount(owner, parkMapId, mountId);
        if (stabled.isEmpty()) {
            return false;
        }
        Optional<ItemTemplate> template = templates.findById(stabled.get().model().certificateTemplateId());
        if (template.isEmpty()) {
            return false;
        }
        mounts.update(stabled.get().certified());
        Inventory inventory = inventories.of(owner);
        inventories.apply(owner, inventory, inventory.add(template.get(), 1,
                List.of(ItemEffect.fixed(CERTIFICATE_MOUNT_EFFECT, Math.toIntExact(mountId.value())))));
        notify(owner, new MountNotice.StableRemoved(mountId));
        return true;
    }

    private boolean equipFromStable(CharacterId owner, int parkMapId, MountId mountId) {
        Optional<Mount> stabled = stabledMount(owner, parkMapId, mountId);
        if (stabled.isEmpty() || mounts.findEquipped(owner).isPresent()) {
            return false;
        }
        Mount equipped = stabled.get().equippedBy(owner);
        mounts.update(equipped);
        notify(owner, new MountNotice.StableRemoved(mountId));
        notify(owner, new MountNotice.Equipped(sheet(equipped)));
        notify(owner, new MountNotice.ExperienceShareChanged(mounts.experienceShare(owner).percent()));
        return true;
    }

    private boolean stableEquipped(CharacterId owner, int parkMapId, MountId mountId) {
        Optional<Mount> equipped = mounts.findEquipped(owner).filter(mount -> mount.id().equals(mountId));
        if (equipped.isEmpty() || stableIsFull(owner, parkMapId)) {
            return false;
        }
        if (equipped.get().ridden()) {
            dismount(owner, equipped.get());
        }
        Mount stabled = equipped.get().stabledIn(parkMapId, owner);
        mounts.update(stabled);
        notify(owner, new MountNotice.StableAdded(sheet(stabled)));
        notify(owner, new MountNotice.Unequipped());
        return true;
    }

    private Optional<Mount> stabledMount(CharacterId owner, int parkMapId, MountId mountId) {
        return mounts.findById(mountId)
                .filter(mount -> mount.owner().equals(owner) && mount.isStabledIn(parkMapId));
    }

    private boolean stableIsFull(CharacterId owner, int parkMapId) {
        return mounts.findStabled(owner, parkMapId).size() >= MountPark.STABLE_CAPACITY;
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
        return MountSheet.of(mount, catalog.experience());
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
        if (equipped.isEmpty()) {
            return false;
        }
        if (equipped.get().ridden()) {
            dismount(characterId, equipped.get());
        }
        mounts.delete(equipped.get().id());
        notify(characterId, new MountNotice.Unequipped());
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
