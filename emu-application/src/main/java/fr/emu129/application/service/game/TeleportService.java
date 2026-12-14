package fr.emu129.application.service.game;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPlace;

public final class TeleportService implements TeleportUseCase {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final MapTransfer transfer;

    public TeleportService(PresenceRegistry presence, MapRepository maps, CharacterRepository characters,
                           DomainEventPublisher events) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.transfer = new MapTransfer(presence, characters, events);
    }

    @Override
    public TeleportResult teleport(CharacterId characterId, int mapId, OptionalInt cellId) {
        Optional<GameMap> map = maps.findById(mapId);
        if (map.isEmpty()) {
            return new TeleportResult.MapNotFound("carte " + mapId);
        }
        return teleport(characterId, map.get(), cellId);
    }

    @Override
    public TeleportResult teleportToCoordinates(CharacterId characterId, int x, int y, Optional<String> zone) {
        List<MapPlace> places = maps.findPlacesAt(x, y);
        if (zone.isPresent()) {
            places = places.stream().filter(place -> place.isIn(zone.get())).toList();
        } else {
            Optional<String> currentSuperArea = presence.find(characterId)
                    .flatMap(player -> maps.findPlace(player.mapId()))
                    .map(MapPlace::superArea);
            List<MapPlace> nearby = places.stream()
                    .filter(place -> currentSuperArea.filter(place.superArea()::equals).isPresent())
                    .toList();
            if (!nearby.isEmpty()) {
                places = nearby;
            }
        }
        if (places.isEmpty()) {
            return new TeleportResult.MapNotFound("coordonnées " + x + "," + y
                    + zone.map(name -> " dans « " + name + " »").orElse(""));
        }
        List<String> areas = places.stream().map(MapPlace::area).distinct().sorted().toList();
        if (areas.size() > 1) {
            return new TeleportResult.AmbiguousCoordinates(x, y, areas);
        }
        MapPlace chosen = places.stream()
                .min(Comparator.comparing((MapPlace place) -> place.subArea().startsWith("//"))
                        .thenComparingInt(place -> place.map().id()))
                .orElseThrow();
        return teleport(characterId, chosen.map(), OptionalInt.empty());
    }

    private TeleportResult teleport(CharacterId characterId, GameMap map, OptionalInt wantedCell) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return new TeleportResult.NotInGame();
        }
        Optional<Integer> cell = MapLayout.of(map).nearestWalkable(wantedCell.orElse(map.cellCount() / 2));
        if (cell.isEmpty()) {
            return new TeleportResult.NoWalkableCell(map.id());
        }
        transfer.transfer(player.get(), map, new MapPosition(map.id(), cell.get()));
        return new TeleportResult.Teleported(map, cell.get());
    }
}
