package fr.emu129.application.service.world;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.ObjectFrame;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Passage;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.GateRepository;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.Gate;
import fr.emu129.domain.world.InteractiveObjectFrame;
import fr.emu129.domain.world.MapCell;
import fr.emu129.domain.world.MapLayout;

/**
 * Les portes que des joueurs ouvrent ensemble, comme en 1.29 : chacun sur sa dalle, ou l'objet attendu posé dessus, puis
 * le levier s'il y en a un. Elles se referment d'elles-mêmes.
 */
public final class Gates {

    /** Dessin des leviers qui s'abaissent ; les autres basculent. */
    static final int LOWERED_LEVER_GRAPHIC = 7045;
    /** Un levier qui n'ouvre rien revient en place presque aussitôt. */
    static final Duration LEVER_RETURN_TIME = Duration.ofSeconds(2);

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final FightScheduler scheduler;
    private final List<Gate> gates;
    private final Map<Integer, List<Gate>> gatesByMap = new HashMap<>();
    /** Portes ouvertes ; la valeur distingue une ouverture de la suivante. */
    private final Map<Gate, Object> open = new HashMap<>();
    private final Set<MapPosition> pulled = new HashSet<>();
    private volatile Function<MapPosition, OptionalInt> itemsOnGround = position -> OptionalInt.empty();
    private volatile IntFunction<Set<Integer>> monsterCells = mapId -> Set.of();

    public Gates(GateRepository repository, PresenceRegistry presence, MapRepository maps,
                 FightScheduler scheduler) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.gates = List.copyOf(repository.findAll());
        gates.forEach(gate -> Stream.concat(gate.doors().stream(), gate.passages().stream())
                .map(MapPosition::mapId).distinct()
                .forEach(mapId -> gatesByMap.computeIfAbsent(mapId, id -> new ArrayList<>()).add(gate)));
    }

    /**
     * @param items    objet posé au sol à un endroit
     * @param monsters cellules où se tiennent les groupes de monstres d'une carte
     */
    public void watch(Function<MapPosition, OptionalInt> items, IntFunction<Set<Integer>> monsters) {
        this.itemsOnGround = Objects.requireNonNull(items, "items");
        this.monsterCells = Objects.requireNonNull(monsters, "monsters");
    }

    /** Les cellules de la carte, telles que ses portes les laissent traverser en ce moment. */
    public MapLayout layoutOf(GameMap map) {
        return MapLayout.of(map).withPassages(passagesOf(map.id()));
    }

    private synchronized Map<Integer, Boolean> passagesOf(int mapId) {
        Map<Integer, Boolean> passages = new TreeMap<>();
        for (Gate gate : gatesByMap.getOrDefault(mapId, List.of())) {
            cellsOn(mapId, gate.passages()).forEach(cell -> passages.merge(cell, open.containsKey(gate),
                    Boolean::logicalOr));
        }
        return passages;
    }

    /** Les passages dont l'état diffère de ce que le client lit dans les données de la carte. */
    List<Passage> passagesOn(int mapId) {
        MapLayout drawn = maps.findById(mapId).map(MapLayout::of).orElse(null);
        return drawn == null ? List.of() : passagesOf(mapId).entrySet().stream()
                .filter(passage -> drawn.isWalkable(passage.getKey()) != passage.getValue())
                .map(passage -> new Passage(passage.getKey(), passage.getValue()))
                .toList();
    }

    /** Les portes ouvertes et les leviers actionnés de la carte. */
    synchronized List<ObjectFrame> framesOn(int mapId) {
        Stream<ObjectFrame> doors = gatesByMap.getOrDefault(mapId, List.of()).stream().filter(open::containsKey)
                .flatMap(gate -> cellsOn(mapId, gate.doors()).stream()).distinct()
                .map(cell -> new ObjectFrame(cell, InteractiveObjectFrame.OPEN));
        Stream<ObjectFrame> levers = cellsOn(mapId, pulled).stream()
                .map(cell -> new ObjectFrame(cell, pulledFrame(new MapPosition(mapId, cell))));
        return Stream.concat(doors, levers).sorted(Comparator.comparingInt(ObjectFrame::cellId)).toList();
    }

    boolean hasLeverAt(MapPosition position) {
        return gates.stream().anyMatch(gate -> gate.levers().contains(position));
    }

    /**
     * Actionne un levier : sa porte s'ouvre si tout est réuni, sinon il revient seulement en place.
     *
     * @return faux s'il est déjà actionné
     */
    synchronized boolean pull(MapPosition lever) {
        if (!pulled.add(lever)) {
            return false;
        }
        Duration time = LEVER_RETURN_TIME;
        for (Gate gate : gates) {
            if (gate.levers().contains(lever) && !open.containsKey(gate) && isReady(gate)) {
                openUp(gate);
                time = gate.opening();
            }
        }
        tell(lever.mapId(), new MapNotification.InteractiveObjectChanged(lever.cellId(), pulledFrame(lever), false));
        scheduler.schedule(time, () -> release(lever));
        return true;
    }

    private synchronized void release(MapPosition lever) {
        pulled.remove(lever);
        tell(lever.mapId(), new MapNotification.InteractiveObjectChanged(lever.cellId(), InteractiveObjectFrame.FULL,
                true));
    }

    /** Un joueur vient de s'arrêter là : les portes sans levier s'ouvrent dès que leurs dalles sont occupées. */
    public synchronized void steppedOn(MapPosition position) {
        for (Gate gate : gates) {
            if (gate.opensBySteppingOn(position.mapId()) && !open.containsKey(gate) && isReady(gate)) {
                openUp(gate);
            }
        }
    }

    private boolean isReady(Gate gate) {
        return gate.conditions().stream().allMatch(condition -> condition.cells().stream()
                .anyMatch(isOccupied(condition)));
    }

    private Predicate<MapPosition> isOccupied(Gate.Condition condition) {
        return switch (condition.occupant()) {
            case PLAYER -> cell -> presence.playersOn(cell.mapId()).stream()
                    .anyMatch(player -> player.cellId() == cell.cellId() && player.movement().isEmpty()
                            && !player.fighting());
            case ITEM -> cell -> itemsOnGround.apply(cell).equals(condition.itemTemplateId());
            case MONSTERS -> cell -> monsterCells.apply(cell.mapId()).contains(cell.cellId());
        };
    }

    private void openUp(Gate gate) {
        List.copyOf(open.keySet()).stream().filter(gate::excludes).forEach(this::shut);
        Object opening = new Object();
        open.put(gate, opening);
        show(gate, true);
        scheduler.schedule(gate.opening(), () -> {
            synchronized (this) {
                if (open.get(gate) == opening) {
                    shut(gate);
                }
            }
        });
    }

    private void shut(Gate gate) {
        open.remove(gate);
        show(gate, false);
    }

    private void show(Gate gate, boolean opened) {
        byMap(gate.passages()).forEach((mapId, cells) ->
                tell(mapId, new MapNotification.PassagesChanged(cells, opened)));
        InteractiveObjectFrame frame = opened ? InteractiveObjectFrame.OPENING : InteractiveObjectFrame.CLOSING;
        byMap(gate.doors()).forEach((mapId, cells) -> cells.forEach(cell ->
                tell(mapId, new MapNotification.InteractiveObjectChanged(cell, frame, false))));
    }

    private InteractiveObjectFrame pulledFrame(MapPosition lever) {
        return graphicAt(lever) == LOWERED_LEVER_GRAPHIC ? InteractiveObjectFrame.PULLED_DOWN
                : InteractiveObjectFrame.PULLED;
    }

    private int graphicAt(MapPosition position) {
        return maps.findById(position.mapId()).flatMap(map -> MapLayout.of(map).cell(position.cellId()))
                .map(MapCell::interactiveObject).orElse(MapCell.NO_OBJECT);
    }

    private static List<Integer> cellsOn(int mapId, Set<MapPosition> positions) {
        return positions.stream().filter(position -> position.mapId() == mapId).map(MapPosition::cellId).sorted()
                .toList();
    }

    private static Map<Integer, List<Integer>> byMap(Set<MapPosition> positions) {
        return positions.stream().sorted(Comparator.comparingInt(MapPosition::cellId))
                .collect(Collectors.groupingBy(MapPosition::mapId, TreeMap::new,
                        Collectors.mapping(MapPosition::cellId, Collectors.toList())));
    }

    private void tell(int mapId, GameNotification notification) {
        presence.playersOn(mapId).forEach(player -> player.connection().notify(notification));
    }
}
