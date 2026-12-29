package fr.emu129.application.service.world;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntPredicate;
import java.util.stream.Stream;

import fr.emu129.application.port.in.account.VipPerksUseCase;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.in.world.UseZaapUseCase;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.world.MapPlace;
import fr.emu129.domain.world.Zaap;
import fr.emu129.domain.world.ZaapFares;

public final class UseZaapService implements UseZaapUseCase {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final ZaapRepository zaaps;
    private final TeleportUseCase teleport;
    private final SavePoints savePoints;
    private final ZaapDiscoveries discoveries;
    private final Inventories inventories;
    private final ZaapFares fares;
    private final VipPerksUseCase perks;

    public UseZaapService(PresenceRegistry presence, MapRepository maps, ZaapRepository zaaps,
                          TeleportUseCase teleport, SavePoints savePoints, ZaapDiscoveries discoveries,
                          Inventories inventories, ZaapFares fares, VipPerksUseCase perks) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.zaaps = Objects.requireNonNull(zaaps, "zaaps");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.savePoints = Objects.requireNonNull(savePoints, "savePoints");
        this.discoveries = Objects.requireNonNull(discoveries, "discoveries");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.fares = Objects.requireNonNull(fares, "fares");
        this.perks = Objects.requireNonNull(perks, "perks");
    }

    @Override
    public ZaapMenu open(CharacterId characterId) {
        Optional<Integer> mapId = presence.find(characterId).map(OnlinePlayer::mapId);
        if (mapId.isEmpty() || zaaps.findOnMap(mapId.get()).isEmpty()) {
            return new NoZaapHere();
        }
        return menuFrom(characterId, mapId.get());
    }

    @Override
    public ZaapMenu openAnywhere(CharacterId characterId) {
        Optional<String> refusal = perks.refusal(characterId, VipPerksUseCase.Perk.ZAAP);
        if (refusal.isPresent()) {
            return new Refused(refusal.get());
        }
        return presence.find(characterId).map(player -> menuFrom(characterId, player.mapId()))
                .filter(menu -> !menu.destinations().isEmpty())
                .<ZaapMenu>map(menu -> menu)
                .orElseGet(() -> new Refused("Tu ne connais aucun zaap accessible depuis cette région."));
    }

    private Opened menuFrom(CharacterId characterId, int mapId) {
        return new Opened(savePoints.of(characterId).mapId(), destinationsFrom(characterId, mapId));
    }

    /**
     * Un zaap ne mène qu'aux zaaps connus de sa super-zone : le continent amaknien, Incarnam et le Duty Free ont
     * chacun leur réseau. S'y ajoutent les liaisons à sens unique, gratuites.
     */
    private List<Destination> destinationsFrom(CharacterId characterId, int mapId) {
        Optional<MapPlace> here = maps.findPlace(mapId);
        if (here.isEmpty()) {
            return List.of();
        }
        IntPredicate known = discoveries.knownBy(characterId);
        Stream<Destination> network = zaaps.findAll().stream()
                .map(Zaap::mapId)
                .filter(known::test)
                .sorted()
                .map(maps::findPlace)
                .flatMap(Optional::stream)
                .filter(place -> place.superArea().equals(here.get().superArea()))
                .map(place -> new Destination(place.map().id(), fares.between(here.get(), place)));
        Stream<Destination> oneWay = oneWayFrom(mapId, known).stream()
                .map(zaap -> new Destination(zaap.mapId(), 0));
        return Stream.concat(network, oneWay).toList();
    }

    /** Les liaisons vers des zaaps connus ; sans aucun, celles d'Incarnam, pour que personne ne reste bloqué. */
    private List<Zaap> oneWayFrom(int mapId, IntPredicate known) {
        List<Zaap> links = zaaps.findOneWayFrom(mapId);
        List<Zaap> discovered = links.stream().filter(zaap -> known.test(zaap.mapId())).toList();
        return discovered.isEmpty() ? links.stream().filter(this::isForBeginners).toList() : discovered;
    }

    private boolean isForBeginners(Zaap zaap) {
        return maps.findPlace(zaap.mapId()).filter(MapPlace::inBeginnerArea).isPresent();
    }

    @Override
    public Optional<Integer> save(CharacterId characterId) {
        Optional<Zaap> here = presence.find(characterId).flatMap(player -> zaaps.findOnMap(player.mapId()));
        here.ifPresent(zaap -> savePoints.save(characterId, zaap.arrival()));
        return here.map(Zaap::mapId);
    }

    /** Revérifié au départ : depuis l'ouverture de la liste, le joueur a pu entrer en combat ou dans un donjon. */
    private boolean mayTravelFrom(CharacterId characterId, int mapId) {
        return zaaps.findOnMap(mapId).isPresent()
                || perks.refusal(characterId, VipPerksUseCase.Perk.ZAAP).isEmpty();
    }

    @Override
    public Optional<TeleportResult.Teleported> travel(CharacterId characterId, int destinationMapId) {
        Optional<Integer> mapId = presence.find(characterId).map(OnlinePlayer::mapId);
        if (mapId.isEmpty() || !mayTravelFrom(characterId, mapId.get())) {
            return Optional.empty();
        }
        Optional<Destination> chosen = destinationsFrom(characterId, mapId.get()).stream()
                .filter(destination -> destination.mapId() == destinationMapId)
                .findFirst();
        Optional<Kamas> kamas = chosen.flatMap(destination -> inventories.kamasOf(characterId)
                .filter(owned -> owned.amount() >= destination.cost()));
        if (kamas.isEmpty()) {
            return Optional.empty();
        }
        Optional<TeleportResult.Teleported> arrived = zaaps.findOnMap(destinationMapId)
                .map(zaap -> teleport.teleport(characterId, zaap.mapId(), OptionalInt.of(zaap.arrival().cellId())))
                .filter(TeleportResult.Teleported.class::isInstance)
                .map(TeleportResult.Teleported.class::cast);
        if (arrived.isPresent() && chosen.get().cost() > 0) {
            inventories.setKamas(characterId, kamas.get().minus(chosen.get().cost()));
        }
        return arrived;
    }
}
