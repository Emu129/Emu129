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
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.Zaap;

public final class UseZaapService implements UseZaapUseCase {

    private static final int FREE = 0;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final ZaapRepository zaaps;
    private final TeleportUseCase teleport;

    public UseZaapService(PresenceRegistry presence, MapRepository maps, ZaapRepository zaaps,
                          TeleportUseCase teleport) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.zaaps = Objects.requireNonNull(zaaps, "zaaps");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
    }

    @Override
    public ZaapMenu open(CharacterId characterId) {
        Optional<Integer> mapId = presence.find(characterId).map(OnlinePlayer::mapId);
        if (mapId.isEmpty() || zaaps.findOnMap(mapId.get()).isEmpty()) {
            return new NoZaapHere();
        }
        List<Destination> destinations = zaaps.findAll().stream()
                .filter(zaap -> maps.findById(zaap.mapId()).isPresent())
                .sorted(Comparator.comparingInt(Zaap::mapId))
                .map(zaap -> new Destination(zaap.mapId(), FREE))
                .toList();
        return new Opened(mapId.get(), destinations);
    }

    @Override
    public Optional<TeleportResult.Teleported> travel(CharacterId characterId, int destinationMapId) {
        Optional<Integer> mapId = presence.find(characterId).map(OnlinePlayer::mapId);
        if (mapId.isEmpty() || zaaps.findOnMap(mapId.get()).isEmpty()) {
            return Optional.empty();
        }
        return zaaps.findOnMap(destinationMapId)
                .map(zaap -> teleport.teleport(characterId, zaap.mapId(), OptionalInt.of(zaap.arrival().cellId())))
                .filter(TeleportResult.Teleported.class::isInstance)
                .map(TeleportResult.Teleported.class::cast);
    }
}
