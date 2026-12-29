package fr.emu129.application.service.game;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;

import fr.emu129.application.port.in.game.MoveUseCase;
import fr.emu129.application.port.in.game.MovementResult;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.scene.PlayerArrivedOnCell;
import fr.emu129.domain.scene.StepWatcher;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;

public final class MoveService implements MoveUseCase {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final TeleporterRepository teleporters;
    private final CharacterRepository characters;
    private final DomainEventPublisher events;
    private final Inventories inventories;
    private final MapTransfer transfer;
    private final Lives lives;
    private Passages passages = (characterId, from, to) -> true;
    private volatile MovementLimit limit = (player, layout, path) -> path;
    private Consumer<CharacterId> mapChangeListener = characterId -> { };
    private Consumer<CharacterId> stepListener = characterId -> { };
    private Consumer<MapPosition> arrivalListener = position -> { };
    private Consumer<MapPosition> departureListener = exit -> { };
    private IntFunction<Optional<StepWatcher>> watchers = mapId -> Optional.empty();
    private Function<GameMap, MapLayout> layouts = MapLayout::of;

    public MoveService(PresenceRegistry presence, MapRepository maps, TeleporterRepository teleporters,
                       CharacterRepository characters, DomainEventPublisher events, Lives lives,
                       Inventories inventories) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleporters = Objects.requireNonNull(teleporters, "teleporters");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.events = Objects.requireNonNull(events, "events");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.transfer = new MapTransfer(presence, characters, events);
        this.lives = Objects.requireNonNull(lives, "lives");
    }

    /** Des passages qui ne sont pas ouverts à tous. */
    @FunctionalInterface
    public interface Passages {

        /** Faux si ce passage lui est fermé ; le joueur sait alors pourquoi. */
        boolean mayPass(CharacterId characterId, MapPosition from, MapPosition to);
    }

    /** Ajoute un gardien : un passage n'est ouvert que si tous laissent passer. */
    public void guardPassagesWith(Passages guard) {
        Passages others = passages;
        this.passages = (characterId, from, to) -> others.mayPass(characterId, from, to)
                && guard.mayPass(characterId, from, to);
    }

    /** Ce qui arrête un joueur en chemin, comme des monstres agressifs. */
    @FunctionalInterface
    public interface MovementLimit {

        /** @return le trajet, ou son début */
        MovementPath limit(OnlinePlayer player, MapLayout layout, MovementPath path);
    }

    public void limitWith(MovementLimit newLimit) {
        limit = Objects.requireNonNull(newLimit, "newLimit");
    }

    /** Prévient listener quand un personnage change de carte en marchant. */
    public void onMapChanged(Consumer<CharacterId> listener) {
        mapChangeListener = mapChangeListener.andThen(listener);
    }

    /** Prévient listener quand un personnage se met en marche. */
    public void onStep(Consumer<CharacterId> listener) {
        stepListener = stepListener.andThen(listener);
    }

    /** Prévient listener quand un personnage s'arrête sur une cellule. */
    public void onArrival(Consumer<MapPosition> listener) {
        arrivalListener = arrivalListener.andThen(listener);
    }

    /** Prévient listener quand un personnage quitte sa carte par cette sortie, avant qu'il n'arrive sur la suivante. */
    public void onDeparture(Consumer<MapPosition> listener) {
        departureListener = departureListener.andThen(listener);
    }

    /** @param byMap qui suit les pas des joueurs sur une carte */
    public void watchStepsWith(IntFunction<Optional<StepWatcher>> byMap) {
        watchers = Objects.requireNonNull(byMap, "byMap");
    }

    /** @param current les cellules d'une carte telles qu'elles sont en ce moment, portes ouvertes ou fermées */
    public void readLayoutsWith(Function<GameMap, MapLayout> current) {
        layouts = Objects.requireNonNull(current, "current");
    }

    @Override
    public MovementResult startMovement(CharacterId characterId, List<PathStep> requestedPath) {
        Optional<OnlinePlayer> found = presence.find(characterId);
        if (found.isEmpty()) {
            return new MovementResult.Refused("not in game");
        }
        OnlinePlayer player = found.get();
        Inventory inventory = inventories.of(characterId);
        int maxPods = Characteristics.of(player.character(), inventories.bonusOf(characterId, inventory)).maxPods();
        if (inventory.usedPods() > maxPods) {
            return new MovementResult.Overloaded(inventory.usedPods(), maxPods);
        }
        Optional<MapLayout> layout = maps.findById(player.mapId()).map(layouts);
        Optional<MovementPath> path = layout.flatMap(
                cells -> MovementPath.validate(cells, player.cellId(), requestedPath));
        if (path.isEmpty()) {
            return new MovementResult.Refused("invalid path");
        }
        path = path.flatMap(valid -> valid.stoppedBeforeObject(layout.orElseThrow()));
        if (path.isEmpty()) {
            return new MovementResult.Refused("already next to the object");
        }
        path = Optional.of(limit.limit(player, layout.orElseThrow(), path.get()));
        lives.stand(characterId);
        stepListener.accept(characterId);
        presence.place(presence.find(characterId).orElse(player).moving(path.get()));
        GameNotification moving = new MapNotification.PlayerMoving(characterId, path.get());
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
        settle(player, path.destination(), path.finalOrientation());

        Optional<MapPosition> sent = watchers.apply(player.mapId())
                .flatMap(watcher -> watcher.walked(characterId, cellsOf(player.mapId(), path)));
        // Relu après le module, qui a pu lui prendre de la vie.
        OnlinePlayer arrived = presence.find(characterId).orElseThrow();
        Optional<GameMap> sentTo = sent.flatMap(position -> maps.findById(position.mapId()));
        if (sentTo.isPresent()) {
            transfer.transfer(arrived, sentTo.get(), sent.get());
            mapChangeListener.accept(characterId);
            return new MovementResult.ChangedMap(sentTo.get(), sent.get().cellId());
        }
        Optional<Teleporter> teleporter = teleporters.findAt(arrived.character().position());
        Optional<GameMap> destinationMap = teleporter.flatMap(target -> maps.findById(target.destination().mapId()));
        if (teleporter.isPresent() && destinationMap.isPresent()
                && passages.mayPass(characterId, teleporter.get().location(), teleporter.get().destination())
                && payTolls(arrived, teleporter.get())) {
            departureListener.accept(arrived.character().position());
            transfer.transfer(arrived, destinationMap.get(), teleporter.get().destination());
            mapChangeListener.accept(characterId);
            return new MovementResult.ChangedMap(destinationMap.get(), teleporter.get().destination().cellId());
        }
        return new MovementResult.Arrived(path.destination());
    }

    private List<Integer> cellsOf(int mapId, MovementPath path) {
        return maps.findById(mapId).map(map -> path.cells(layouts.apply(map))).orElse(List.of());
    }

    /** Prend les objets que le passage demande ; faux, avec un message au joueur, s'il ne les a pas tous sur lui. */
    private boolean payTolls(OnlinePlayer player, Teleporter teleporter) {
        if (teleporter.tolls().isEmpty()) {
            return true;
        }
        CharacterId characterId = player.character().id();
        if (!teleporter.opensTo(inventories.of(characterId))) {
            player.connection().notify(new ChatNotification.Information(
                    "Pour passer par ici, il vous faut : " + teleporter.describeTolls() + "."));
            return false;
        }
        teleporter.tolls().stream().filter(Teleporter.Toll::consumed)
                .forEach(toll -> inventories.take(characterId, toll.itemTemplateId(), toll.quantity()));
        return true;
    }

    @Override
    public MovementResult interruptMovement(CharacterId characterId, int reachedCellId) {
        Optional<OnlinePlayer> found = presence.find(characterId);
        if (found.isEmpty() || found.get().movement().isEmpty()) {
            return new MovementResult.NothingInProgress();
        }
        OnlinePlayer player = found.get();
        MovementPath path = player.movement().orElseThrow();
        Optional<MapLayout> layout = maps.findById(player.mapId()).map(layouts);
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
        arrivalListener.accept(settled.character().position());
        return settled;
    }
}
