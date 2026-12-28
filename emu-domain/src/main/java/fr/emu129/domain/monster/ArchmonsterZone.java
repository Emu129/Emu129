package fr.emu129.domain.monster;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Archimonstres qui peuvent se glisser dans les groupes d'une carte.
 *
 * @param zoneId sous-zone de la carte : chaque archimonstre n'y a qu'un exemplaire à la fois
 * @param byBase archimonstres de chaque espèce ordinaire présente sur la carte
 */
public record ArchmonsterZone(int zoneId, Map<Integer, List<MonsterTemplate>> byBase) {

    /** Carte sans archimonstre : un donjon, ou des espèces qui n'en ont pas. */
    public static final ArchmonsterZone NONE = new ArchmonsterZone(0, Map.of());

    public ArchmonsterZone {
        byBase = byBase.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
    }

    /** Archimonstres de cette espèce qui existent au niveau demandé. */
    public List<MonsterTemplate> archmonstersOf(MonsterGroup.Member member) {
        return byBase.getOrDefault(member.monster().id(), List.of()).stream()
                .filter(archmonster -> archmonster.hasLevel(member.level()))
                .toList();
    }

    public boolean holds(int monsterId) {
        return byBase.values().stream().flatMap(List::stream).anyMatch(archmonster -> archmonster.id() == monsterId);
    }
}
