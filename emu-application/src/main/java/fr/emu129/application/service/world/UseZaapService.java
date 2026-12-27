package fr.emu129.application.service.world;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.in.world.UseZaapUseCase;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.MapPlace;
import fr.emu129.domain.world.Zaap;

public final class UseZaapService implements UseZaapUseCase {

    private static final int FREE = 0;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final ZaapRepository zaaps;
    private final TeleportUseCase teleport;
    private final SavePoints savePoints;

    public UseZaapService(PresenceRegistry presence, MapRepository maps, ZaapRepository zaaps,
                          TeleportUseCase teleport, SavePoints savePoints) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.zaaps = Objects.requireNonNull(zaaps, "zaaps");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.savePoints = Objects.requireNonNull(savePoints, "savePoints");
    }

    @Override
    public ZaapMenu open(CharacterId characterId) {
        Optional<Integer> mapId = presence.find(characterId).map(OnlinePlayer::mapId);
        if (mapId.isEmpty() || zaaps.findOnMap(mapId.get()).isEmpty()) {
            return new NoZaapHere();
        }
        // Un zaap ne mène qu'aux zaaps de sa super-zone : le continent amaknien, Incarnam et le Duty Free ont
        // chacun leur réseau.
        Optional<String> superArea = superAreaOf(mapId.get());
        List<Destination> destinations = zaaps.findAll().stream()
                .filter(zaap -> superArea.isPresent() && superAreaOf(zaap.mapId()).equals(superArea))
                .sorted(Comparator.comparingInt(Zaap::mapId))
                .map(zaap -> new Destination(zaap.mapId(), FREE))
                .toList();
        return new Opened(savePoints.of(characterId).mapId(), destinations);
    }

    @Override
    public Optional<Integer> save(CharacterId characterId) {
        Optional<Zaap> here = presence.find(characterId).flatMap(player -> zaaps.findOnMap(player.mapId()));
        here.ifPresent(zaap -> savePoints.save(characterId, zaap.arrival()));
        return here.map(Zaap::mapId);
    }

    @Override
    public Optional<TeleportResult.Teleported> travel(CharacterId characterId, int destinationMapId) {
        Optional<Integer> mapId = presence.find(characterId).map(OnlinePlayer::mapId);
        if (mapId.isEmpty() || zaaps.findOnMap(mapId.get()).isEmpty()) {
            return Optional.empty();
        }
        Optional<String> superArea = superAreaOf(mapId.get());
        return zaaps.findOnMap(destinationMapId)
                .filter(zaap -> superAreaOf(zaap.mapId()).equals(superArea))
                .map(zaap -> teleport.teleport(characterId, zaap.mapId(), OptionalInt.of(zaap.arrival().cellId())))
                .filter(TeleportResult.Teleported.class::isInstance)
                .map(TeleportResult.Teleported.class::cast);
    }

    /** Super-zone d'une carte ; vide si la carte n'existe pas. */
    private Optional<String> superAreaOf(int mapId) {
        return maps.findPlace(mapId).map(MapPlace::superArea);
    }
}
