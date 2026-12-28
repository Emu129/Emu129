package fr.emu129.application.service.conquest;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

import fr.emu129.application.port.in.conquest.ConquestUseCase;
import fr.emu129.application.port.in.conquest.WorldSheet;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.ConquestEvent.Fate;
import fr.emu129.application.port.out.ConquestEvent.Refusal;
import fr.emu129.application.port.out.ConquestEvent;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.siege.SiegeBattles.Defender;
import fr.emu129.application.service.siege.SiegeBattles.Enrolment;
import fr.emu129.application.service.siege.SiegeBattles.SiegeReport;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.Sanction;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.conquest.ConquestBonus;
import fr.emu129.domain.conquest.PowerBalance;
import fr.emu129.domain.conquest.Prism;
import fr.emu129.domain.conquest.PrismId;
import fr.emu129.domain.conquest.Territories;
import fr.emu129.domain.conquest.Village;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPlace;

/**
 * La conquête de territoire. Les combats sont livrés par {@link PrismBattles} ; pour ne jamais bloquer un combat, rien
 * ici ne l'interroge en tenant un autre verrou, et les annonces d'un combat n'en interrogent pas un autre.
 */
public final class ConquestService implements ConquestUseCase, PrismWatch, ConquestItems, ZoneBonus {

    static final int MIN_LEVEL = 10;
    static final int MIN_GRADE = 3;
    /** Temps que les ailes doivent être restées déployées pour poser un prisme. */
    static final Duration WINGS_TIME = Duration.ofMinutes(5);
    static final int VICTORY_HONOUR = 250;
    static final int DEFENCE_HONOUR = 100;
    /** Un joueur ne gagne d'honneur à défendre un prisme qu'une fois dans ce délai. */
    static final Duration DEFENCE_HONOUR_REST = Duration.ofHours(1);
    /** Honneur que gagne un prisme qui résiste : il monte ainsi de niveau. */
    static final int PRISM_HONOUR = 250;
    static final int COST_PER_MAP = 10;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final Dominion dominion;
    private final VillageGates gates;
    private final Allegiances allegiances;
    private final PrismBattles battles;
    private final Inventories inventories;
    private final TeleportUseCase teleport;
    private final FightScheduler scheduler;
    private final Clock clock;
    /** Ce joueur est dans un échange : il ne peut pas être appelé à défendre. */
    private final Predicate<CharacterId> busy;
    private final PrismDefences defences;
    /** Depuis quand les ailes de chaque joueur en jeu sont déployées. */
    private final Map<CharacterId, Instant> wingsSince = new ConcurrentHashMap<>();
    private final Map<CharacterId, Instant> lastDefences = new ConcurrentHashMap<>();
    private final Set<CharacterId> worldWatchers = ConcurrentHashMap.newKeySet();
    /** Prismes attaqués, et le camp de leurs attaquants. */
    private final Map<PrismId, Alignment> assailants = new ConcurrentHashMap<>();
    private final VillageAlarms alarms;
    private volatile Consumer<Village> villageListener = village -> { };

    public ConquestService(PresenceRegistry presence, MapRepository maps, Dominion dominion, VillageGates gates,
                           Allegiances allegiances, PrismBattles battles, Inventories inventories,
                           TeleportUseCase teleport, FightScheduler scheduler, Clock clock,
                           Predicate<CharacterId> busy) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.dominion = Objects.requireNonNull(dominion, "dominion");
        this.gates = Objects.requireNonNull(gates, "gates");
        this.allegiances = Objects.requireNonNull(allegiances, "allegiances");
        this.battles = Objects.requireNonNull(battles, "battles");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.busy = Objects.requireNonNull(busy, "busy");
        this.defences = new PrismDefences(presence, battles);
        this.alarms = new VillageAlarms(presence, maps, dominion, teleport);
        allegiances.onChange(this::allegianceChanged);
    }

    /** Appelle listener quand un village change de camp : ses gardiens ne sont plus les mêmes. */
    public void onVillageTaken(Consumer<Village> listener) {
        this.villageListener = Objects.requireNonNull(listener, "listener");
    }

    // ------------------------------------------------------------------ entrer et sortir du jeu

    @Override
    public Map<Integer, Alignment> enterGame(CharacterId characterId) {
        if (allegiances.of(characterId).wingsShown()) {
            wingsSince.put(characterId, Instant.EPOCH);
        }
        return dominion.owners();
    }

    @Override
    public void leaveGame(CharacterId characterId) {
        stopDefending(characterId);
        stopWatchingPrism(characterId);
        stopWatchingWorld(characterId);
        wingsSince.remove(characterId);
        alarms.leaveGame(characterId);
    }

    /** Un combat s'achève pour ce joueur, revenu sur sa carte. */
    public void fightEnded(CharacterId characterId) {
        alarms.fightEnded(characterId);
    }

    private void allegianceChanged(CharacterId characterId) {
        if (!allegiances.of(characterId).wingsShown()) {
            wingsSince.remove(characterId);
        } else if (presence.find(characterId).isPresent()) {
            wingsSince.putIfAbsent(characterId, clock.instant());
        }
    }

    // ------------------------------------------------------------------ poser un prisme

    @Override
    public boolean place(CharacterId characterId) {
        Optional<OnlinePlayer> player = presence.find(characterId).filter(found -> !found.fighting());
        if (player.isEmpty()) {
            return false;
        }
        PlayerCharacter character = player.get().character();
        OptionalInt territory = territoryUnder(player.get());
        Optional<Refusal> refusal = obstacleToPlacing(character, territory);
        if (refusal.isPresent()) {
            return refuse(characterId, refusal.get());
        }
        Alignment side = character.allegiance().alignment();
        Optional<Prism> placed = dominion.place(territory.getAsInt(), side, character.position());
        if (placed.isEmpty()) {
            return refuse(characterId, Refusal.ALREADY_A_PRISM);
        }
        tellMap(placed.get(), new AllegianceNotification.PrismAppeared(placed.get()));
        announceOwner(placed.get().subAreaId(), side, false);
        return true;
    }

    private Optional<Refusal> obstacleToPlacing(PlayerCharacter character, OptionalInt territory) {
        Allegiance allegiance = character.allegiance();
        Alignment side = allegiance.alignment();
        if (!side.isCity() || character.level().value() < MIN_LEVEL || allegiance.grade() < MIN_GRADE) {
            return Optional.of(Refusal.RANK_TOO_LOW);
        }
        if (Sanction.PRISM.appliesTo(allegiance)) {
            return Optional.of(Refusal.DISGRACED);
        }
        if (!allegiance.wingsShown() || wingsSince.getOrDefault(character.id(), clock.instant()).plus(WINGS_TIME)
                .isAfter(clock.instant())) {
            return Optional.of(Refusal.WINGS_TOO_RECENT);
        }
        int mapId = character.position().mapId();
        if (territory.isEmpty() || dominion.territories().village(territory.getAsInt()).isPresent()) {
            return Optional.of(Refusal.FORBIDDEN_ZONE);
        }
        if (!maps.findCapabilities(mapId).allowsPrism()
                || maps.findFightPlaces(mapId).filter(places -> places.fits(1, 1)).isEmpty()) {
            return Optional.of(Refusal.FORBIDDEN_MAP);
        }
        if (dominion.prismOf(territory.getAsInt()).isPresent()) {
            return Optional.of(Refusal.ALREADY_A_PRISM);
        }
        if (!dominion.touches(territory.getAsInt(), side)) {
            return Optional.of(Refusal.FORBIDDEN_ZONE);
        }
        if (dominion.zonesOf(side) >= capacityOf(side)) {
            return Optional.of(Refusal.NOT_ENOUGH_VILLAGES);
        }
        return balanceIn(territory.getAsInt()).isAgainst(side) ? Optional.of(Refusal.TOO_MANY_ENEMIES_TO_PLACE)
                : Optional.empty();
    }

    /** Zones que ce camp peut tenir, avec les villages qu'il a. */
    private long capacityOf(Alignment side) {
        return dominion.villagesOf(side) * Territories.PER_VILLAGE;
    }

    /** La zone à conquérir où il se tient. */
    private OptionalInt territoryUnder(OnlinePlayer player) {
        int subArea = coordinatesOf(player.mapId()).subAreaId();
        return dominion.territories().neighboursOf(subArea).isEmpty() ? OptionalInt.empty() : OptionalInt.of(subArea);
    }

    // ------------------------------------------------------------------ ce que valent les zones

    @Override
    public Bonuses bonusesOf(CharacterId characterId) {
        Allegiance allegiance = allegiances.of(characterId);
        int base = ConquestBonus.baseFor(worldBalance().shareOf(allegiance.alignment()));
        boolean counts = allegiance.alignment().isCity() && allegiance.wingsShown();
        return new Bonuses(counts ? base : 0, counts ? ConquestBonus.multiplierOf(allegiance.grade()) : 0,
                counts ? base : 0);
    }

    @Override
    public int percentFor(CharacterId characterId) {
        Alignment side = allegiances.of(characterId).alignment();
        Alignment owner = presence.find(characterId)
                .map(player -> dominion.ownerOf(coordinatesOf(player.mapId()).subAreaId())).orElse(Alignment.NEUTRAL);
        if (owner == Alignment.NEUTRAL) {
            return 0;
        }
        Bonuses bonuses = bonusesOf(characterId);
        return owner == side ? bonuses.base() * bonuses.multiplier() : -bonuses.malus();
    }

    @Override
    public Balance balanceOf(CharacterId characterId) {
        Alignment side = allegiances.of(characterId).alignment();
        int area = presence.find(characterId)
                .map(player -> dominion.territories().territoryOf(coordinatesOf(player.mapId()).subAreaId())
                        .orElse(coordinatesOf(player.mapId()).subAreaId()))
                .map(zone -> balanceIn(zone).shareOf(side)).orElse(0);
        return new Balance(worldBalance().shareOf(side), area);
    }

    private PowerBalance worldBalance() {
        return balanceOf(presence.all());
    }

    private PowerBalance balanceIn(int zone) {
        Map<Integer, Boolean> inside = new HashMap<>();
        return balanceOf(presence.all().stream().filter(player -> inside.computeIfAbsent(player.mapId(), mapId -> {
            int subArea = coordinatesOf(mapId).subAreaId();
            return dominion.territories().territoryOf(subArea).orElse(subArea) == zone;
        })).toList());
    }

    private static PowerBalance balanceOf(List<OnlinePlayer> players) {
        return new PowerBalance(countOf(players, Alignment.BONTA), countOf(players, Alignment.BRAKMAR));
    }

    private static int countOf(List<OnlinePlayer> players, Alignment side) {
        return (int) players.stream().map(player -> player.character().allegiance())
                .filter(allegiance -> allegiance.wingsShown() && allegiance.alignment() == side).count();
    }

    // ------------------------------------------------------------------ l'état du monde

    @Override
    public List<Prism> prismsAround(CharacterId characterId) {
        return presence.find(characterId).stream()
                .flatMap(player -> dominion.prisms().stream()
                        .filter(prism -> prism.position().mapId() == player.mapId()))
                .filter(prism -> !assailants.containsKey(prism.id())).toList();
    }

    @Override
    public WorldSheet watchWorld(CharacterId characterId) {
        worldWatchers.add(characterId);
        return worldFor(allegiances.of(characterId).alignment());
    }

    @Override
    public void stopWatchingWorld(CharacterId characterId) {
        worldWatchers.remove(characterId);
    }

    private WorldSheet worldFor(Alignment side) {
        Territories territories = dominion.territories();
        List<WorldSheet.Zone> zones = new ArrayList<>();
        List<WorldSheet.VillageSheet> villages = new ArrayList<>();
        for (int territory : territories.all()) {
            Optional<Village> village = territories.village(territory);
            Optional<Prism> prism = dominion.prismOf(territory);
            Alignment owner = dominion.ownerOf(territory);
            zones.add(new WorldSheet.Zone(territory, owner,
                    prism.filter(found -> assailants.containsKey(found.id())).isPresent(),
                    prism.map(found -> found.position().mapId()).orElse(0),
                    side.isCity() && isExposed(territory, owner, side)));
            village.ifPresent(found -> villages.add(new WorldSheet.VillageSheet(
                    territories.areaOf(territory), owner, gates.isDoorOpen(found), gates.isHeartOpen(found))));
        }
        return new WorldSheet(side.isCity() ? (int) dominion.zonesOf(side) : 0,
                side.isCity() ? (int) capacityOf(side) : 0, side.isCity() ? (int) dominion.villagesOf(side) : 0,
                zones, villages);
    }

    /** Une zone de son camp que l'ennemi peut attaquer, ou une autre que son camp peut prendre. */
    private boolean isExposed(int territory, Alignment owner, Alignment side) {
        boolean village = dominion.territories().village(territory).isPresent();
        boolean protectedPrism = dominion.prismOf(territory)
                .filter(prism -> prism.isProtectedAt(clock.instant())).isPresent();
        Alignment attacker = owner != side ? side : side == Alignment.BONTA ? Alignment.BRAKMAR : Alignment.BONTA;
        return village || !protectedPrism && dominion.touches(territory, attacker);
    }

    private void refreshWorld() {
        Map<Alignment, WorldSheet> sheets = new HashMap<>();
        worldWatchers.forEach(watcher -> tell(watcher, new ConquestEvent.WorldChanged(
                sheets.computeIfAbsent(allegiances.of(watcher).alignment(), this::worldFor))));
    }

    private void announceOwner(int territory, Alignment owner, boolean destroyed) {
        ConquestEvent changed = new ConquestEvent.ZonesChanged(territory, dominion.territories().governedBy(territory)
                .stream().filter(subArea -> subArea != territory).toList(), owner, destroyed);
        presence.all().forEach(player ->
                player.connection().notify(new AllegianceNotification.ConquestChanged(changed)));
        refreshWorld();
    }

    // ------------------------------------------------------------------ attaquer

    @Override
    public boolean attack(CharacterId characterId, long actorId) {
        Optional<Prism> target = prismNear(characterId, actorId);
        Allegiance allegiance = allegiances.of(characterId);
        Alignment side = allegiance.alignment();
        if (target.isEmpty() || !side.isCity() || target.get().alignment() == side || busy.test(characterId)) {
            return false;
        }
        Prism prism = target.get();
        Optional<Refusal> refusal = obstacleToAttacking(prism, allegiance);
        if (refusal.isPresent()) {
            return refuse(characterId, refusal.get());
        }
        if (assailants.putIfAbsent(prism.id(), side) != null) {
            return false;
        }
        allegiances.change(characterId, Allegiance::showingWings);
        if (!battles.attack(characterId, prism)) {
            assailants.remove(prism.id());
            return false;
        }
        return true;
    }

    private Optional<Refusal> obstacleToAttacking(Prism prism, Allegiance attacker) {
        if (Sanction.PRISM.appliesTo(attacker)) {
            return Optional.of(Refusal.DISGRACED);
        }
        if (prism.isProtectedAt(clock.instant())) {
            return Optional.of(Refusal.PROTECTED_PRISM);
        }
        if (!dominion.touches(prism.subAreaId(), attacker.alignment())) {
            return Optional.of(Refusal.TOO_FAR);
        }
        return balanceIn(prism.subAreaId()).isAgainst(attacker.alignment())
                ? Optional.of(Refusal.TOO_MANY_ENEMIES_TO_ATTACK) : Optional.empty();
    }

    /** Le prisme que représente cet acteur, s'il est bien sur la carte du joueur et que personne ne l'attaque. */
    private Optional<Prism> prismNear(CharacterId characterId, long actorId) {
        return presence.find(characterId).filter(player -> !player.fighting())
                .flatMap(player -> PrismId.ofActor(actorId).flatMap(dominion::find)
                        .filter(prism -> prism.position().mapId() == player.mapId()
                                && !assailants.containsKey(prism.id())));
    }

    // ------------------------------------------------------------------ défendre

    /** Le prisme de la zone où il est, si c'est celui de son camp. */
    private Optional<Prism> ownPrismAround(CharacterId characterId) {
        Alignment side = allegiances.of(characterId).alignment();
        return presence.find(characterId)
                .flatMap(player -> dominion.prismOf(coordinatesOf(player.mapId()).subAreaId()))
                .filter(prism -> side.isCity() && prism.alignment() == side);
    }

    @Override
    public void watchPrism(CharacterId characterId) {
        defences.watch(characterId, ownPrismAround(characterId).map(Prism::id));
    }

    @Override
    public void stopWatchingPrism(CharacterId characterId) {
        defences.forget(characterId);
    }

    @Override
    public void defend(CharacterId characterId) {
        Optional<Prism> prism = ownPrismAround(characterId);
        if (prism.isEmpty()) {
            return;
        }
        if (Sanction.PRISM.appliesTo(allegiances.of(characterId))) {
            refuse(characterId, Refusal.DISGRACED);
            return;
        }
        Allegiance ready = allegiances.change(characterId, Allegiance::showingWings);
        presence.find(characterId).ifPresent(player -> {
            Enrolment enrolment = battles.enrol(prism.get().id(),
                    new Defender(player.character().withAllegiance(ready), false), Optional.empty());
            if (enrolment == Enrolment.REFUSED) {
                defences.watch(characterId, Optional.of(prism.get().id()));
            }
        });
    }

    @Override
    public void stopDefending(CharacterId characterId) {
        battles.withdraw(characterId);
    }

    @Override
    public void exchangePlaces(CharacterId characterId, CharacterId otherId) {
        Optional<PrismId> prism = ownPrismAround(characterId).map(Prism::id);
        Optional<SiegeReport> siege = prism.flatMap(battles::siegeOf);
        if (siege.isEmpty()) {
            return;
        }
        boolean fighting = isAmong(siege.get().defenders(), characterId);
        if (fighting && isAmong(siege.get().reservists(), otherId)) {
            battles.exchange(prism.get(), characterId, otherId);
        } else if (isAmong(siege.get().reservists(), characterId) && isAmong(siege.get().defenders(), otherId)) {
            if (allegiances.of(characterId).grade() > allegiances.of(otherId).grade()) {
                battles.exchange(prism.get(), otherId, characterId);
            } else {
                refuse(characterId, Refusal.PLACE_KEPT);
            }
        }
    }

    private static boolean isAmong(List<Defender> defenders, CharacterId id) {
        return defenders.stream().anyMatch(defender -> defender.id().equals(id));
    }

    // ------------------------------------------------------------------ voyager

    @Override
    public Optional<PrismMenu> openTravel(CharacterId characterId, long actorId) {
        Optional<Prism> here = prismNear(characterId, actorId);
        if (here.isEmpty()) {
            return Optional.empty();
        }
        Allegiance allegiance = allegiances.of(characterId);
        Optional<Refusal> refusal = obstacleToTravelling(here.get(), allegiance);
        if (refusal.isPresent()) {
            refuse(characterId, refusal.get());
            return Optional.empty();
        }
        Map<Integer, Integer> costs = new HashMap<>();
        List<Integer> attacked = new ArrayList<>();
        reachableFrom(here.get()).forEach(prism -> {
            costs.put(prism.position().mapId(), costBetween(here.get(), prism));
            if (assailants.containsKey(prism.id())) {
                attacked.add(prism.position().mapId());
            }
        });
        return Optional.of(new PrismMenu(here.get().position().mapId(), costs, attacked));
    }

    private static Optional<Refusal> obstacleToTravelling(Prism prism, Allegiance traveller) {
        if (!traveller.alignment().isCity() || prism.alignment() != traveller.alignment()) {
            return Optional.of(Refusal.FOREIGN_PRISM);
        }
        if (Sanction.PRISM.appliesTo(traveller)) {
            return Optional.of(Refusal.DISGRACED);
        }
        return traveller.wingsShown() ? Optional.empty() : Optional.of(Refusal.WINGS_HIDDEN);
    }

    @Override
    public Optional<TeleportResult.Teleported> travel(CharacterId characterId, int destinationMapId) {
        Allegiance allegiance = allegiances.of(characterId);
        Optional<Prism> here = presence.find(characterId).filter(player -> !player.fighting()).flatMap(player ->
                dominion.prisms().stream().filter(prism -> prism.position().mapId() == player.mapId()
                        && obstacleToTravelling(prism, allegiance).isEmpty()).findFirst());
        Optional<Prism> there = here.flatMap(from -> reachableFrom(from).stream()
                .filter(prism -> prism.position().mapId() == destinationMapId).findFirst());
        if (there.isEmpty()) {
            return Optional.empty();
        }
        int cost = costBetween(here.get(), there.get());
        Optional<Kamas> kamas = inventories.kamasOf(characterId).filter(owned -> owned.amount() >= cost);
        if (kamas.isEmpty()) {
            tellInformation(characterId, "Vous n'avez pas assez de kamas pour effectuer cette action.");
            return Optional.empty();
        }
        Optional<TeleportResult.Teleported> arrived = bring(characterId, there.get().position());
        arrived.ifPresent(paid -> inventories.setKamas(characterId, kamas.get().minus(cost)));
        return arrived;
    }

    /** Les autres prismes du même camp, sur la même terre. */
    private List<Prism> reachableFrom(Prism here) {
        Optional<String> land = landOf(here);
        return dominion.prisms().stream()
                .filter(prism -> prism.alignment() == here.alignment() && !prism.id().equals(here.id())
                        && landOf(prism).equals(land)).toList();
    }

    private Optional<String> landOf(Prism prism) {
        return maps.findPlace(prism.position().mapId()).map(MapPlace::superArea);
    }

    private int costBetween(Prism from, Prism to) {
        return COST_PER_MAP * distance(coordinatesOf(from.position().mapId()), coordinatesOf(to.position().mapId()));
    }

    private static int distance(MapCoordinates from, MapCoordinates to) {
        return Math.abs(from.x() - to.x()) + Math.abs(from.y() - to.y());
    }

    private Optional<TeleportResult.Teleported> bring(CharacterId characterId, MapPosition destination) {
        return Optional.of(teleport.teleport(characterId, destination.mapId(), OptionalInt.of(destination.cellId())))
                .filter(TeleportResult.Teleported.class::isInstance).map(TeleportResult.Teleported.class::cast);
    }

    @Override
    public Optional<MapPosition> nearestPrismOf(CharacterId characterId) {
        Alignment side = allegiances.of(characterId).alignment();
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return Optional.empty();
        }
        MapCoordinates here = coordinatesOf(player.get().mapId());
        Optional<String> land = maps.findPlace(player.get().mapId()).map(MapPlace::superArea);
        Optional<Prism> nearest = dominion.prisms().stream()
                .filter(prism -> side.isCity() && prism.alignment() == side)
                .min(Comparator.comparing((Prism prism) -> !landOf(prism).equals(land))
                        .thenComparingInt(prism -> distance(here, coordinatesOf(prism.position().mapId()))));
        if (nearest.isEmpty()) {
            tellInformation(characterId, "Votre camp ne possède aucun prisme.");
        }
        return nearest.map(Prism::position);
    }

    @Override
    public Optional<MapPosition> arrivalIn(CharacterId characterId, int villageId) {
        Alignment side = allegiances.of(characterId).alignment();
        Optional<Village> village = dominion.territories().village(villageId)
                .filter(found -> side.isCity() && dominion.ownerOf(found.subAreaId()) == side);
        if (village.isEmpty()) {
            refuse(characterId, Refusal.HOSTILE_DESTINATION);
        }
        return village.map(Village::arrival);
    }

    // ------------------------------------------------------------------ les villages

    /**
     * Des monstres sont vaincus sur cette carte. S'ils gardaient la porte d'un village, elle s'ouvre ; si c'était son
     * cœur, le village passe à la cité du vainqueur.
     */
    public void monstersDefeated(CharacterId winner, Set<Integer> species) {
        int mapId = presence.find(winner).map(OnlinePlayer::mapId).orElse(-1);
        Alignment side = allegiances.of(winner).alignment();
        dominion.territories().villages().stream().filter(village -> village.doorMapId() == mapId)
                .filter(village -> species.stream().anyMatch(dominion.territories()::isGuard))
                .findFirst().ifPresent(village -> openGates(village, side));
        dominion.territories().villages().stream().filter(village -> village.heart().mapId() == mapId)
                .filter(village -> species.contains(heartOf(village)) && isEnemyOf(village, side))
                .findFirst().ifPresent(village -> capture(village, side));
    }

    /** Seule l'autre cité peut attaquer le cœur d'un village. */
    public boolean mayAttack(CharacterId characterId, int monsterId) {
        return dominion.territories().villages().stream()
                .filter(village -> heartOf(village) == monsterId)
                .allMatch(village -> isEnemyOf(village, allegiances.of(characterId).alignment()));
    }

    private int heartOf(Village village) {
        return village.heart().monsterOf(dominion.ownerOf(village.subAreaId()));
    }

    private boolean isEnemyOf(Village village, Alignment side) {
        return side.isCity() && side != dominion.ownerOf(village.subAreaId());
    }

    private boolean openGates(Village village, Alignment attackers) {
        if (!gates.open(village)) {
            return false;
        }
        alarms.doorOpened(village, attackers);
        refreshWorld();
        scheduler.schedule(VillageGates.DOOR_TIME, () -> {
            if (gates.isUnderAttack(village) && gates.isHeartOpen(village)) {
                alarms.heartOpened(village, attackers);
            }
            refreshWorld();
        });
        scheduler.schedule(VillageGates.DOOR_TIME.plus(VillageGates.HEART_TIME), () -> {
            if (gates.isUnderAttack(village) && !gates.isDoorOpen(village) && !gates.isHeartOpen(village)) {
                gates.close(village);
                alarms.heartClosed(village);
            }
            refreshWorld();
        });
        return true;
    }

    /** Vrai si ce passage lui est ouvert ; sinon, le joueur apprend pourquoi. */
    public boolean mayPass(CharacterId characterId, MapPosition from, MapPosition to) {
        Optional<String> obstacle = gates.obstacleTo(allegiances.of(characterId).alignment(), from, to);
        obstacle.ifPresent(text -> tellInformation(characterId, text));
        return obstacle.isEmpty();
    }

    /** Le gardien, ou le cœur, de village qui se tient sur cette carte à la place de celui-ci : il est du camp du village. */
    public int guardOn(int mapId, int monsterId) {
        if (!dominion.territories().isGuard(monsterId)) {
            return monsterId;
        }
        return dominion.territories().guardOf(monsterId, dominion.ownerOf(coordinatesOf(mapId).subAreaId()));
    }

    // ------------------------------------------------------------------ console des maîtres du jeu

    /** @param protectedNow son prisme ne peut pas encore être attaqué */
    public record ZoneState(int subAreaId, boolean village, Alignment owner, Optional<Prism> prism,
                            boolean protectedNow) {
    }

    /** La zone d'un joueur, et ce qui s'y trouve ; vide si elle ne se conquiert pas. */
    public Optional<ZoneState> stateOf(CharacterId characterId) {
        return zoneOf(characterId).map(zone -> {
            Optional<Prism> prism = dominion.prismOf(zone);
            return new ZoneState(zone, dominion.territories().village(zone).isPresent(), dominion.ownerOf(zone), prism,
                    prism.filter(found -> found.isProtectedAt(clock.instant())).isPresent());
        });
    }

    private Optional<Integer> zoneOf(CharacterId characterId) {
        return presence.find(characterId)
                .flatMap(player -> dominion.territories().territoryOf(coordinatesOf(player.mapId()).subAreaId()));
    }

    /**
     * Donne la zone de ce joueur à un camp, sans combat : son prisme apparaît là où se tient le joueur. Neutre, la zone
     * n'est plus à personne. Un village n'a pas de prisme, et il est toujours à une cité.
     *
     * @return faux si elle ne se conquiert pas, si son prisme est attaqué, ou pour un village neutre
     */
    public boolean grant(CharacterId characterId, Alignment side) {
        Optional<Integer> zone = zoneOf(characterId);
        Optional<Prism> current = zone.flatMap(dominion::prismOf);
        if (zone.isEmpty() || side == Alignment.MERCENARY
                || current.filter(prism -> assailants.containsKey(prism.id())).isPresent()) {
            return false;
        }
        Optional<Village> village = dominion.territories().village(zone.get());
        if (village.isPresent()) {
            if (!side.isCity()) {
                return false;
            }
            capture(village.get(), side);
            return true;
        }
        current.ifPresent(prism -> {
            dominion.remove(prism);
            tellMap(prism, new MapNotification.InhabitantRemoved(prism.id().actorId()));
        });
        if (side != Alignment.NEUTRAL) {
            presence.find(characterId).flatMap(player -> dominion.place(zone.get(), side,
                    player.character().position())).ifPresent(this::show);
        }
        announceOwner(zone.get(), side, side == Alignment.NEUTRAL);
        return true;
    }

    /** Le prisme de sa zone n'est plus protégé. */
    public boolean liftProtection(CharacterId characterId) {
        Optional<Prism> prism = zoneOf(characterId).flatMap(dominion::prismOf);
        prism.ifPresent(found -> dominion.update(new Prism(found.id(), found.subAreaId(), found.alignment(),
                found.position(), found.honour(), clock.instant().minus(Prism.PROTECTION))));
        return prism.isPresent();
    }

    /** Ouvre la porte du village où il est, comme si ses gardiens étaient vaincus. */
    public boolean openGates(CharacterId characterId) {
        return zoneOf(characterId).flatMap(dominion.territories()::village)
                .filter(village -> openGates(village, allegiances.of(characterId).alignment())).isPresent();
    }

    // ------------------------------------------------------------------ ce que lui signalent les combats

    @Override
    public boolean isAvailable(CharacterId characterId) {
        return !busy.test(characterId);
    }

    @Override
    public int honourOf(PrismId id, FightTeam winner) {
        return winner == FightTeam.CHALLENGERS ? VICTORY_HONOUR : DEFENCE_HONOUR;
    }

    @Override
    public int defenceHonourOf(CharacterId defenderId, int stake) {
        Instant now = clock.instant();
        Instant last = lastDefences.get(defenderId);
        if (last != null && now.isBefore(last.plus(DEFENCE_HONOUR_REST))) {
            tell(defenderId, new ConquestEvent.NoHonourThisTime());
            return 0;
        }
        lastDefences.put(defenderId, now);
        return stake;
    }

    @Override
    public void attacked(PrismId id) {
        alert(id, Fate.ATTACKED);
        defences.refresh(id);
        refreshWorld();
    }

    @Override
    public void attackerJoined(PrismId id, PlayerCharacter attacker) {
        defences.tell(id, new ConquestEvent.AttackersShown(id.value(), List.of(attacker)));
    }

    @Override
    public void attackerLeft(PrismId id, CharacterId attackerId) {
        defences.tell(id, new ConquestEvent.AttackerGone(id.value(), attackerId));
    }

    @Override
    public void defenderEnrolled(PrismId id, Defender defender, boolean reservist) {
        defences.tell(id, new ConquestEvent.DefendersShown(id.value(), List.of(defender.character()), reservist));
    }

    @Override
    public void defenderGone(PrismId id, CharacterId defenderId) {
        defences.tell(id, new ConquestEvent.DefenderGone(id.value(), defenderId));
    }

    @Override
    public void recruitmentEnded(PrismId id) {
        defences.refresh(id);
    }

    @Override
    public void battleEnded(PrismId id, boolean survived) {
        boolean attacked = assailants.remove(id) != null;
        Optional<Prism> found = dominion.find(id);
        if (found.isEmpty()) {
            return;
        }
        Prism prism = found.get();
        if (survived || !attacked) {
            Prism stronger = prism.gainingHonour(PRISM_HONOUR);
            dominion.update(stronger);
            alert(id, Fate.SURVIVED);
            show(stronger);
            defences.refresh(id);
            refreshWorld();
            return;
        }
        alert(id, Fate.DIED);
        defences.dismiss(id);
        dominion.remove(prism);
        announceOwner(prism.subAreaId(), Alignment.NEUTRAL, true);
    }

    private void capture(Village village, Alignment side) {
        dominion.capture(village, side);
        gates.close(village);
        announceOwner(village.subAreaId(), side, false);
        villageListener.accept(village);
        alarms.captured(village);
    }

    // ------------------------------------------------------------------ prévenir

    /** Ceux de son camp apprennent ce qui arrive à ce prisme. */
    private void alert(PrismId id, Fate fate) {
        dominion.find(id).filter(prism -> prism.alignment().isCity()).ifPresent(prism -> {
            MapCoordinates coordinates = coordinatesOf(prism.position().mapId());
            ConquestEvent alert = new ConquestEvent.PrismAlert(fate, prism.position().mapId(), coordinates.x(),
                    coordinates.y());
            presence.all().stream()
                    .filter(player -> player.character().allegiance().alignment() == prism.alignment())
                    .forEach(player -> player.connection().notify(new AllegianceNotification.ConquestChanged(alert)));
        });
    }

    private void show(Prism prism) {
        tellMap(prism, new MapNotification.InhabitantRemoved(prism.id().actorId()));
        tellMap(prism, new AllegianceNotification.PrismAppeared(prism));
    }

    private void tellMap(Prism prism, GameNotification notification) {
        presence.playersOn(prism.position().mapId()).forEach(player -> player.connection().notify(notification));
    }

    private boolean refuse(CharacterId characterId, Refusal reason) {
        tell(characterId, new ConquestEvent.Refused(reason));
        return false;
    }

    private void tell(CharacterId characterId, ConquestEvent event) {
        presence.find(characterId).ifPresent(player ->
                player.connection().notify(new AllegianceNotification.ConquestChanged(event)));
    }

    private void tellInformation(CharacterId characterId, String text) {
        presence.find(characterId).ifPresent(player ->
                player.connection().notify(new ChatNotification.Information(text)));
    }

    private MapCoordinates coordinatesOf(int mapId) {
        return maps.findById(mapId).map(GameMap::coordinates).orElse(MapCoordinates.UNKNOWN);
    }
}
