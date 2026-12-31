package fr.emu129.application.service.game;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.GroupStars;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.scene.MapPopulation;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.Orientation;

/**
 * PNJ et monstres de chaque carte, placés la première fois qu'un joueur la regarde puis gardés tant que
 * le serveur tourne. Un groupe attaqué quitte la carte le temps du combat ; la console des maîtres du jeu
 * peut aussi les changer.
 *
 * <p>Chaque groupe garde l'instant de son apparition : il gagne des étoiles en attendant (voir {@link GroupStars}),
 * même s'il se promène ou revient après une fuite des joueurs.
 */
public final class MapPopulations {

    private final NpcRepository npcs;
    private final MonsterRepository monsters;
    private final TeleporterRepository teleporters;
    private final MapPopulator populator;
    private final Clock clock;
    private final Archmonsters archmonsters;
    private final Map<Integer, MapPopulation> populations = new ConcurrentHashMap<>();
    /** Quand chaque monstre des groupes fixes vaincus revient. */
    private final Map<Integer, Instant> returns = new ConcurrentHashMap<>();
    /** Quand chaque carte a été repeuplée pour la dernière fois. */
    private final Map<Integer, Instant> repopulated = new ConcurrentHashMap<>();
    private volatile IntFunction<List<NpcSpawn>> visitors = mapId -> List.of();
    private volatile Substitution substitution = (mapId, monsterId) -> monsterId;

    public MapPopulations(NpcRepository npcs, MonsterRepository monsters, TeleporterRepository teleporters,
                          MapPopulator populator) {
        this(npcs, monsters, teleporters, populator, Clock.systemUTC());
    }

    public MapPopulations(NpcRepository npcs, MonsterRepository monsters, TeleporterRepository teleporters,
                          MapPopulator populator, Clock clock) {
        this(npcs, monsters, teleporters, populator, clock,
                new Archmonsters(monsters, new SplittableRandom(), clock, Archmonsters.Settings.NEVER));
    }

    public MapPopulations(NpcRepository npcs, MonsterRepository monsters, TeleporterRepository teleporters,
                          MapPopulator populator, Clock clock, Archmonsters archmonsters) {
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.monsters = Objects.requireNonNull(monsters, "monsters");
        this.teleporters = Objects.requireNonNull(teleporters, "teleporters");
        this.populator = Objects.requireNonNull(populator, "populator");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.archmonsters = Objects.requireNonNull(archmonsters, "archmonsters");
    }

    /** Des monstres qui changent selon la carte où ils apparaissent. */
    @FunctionalInterface
    public interface Substitution {

        /** Le monstre qui apparaît sur cette carte à la place de celui-ci. */
        int monsterOn(int mapId, int monsterId);
    }

    /** @param guests ceux qui se tiennent en ce moment sur une carte, en plus de ses habitants de toujours */
    public void welcomeNpcsWith(IntFunction<List<NpcSpawn>> guests) {
        this.visitors = Objects.requireNonNull(guests, "guests");
    }

    /** Ce remplacement s'ajoute aux précédents et passe après eux. */
    public synchronized void replaceMonstersWith(Substitution chosen) {
        Objects.requireNonNull(chosen, "chosen");
        Substitution previous = substitution;
        substitution = (mapId, monsterId) -> chosen.monsterOn(mapId, previous.monsterOn(mapId, monsterId));
    }

    private Optional<MapMonsterRules> rulesOf(int mapId) {
        return monsters.findRules(mapId).map(rules -> rules.withPool(rules.pool().stream()
                .map(monster -> new MonsterGrade(substitution.monsterOn(mapId, monster.monsterId()), monster.level()))
                .toList()));
    }

    private List<FixedMonsterGroup> fixedGroupsOf(int mapId) {
        return monsters.findFixedGroups(mapId).stream().map(group -> new FixedMonsterGroup(group.position(),
                group.members().stream().map(member -> new FixedMonsterGroup.Member(
                        substitution.monsterOn(mapId, member.monsterId()), member.minLevel(), member.maxLevel()))
                        .toList(),
                group.motionless(), group.returnDelay())).toList();
    }

    /** Cartes déjà peuplées. */
    public Set<Integer> populatedMaps() {
        return Set.copyOf(populations.keySet());
    }

    /** Bonus en pour cent des étoiles du groupe, à cet instant. */
    public int starBonus(MonsterGroup group) {
        return group.starBonus(clock.instant());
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
                                ? group.movedTo(cellId, orientation)
                                : group)
                        .toList()));
    }

    /**
     * Retire un groupe de la carte pour un combat. Un seul appelant l'obtient : deux joueurs ne peuvent pas
     * attaquer le même groupe.
     *
     * @return le groupe tel qu'il était ; vide s'il n'est plus là
     */
    public Optional<MonsterGroup> takeGroup(int mapId, int actorId) {
        MonsterGroup[] taken = new MonsterGroup[1];
        populations.computeIfPresent(mapId, (id, population) -> {
            List<MonsterGroup> groups = new ArrayList<>();
            for (MonsterGroup group : population.monsterGroups()) {
                if (group.actorId() == actorId && taken[0] == null) {
                    taken[0] = group;
                } else {
                    groups.add(group);
                }
            }
            return new MapPopulation(population.npcs(), groups);
        });
        return Optional.ofNullable(taken[0]);
    }

    /**
     * Rend à la carte un groupe retiré pour un combat (les joueurs ont fui). Si son identifiant a été repris
     * entre-temps, il en reçoit un nouveau.
     *
     * @return le groupe tel qu'il est reposé
     */
    public MonsterGroup returnGroup(GameMap map, MonsterGroup group) {
        MonsterGroup[] returned = new MonsterGroup[1];
        populations.compute(map.id(), (id, current) -> {
            MapPopulation population = current == null ? populate(map) : current;
            boolean idTaken = Stream.concat(population.npcs().stream().map(Npc::actorId),
                    population.monsterGroups().stream().map(MonsterGroup::actorId))
                    .anyMatch(actorId -> actorId == group.actorId());
            returned[0] = idTaken ? group.withActorId(nextActorId(population)) : group;
            List<MonsterGroup> groups = new ArrayList<>(population.monsterGroups());
            groups.add(returned[0]);
            return new MapPopulation(population.npcs(), groups);
        });
        return returned[0];
    }

    /**
     * Rend à la carte un groupe que les joueurs n'ont pas vaincu, sauf si elle a été repeuplée pendant le combat : ses
     * nouveaux habitants ont pris la place, et les monstres d'un événement fini ne reviennent pas.
     */
    public Optional<MonsterGroup> returnFromFight(GameMap map, MonsterGroup group) {
        Instant renewal = repopulated.get(map.id());
        return !group.temporary() && renewal != null && group.spawnedAt().isBefore(renewal)
                ? Optional.empty() : Optional.of(returnGroup(map, group));
    }

    /** Pose un groupe de plus sur la carte ; il reçoit un identifiant libre. */
    public MonsterGroup addMonsterGroup(GameMap map, int cellId, Orientation orientation,
                                        List<MonsterGroup.Member> members, boolean temporary) {
        MonsterGroup[] added = new MonsterGroup[1];
        populations.compute(map.id(), (id, current) -> {
            MapPopulation population = current == null ? populate(map) : current;
            added[0] = new MonsterGroup(nextActorId(population), cellId, orientation, members, temporary,
                    clock.instant());
            List<MonsterGroup> groups = new ArrayList<>(population.monsterGroups());
            groups.add(added[0]);
            return new MapPopulation(population.npcs(), groups);
        });
        return added[0];
    }

    /**
     * Pose sur la carte un groupe tiré selon ses règles, mené par ce monstre. Vaincu, il ne revient pas ; vainqueur, si.
     *
     * @return vide si la carte ne fait pas apparaître de monstres, n'a plus de place ou si l'espèce n'existe pas
     */
    public Optional<MonsterGroup> addGroupLedBy(GameMap map, int monsterId, RandomGenerator random) {
        MonsterTemplate leader = monsters.findMonsters(Set.of(monsterId)).get(monsterId);
        Optional<MapMonsterRules> rules = rulesOf(map.id());
        if (leader == null || rules.isEmpty()) {
            return Optional.empty();
        }
        Map<Integer, MonsterTemplate> templates = monsters.findMonsters(rules.get().pool().stream()
                .map(MonsterGrade::monsterId).collect(Collectors.toSet()));
        return populator.randomGroup(map, rules.get(), templates, takenCells(map, of(map)), -1).map(group -> {
            List<MonsterGroup.Member> members = new ArrayList<>(group.members());
            members.set(0, new MonsterGroup.Member(leader,
                    leader.levels().get(random.nextInt(leader.levels().size()))));
            return addMonsterGroup(map, group.cellId(), group.orientation(), members, true);
        });
    }

    /**
     * Pose sur la carte un groupe fait de ces espèces, dans cet ordre. Vaincu, il ne revient pas ; vainqueur, si.
     *
     * @return vide si la carte ne fait pas apparaître de monstres, n'a plus de place ou si une espèce n'existe pas
     */
    public Optional<MonsterGroup> addGroupOf(GameMap map, List<Integer> monsterIds, RandomGenerator random) {
        Map<Integer, MonsterTemplate> templates = monsters.findMonsters(Set.copyOf(monsterIds));
        if (!templates.keySet().containsAll(monsterIds)) {
            return Optional.empty();
        }
        return addGroupLedBy(map, monsterIds.getFirst(), random).flatMap(group -> takeGroup(map.id(), group.actorId()))
                .map(group -> addMonsterGroup(map, group.cellId(), group.orientation(), monsterIds.stream()
                        .map(templates::get).map(monster -> new MonsterGroup.Member(monster,
                                monster.levels().get(random.nextInt(monster.levels().size())))).toList(), true));
    }

    private Set<Integer> takenCells(GameMap map, MapPopulation population) {
        Set<Integer> taken = new HashSet<>();
        population.npcs().forEach(npc -> taken.add(npc.cellId()));
        population.monsterGroups().forEach(group -> taken.add(group.cellId()));
        teleporters.findOnMap(map.id()).forEach(teleporter -> taken.add(teleporter.location().cellId()));
        return taken;
    }

    /** Retire pour de bon un groupe que mène ce monstre ; vide s'il n'y en a pas, ou s'il est en combat. */
    public Optional<MonsterGroup> removeGroupLedBy(int mapId, int monsterId) {
        return ifPopulated(mapId).stream().flatMap(population -> population.monsterGroups().stream())
                .filter(group -> group.members().getFirst().monster().id() == monsterId).findFirst()
                .flatMap(group -> takeGroup(mapId, group.actorId()));
    }

    /** Pose un PNJ de plus sur la carte ; il reçoit un identifiant libre. */
    public Npc addNpc(GameMap map, NpcTemplate template, int cellId, Orientation orientation) {
        Npc[] added = new Npc[1];
        populations.compute(map.id(), (id, current) -> {
            MapPopulation population = current == null ? populate(map) : current;
            added[0] = new Npc(nextActorId(population), template, cellId, orientation);
            List<Npc> npcList = new ArrayList<>(population.npcs());
            npcList.add(added[0]);
            return new MapPopulation(npcList, population.monsterGroups());
        });
        return added[0];
    }

    /** Retire un PNJ de la carte ; sans effet s'il n'y est plus. */
    public void removeNpc(int mapId, int actorId) {
        populations.computeIfPresent(mapId, (id, population) -> new MapPopulation(
                population.npcs().stream().filter(npc -> npc.actorId() != actorId).toList(),
                population.monsterGroups()));
    }

    /**
     * Replace PNJ et monstres d'après la base, comme au premier regard sur la carte : les groupes temporaires
     * disparaissent.
     *
     * @return l'ancienne population (vide si la carte n'était pas peuplée) et la nouvelle
     */
    public Repopulation repopulate(GameMap map) {
        return repopulate(map, group -> false);
    }

    /** Comme {@link #repopulate(GameMap)}, mais les groupes temporaires restent où ils sont. */
    public Repopulation renew(GameMap map) {
        return repopulate(map, MonsterGroup::temporary);
    }

    private Repopulation repopulate(GameMap map, Predicate<MonsterGroup> stays) {
        ifPopulated(map.id()).ifPresent(old -> old.monsterGroups().stream().filter(stays.negate())
                .forEach(group -> archmonsters.dismissed(map.id(), group)));
        repopulated.put(map.id(), clock.instant());
        fixedGroupsOf(map.id()).stream().flatMap(group -> group.members().stream())
                .forEach(member -> returns.remove(member.monsterId()));
        MapPopulation[] previous = {MapPopulation.EMPTY};
        MapPopulation current = populations.compute(map.id(), (id, old) -> {
            previous[0] = old == null ? MapPopulation.EMPTY : old;
            List<MonsterGroup> kept = previous[0].monsterGroups().stream().filter(stays).toList();
            MapPopulation population = populate(map, kept.stream().map(MonsterGroup::cellId).collect(Collectors.toSet()));
            for (MonsterGroup group : kept) {
                List<MonsterGroup> groups = new ArrayList<>(population.monsterGroups());
                groups.add(group.withActorId(nextActorId(population)));
                population = new MapPopulation(population.npcs(), groups);
            }
            return population;
        });
        return new Repopulation(previous[0], current);
    }

    /**
     * Un groupe vient d'être vaincu.
     *
     * @param usual délai de retour des groupes qui n'ont pas le leur
     * @return dans combien de temps le faire réapparaître avec {@link #respawn}
     */
    public Duration returnDelayOf(GameMap map, MonsterGroup defeated, Duration usual) {
        Optional<FixedMonsterGroup> fixed = missingFixedGroup(map, defeated);
        Duration delay = fixed.flatMap(FixedMonsterGroup::returnDelay).orElse(usual);
        fixed.ifPresent(group -> group.members()
                .forEach(member -> returns.put(member.monsterId(), clock.instant().plus(delay))));
        return delay;
    }

    /** Le temps qu'il reste avant le retour de ce monstre d'un groupe fixe ; vide s'il n'est pas vaincu. */
    public Optional<Duration> timeBeforeReturnOf(int monsterId) {
        return Optional.ofNullable(returns.get(monsterId))
                .map(back -> Duration.between(clock.instant(), back))
                .filter(Duration::isPositive);
    }

    /**
     * Le groupe fixe qu'est ce groupe vaincu ; vide si c'en est un ordinaire. Un groupe tiré au hasard peut lui
     * ressembler : ce n'est pas lui tant que le vrai est encore sur la carte.
     */
    private Optional<FixedMonsterGroup> missingFixedGroup(GameMap map, MonsterGroup defeated) {
        if (defeated.temporary()) {
            return Optional.empty();
        }
        List<FixedMonsterGroup> alike = fixedGroupsOf(map.id()).stream()
                .filter(fixed -> fixed.isComposedLike(defeated)).toList();
        long present = alike.isEmpty() ? 0 : of(map).monsterGroups().stream()
                .filter(other -> !other.temporary() && alike.getFirst().isComposedLike(other)).count();
        return present < alike.size() ? Optional.of(alike.getFirst()) : Optional.empty();
    }

    /**
     * Fait réapparaître des monstres à la place d'un groupe vaincu : un nouveau groupe tiré selon les règles de
     * la carte, ou le même groupe à sa place si c'est un groupe fixe (donjon, quête). Un groupe posé par un
     * maître du jeu ne revient pas, ni un groupe fixe déjà revenu ou relevé.
     *
     * @return le groupe posé ; vide si rien ne revient
     */
    public Optional<MonsterGroup> respawn(GameMap map, MonsterGroup defeated) {
        if (defeated.temporary()) {
            return Optional.empty();
        }
        if (missingFixedGroup(map, defeated).isPresent()) {
            return Optional.of(returnGroup(map, defeated.withSpawnedAt(clock.instant())));
        }
        archmonsters.defeated(map.id(), defeated);
        Optional<MapMonsterRules> rules = rulesOf(map.id()).filter(found -> !found.spawnsNothing());
        if (rules.isEmpty()) {
            // Un groupe fixe déjà revenu, ou relevé par celui de l'autre camp.
            return fixedGroupsOf(map.id()).isEmpty()
                    ? Optional.of(returnGroup(map, defeated.withSpawnedAt(clock.instant()))) : Optional.empty();
        }
        Map<Integer, MonsterTemplate> templates = monsters.findMonsters(rules.get().pool().stream()
                .map(MonsterGrade::monsterId).collect(Collectors.toSet()));
        MonsterGroup[] added = new MonsterGroup[1];
        populations.compute(map.id(), (id, current) -> {
            MapPopulation population = current == null ? populate(map) : current;
            Optional<MonsterGroup> group = populator.randomGroup(map, rules.get(), templates,
                    takenCells(map, population), nextActorId(population));
            if (group.isEmpty()) {
                return population;
            }
            added[0] = archmonsters.visit(map.id(), List.of(group.get())).getFirst()
                    .withSpawnedAt(clock.instant());
            List<MonsterGroup> groups = new ArrayList<>(population.monsterGroups());
            groups.add(added[0]);
            return new MapPopulation(population.npcs(), groups);
        });
        return Optional.ofNullable(added[0]);
    }

    private static int nextActorId(MapPopulation population) {
        int lowest = Stream.concat(population.npcs().stream().map(Npc::actorId),
                        population.monsterGroups().stream().map(MonsterGroup::actorId))
                .min(Integer::compare)
                .orElse(0);
        return Math.min(lowest, 0) - 1;
    }

    public record Repopulation(MapPopulation previous, MapPopulation current) {
    }

    private MapPopulation populate(GameMap map) {
        return populate(map, Set.of());
    }

    /** @param occupied cellules à laisser libres, sauf pour un PNJ ou un groupe fixe qui y a sa place */
    private MapPopulation populate(GameMap map, Set<Integer> occupied) {
        List<NpcSpawn> spawns = Stream.concat(npcs.findSpawnsOn(map.id()).stream(),
                visitors.apply(map.id()).stream()).toList();
        Optional<MapMonsterRules> rules = rulesOf(map.id());
        List<FixedMonsterGroup> fixedGroups = fixedGroupsOf(map.id());
        Set<Integer> monsterIds = Stream.concat(
                        rules.stream().flatMap(found -> found.pool().stream()).map(MonsterGrade::monsterId),
                        fixedGroups.stream().flatMap(group -> group.members().stream())
                                .map(FixedMonsterGroup.Member::monsterId))
                .collect(Collectors.toSet());
        Set<Integer> reserved = new HashSet<>(occupied);
        spawns.forEach(spawn -> reserved.remove(spawn.position().cellId()));
        fixedGroups.forEach(group -> reserved.remove(group.position().cellId()));
        teleporters.findOnMap(map.id()).forEach(teleporter -> reserved.add(teleporter.location().cellId()));
        MapPopulation population = populator.populate(map, spawns,
                spawns.isEmpty() ? Map.of()
                        : npcs.findTemplates(spawns.stream().map(NpcSpawn::templateId).collect(Collectors.toSet())),
                rules, fixedGroups, monsterIds.isEmpty() ? Map.of() : monsters.findMonsters(monsterIds), reserved);
        var now = clock.instant();
        Set<Integer> fixedCells = fixedGroups.stream().map(group -> group.position().cellId())
                .collect(Collectors.toSet());
        Map<Boolean, List<MonsterGroup>> groups = population.monsterGroups().stream()
                .collect(Collectors.partitioningBy(group -> fixedCells.contains(group.cellId())));
        return new MapPopulation(population.npcs(),
                Stream.concat(groups.get(true).stream(), archmonsters.visit(map.id(), groups.get(false)).stream())
                        .map(group -> group.withSpawnedAt(now)).toList());
    }
}
