package fr.emu129.application.service.mount;

import java.time.Clock;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.LaidObjectRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MountCatalog;
import fr.emu129.application.port.out.MountMessage;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.port.out.MountRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.ParkedMount;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.achievement.DeedAnnouncer;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.mount.LaidObject;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.PaddockWalk;
import fr.emu129.domain.world.MapCell;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.Orientation;

/**
 * Les dragodindes en liberté dans les enclos et les objets d'élevage qui s'y trouvent. Elles se promènent d'elles-mêmes
 * ou répondent aux attitudes de leur propriétaire ; un objet sur leur chemin les arrête, et elles s'en servent.
 *
 * <p>La position des dragodindes vit en mémoire ; elle est gardée avec leurs jauges quand un objet leur sert.
 * {@link MountService} n'appelle cette classe que sous son propre verrou.
 */
public final class Paddocks {

    /** À chaque passage, une dragodinde sur quatre fait quelques pas. */
    private static final int STIRS_ONE_IN = 4;
    private static final int MAX_STROLL = 3;
    /** Attitude de deux dragodindes qui s'accouplent. */
    private static final int MATING_EMOTE = 4;

    /** Attitudes auxquelles les dragodindes répondent : combien de pas, et si elles s'approchent. */
    private static final Map<Integer, Call> CALLS = Map.of(
            2, new Call(true, 1, 1),
            4, new Call(false, 1, 1),
            3, new Call(true, 2, 3),
            8, new Call(false, 2, 3),
            10, new Call(true, 4, 7),
            6, new Call(false, 4, 7));

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final CharacterRepository characters;
    private final MountRepository mounts;
    private final MountCatalog catalog;
    private final LaidObjectRepository laidObjects;
    private final RandomGenerator random;
    private final Clock clock;
    private final Map<Integer, MapLayout> layouts = new HashMap<>();
    private final Map<Integer, Map<Integer, LaidObject>> objects = new HashMap<>();
    private final Map<MountId, Stand> stands = new HashMap<>();
    private final DeedAnnouncer deeds = new DeedAnnouncer();

    public Paddocks(PresenceRegistry presence, MapRepository maps, CharacterRepository characters,
                    MountRepository mounts, MountCatalog catalog, LaidObjectRepository laidObjects,
                    RandomGenerator random, Clock clock) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.mounts = Objects.requireNonNull(mounts, "mounts");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.laidObjects = Objects.requireNonNull(laidObjects, "laidObjects");
        this.random = Objects.requireNonNull(random, "random");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    void onDeed(BiConsumer<CharacterId, Deed> listener) {
        deeds.listen(listener);
    }

    List<ParkedMount> mountsOn(int mapId) {
        return mounts.findParked(mapId).stream().map(this::describe).toList();
    }

    List<LaidObject> objectsOn(int mapId) {
        return catalog.findPark(mapId).map(park -> List.copyOf(objectsOf(park).values())).orElse(List.of());
    }

    private ParkedMount describe(Mount mount) {
        Stand stand = standOf(mount);
        String owner = characters.findById(mount.owner()).map(character -> character.name().value()).orElse("");
        return new ParkedMount(mount, stand.cellId(), stand.orientation(), owner);
    }

    private Stand standOf(Mount mount) {
        return stands.computeIfAbsent(mount.id(), id ->
                new Stand(mount.parkCellId().orElseThrow(), Orientation.DEFAULT));
    }

    /** La dragodinde entre dans l'enclos : toute la carte la voit arriver. */
    Mount admit(Mount mount, MountPark park, CharacterId keeper) {
        Mount parked = mount.parkedIn(park.mapId(), park.spawnCellId(), keeper);
        stands.put(mount.id(), new Stand(park.spawnCellId(), Orientation.DEFAULT));
        mounts.update(parked);
        tellMap(park.mapId(), new MountNotice.ParkedMountShown(describe(parked)));
        return parked;
    }

    /** La dragodinde quitte l'enclos. */
    void release(Mount mount) {
        stands.remove(mount.id());
        tellMap(mount.parkMapId().orElseThrow(), new MountNotice.ParkedMountGone(mount.id()));
    }

    /** Son nom ou sa taille a changé : la carte la redessine. */
    void redraw(Mount mount) {
        int mapId = mount.parkMapId().orElseThrow();
        tellMap(mapId, new MountNotice.ParkedMountGone(mount.id()));
        tellMap(mapId, new MountNotice.ParkedMountShown(describe(mount)));
    }

    /** Quelques dragodindes de chaque enclos font quelques pas, même sans personne pour les voir. */
    int stir() {
        int moved = 0;
        for (MountPark park : mounts.findParksInUse().stream().flatMap(id -> catalog.findPark(id).stream()).toList()) {
            List<Mount> parked = mounts.findParked(park.mapId());
            for (Mount mount : parked) {
                if (random.nextInt(STIRS_ONE_IN) == 0) {
                    advance(park, mount.id(), parked, strollDirection(park, mount, parked), 1 + random.nextInt(MAX_STROLL));
                    moved++;
                }
            }
        }
        return moved;
    }

    /** Au hasard ; une fois sur deux, une dragodinde féconde va vers le partenaire le plus proche. */
    private Orientation strollDirection(MountPark park, Mount mount, List<Mount> parked) {
        Optional<MapLayout> layout = layoutOf(park.mapId());
        if (layout.isPresent() && mount.fertile() && random.nextBoolean()) {
            int cell = standOf(mount).cellId();
            Optional<Integer> partner = parked.stream().filter(mount::canMateWith)
                    .map(other -> standOf(other).cellId())
                    .min(Comparator.comparingDouble(other -> layout.get().distance(cell, other)));
            if (partner.isPresent()) {
                return PaddockWalk.towards(layout.get(), cell, partner.get());
            }
        }
        return PaddockWalk.DIRECTIONS.get(random.nextInt(PaddockWalk.DIRECTIONS.size()));
    }

    /** La plus proche des dragodindes de ce joueur répond à son attitude : elle vient, ou s'éloigne. */
    void call(OnlinePlayer player, int emoteId) {
        Call call = CALLS.get(emoteId);
        Optional<MountPark> park = catalog.findPark(player.mapId());
        Optional<MapLayout> layout = layoutOf(player.mapId());
        if (call == null || park.isEmpty() || layout.isEmpty()) {
            return;
        }
        List<Mount> parked = mounts.findParked(player.mapId());
        parked.stream()
                .filter(mount -> mount.owner().equals(player.character().id()))
                .min(Comparator.comparingDouble(mount ->
                        layout.get().distance(standOf(mount).cellId(), player.cellId())))
                .ifPresent(mount -> {
                    int cell = standOf(mount).cellId();
                    Orientation direction = call.attracts()
                            ? PaddockWalk.towards(layout.get(), cell, player.cellId())
                            : PaddockWalk.awayFrom(layout.get(), cell, player.cellId());
                    advance(park.get(), mount.id(), parked, direction,
                            random.nextInt(call.minSteps(), call.maxSteps() + 1));
                });
    }

    private void advance(MountPark park, MountId mountId, List<Mount> parked, Orientation direction, int steps) {
        Optional<MapLayout> layout = layoutOf(park.mapId());
        // Elle a pu changer depuis le début de la promenade des autres.
        Optional<Mount> found = mounts.findById(mountId).filter(mount -> mount.isParkedIn(park.mapId()));
        if (layout.isEmpty() || found.isEmpty()) {
            return;
        }
        Mount mount = found.get();
        Map<Integer, MountId> standing = new HashMap<>();
        parked.stream().filter(other -> !other.id().equals(mountId))
                .forEach(other -> standing.put(standOf(other).cellId(), other.id()));
        PaddockWalk walk = PaddockWalk.of(layout.get(), standOf(mount).cellId(), direction, steps,
                objectsOf(park).keySet(), standing.keySet());
        if (walk.path().isPresent()) {
            tellMap(park.mapId(), new MountNotice.ParkedMountMoving(mountId, walk.path().get()));
        } else if (walk.object().isPresent() || walk.met().isPresent()) {
            tellMap(park.mapId(), new MountNotice.ParkedMountTurned(mountId, walk.facing()));
        } else {
            return;
        }
        stands.put(mountId, new Stand(walk.cellId(), walk.facing()));
        if (walk.object().isPresent()) {
            train(park, mount, walk.cellId(), objectsOf(park).get(walk.object().getAsInt()));
        } else if (walk.met().isPresent()) {
            mounts.findById(standing.get(walk.met().getAsInt()))
                    .filter(other -> other.isParkedIn(park.mapId()) && mount.canMateWith(other))
                    .ifPresent(other -> mate(park, mount, other));
        }
    }

    /** Deux dragodindes fécondes se rencontrent, à qui qu'elles soient : la femelle attend des petits. */
    private void mate(MountPark park, Mount one, Mount other) {
        Mount female = keepInPlace(park, one.gender() == Gender.FEMALE ? one : other);
        Mount male = keepInPlace(park, one.gender() == Gender.FEMALE ? other : one);
        tellMap(park.mapId(), new MountNotice.ParkedMountEmoting(one.id(), MATING_EMOTE));
        tellMap(park.mapId(), new MountNotice.ParkedMountEmoting(other.id(), MATING_EMOTE));
        mounts.update(female.fertilizedBy(male, clock.instant()));
        if (male.model().wild()) {
            release(male);
            mounts.delete(male.id());
            presence.find(male.owner()).ifPresent(owner -> owner.connection().notify(
                    new CharacterNotification.MountChanged(new MountNotice.Told(MountMessage.WILD_MALE_FLED,
                            " " + male.name(), placeOf(park)))));
        } else {
            mounts.update(male.havingMated());
        }
        deeds.announce(female.owner(), new Deed.MountMated());
        if (!male.owner().equals(female.owner())) {
            deeds.announce(male.owner(), new Deed.MountMated());
        }
    }

    private Mount keepInPlace(MountPark park, Mount mount) {
        return mount.parkedIn(park.mapId(), standOf(mount).cellId(), mount.owner());
    }

    /** Ses coordonnées, telles que le client les écrit dans ses messages. */
    String placeOf(MountPark park) {
        return maps.findById(park.mapId())
                .map(map -> map.coordinates().x() + "," + map.coordinates().y()).orElse("");
    }

    private void train(MountPark park, Mount mount, int cellId, LaidObject object) {
        Optional<Mount> trained = mount.using(object.item(), clock.instant());
        if (trained.isEmpty()) {
            return;
        }
        Mount kept = trained.get().parkedIn(park.mapId(), cellId, mount.owner());
        mounts.update(kept);
        tellMap(park.mapId(), new MountNotice.LaidObjectUsed(object.cellId()));
        if (kept.size() != mount.size()) {
            redraw(kept);
        }
        LaidObject used = object.used();
        if (used.broken()) {
            remove(park, used.cellId());
        } else if (!used.equals(object)) {
            put(park, used);
        }
    }

    /** Vrai si l'on peut poser un objet d'élevage sur cette cellule : du sol d'enclos, que rien n'occupe. */
    boolean hasRoomAt(MountPark park, int cellId) {
        return cellId != park.spawnCellId() && encloses(park, cellId)
                && !objectsOf(park).containsKey(cellId)
                && mounts.findParked(park.mapId()).stream().noneMatch(mount -> standOf(mount).cellId() == cellId);
    }

    /** Vrai si cette cellule est du sol de l'enclos. */
    boolean encloses(MountPark park, int cellId) {
        return layoutOf(park.mapId()).flatMap(layout -> layout.cell(cellId)).filter(MapCell::isPaddock).isPresent();
    }

    Optional<LaidObject> objectAt(MountPark park, int cellId) {
        return Optional.ofNullable(objectsOf(park).get(cellId));
    }

    long countObjectsOf(CharacterId owner, MountPark park) {
        return objectsOf(park).values().stream().filter(object -> object.belongsTo(owner)).count();
    }

    /** Les objets que les joueurs y ont posés, sans ceux de la cité. */
    long countLaidObjects(MountPark park) {
        return objectsOf(park).values().stream().filter(object -> object.owner().isPresent()).count();
    }

    /** Pose l'objet, ou change son usure. */
    void put(MountPark park, LaidObject object) {
        laidObjects.save(park.mapId(), object);
        objectsOf(park).put(object.cellId(), object);
        tellMap(park.mapId(), new MountNotice.LaidObjectsShown(List.of(object)));
    }

    void remove(MountPark park, int cellId) {
        laidObjects.delete(park.mapId(), cellId);
        objectsOf(park).remove(cellId);
        tellMap(park.mapId(), new MountNotice.LaidObjectRemoved(cellId));
    }

    private Map<Integer, LaidObject> objectsOf(MountPark park) {
        return objects.computeIfAbsent(park.mapId(), mapId -> {
            Map<Integer, LaidObject> found = new HashMap<>();
            laidObjects.findIn(mapId).forEach(object -> found.put(object.cellId(), object));
            park.fixtures().forEach((cellId, item) -> found.put(cellId, LaidObject.fixture(cellId, item)));
            return found;
        });
    }

    private Optional<MapLayout> layoutOf(int mapId) {
        return Optional.ofNullable(layouts.computeIfAbsent(mapId, id ->
                maps.findById(id).map(MapLayout::of).orElse(null)));
    }

    private void tellMap(int mapId, MountNotice notice) {
        GameNotification notification = new CharacterNotification.MountChanged(notice);
        presence.playersOn(mapId).forEach(player -> player.connection().notify(notification));
    }

    private record Stand(int cellId, Orientation orientation) {
    }

    private record Call(boolean attracts, int minSteps, int maxSteps) {
    }
}
