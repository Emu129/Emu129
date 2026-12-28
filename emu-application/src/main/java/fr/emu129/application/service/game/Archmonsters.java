package fr.emu129.application.service.game;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.domain.monster.ArchmonsterZone;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;

/**
 * Glisse de temps en temps un archimonstre dans un groupe déjà formé, à la place d'un de ses congénères et au même
 * niveau. Un groupe en compte un au plus, et chaque archimonstre n'a qu'un exemplaire par sous-zone ; une fois
 * vaincu, il n'y revient pas avant un délai.
 */
public final class Archmonsters {

    private static final double PERCENT = 100;

    private final MonsterRepository monsters;
    private final RandomGenerator random;
    private final Clock clock;
    private final Settings settings;
    /** Quand chaque archimonstre peut revenir dans sa zone ; {@link Instant#MAX} tant qu'il y est. */
    private final Map<Sighting, Instant> returns = new ConcurrentHashMap<>();

    public Archmonsters(MonsterRepository monsters, RandomGenerator random, Clock clock, Settings settings) {
        this.monsters = Objects.requireNonNull(monsters, "monsters");
        this.random = Objects.requireNonNull(random, "random");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    /** Ce que ces groupes deviennent sur cette carte : chacun a sa chance d'accueillir un archimonstre. */
    List<MonsterGroup> visit(int mapId, List<MonsterGroup> groups) {
        List<MonsterGroup> chosen = groups.stream()
                .filter(group -> random.nextDouble() * PERCENT < settings.chancePercent())
                .toList();
        if (chosen.isEmpty()) {
            return groups;
        }
        ArchmonsterZone zone = monsters.findArchmonsters(mapId);
        return groups.stream().map(group -> chosen.contains(group) ? withArchmonster(zone, group) : group).toList();
    }

    /** Le groupe a été vaincu : son archimonstre ne reviendra dans la zone qu'après le délai. */
    void defeated(int mapId, MonsterGroup group) {
        leave(mapId, group, clock.instant().plus(settings.respawnDelay()));
    }

    /** Le groupe a disparu sans combat (carte rechargée) : son archimonstre peut revenir tout de suite. */
    void dismissed(int mapId, MonsterGroup group) {
        leave(mapId, group, clock.instant());
    }

    private void leave(int mapId, MonsterGroup group, Instant returnsAt) {
        ArchmonsterZone zone = monsters.findArchmonsters(mapId);
        group.members().stream()
                .map(member -> member.monster().id())
                .filter(zone::holds)
                .forEach(id -> returns.replace(new Sighting(zone.zoneId(), id), Instant.MAX, returnsAt));
    }

    private MonsterGroup withArchmonster(ArchmonsterZone zone, MonsterGroup group) {
        List<Integer> positions = new ArrayList<>();
        for (int i = 0; i < group.members().size(); i++) {
            if (!zone.archmonstersOf(group.members().get(i)).isEmpty()) {
                positions.add(i);
            }
        }
        if (positions.isEmpty()) {
            return group;
        }
        int position = positions.get(random.nextInt(positions.size()));
        MonsterGroup.Member replaced = group.members().get(position);
        List<MonsterTemplate> archmonsters = zone.archmonstersOf(replaced);
        MonsterTemplate archmonster = archmonsters.get(random.nextInt(archmonsters.size()));
        if (!enter(new Sighting(zone.zoneId(), archmonster.id()))) {
            return group;
        }
        List<MonsterGroup.Member> members = new ArrayList<>(group.members());
        members.set(position, new MonsterGroup.Member(archmonster, replaced.level()));
        return group.withMembers(members);
    }

    /** @return faux s'il est déjà dans la zone, ou s'il n'a pas encore le droit d'y revenir */
    private boolean enter(Sighting sighting) {
        boolean[] entered = new boolean[1];
        Instant now = clock.instant();
        returns.compute(sighting, (key, returnsAt) -> {
            entered[0] = returnsAt == null || !returnsAt.isAfter(now);
            return entered[0] ? Instant.MAX : returnsAt;
        });
        return entered[0];
    }

    /**
     * @param chancePercent chance, pour chaque groupe qui apparaît, de compter un archimonstre
     * @param respawnDelay  temps avant qu'un archimonstre vaincu puisse revenir dans sa zone
     */
    public record Settings(double chancePercent, Duration respawnDelay) {

        /** Aucun archimonstre. */
        public static final Settings NEVER = new Settings(0, Duration.ZERO);

        public Settings {
            Objects.requireNonNull(respawnDelay, "respawnDelay");
        }
    }

    private record Sighting(int zoneId, int archmonsterId) {
    }
}
