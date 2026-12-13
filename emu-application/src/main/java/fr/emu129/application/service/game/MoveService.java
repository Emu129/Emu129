package fr.emu129.application.service.game;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.game.MoveUseCase;
import fr.emu129.application.port.in.game.MovementResult;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;
import fr.emu129.domain.world.PlayerArrivedOnCell;
import fr.emu129.domain.world.PlayerEnteredMap;
import fr.emu129.domain.world.PlayerLeftMap;
import fr.emu129.domain.world.Teleporter;

public final class MoveService implements MoveUseCase {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final TeleporterRepository teleporters;
    private final CharacterRepository characters;
    private final DomainEventPublisher events;

    public MoveService(PresenceRegistry presence, MapRepository maps, TeleporterRepository teleporters,
                       CharacterRepository characters, DomainEventPublisher events) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleporters = Objects.requireNonNull(teleporters, "teleporters");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.events = Objects.requireNonNull(events, "events");
    }

    @Override
    public MovementResult startMovement(CharacterId characterId, List<PathStep> requestedPath) {
        Optional<OnlinePlayer> found = presence.find(characterId);
        if (found.isEmpty()) {
            return new MovementResult.Refused("not in game");
        }
        OnlinePlayer player = found.get();
        Optional<MapLayout> layout = maps.findById(player.mapId()).map(MapLayout::of);
        Optional<MovementPath> path = layout.flatMap(
                cells -> MovementPath.validate(cells, player.cellId(), requestedPath));
        if (path.isEmpty()) {
            return new MovementResult.Refused("invalid path");
        }
        presence.place(player.moving(path.get()));
        GameNotification moving = new GameNotification.PlayerMoving(characterId, path.get());
        presence.playersOn(player.mapId()).forEach(other -> other.connection().notify(moving));
        return new MovementResult.Started(path.get());
    }

    @Override
    public MovementResult finishMovement(CharacterId characterId) {
        Optional<OnlinePlayer> found = presence.find(characterId);
        if (found.isEmpty() || found.get().movement().isEmpty()) {
            return new MovementResult.NothingInProgress();
        }
        OnlinePlayer player = found.get();
        MovementPath path = player.movement().orElseThrow();
        OnlinePlayer arrived = settle(player, path.destination(), path.finalOrientation());

        Optional<Teleporter> teleporter = teleporters.findAt(arrived.character().position());
        Optional<GameMap> destinationMap = teleporter.flatMap(target -> maps.findById(target.destination().mapId()));
        if (teleporter.isPresent() && destinationMap.isPresent()) {
            changeMap(arrived, destinationMap.get(), teleporter.get().destination());
            return new MovementResult.ChangedMap(destinationMap.get(), teleporter.get().destination().cellId());
        }
        return new MovementResult.Arrived(path.destination());
    }

    @Override
    public MovementResult interruptMovement(CharacterId characterId, int reachedCellId) {
        Optional<OnlinePlayer> found = presence.find(characterId);
        if (found.isEmpty() || found.get().movement().isEmpty()) {
            return new MovementResult.NothingInProgress();
        }
        OnlinePlayer player = found.get();
        MovementPath path = player.movement().orElseThrow();
        Optional<MapLayout> layout = maps.findById(player.mapId()).map(MapLayout::of);
        int cell = layout.isPresent() && path.passesThrough(reachedCellId, layout.get())
                ? reachedCellId
                : player.cellId();
        settle(player, cell, path.finalOrientation());
        return new MovementResult.Arrived(cell);
    }

    /** Pose le personnage sur sa cellule, sauvegarde sa position et prévient les plugins. */
    private OnlinePlayer settle(OnlinePlayer player, int cellId, Orientation orientation) {
        OnlinePlayer settled = player.standingAt(new MapPosition(player.mapId(), cellId), orientation);
        presence.place(settled);
        characters.updatePosition(settled.character().id(), settled.character().position());
        events.publish(new PlayerArrivedOnCell(settled.character()));
        return settled;
    }

    private void changeMap(OnlinePlayer player, GameMap destination, MapPosition position) {
        presence.remove(player.character().id());
        GameNotification disappeared = new GameNotification.PlayerDisappeared(player.character().id());
        presence.playersOn(player.mapId()).forEach(other -> other.connection().notify(disappeared));
        events.publish(new PlayerLeftMap(player.character(), player.mapId()));

        OnlinePlayer moved = player.standingAt(position, player.orientation());
        characters.updatePosition(moved.character().id(), position);
        GameNotification appeared = new GameNotification.PlayerAppeared(moved.toActor());
        presence.playersOn(position.mapId()).forEach(other -> other.connection().notify(appeared));
        presence.place(moved);
        events.publish(new PlayerEnteredMap(moved.character(), destination));
    }
}
