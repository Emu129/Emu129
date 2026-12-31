package fr.emu129.application.service.bot;

import java.time.Duration;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCell;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.Pathfinder;

/**
 * Les gestes d'un bot sur une carte : les joueurs présents en voient ce qu'ils verraient d'un autre joueur. Rien ne passe
 * par les services du jeu qui sauvegardent, récompensent ou font avancer une quête.
 */
final class BotMoves {

    private static final int TRIES = 12;
    /** Au-delà de ce nombre de cellules, on court. */
    private static final int LONGEST_WALK = 5;
    private static final Duration RUN_STEP = Duration.ofMillis(210);
    private static final Duration WALK_STEP = Duration.ofMillis(480);

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final TeleporterRepository teleporters;
    private final MapPopulations populations;
    private final CharacterRepository characters;
    private final BotWatchman watchman;
    private final RandomGenerator random;

    BotMoves(PresenceRegistry presence, MapRepository maps, TeleporterRepository teleporters,
             MapPopulations populations, CharacterRepository characters, BotWatchman watchman, RandomGenerator random) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleporters = Objects.requireNonNull(teleporters, "teleporters");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.watchman = Objects.requireNonNull(watchman, "watchman");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** Qui regarde ce que fait chaque bot. */
    BotWatchman watchman() {
        return watchman;
    }

    void appear(BotProfile profile, BotConnection connection) {
        show(new OnlinePlayer(profile.character(), orientation(), connection, Optional.empty(), false,
                accessoriesOf(profile)));
    }

    private static Accessories accessoriesOf(BotProfile profile) {
        return profile.inventory().accessories();
    }

    private void show(OnlinePlayer player) {
        tell(player.mapId(), player.character().id(), new MapNotification.PlayerAppeared(player.toActor()));
        presence.place(player);
    }

    void disappear(CharacterId bot) {
        presence.remove(bot).ifPresent(player ->
                tell(player.mapId(), bot, new MapNotification.PlayerDisappeared(bot)));
    }

    void changeMap(OnlinePlayer bot, MapPosition arrival) {
        MapPosition departure = bot.character().position();
        disappear(bot.character().id());
        characters.updatePosition(bot.character().id(), arrival);
        show(bot.standingAt(arrival, bot.orientation()));
        watchman.changedMap(bot.character().id(), departure, arrival, canStandAt(arrival));
    }

    private boolean canStandAt(MapPosition place) {
        return maps.findById(place.mapId()).map(MapLayout::of)
                .filter(layout -> layout.isWalkable(place.cellId())).isPresent();
    }

    /** Le temps qu'il lui faudra pour y arriver ; rien si aucun chemin n'y mène. */
    Optional<Duration> walkTo(OnlinePlayer bot, int cellId) {
        return maps.findById(bot.mapId()).map(MapLayout::of).flatMap(layout ->
                new Pathfinder(layout).find(bot.cellId(), cellId, obstaclesOn(bot.mapId(), layout)::contains)
                        .map(path -> start(bot, path, layout)));
    }

    /** Un chemin existe-t-il sans compter ce qui le barre pour l'instant : une ressource qui repousse, un monstre ? */
    boolean couldReach(OnlinePlayer bot, List<Integer> cells) {
        return maps.findById(bot.mapId()).map(MapLayout::of).map(Pathfinder::new).filter(paths -> cells.stream()
                .anyMatch(cell -> cell == bot.cellId() || paths.find(bot.cellId(), cell, obstacle -> false).isPresent()))
                .isPresent();
    }

    List<MonsterGroup> monstersOn(int mapId) {
        return maps.findById(mapId).map(map -> populations.of(map).monsterGroups()).orElse(List.of());
    }

    /** Jusqu'à la cellule la plus proche qui touche celle-ci. */
    Optional<Duration> approach(OnlinePlayer bot, int cellId) {
        MapLayout layout = MapLayout.of(maps.findById(bot.mapId()).orElseThrow());
        if (layout.areNeighbours(bot.cellId(), cellId)) {
            return Optional.of(Duration.ZERO);
        }
        Optional<Duration> time = Arrays.stream(Orientation.values())
                .map(side -> side.neighbourOf(cellId, layout.width()))
                .filter(cell -> layout.areNeighbours(cellId, cell))
                .sorted(Comparator.comparingDouble(cell -> layout.distance(bot.cellId(), cell)))
                .map(cell -> walkTo(bot, cell)).flatMap(Optional::stream).findFirst();
        watchman.walked(bot.character().id(), "près de la cellule " + cellId, time.isPresent());
        return time;
    }

    private Duration start(OnlinePlayer bot, MovementPath path, MapLayout layout) {
        presence.place(bot.moving(path));
        tell(bot.mapId(), bot.character().id(), new MapNotification.PlayerMoving(bot.character().id(), path));
        int cells = path.cells(layout).size();
        return (cells > LONGEST_WALK ? RUN_STEP : WALK_STEP).multipliedBy(cells);
    }

    OnlinePlayer arrive(OnlinePlayer bot) {
        MovementPath path = bot.movement().orElseThrow();
        MapPosition position = new MapPosition(bot.mapId(), path.destination());
        OnlinePlayer arrived = bot.standingAt(position, path.finalOrientation());
        presence.place(arrived);
        characters.updatePosition(arrived.character().id(), position);
        return arrived;
    }

    void turn(OnlinePlayer bot) {
        Orientation orientation = orientation();
        presence.place(bot.standingAt(bot.character().position(), orientation));
        tell(bot.mapId(), bot.character().id(),
                new MapNotification.DirectionChanged(bot.character().id(), orientation));
    }

    void playEmote(OnlinePlayer bot, int emote) {
        tell(bot.mapId(), bot.character().id(),
                new ChatNotification.EmotePlayed(bot.character().id(), OptionalInt.of(emote)));
    }

    void showSmiley(OnlinePlayer bot, int smiley) {
        tell(bot.mapId(), bot.character().id(), new ChatNotification.SmileyShown(bot.character().id(), smiley));
    }

    private Orientation orientation() {
        // Les quatre diagonales : les seules où tous les dessins de personnage regardent quand ils sont à l'arrêt.
        return Orientation.values()[random.nextInt(Orientation.values().length / 2) * 2 + 1];
    }

    /** Une cellule où s'arrêter sans gêner personne : ni sur un passage, ni contre un PNJ, ni sur quelqu'un. */
    Optional<Integer> placeToStand(int mapId, Predicate<Integer> suits) {
        Optional<GameMap> map = maps.findById(mapId);
        if (map.isEmpty()) {
            return Optional.empty();
        }
        MapLayout layout = MapLayout.of(map.get());
        Set<Integer> kept = keptClearOn(mapId, layout);
        List<Integer> cells = layout.cells().stream()
                .filter(cell -> cell.holdsMonsters() && !cell.isPaddock() && !cell.hasInteractiveObject())
                .map(MapCell::id).filter(cell -> !kept.contains(cell)).toList();
        if (cells.isEmpty()) {
            return Optional.empty();
        }
        return random.ints(TRIES, 0, cells.size()).mapToObj(cells::get).filter(suits).findFirst();
    }

    /** Depuis cette cellule, peut-on atteindre au moins l'une de celles-ci ? */
    boolean leadsToOneOf(int mapId, int cellId, List<Integer> destinations) {
        return maps.findById(mapId).map(MapLayout::of).filter(layout -> destinations.stream().anyMatch(destination ->
                destination == cellId || new Pathfinder(layout).find(cellId, destination,
                        obstaclesOn(mapId, layout)::contains).isPresent())).isPresent();
    }

    double distance(OnlinePlayer bot, int cellId) {
        return maps.findById(bot.mapId()).map(MapLayout::of).map(layout -> layout.distance(bot.cellId(), cellId))
                .orElse(0.0);
    }

    /** Ce qu'un joueur contourne : PNJ, monstres, objets posés, et les passages qui l'emmèneraient ailleurs. */
    private Set<Integer> obstaclesOn(int mapId, MapLayout layout) {
        Set<Integer> obstacles = new HashSet<>();
        teleporters.findOnMap(mapId).forEach(teleporter -> obstacles.add(teleporter.location().cellId()));
        populations.ifPopulated(mapId).ifPresent(population -> {
            population.npcs().forEach(npc -> obstacles.add(npc.cellId()));
            population.monsterGroups().forEach(group -> obstacles.add(group.cellId()));
        });
        layout.cells().stream().filter(MapCell::hasInteractiveObject).forEach(cell -> obstacles.add(cell.id()));
        return obstacles;
    }

    private Set<Integer> keptClearOn(int mapId, MapLayout layout) {
        Set<Integer> kept = new HashSet<>();
        for (int obstacle : obstaclesOn(mapId, layout)) {
            kept.add(obstacle);
            for (Orientation direction : Orientation.values()) {
                int neighbour = direction.neighbourOf(obstacle, layout.width());
                if (layout.areNeighbours(obstacle, neighbour)) {
                    kept.add(neighbour);
                }
            }
        }
        presence.playersOn(mapId).forEach(player -> kept.add(player.cellId()));
        return kept;
    }

    private void tell(int mapId, CharacterId bot, GameNotification notification) {
        presence.playersOn(mapId).stream().filter(other -> !other.character().id().equals(bot))
                .forEach(other -> other.connection().notify(notification));
    }
}
