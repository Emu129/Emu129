package fr.emu129.application.service.game;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapPopulation;
import fr.emu129.domain.world.MapPopulator;
import fr.emu129.domain.world.Orientation;

/**
 * PNJ et monstres de chaque carte, placés la première fois qu'un joueur la regarde puis gardés tant que
 * le serveur tourne. Sans combat, rien ne les fait disparaître.
 */
public final class MapPopulations {

    private final NpcRepository npcs;
    private final MonsterRepository monsters;
    private final TeleporterRepository teleporters;
    private final MapPopulator populator;
    private final Map<Integer, MapPopulation> populations = new ConcurrentHashMap<>();

    public MapPopulations(NpcRepository npcs, MonsterRepository monsters, TeleporterRepository teleporters,
                          MapPopulator populator) {
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.monsters = Objects.requireNonNull(monsters, "monsters");
        this.teleporters = Objects.requireNonNull(teleporters, "teleporters");
        this.populator = Objects.requireNonNull(populator, "populator");
    }

    public MapPopulation of(GameMap map) {
        return populations.computeIfAbsent(map.id(), id -> populate(map));
    }

    /** Habitants d'une carte déjà peuplée ; vide si aucun joueur ne l'a encore regardée. */
    public Optional<MapPopulation> ifPopulated(int mapId) {
        return Optional.ofNullable(populations.get(mapId));
    }

    /** Déplace un groupe de monstres ; sans effet si le groupe n'est plus là. */
    public void moveGroup(int mapId, int actorId, int cellId, Orientation orientation) {
        populations.computeIfPresent(mapId, (id, population) -> new MapPopulation(population.npcs(),
                population.monsterGroups().stream()
                        .map(group -> group.actorId() == actorId
                                ? new MonsterGroup(actorId, cellId, orientation, group.members())
                                : group)
                        .toList()));
    }

    private MapPopulation populate(GameMap map) {
        List<NpcSpawn> spawns = npcs.findSpawnsOn(map.id());
        Optional<MapMonsterRules> rules = monsters.findRules(map.id());
        List<FixedMonsterGroup> fixedGroups = monsters.findFixedGroups(map.id());
        Set<Integer> monsterIds = Stream.concat(
                        rules.stream().flatMap(found -> found.pool().stream()).map(MonsterGrade::monsterId),
                        fixedGroups.stream().flatMap(group -> group.members().stream())
                                .map(FixedMonsterGroup.Member::monsterId))
                .collect(Collectors.toSet());
        Set<Integer> reserved = new HashSet<>();
        teleporters.findOnMap(map.id()).forEach(teleporter -> reserved.add(teleporter.location().cellId()));
        return populator.populate(map, spawns,
                spawns.isEmpty() ? Map.of()
                        : npcs.findTemplates(spawns.stream().map(NpcSpawn::templateId).collect(Collectors.toSet())),
                rules, fixedGroups, monsterIds.isEmpty() ? Map.of() : monsters.findMonsters(monsterIds), reserved);
    }
}
