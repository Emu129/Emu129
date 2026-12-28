package fr.emu129.domain.scene;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCell;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.Orientation;

/**
 * Place les PNJ et les groupes de monstres d'une carte. Les PNJ ont une place fixe ; les groupes
 * aléatoires prennent une cellule de sol libre (jamais dans l'eau ni sur un décor), jamais un téléporteur pour
 * ne pas bloquer un passage.
 */
public final class MapPopulator {

    /** Les monstres n'ont que quatre directions dessinées : les diagonales. */
    private static final List<Orientation> GROUP_ORIENTATIONS = List.of(Orientation.SOUTH_EAST,
            Orientation.SOUTH_WEST, Orientation.NORTH_WEST, Orientation.NORTH_EAST);

    private final RandomGenerator random;

    public MapPopulator(RandomGenerator random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * @param npcTemplates     apparences des PNJ, par identifiant ; un PNJ sans apparence connue est ignoré
     * @param monsters         espèces de monstres utilisées par la carte, par identifiant
     * @param reservedCells    cellules à laisser libres (téléporteurs)
     */
    public MapPopulation populate(GameMap map, List<NpcSpawn> npcSpawns, Map<Integer, NpcTemplate> npcTemplates,
                                  Optional<MapMonsterRules> rules, List<FixedMonsterGroup> fixedGroups,
                                  Map<Integer, MonsterTemplate> monsters, Set<Integer> reservedCells) {
        MapLayout layout = MapLayout.of(map);
        Set<Integer> taken = new HashSet<>(reservedCells);
        int[] nextId = {-1};

        List<Npc> npcs = new ArrayList<>();
        for (NpcSpawn spawn : npcSpawns) {
            NpcTemplate template = npcTemplates.get(spawn.templateId());
            if (template != null && taken.add(spawn.position().cellId())) {
                npcs.add(new Npc(nextId[0]--, template, spawn.position().cellId(), spawn.orientation()));
            }
        }

        List<MonsterGroup> groups = new ArrayList<>();
        for (FixedMonsterGroup fixed : fixedGroups) {
            List<MonsterGroup.Member> members = fixedMembers(fixed, monsters);
            if (!members.isEmpty() && taken.add(fixed.position().cellId())) {
                MonsterGroup group = new MonsterGroup(nextId[0]--, fixed.position().cellId(), randomOrientation(),
                        members);
                groups.add(fixed.motionless() ? group.withoutWandering() : group);
            }
        }

        rules.filter(found -> !found.spawnsNothing()).ifPresent(found -> {
            List<MonsterGroup.Member> candidates = found.pool().stream()
                    .map(grade -> member(grade, monsters))
                    .flatMap(Optional::stream)
                    .toList();
            if (candidates.isEmpty()) {
                return;
            }
            List<Integer> freeCells = new ArrayList<>(layout.cells().stream()
                    .filter(MapCell::holdsMonsters)
                    .map(MapCell::id)
                    .filter(cell -> !taken.contains(cell))
                    .toList());
            for (int i = 0; i < found.groupCount() && !freeCells.isEmpty(); i++) {
                int cell = freeCells.remove(random.nextInt(freeCells.size()));
                int size = 1 + random.nextInt(found.maxGroupSize());
                List<MonsterGroup.Member> members = new ArrayList<>(size);
                for (int j = 0; j < size; j++) {
                    members.add(candidates.get(random.nextInt(candidates.size())));
                }
                groups.add(new MonsterGroup(nextId[0]--, cell, randomOrientation(), members));
            }
        });
        return new MapPopulation(npcs, groups);
    }

    /**
     * Un nouveau groupe tiré au hasard selon les règles de la carte, sur une cellule de sol libre : celui
     * qui remplace un groupe vaincu.
     *
     * @param takenCells cellules à éviter (autres habitants, téléporteurs)
     * @return vide si la carte ne fait pas apparaître de monstres ou n'a plus de place
     */
    public Optional<MonsterGroup> randomGroup(GameMap map, MapMonsterRules rules,
                                              Map<Integer, MonsterTemplate> monsters, Set<Integer> takenCells,
                                              int actorId) {
        if (rules.spawnsNothing()) {
            return Optional.empty();
        }
        List<MonsterGroup.Member> candidates = rules.pool().stream()
                .map(grade -> member(grade, monsters))
                .flatMap(Optional::stream)
                .toList();
        List<Integer> freeCells = MapLayout.of(map).cells().stream()
                .filter(MapCell::holdsMonsters)
                .map(MapCell::id)
                .filter(cell -> !takenCells.contains(cell))
                .toList();
        if (candidates.isEmpty() || freeCells.isEmpty()) {
            return Optional.empty();
        }
        int cell = freeCells.get(random.nextInt(freeCells.size()));
        int size = 1 + random.nextInt(rules.maxGroupSize());
        List<MonsterGroup.Member> members = new ArrayList<>(size);
        for (int j = 0; j < size; j++) {
            members.add(candidates.get(random.nextInt(candidates.size())));
        }
        return Optional.of(new MonsterGroup(actorId, cell, randomOrientation(), members));
    }

    private List<MonsterGroup.Member> fixedMembers(FixedMonsterGroup group, Map<Integer, MonsterTemplate> monsters) {
        List<MonsterGroup.Member> members = new ArrayList<>();
        for (FixedMonsterGroup.Member wanted : group.members()) {
            MonsterTemplate monster = monsters.get(wanted.monsterId());
            if (monster == null) {
                continue;
            }
            List<Integer> levels = monster.levelsBetween(wanted.minLevel(), wanted.maxLevel());
            if (!levels.isEmpty()) {
                members.add(new MonsterGroup.Member(monster, levels.get(random.nextInt(levels.size()))));
            }
        }
        return members;
    }

    private static Optional<MonsterGroup.Member> member(MonsterGrade grade, Map<Integer, MonsterTemplate> monsters) {
        return Optional.ofNullable(monsters.get(grade.monsterId()))
                .filter(monster -> monster.hasLevel(grade.level()))
                .map(monster -> new MonsterGroup.Member(monster, grade.level()));
    }

    private Orientation randomOrientation() {
        return GROUP_ORIENTATIONS.get(random.nextInt(GROUP_ORIENTATIONS.size()));
    }
}
