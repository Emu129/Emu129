package fr.emu129.application.service.guild;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;

/** Les voyages vers les enclos et les maisons d'une guilde : chacun boit une potion. */
public final class GuildTravel {

    /** Potion de Foyer de Guilde. */
    public static final int HOUSE_POTION = 8883;
    /** Potion d'enclos de Guilde. */
    public static final int PARK_POTION = 9035;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final Inventories inventories;
    private final TeleportUseCase teleport;

    public GuildTravel(PresenceRegistry presence, MapRepository maps, Inventories inventories,
                       TeleportUseCase teleport) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
    }

    /**
     * Boit la potion et arrive. Rien ne se passe pour un joueur en combat ou déjà sur place ; là où la carte interdit de
     * se téléporter, il en est prévenu et garde sa potion.
     *
     * @return faux s'il n'a pas de potion
     */
    public boolean travel(CharacterId characterId, int potion, MapPosition destination) {
        Optional<OnlinePlayer> player = presence.find(characterId)
                .filter(found -> !found.fighting() && found.mapId() != destination.mapId());
        if (player.isEmpty()) {
            return true;
        }
        if (inventories.of(characterId).items().stream()
                .noneMatch(item -> !item.isEquipped() && item.template().id() == potion)) {
            return false;
        }
        if (!maps.findCapabilities(player.get().mapId()).allowsTeleport()) {
            player.get().connection().notify(new GameNotification.ForbiddenOnMap());
            return true;
        }
        if (teleport.teleport(characterId, destination.mapId(), OptionalInt.of(destination.cellId()))
                instanceof TeleportResult.Teleported teleported) {
            inventories.take(characterId, potion, 1);
            presence.find(characterId).ifPresent(moved -> moved.connection()
                    .notify(new GameNotification.TeleportedAway(characterId, teleported.map())));
        }
        return true;
    }
}
