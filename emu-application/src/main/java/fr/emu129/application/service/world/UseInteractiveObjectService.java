package fr.emu129.application.service.world;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.in.exchange.ExchangeUseCase;
import fr.emu129.application.port.in.exchange.WorkshopOpening;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.InteractiveObjectRepository;
import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.conquest.ZoneBonus;
import fr.emu129.application.service.exchange.TrashBins;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.ResourceProtectors;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.Crushing;
import fr.emu129.domain.job.JobSkill;
import fr.emu129.domain.scene.TouchWatcher;
import fr.emu129.domain.world.InteractiveObjectFrame;
import fr.emu129.domain.world.MapCell;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Skill;

/**
 * Les objets du décor, comme en 1.29.1 : on puise de l'eau aux puits, on se régénère aux sources et aux marmites, les
 * statues de classe ramènent à Incarnam, les leviers ouvrent des portes, on fouille les poubelles et on
 * joue à la foire du Trool. On récolte les ressources (couper, faucher, miner, pêcher…) et on travaille aux ateliers
 * dans un métier qu'on exerce, son outil en main.
 */
public final class UseInteractiveObjectService implements UseInteractiveObjectUseCase {

    /** Puiser (puits). */
    static final int DRAW_WATER_SKILL = 102;
    /** Se régénérer à une source de jouvence : réservé aux débutants. */
    static final int YOUTH_SPRING_SKILL = 62;
    /** Se régénérer à une marmite. */
    static final int CAULDRON_SKILL = 111;
    /** Se rendre à Incarnam (statue de classe). */
    static final int RETURN_TO_INCARNAM_SKILL = 183;

    /** Eau, et ce qu'un puits en donne à chaque fois. */
    static final int WATER_TEMPLATE_ID = 311;
    static final int MIN_WATER = 1;
    static final int MAX_WATER = 10;
    /** Puiser dure une seconde et demie ; le puits se remplit deux minutes plus tard. */
    static final Duration DRAWING_TIME = Duration.ofMillis(1500);
    static final Duration WELL_REFILL_TIME = Duration.ofMinutes(2);
    /** Un tas de patates se refait en quelques secondes : il en faut deux cents pour la corvée des milices. */
    static final Duration HEAP_REFILL_TIME = Duration.ofSeconds(5);
    /** Consulter la liste des artisans, posée dans chaque atelier. */
    static final int CRAFTER_BOOK_SKILL = 170;
    /** Ramasser des patates sur le tas d'une milice, les éplucher, concasser des ressources : sans métier. */
    static final int PICK_POTATOES_SKILL = 42;
    static final int POTATO_TEMPLATE_ID = 537;
    static final int PEEL_SKILL = 22;
    static final int CRUSH_RESOURCES_SKILL = 121;
    /** Animation du personnage qui puise. */
    static final int DRAWING_ANIMATION = 4;

    /** Actionner un levier. */
    static final int LEVER_SKILL = 179;
    /** Éteindre une bougie spectrale (Sanctuaire de Pandala). */
    static final int EXTINGUISH_SKILL = 190;
    /** Fouiller une poubelle. */
    static final int SEARCH_BIN_SKILL = 153;
    /** Établi en bois et établi à fées d'artifice : sans métier. */
    static final int PLANK_BENCH_SKILL = 110;
    static final int FIREWORK_BENCH_SKILL = 151;
    /** La machine de force de la foire : la cloche monte et redescend. */
    static final int STRENGTH_MACHINE_SKILL = 150;
    static final Duration STRENGTH_MACHINE_TIME = Duration.ofSeconds(5);
    /** Pêcher un koinkoin à la foire : une canne achetée sur place, un seul essai, réussi une fois sur deux. */
    static final int FISH_KOINKOIN_SKILL = 152;
    static final int KOINKOIN_ROD_TEMPLATE_ID = 6661;
    static final int KOINKOIN_TEMPLATE_ID = 6659;
    static final Duration KOINKOIN_TIME = Duration.ofMillis(2900);
    static final Duration KOINKOIN_RETURN_TIME = Duration.ofSeconds(5);

    /** Une ressource récoltée repousse trois minutes plus tard. */
    static final Duration RESOURCE_REGROWTH_TIME = Duration.ofMinutes(3);

    /** Niveau des « débutants » pour le client : les sources de jouvence leur sont réservées. */
    static final int NOVICE_LEVEL = 5;
    private static final int PERCENT = 100;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final InteractiveObjectRepository objects;
    private final Scenery scenery;
    private final TeleportUseCase teleport;
    private final Gifts gifts;
    private final Lives lives;
    private final FightScheduler scheduler;
    private final RandomGenerator random;
    private final Function<Breed, MapPosition> incarnam;
    private final Optional<Jobs> jobs;
    private final Optional<ExchangeUseCase> exchanges;
    private volatile ZoneBonus zoneBonus = ZoneBonus.NONE;
    private final Optional<ResourceProtectors> protectors;
    private volatile Function<MapPosition, Optional<TouchWatcher>> watchers = object -> Optional.empty();
    private volatile Optional<Fittings> fittings = Optional.empty();
    /** Objets qui ne sont pas pleins, par carte puis par cellule ; un objet absent est plein. */
    private final Map<Integer, Map<Integer, InteractiveObjectFrame>> frames = new ConcurrentHashMap<>();

    /**
     * @param scheduler minuteur des objets (fin de l'action, remplissage des puits)
     * @param incarnam  où les statues de classe envoient, selon la classe
     */
    public UseInteractiveObjectService(PresenceRegistry presence, MapRepository maps,
                                       InteractiveObjectRepository objects, TeleportUseCase teleport, Gifts gifts,
                                       Lives lives, FightScheduler scheduler, RandomGenerator random,
                                       Function<Breed, MapPosition> incarnam) {
        this(presence, maps, objects, teleport, gifts, lives, scheduler, random, incarnam, Optional.empty(),
                Optional.empty(), Optional.empty());
    }

    /**
     * @param jobs      métiers des personnages, pour récolter ; vide : les compétences de métier sont refusées
     * @param exchanges commerce, qui ouvre la fenêtre de fabrication des ateliers ; vide : ateliers fermés
     * @param protectors monstres qu'une récolte peut réveiller ; vide : aucun
     */
    public UseInteractiveObjectService(PresenceRegistry presence, MapRepository maps,
                                       InteractiveObjectRepository objects, TeleportUseCase teleport, Gifts gifts,
                                       Lives lives, FightScheduler scheduler, RandomGenerator random,
                                       Function<Breed, MapPosition> incarnam, Optional<Jobs> jobs,
                                       Optional<ExchangeUseCase> exchanges,
                                       Optional<ResourceProtectors> protectors) {
        this.protectors = Objects.requireNonNull(protectors, "protectors");
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.exchanges = Objects.requireNonNull(exchanges, "exchanges");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.objects = Objects.requireNonNull(objects, "objects");
        this.scenery = new Scenery(maps, objects);
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.lives = Objects.requireNonNull(lives, "lives");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.random = Objects.requireNonNull(random, "random");
        this.incarnam = Objects.requireNonNull(incarnam, "incarnam");
    }

    /**
     * Ce qui fait fonctionner les leviers, les objets à toucher, les poubelles et la pêche aux koinkoins.
     */
    public void fitWith(Gates gates, MovingMaze maze, TouchableScenery touchable, TrashBins bins,
                        Inventories inventories) {
        this.fittings = Optional.of(new Fittings(gates, maze, touchable, bins, inventories));
    }

    /** Les objets du décor qu'un module suit : c'est lui qui répond, avant les portes et les objets du jeu. */
    public void watchTouchesWith(Function<MapPosition, Optional<TouchWatcher>> byObject) {
        this.watchers = Objects.requireNonNull(byObject, "byObject");
    }

    @Override
    public InteractionResult use(CharacterId characterId, int cellId, int skillId) {
        Optional<OnlinePlayer> found = presence.find(characterId).filter(player -> !player.fighting());
        if (found.isEmpty()) {
            return new Refused(Reason.NOT_IN_GAME);
        }
        OnlinePlayer player = found.get();
        Optional<Skill> skill = scenery.skillOn(new MapPosition(player.mapId(), cellId), skillId);
        if (skill.isEmpty()) {
            return new Refused(Reason.NO_SUCH_OBJECT);
        }
        if (skill.get().requiresJob()) {
            return jobs.map(known -> harvest(player, cellId, skillId, known))
                    .orElseGet(() -> new Refused(Reason.JOB_REQUIRED));
        }
        int level = player.character().level().value();
        return switch (skillId) {
            case DRAW_WATER_SKILL -> pickUp(player, cellId, WATER_TEMPLATE_ID, WELL_REFILL_TIME);
            case PICK_POTATOES_SKILL -> pickUp(player, cellId, POTATO_TEMPLATE_ID, HEAP_REFILL_TIME);
            case YOUTH_SPRING_SKILL -> level <= NOVICE_LEVEL ? regenerate(characterId)
                    : new Refused(Reason.LEVEL_TOO_HIGH);
            case CAULDRON_SKILL -> regenerate(characterId);
            case LEVER_SKILL -> watched(player, cellId).or(() -> fittings
                            .map(known -> pull(known.gates(), new MapPosition(player.mapId(), cellId))))
                    .orElseGet(() -> new Refused(Reason.NOT_SUPPORTED));
            case EXTINGUISH_SKILL -> fittings
                    .map(known -> known.touchable().touch(player, new MapPosition(player.mapId(), cellId)))
                    .orElseGet(() -> new Refused(Reason.NOT_SUPPORTED));
            case SEARCH_BIN_SKILL -> fittings
                    .map(known -> openBin(characterId, new MapPosition(player.mapId(), cellId), known.bins()))
                    .orElseGet(() -> new Refused(Reason.NOT_SUPPORTED));
            case STRENGTH_MACHINE_SKILL -> strike(player.mapId(), cellId);
            case FISH_KOINKOIN_SKILL -> fittings.map(known -> fishKoinkoin(player, cellId, known.inventories()))
                    .orElseGet(() -> new Refused(Reason.NOT_SUPPORTED));
            case Crushing.SKILL, PEEL_SKILL, CRUSH_RESOURCES_SKILL, PLANK_BENCH_SKILL, FIREWORK_BENCH_SKILL ->
                    openWorkshop(characterId, skillId);
            case CRAFTER_BOOK_SKILL -> openCrafterBook(player);
            case RETURN_TO_INCARNAM_SKILL -> returnToIncarnam(player);
            default -> new Refused(Reason.NOT_SUPPORTED);
        };
    }

    private Optional<InteractionResult> watched(OnlinePlayer player, int cellId) {
        return watchers.apply(new MapPosition(player.mapId(), cellId)).map(watcher -> {
            watcher.touched(player.character().id());
            return new Started(0);
        });
    }

    private InteractionResult returnToIncarnam(OnlinePlayer player) {
        MapPosition arrival = incarnam.apply(player.character().breed());
        return teleported(teleport.teleport(player.character().id(), arrival.mapId(),
                OptionalInt.of(arrival.cellId())));
    }

    @Override
    public InteractionResult touch(CharacterId characterId, int cellId) {
        Optional<OnlinePlayer> found = presence.find(characterId).filter(player -> !player.fighting());
        if (found.isEmpty() || fittings.isEmpty()) {
            return new Refused(Reason.NOT_IN_GAME);
        }
        OnlinePlayer player = found.get();
        if (maps.findById(player.mapId()).map(MapLayout::of)
                .filter(layout -> layout.areClose(player.cellId(), cellId)).isEmpty()) {
            return new Refused(Reason.NO_SUCH_OBJECT);
        }
        MapPosition position = new MapPosition(player.mapId(), cellId);
        Gates gates = fittings.get().gates();
        return watched(player, cellId).orElseGet(() -> gates.hasLeverAt(position) ? pull(gates, position)
                : fittings.get().touchable().touch(player, position));
    }

    @Override
    public List<Passage> passagesAround(CharacterId characterId) {
        return presence.find(characterId).flatMap(player -> fittings.map(known -> Stream.concat(
                known.gates().passagesOn(player.mapId()).stream(),
                known.maze().passagesOn(player.mapId()).stream()).toList())).orElse(List.of());
    }

    private static InteractionResult pull(Gates gates, MapPosition lever) {
        return gates.pull(lever) ? new Started(0) : new Refused(Reason.OBJECT_BUSY);
    }

    private static InteractionResult openBin(CharacterId characterId, MapPosition position, TrashBins bins) {
        return bins.open(characterId, position).<InteractionResult>map(ChestOpened::new)
                .orElseGet(() -> new Refused(Reason.OBJECT_BUSY));
    }

    private InteractionResult strike(int mapId, int cellId) {
        if (!changeFrame(mapId, cellId, InteractiveObjectFrame.FULL, InteractiveObjectFrame.STRUCK)) {
            return new Refused(Reason.OBJECT_BUSY);
        }
        notifyMap(mapId, new MapNotification.InteractiveObjectChanged(cellId, InteractiveObjectFrame.STRUCK, false));
        scheduler.schedule(STRENGTH_MACHINE_TIME, () -> {
            changeFrame(mapId, cellId, InteractiveObjectFrame.STRUCK, InteractiveObjectFrame.FULL);
            notifyMap(mapId, new MapNotification.InteractiveObjectChanged(cellId, InteractiveObjectFrame.FULL, true));
        });
        return new Started((int) STRENGTH_MACHINE_TIME.toMillis());
    }

    /** Un essai use la canne, qu'on attrape le koinkoin ou non. */
    private InteractionResult fishKoinkoin(OnlinePlayer player, int cellId, Inventories inventories) {
        CharacterId characterId = player.character().id();
        Inventory inventory = inventories.of(characterId);
        Optional<Item> rod = inventory.equippedIn(EquipmentSlot.WEAPON)
                .filter(item -> item.template().id() == KOINKOIN_ROD_TEMPLATE_ID);
        if (rod.isEmpty()) {
            return new Refused(Reason.TOOL_REQUIRED);
        }
        int mapId = player.mapId();
        if (!changeFrame(mapId, cellId, InteractiveObjectFrame.FULL, InteractiveObjectFrame.EMPTYING)) {
            return new Refused(Reason.OBJECT_BUSY);
        }
        int duration = (int) KOINKOIN_TIME.toMillis();
        notifyMap(mapId, new MapNotification.InteractiveObjectUsed(characterId, cellId, duration,
                OptionalInt.empty()));
        notifyMap(mapId, new MapNotification.InteractiveObjectChanged(cellId, InteractiveObjectFrame.EMPTYING,
                false));
        inventories.apply(characterId, inventory, inventory.remove(rod.get().id(), 1).orElseThrow());
        scheduler.schedule(KOINKOIN_TIME, () -> {
            changeFrame(mapId, cellId, InteractiveObjectFrame.EMPTYING, InteractiveObjectFrame.EMPTY);
            notifyMap(mapId, new MapNotification.InteractiveObjectChanged(cellId, InteractiveObjectFrame.EMPTY,
                    false));
            if (random.nextBoolean()) {
                gifts.giveItem(characterId, KOINKOIN_TEMPLATE_ID, 1, false);
            } else {
                presence.find(characterId).ifPresent(fisher -> fisher.connection()
                        .notify(new ChatNotification.Information("Raté ! Le koinkoin vous a échappé.")));
            }
            refillLater(mapId, cellId, KOINKOIN_RETURN_TIME);
        });
        return new Started(duration);
    }

    @Override
    public List<ObjectFrame> objectsAround(CharacterId characterId) {
        return presence.find(characterId).stream()
                .flatMap(player -> Stream.concat(
                        frames.getOrDefault(player.mapId(), Map.of()).entrySet().stream()
                                .map(entry -> new ObjectFrame(entry.getKey(), entry.getValue())),
                        fittings.stream().flatMap(known -> Stream.concat(
                                known.gates().framesOn(player.mapId()).stream(),
                                known.maze().framesOn(player.mapId()).stream()))))
                .sorted(Comparator.comparingInt(ObjectFrame::cellId))
                .toList();
    }

    /** Le puits ou le tas se vide pendant qu'on s'y sert, donne quelques exemplaires, puis se remplit après ce délai. */
    private InteractionResult pickUp(OnlinePlayer player, int cellId, int templateId, Duration refillTime) {
        int mapId = player.mapId();
        if (!changeFrame(mapId, cellId, InteractiveObjectFrame.FULL, InteractiveObjectFrame.EMPTYING)) {
            return new Refused(Reason.OBJECT_BUSY);
        }
        CharacterId characterId = player.character().id();
        int duration = (int) DRAWING_TIME.toMillis();
        notifyMap(mapId, new MapNotification.InteractiveObjectUsed(characterId, cellId, duration,
                DRAWING_ANIMATION));
        notifyMap(mapId, new MapNotification.InteractiveObjectChanged(cellId, InteractiveObjectFrame.EMPTYING,
                false));
        scheduler.schedule(DRAWING_TIME, () -> {
            changeFrame(mapId, cellId, InteractiveObjectFrame.EMPTYING, InteractiveObjectFrame.EMPTY);
            notifyMap(mapId, new MapNotification.InteractiveObjectChanged(cellId, InteractiveObjectFrame.EMPTY,
                    false));
            gifts.giveItem(characterId, templateId, random.nextInt(MIN_WATER, MAX_WATER + 1), false);
            refillLater(mapId, cellId, refillTime);
        });
        return new Started(duration);
    }

    /** La zone change ce que chacun y récolte, selon le camp qui la tient. */
    public void enrichWith(ZoneBonus bonus) {
        this.zoneBonus = Objects.requireNonNull(bonus, "bonus");
    }

    /**
     * Récolte une ressource, comme en 1.29 : il faut exercer le métier au niveau requis et en porter l'outil.
     * La ressource s'épuise pendant la récolte (plus longue aux bas niveaux), rapporte quelques exemplaires et
     * de l'expérience de métier, puis repousse trois minutes plus tard. Son protecteur se réveille parfois.
     */
    private InteractionResult harvest(OnlinePlayer player, int cellId, int skillId, Jobs jobs) {
        if (jobs.catalog().skill(skillId).filter(skill -> !skill.isHarvest()).isPresent()) {
            return openWorkshop(player.character().id(), skillId);
        }
        Optional<JobSkill> found = jobs.catalog().skill(skillId).filter(JobSkill::isHarvest);
        List<Integer> resources = jobs.catalog().resourcesOf(skillId);
        if (found.isEmpty() || resources.isEmpty()) {
            return new Refused(Reason.NOT_SUPPORTED);
        }
        JobSkill skill = found.get();
        CharacterId characterId = player.character().id();
        Optional<CharacterJob> job = jobs.of(characterId).find(skill.jobId())
                .filter(known -> skill.knownAt(known.level()));
        if (job.isEmpty()) {
            return new Refused(Reason.JOB_REQUIRED);
        }
        if (!jobs.currentJob(characterId).equals(OptionalInt.of(skill.jobId()))) {
            return new Refused(Reason.TOOL_REQUIRED);
        }
        int mapId = player.mapId();
        if (!changeFrame(mapId, cellId, InteractiveObjectFrame.FULL, InteractiveObjectFrame.EMPTYING)) {
            return new Refused(Reason.OBJECT_BUSY);
        }
        int level = job.get().level();
        int duration = skill.harvestMillisAt(level);
        int resource = resources.get(random.nextInt(resources.size()));
        int gathered = random.nextInt(skill.minQuantityAt(level), skill.maxQuantityAt(level) + 1);
        int quantity = Math.max(1, gathered + gathered * zoneBonus.percentFor(characterId) / PERCENT);
        notifyMap(mapId, new MapNotification.InteractiveObjectUsed(characterId, cellId, duration,
                OptionalInt.empty()));
        notifyMap(mapId, new MapNotification.InteractiveObjectChanged(cellId, InteractiveObjectFrame.EMPTYING,
                false));
        scheduler.schedule(Duration.ofMillis(duration), () -> {
            changeFrame(mapId, cellId, InteractiveObjectFrame.EMPTYING, InteractiveObjectFrame.EMPTY);
            notifyMap(mapId, new MapNotification.InteractiveObjectChanged(cellId, InteractiveObjectFrame.EMPTY,
                    false));
            gifts.giveItem(characterId, resource, quantity, false);
            presence.find(characterId).ifPresent(harvester -> harvester.connection()
                    .notify(new JobNotification.HarvestedQuantityShown(characterId, quantity)));
            jobs.harvested(characterId, skill);
            refillLater(mapId, cellId, RESOURCE_REGROWTH_TIME);
            presence.find(characterId).ifPresent(harvester -> protectors.ifPresent(awake ->
                    awake.harvested(harvester, resource, level)));
        });
        return new Started(duration);
    }

    /** Ouvre la fenêtre de fabrication de l'atelier. */
    private InteractionResult openWorkshop(CharacterId characterId, int skillId) {
        if (exchanges.isEmpty()) {
            return new Refused(Reason.NOT_SUPPORTED);
        }
        return switch (exchanges.get().openWorkshop(characterId, skillId)) {
            case WorkshopOpening.Opened opened -> new WorkshopOpened(opened.skillId(), opened.slots());
            case WorkshopOpening.Refused refused -> new Refused(switch (refused.reason()) {
                case JOB_REQUIRED -> Reason.JOB_REQUIRED;
                case TOOL_REQUIRED -> Reason.TOOL_REQUIRED;
                case BUSY -> Reason.OBJECT_BUSY;
                case NOT_A_WORKSHOP -> Reason.NOT_SUPPORTED;
            });
        };
    }

    /** La liste des artisans, pour les métiers qui travaillent sur cette carte, sinon pour tous les artisans. */
    private InteractionResult openCrafterBook(OnlinePlayer player) {
        if (exchanges.isEmpty() || jobs.isEmpty()) {
            return new Refused(Reason.NOT_SUPPORTED);
        }
        Set<Integer> objectTypes = maps.findById(player.mapId()).stream()
                .flatMap(map -> MapLayout.of(map).cells().stream())
                .filter(MapCell::hasInteractiveObject).map(MapCell::interactiveObject).distinct()
                .flatMap(graphic -> objects.findTypeOfGraphic(graphic).stream())
                .collect(Collectors.toSet());
        List<JobSkill> workshops = jobs.get().catalog().jobs().stream()
                .flatMap(job -> jobs.get().catalog().skillsOf(job.id()).stream())
                .filter(skill -> !skill.isHarvest())
                .toList();
        List<Integer> here = workshops.stream()
                .filter(skill -> objects.findSkill(skill.skillId())
                        .filter(found -> objectTypes.contains(found.objectTypeId())).isPresent())
                .map(JobSkill::jobId).distinct().sorted().toList();
        List<Integer> shown = here.isEmpty() ? workshops.stream().map(JobSkill::jobId).distinct().sorted().toList()
                : here;
        return exchanges.get().openCrafterBook(player.character().id()) ? new CrafterBookOpened(shown)
                : new Refused(Reason.OBJECT_BUSY);
    }

    /** L'objet vide redevient plein après ce délai ; les joueurs de la carte le voient se remplir. */
    private void refillLater(int mapId, int cellId, Duration delay) {
        scheduler.schedule(delay, () -> {
            changeFrame(mapId, cellId, InteractiveObjectFrame.EMPTY, InteractiveObjectFrame.FULL);
            notifyMap(mapId, new MapNotification.InteractiveObjectChanged(cellId,
                    InteractiveObjectFrame.REFILLING, true));
        });
    }

    /** Passe l'objet de from à to, seulement s'il est bien dans l'état from ; un objet plein n'est pas gardé. */
    private boolean changeFrame(int mapId, int cellId, InteractiveObjectFrame from, InteractiveObjectFrame to) {
        boolean[] changed = {false};
        frames.compute(mapId, (key, cells) -> {
            Map<Integer, InteractiveObjectFrame> updated = cells == null ? new ConcurrentHashMap<>() : cells;
            if (updated.getOrDefault(cellId, InteractiveObjectFrame.FULL) == from) {
                if (to == InteractiveObjectFrame.FULL) {
                    updated.remove(cellId);
                } else {
                    updated.put(cellId, to);
                }
                changed[0] = true;
            }
            return updated.isEmpty() ? null : updated;
        });
        return changed[0];
    }

    private InteractionResult regenerate(CharacterId characterId) {
        int restored = lives.heal(characterId, Integer.MAX_VALUE);
        presence.find(characterId).ifPresent(player -> player.connection()
                .notify(new CharacterNotification.LifeRestored(restored)));
        return new Healed(restored);
    }

    private static InteractionResult teleported(TeleportResult result) {
        return result instanceof TeleportResult.Teleported teleported
                ? new Teleported(teleported)
                : new Refused(Reason.NOT_IN_GAME);
    }

    private void notifyMap(int mapId, GameNotification notification) {
        List<OnlinePlayer> players = presence.playersOn(mapId);
        players.forEach(player -> player.connection().notify(notification));
    }

    private record Fittings(Gates gates, MovingMaze maze, TouchableScenery touchable, TrashBins bins,
                            Inventories inventories) {
    }
}
