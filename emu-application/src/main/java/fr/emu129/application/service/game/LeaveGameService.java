package fr.emu129.application.service.game;

import java.util.Objects;

import fr.emu129.application.port.in.game.LeaveGameUseCase;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Lives;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.PlayerLeftMap;

public final class LeaveGameService implements LeaveGameUseCase {

    private final PresenceRegistry presence;
    private final DomainEventPublisher events;
    private final Lives lives;

    public LeaveGameService(PresenceRegistry presence, DomainEventPublisher events, Lives lives) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.events = Objects.requireNonNull(events, "events");
        this.lives = Objects.requireNonNull(lives, "lives");
    }

    @Override
    public void leaveGame(CharacterId characterId) {
        lives.forget(characterId);
        presence.remove(characterId).ifPresent(player -> {
            GameNotification disappeared = new MapNotification.PlayerDisappeared(characterId);
            presence.playersOn(player.mapId()).forEach(other -> other.connection().notify(disappeared));
            events.publish(new PlayerLeftMap(player.character(), player.mapId()));
        });
    }
}
