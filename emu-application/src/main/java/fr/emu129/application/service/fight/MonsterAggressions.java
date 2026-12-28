package fr.emu129.application.service.fight;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.monster.Aggression;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MovementPath;

/**
 * Les groupes agressifs : un seul monstre agressif suffit à rendre son groupe agressif. Un joueur qui entre dans leur
 * zone s'y arrête, et le combat commence.
 */
public final class MonsterAggressions {

    private final MonsterRepository monsters;
    private final MapPopulations populations;
    private final Allegiances allegiances;
    /** Les monstres agressifs de chaque carte déjà visitée ; ces données ne changent pas en jeu. */
    private final Map<Integer, Map<Integer, Aggression>> aggressive = new ConcurrentHashMap<>();

    public MonsterAggressions(MonsterRepository monsters, MapPopulations populations, Allegiances allegiances) {
        this.monsters = Objects.requireNonNull(monsters, "monsters");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.allegiances = Objects.requireNonNull(allegiances, "allegiances");
    }

    /** Le groupe le plus proche qui attaque ce joueur sur cette cellule de sa carte. */
    public Optional<MonsterGroup> attackerOf(OnlinePlayer player, MapLayout layout, int cellId) {
        Map<Integer, Aggression> known = aggressive.computeIfAbsent(player.mapId(), monsters::findAggressions);
        if (known.isEmpty() || !player.character().energy().isAlive()) {
            return Optional.empty();
        }
        Alignment camp = allegiances.of(player.character().id()).alignment();
        FightGrid grid = new FightGrid(layout);
        return populations.ifPopulated(player.mapId()).stream()
                .flatMap(population -> population.monsterGroups().stream())
                .filter(group -> grid.distance(cellId, group.cellId()) <= reachOf(group, known, camp))
                .min((first, second) -> Integer.compare(grid.distance(cellId, first.cellId()),
                        grid.distance(cellId, second.cellId())));
    }

    /** Le trajet, arrêté à la première case où un groupe attaque. */
    public MovementPath stopNearMonsters(OnlinePlayer player, MapLayout layout, MovementPath path) {
        return path.cells(layout).stream()
                .filter(cell -> attackerOf(player, layout, cell).isPresent())
                .findFirst()
                .flatMap(cell -> path.stoppedAt(cell, layout))
                .orElse(path);
    }

    private static int reachOf(MonsterGroup group, Map<Integer, Aggression> known, Alignment player) {
        return group.members().stream()
                .flatMap(member -> Optional.ofNullable(known.get(member.monster().id())).stream())
                .filter(aggression -> aggression.targets(player))
                .mapToInt(Aggression::distance).max().orElse(-1);
    }
}
