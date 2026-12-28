package fr.emu129.application.service.game;

import java.util.Objects;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.PlayerEnteredMap;
import fr.emu129.domain.world.PlayerLeftMap;

/** Fait passer un joueur d'une carte à l'autre : les deux cartes sont prévenues, la position sauvegardée. */
final class MapTransfer {

    private final PresenceRegistry presence;
    private final CharacterRepository characters;
    private final DomainEventPublisher events;

    MapTransfer(PresenceRegistry presence, CharacterRepository characters, DomainEventPublisher events) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.events = Objects.requireNonNull(events, "events");
    }

    OnlinePlayer transfer(OnlinePlayer player, GameMap destination, MapPosition position) {
        presence.remove(player.character().id());
        GameNotification disappeared = new MapNotification.PlayerDisappeared(player.character().id());
        presence.playersOn(player.mapId()).forEach(other -> other.connection().notify(disappeared));
        events.publish(new PlayerLeftMap(player.character(), player.mapId()));

        OnlinePlayer moved = player.standingAt(position, player.orientation());
        characters.updatePosition(moved.character().id(), position);
        GameNotification appeared = new MapNotification.PlayerAppeared(moved.toActor());
        presence.playersOn(position.mapId()).forEach(other -> other.connection().notify(appeared));
        presence.place(moved);
        events.publish(new PlayerEnteredMap(moved.character(), destination));
        return moved;
    }
}
