package fr.emu129.application.service.character;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.character.AfterlifeUseCase;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PhoenixStatueRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPlace;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.PhoenixStatue;

public final class AfterlifeService implements AfterlifeUseCase {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final PhoenixStatueRepository statues;
    private final Energies energies;
    private final Inventories inventories;
    private final TeleportUseCase teleport;

    public AfterlifeService(PresenceRegistry presence, MapRepository maps, PhoenixStatueRepository statues,
                            Energies energies, Inventories inventories, TeleportUseCase teleport) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.statues = Objects.requireNonNull(statues, "statues");
        this.energies = Objects.requireNonNull(energies, "energies");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
    }

    @Override
    public LifeState stateOf(CharacterId characterId) {
        return presence.find(characterId).map(player -> player.character().energy().state()).orElse(LifeState.ALIVE);
    }

    @Override
    public Optional<GameMap> releaseSoul(CharacterId characterId) {
        Optional<OnlinePlayer> tomb = presence.find(characterId)
                .filter(player -> !player.fighting() && player.character().energy().state() == LifeState.TOMB);
        if (tomb.isEmpty()) {
            return Optional.empty();
        }
        energies.change(characterId, tomb.get().character().energy().released());
        return nearestArrival(tomb.get().mapId())
                .map(arrival -> teleport.teleport(characterId, arrival.mapId(), OptionalInt.of(arrival.cellId())))
                .filter(TeleportResult.Teleported.class::isInstance)
                .map(result -> ((TeleportResult.Teleported) result).map());
    }

    /** Dans la même super-zone s'il y en a une : on ne quitte pas Incarnam parce qu'on y est mort. */
    private Optional<MapPosition> nearestArrival(int mapId) {
        Optional<MapPlace> here = maps.findPlace(mapId);
        List<MapPlace> places = statues.findAll().stream()
                .flatMap(statue -> statue.arrival().stream())
                .flatMap(arrival -> maps.findPlace(arrival.mapId()).stream())
                .toList();
        List<MapPlace> nearby = places.stream()
                .filter(place -> here.isPresent() && place.superArea().equals(here.get().superArea()))
                .toList();
        MapCoordinates from = here.map(place -> place.map().coordinates()).orElse(MapCoordinates.UNKNOWN);
        return (nearby.isEmpty() ? places : nearby).stream()
                .min(Comparator.comparingInt(place -> distance(from, place.map().coordinates())))
                .flatMap(place -> statues.findAll().stream()
                        .flatMap(statue -> statue.arrival().stream())
                        .filter(arrival -> arrival.mapId() == place.map().id())
                        .findFirst());
    }

    private static int distance(MapCoordinates from, MapCoordinates to) {
        return Math.abs(from.x() - to.x()) + Math.abs(from.y() - to.y());
    }

    @Override
    public void approachPhoenix(CharacterId characterId) {
        presence.find(characterId)
                .filter(player -> player.character().energy().state() == LifeState.GHOST && isByAPhoenix(player))
                .ifPresent(ghost -> {
                    energies.change(characterId, ghost.character().energy().resurrected());
                    inventories.showSheet(characterId);
                });
    }

    /** Le client arrête le personnage contre la statue, comme devant tout objet du décor. */
    private boolean isByAPhoenix(OnlinePlayer player) {
        return statues.findAll().stream()
                .map(PhoenixStatue::position)
                .filter(statue -> statue.mapId() == player.mapId())
                .anyMatch(statue -> statue.cellId() == player.cellId() || maps.findById(player.mapId())
                        .map(MapLayout::of)
                        .filter(layout -> layout.areNeighbours(statue.cellId(), player.cellId()))
                        .isPresent());
    }
}
