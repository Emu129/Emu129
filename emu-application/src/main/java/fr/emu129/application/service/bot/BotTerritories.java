package fr.emu129.application.service.bot;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Stream;

import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Zaap;

/**
 * Où les bots se promènent : les cartes en plein air autour des zaaps et des entrées de chaque zone. On passe de l'une
 * à l'autre par leurs bords ; les portes, les souterrains et les passages payants restent aux joueurs.
 */
final class BotTerritories {

    /** Au-delà, ils seraient si dispersés que personne ne les verrait. */
    static final int MAX_MAPS = 250;

    private final MapRepository maps;
    private final TeleporterRepository teleporters;
    private final ZaapRepository zaaps;
    private final Map<BotZone, Territory> known = new EnumMap<>(BotZone.class);

    BotTerritories(MapRepository maps, TeleporterRepository teleporters, ZaapRepository zaaps) {
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleporters = Objects.requireNonNull(teleporters, "teleporters");
        this.zaaps = Objects.requireNonNull(zaaps, "zaaps");
    }

    /** Vide si la zone n'a ni zaap ni entrée. Parcourue une fois, puis gardée. */
    synchronized Territory of(BotZone zone) {
        return known.computeIfAbsent(zone, this::explore);
    }

    private Territory explore(BotZone zone) {
        List<MapPosition> landings = Stream.concat(zaaps.findAll().stream().map(Zaap::arrival),
                        zone.gates().stream().flatMap(gate -> entrancesOf(gate).stream().limit(1)))
                .filter(arrival -> isIn(zone, arrival.mapId()) && maps.findById(arrival.mapId()).isPresent())
                .toList();
        Deque<Integer> toVisit = new ArrayDeque<>();
        Map<Integer, List<Exit>> exits = new LinkedHashMap<>();
        for (MapPosition landing : landings) {
            exits.put(landing.mapId(), List.of());
            toVisit.add(landing.mapId());
        }
        while (!toVisit.isEmpty()) {
            int mapId = toVisit.poll();
            List<Exit> found = new ArrayList<>();
            for (Exit exit : bordersOf(mapId)) {
                int neighbour = exit.arrival().mapId();
                if (!exits.containsKey(neighbour) && exits.size() < MAX_MAPS && isIn(zone, neighbour)) {
                    exits.put(neighbour, List.of());
                    toVisit.add(neighbour);
                }
                if (exits.containsKey(neighbour)) {
                    found.add(exit);
                }
            }
            exits.put(mapId, List.copyOf(found));
        }
        return new Territory(landings, exits);
    }

    private boolean isIn(BotZone zone, int mapId) {
        return maps.findAreaId(mapId).equals(OptionalInt.of(zone.areaId()));
    }

    private List<Exit> bordersOf(int mapId) {
        Optional<GameMap> map = maps.findById(mapId);
        if (map.isEmpty()) {
            return List.of();
        }
        return teleporters.findOnMap(mapId).stream()
                .filter(teleporter -> teleporter.tolls().isEmpty() && maps.findById(teleporter.destination().mapId())
                        .filter(other -> areSideBySide(map.get().coordinates(), other.coordinates())).isPresent())
                .map(BotTerritories::exitOf).toList();
    }

    /** Une carte qui touche les autres : ni une maison, ni une salle de donjon. */
    boolean isOpenAir(int mapId) {
        return !bordersOf(mapId).isEmpty();
    }

    /** Où l'on arrive en venant à pied des cartes voisines. */
    List<MapPosition> entrancesOf(int mapId) {
        return bordersOf(mapId).stream().map(exit -> exit.arrival().mapId()).distinct()
                .flatMap(neighbour -> doorsBetween(neighbour, mapId).stream()).map(Exit::arrival).toList();
    }

    List<Exit> doorsBetween(int from, int to) {
        return bordersOf(from).stream().filter(exit -> exit.arrival().mapId() == to).toList();
    }

    private static Exit exitOf(Teleporter teleporter) {
        return new Exit(teleporter.location().cellId(), teleporter.destination());
    }

    private static boolean areSideBySide(MapCoordinates first, MapCoordinates second) {
        return Math.abs(first.x() - second.x()) + Math.abs(first.y() - second.y()) == 1;
    }

    /** Un bord de carte, et où l'on arrive de l'autre côté. */
    record Exit(int cellId, MapPosition arrival) {
    }

    /**
     * Les cartes d'une zone.
     *
     * @param landings les zaaps et les entrées, par où l'on arrive
     * @param exits    les bords de chaque carte vers les autres
     */
    record Territory(List<MapPosition> landings, Map<Integer, List<Exit>> exits) {

        Territory {
            landings = List.copyOf(landings);
            exits = Collections.unmodifiableMap(new LinkedHashMap<>(exits));
        }

        boolean isEmpty() {
            return exits.isEmpty();
        }

        List<Integer> maps() {
            return List.copyOf(exits.keySet());
        }

        List<Exit> exitsOf(int mapId) {
            return exits.getOrDefault(mapId, List.of());
        }

        /** Celles qu'on peut gagner à pied, de la plus proche à la plus lointaine, sans celle d'où l'on part. */
        List<Integer> mapsAround(int from) {
            Set<Integer> found = new LinkedHashSet<>(List.of(from));
            Deque<Integer> toVisit = new ArrayDeque<>(found);
            while (!toVisit.isEmpty()) {
                exitsOf(toVisit.poll()).stream().map(exit -> exit.arrival().mapId()).filter(found::add)
                        .forEach(toVisit::add);
            }
            return found.stream().skip(1).toList();
        }

        /** Les bords à passer pour y aller par le plus court chemin ; vide si aucun n'y mène. */
        Optional<List<Exit>> route(int from, int to) {
            if (!exits.containsKey(from) || !exits.containsKey(to)) {
                return Optional.empty();
            }
            Map<Integer, List<Exit>> routes = new HashMap<>(Map.of(from, List.of()));
            Deque<Integer> toVisit = new ArrayDeque<>(List.of(from));
            while (!toVisit.isEmpty() && !routes.containsKey(to)) {
                int mapId = toVisit.poll();
                for (Exit exit : exitsOf(mapId)) {
                    if (!routes.containsKey(exit.arrival().mapId())) {
                        List<Exit> longer = new ArrayList<>(routes.get(mapId));
                        longer.add(exit);
                        routes.put(exit.arrival().mapId(), longer);
                        toVisit.add(exit.arrival().mapId());
                    }
                }
            }
            return Optional.ofNullable(routes.get(to));
        }

        boolean hasLandingOn(int mapId) {
            return landings.stream().anyMatch(landing -> landing.mapId() == mapId);
        }
    }
}
