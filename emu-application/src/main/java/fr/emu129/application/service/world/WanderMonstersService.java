package fr.emu129.application.service.world;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.world.WanderMonstersUseCase;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.scene.MapPopulation;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Wandering;

/**
 * À chaque appel, chaque groupe d'une carte occupée a une chance sur {@code oneIn} de faire quelques pas.
 * Les groupes immobiles (épouvantails) restent à leur place.
 * Les cartes sans joueur ne bougent pas : personne ne le verrait.
 */
public final class WanderMonstersService implements WanderMonstersUseCase {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final TeleporterRepository teleporters;
    private final MapPopulations populations;
    private final Wandering wandering;
    private final RandomGenerator random;
    private final int oneIn;

    public WanderMonstersService(PresenceRegistry presence, MapRepository maps, TeleporterRepository teleporters,
                                 MapPopulations populations, RandomGenerator random, int oneIn) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleporters = Objects.requireNonNull(teleporters, "teleporters");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.random = Objects.requireNonNull(random, "random");
        this.wandering = new Wandering(random);
        if (oneIn < 1) {
            throw new IllegalArgumentException("oneIn must be at least 1");
        }
        this.oneIn = oneIn;
    }

    @Override
    public int wander() {
        int moved = 0;
        Set<Integer> occupiedMaps = new HashSet<>();
        // Une carte où il n'y a que des bots n'a personne pour voir les monstres bouger.
        presence.all().stream().filter(player -> !player.character().id().isBot())
                .forEach(player -> occupiedMaps.add(player.mapId()));
        for (int mapId : occupiedMaps) {
            Optional<MapPopulation> population = populations.ifPopulated(mapId);
            Optional<GameMap> map = maps.findById(mapId);
            if (population.isPresent() && map.isPresent() && !population.get().monsterGroups().isEmpty()) {
                moved += wanderOn(map.get(), population.get());
            }
        }
        return moved;
    }

    private int wanderOn(GameMap map, MapPopulation population) {
        MapLayout layout = MapLayout.of(map);
        Set<Integer> blocked = new HashSet<>();
        teleporters.findOnMap(map.id()).forEach(teleporter -> blocked.add(teleporter.location().cellId()));
        population.npcs().forEach(npc -> blocked.add(npc.cellId()));
        population.monsterGroups().forEach(group -> blocked.add(group.cellId()));
        List<OnlinePlayer> watchers = presence.playersOn(map.id());
        int moved = 0;
        for (MonsterGroup group : population.monsterGroups()) {
            if (group.motionless() || random.nextInt(oneIn) != 0) {
                continue;
            }
            Optional<MovementPath> path = wandering.nextMove(layout, group.cellId(), blocked);
            if (path.isEmpty()) {
                continue;
            }
            blocked.remove(group.cellId());
            blocked.add(path.get().destination());
            populations.moveGroup(map.id(), group.actorId(), path.get().destination(),
                    path.get().finalOrientation());
            GameNotification notification = new MapNotification.MonsterGroupMoving(group.actorId(), path.get());
            watchers.forEach(watcher -> watcher.connection().notify(notification));
            moved++;
        }
        return moved;
    }
}
