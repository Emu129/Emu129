package fr.emu129.application.service.game;

import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.in.game.DescribeMapUseCase;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.MapActor;

public final class DescribeMapService implements DescribeMapUseCase {

    private final PresenceRegistry presence;

    public DescribeMapService(PresenceRegistry presence) {
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    @Override
    public List<MapActor> describeMapOf(CharacterId characterId) {
        return presence.find(characterId)
                .map(player -> presence.playersOn(player.mapId()).stream().map(OnlinePlayer::toActor).toList())
                .orElse(List.of());
    }
}
