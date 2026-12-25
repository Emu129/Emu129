package fr.emu129.application.service.world;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.in.world.UseZaapiUseCase;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.ZaapiRepository;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.world.Zaapi;

public final class UseZaapiService implements UseZaapiUseCase {

    /** Prix d'un trajet pour un personnage neutre. Les citoyens de la cité paieront moitié prix avec l'alignement. */
    static final int COST = 20;

    private final PresenceRegistry presence;
    private final ZaapiRepository zaapis;
    private final TeleportUseCase teleport;
    private final Inventories inventories;

    public UseZaapiService(PresenceRegistry presence, ZaapiRepository zaapis, TeleportUseCase teleport,
                           Inventories inventories) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.zaapis = Objects.requireNonNull(zaapis, "zaapis");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    @Override
    public Optional<ZaapiMenu> open(CharacterId characterId) {
        return zaapiOfPlayer(characterId).map(here -> new ZaapiMenu(here.mapId(),
                zaapis.findInCityOf(here.mapId()).stream().map(Zaapi::mapId).toList(), COST));
    }

    @Override
    public Optional<TeleportResult.Teleported> travel(CharacterId characterId, int destinationMapId) {
        Optional<Kamas> kamas = inventories.kamasOf(characterId).filter(owned -> owned.amount() >= COST);
        Optional<Zaapi> here = zaapiOfPlayer(characterId).filter(zaapi -> zaapi.mapId() != destinationMapId);
        if (kamas.isEmpty() || here.isEmpty()) {
            return Optional.empty();
        }
        List<Zaapi> city = zaapis.findInCityOf(here.get().mapId());
        Optional<TeleportResult.Teleported> arrived = city.stream()
                .filter(zaapi -> zaapi.mapId() == destinationMapId)
                .findFirst()
                .map(zaapi -> teleport.teleport(characterId, zaapi.mapId(),
                        OptionalInt.of(zaapi.arrival().cellId())))
                .filter(TeleportResult.Teleported.class::isInstance)
                .map(TeleportResult.Teleported.class::cast);
        arrived.ifPresent(paid -> inventories.setKamas(characterId, kamas.get().minus(COST)));
        return arrived;
    }

    private Optional<Zaapi> zaapiOfPlayer(CharacterId characterId) {
        return presence.find(characterId).map(OnlinePlayer::mapId).flatMap(zaapis::findOnMap);
    }
}
