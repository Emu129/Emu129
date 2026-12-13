package fr.emu129.application.service.game;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.game.EnterGameResult;
import fr.emu129.application.port.in.game.EnterGameUseCase;
import fr.emu129.application.port.in.game.GameEntry;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PlayerConnection;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PlayerEnteredMap;

public final class EnterGameService implements EnterGameUseCase {

    private final MapRepository maps;
    private final ExperienceRepository experience;
    private final PresenceRegistry presence;
    private final DomainEventPublisher events;

    public EnterGameService(MapRepository maps, ExperienceRepository experience, PresenceRegistry presence,
                            DomainEventPublisher events) {
        this.maps = Objects.requireNonNull(maps, "maps");
        this.experience = Objects.requireNonNull(experience, "experience");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.events = Objects.requireNonNull(events, "events");
    }

    @Override
    public EnterGameResult enterGame(PlayerCharacter character, PlayerConnection connection) {
        int mapId = character.position().mapId();
        Optional<GameMap> map = maps.findById(mapId);
        if (map.isEmpty()) {
            return new EnterGameResult.MapNotFound(mapId);
        }
        OnlinePlayer player = new OnlinePlayer(character, Orientation.DEFAULT, connection);
        GameNotification appeared = new GameNotification.PlayerAppeared(player.toActor());
        presence.playersOn(mapId).stream()
                .filter(other -> !other.character().id().equals(character.id()))
                .forEach(other -> other.connection().notify(appeared));
        presence.place(player);
        events.publish(new PlayerEnteredMap(character, map.get()));

        ExperienceTable table = experience.load();
        return new EnterGameResult.Entered(new GameEntry(character, map.get(), Characteristics.of(character),
                table.floorOf(character.level()), table.ceilingOf(character.level())));
    }
}
