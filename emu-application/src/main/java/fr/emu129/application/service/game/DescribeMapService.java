package fr.emu129.application.service.game;

import java.util.Objects;

import fr.emu129.application.port.in.game.DescribeMapUseCase;
import fr.emu129.application.port.in.game.MapContents;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.MapPopulation;

public final class DescribeMapService implements DescribeMapUseCase {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final MapPopulations populations;

    public DescribeMapService(PresenceRegistry presence, MapRepository maps, MapPopulations populations) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
    }

    @Override
    public MapContents describeMapOf(CharacterId characterId) {
        return presence.find(characterId)
                .map(player -> new MapContents(
                        presence.playersOn(player.mapId()).stream().map(OnlinePlayer::toActor).toList(),
                        maps.findById(player.mapId()).map(populations::of).orElse(MapPopulation.EMPTY)))
                .orElse(MapContents.NOTHING);
    }
}
