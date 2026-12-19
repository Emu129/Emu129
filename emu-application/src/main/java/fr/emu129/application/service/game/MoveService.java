package fr.emu129.application.service.game;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.game.MoveUseCase;
import fr.emu129.application.port.in.game.MovementResult;
import fr.emu129.application.port.out.CharacterJobRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;
import fr.emu129.domain.world.PlayerArrivedOnCell;
import fr.emu129.domain.world.Teleporter;

public final class MoveService implements MoveUseCase {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final TeleporterRepository teleporters;
    private final CharacterRepository characters;
    private final DomainEventPublisher events;
    private final InventoryRepository inventories;
    private final MapTransfer transfer;
    private final Lives lives;
    private final CharacterJobRepository jobs;

    public MoveService(PresenceRegistry presence, MapRepository maps, TeleporterRepository teleporters,
                       CharacterRepository characters, DomainEventPublisher events, Lives lives,
                       InventoryRepository inventories) {
        this(presence, maps, teleporters, characters, events, lives, inventories, CharacterJobRepository.NONE);
    }

    /** @param jobs métiers des personnages : leurs niveaux donnent des pods */
    public MoveService(PresenceRegistry presence, MapRepository maps, TeleporterRepository teleporters,
                       CharacterRepository characters, DomainEventPublisher events, Lives lives,
                       InventoryRepository inventories, CharacterJobRepository jobs) {
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleporters = Objects.requireNonNull(teleporters, "teleporters");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.events = Objects.requireNonNull(events, "events");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.transfer = new MapTransfer(presence, characters, events);
        this.lives = Objects.requireNonNull(lives, "lives");
    }

    @Override
    public MovementResult startMovement(CharacterId characterId, List<PathStep> requestedPath) {
        Optional<OnlinePlayer> found = presence.find(characterId);
        if (found.isEmpty()) {
            return new MovementResult.Refused("not in game");
        }
        OnlinePlayer player = found.get();
        Inventory inventory = inventories.load(characterId);
        int maxPods = Characteristics.of(player.character(),
                inventory.equipmentStats().plus(Inventories.jobPods(jobs, characterId))).maxPods();
        if (inventory.usedPods() > maxPods) {
            return new MovementResult.Overloaded(inventory.usedPods(), maxPods);
        }
        Optional<MapLayout> layout = maps.findById(player.mapId()).map(MapLayout::of);
        Optional<MovementPath> path = layout.flatMap(
                cells -> MovementPath.validate(cells, player.cellId(), requestedPath));
        if (path.isEmpty()) {
            return new MovementResult.Refused("invalid path");
        }
        path = path.flatMap(valid -> valid.stoppedBeforeObject(layout.orElseThrow()));
        if (path.isEmpty()) {
            return new MovementResult.Refused("already next to the object");
        }
        lives.stand(characterId);
        presence.place(presence.find(characterId).orElse(player).moving(path.get()));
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
            transfer.transfer(arrived, destinationMap.get(), teleporter.get().destination());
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
}
