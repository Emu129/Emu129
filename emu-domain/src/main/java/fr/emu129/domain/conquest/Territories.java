package fr.emu129.domain.conquest;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.domain.alignment.Alignment;

/**
 * La carte de la conquête : les zones que l'on peut prendre, leurs voisines, et ce qui dépend d'une zone sans se
 * conquérir.
 */
public final class Territories {

    /** Zones que l'on peut posséder pour chaque village que l'on tient. */
    public static final int PER_VILLAGE = 17;

    /** Zones des cités, qui ne changent jamais de camp. */
    private static final int BONTA_AREA = 7;
    private static final int BRAKMAR_AREA = 11;

    private final Map<Integer, Integer> areas;
    private final Map<Integer, Set<Integer>> neighbours;
    private final Map<Integer, Village> villages;
    /** Gardiens et cœurs de village de Bonta, et leur double de Brâkmar. */
    private final Map<Integer, Integer> guards;

    /**
     * @param areas      zone de chaque sous-zone du monde
     * @param neighbours sous-zones à conquérir, et les voisines de chacune
     * @param guards     gardiens de village de Bonta, et leur double de Brâkmar
     */
    public Territories(Map<Integer, Integer> areas, Map<Integer, Set<Integer>> neighbours,
                       Collection<Village> villages, Map<Integer, Integer> guards) {
        this.areas = Map.copyOf(areas);
        this.neighbours = Map.copyOf(neighbours);
        this.villages = villages.stream().collect(Collectors.toUnmodifiableMap(
                Village::subAreaId, village -> village));
        Map<Integer, Integer> doubles = new HashMap<>(guards);
        villages.forEach(village -> doubles.put(village.heart().bontaMonsterId(), village.heart().brakmarMonsterId()));
        this.guards = Map.copyOf(doubles);
    }

    /** Toutes les zones à conquérir, villages compris, dans un ordre stable. */
    public List<Integer> all() {
        return neighbours.keySet().stream().sorted().toList();
    }

    public List<Village> villages() {
        return villages.keySet().stream().sorted().map(villages::get).toList();
    }

    public Optional<Village> village(int subAreaId) {
        return Optional.ofNullable(villages.get(subAreaId));
    }

    public Set<Integer> neighboursOf(int territory) {
        return neighbours.getOrDefault(territory, Set.of());
    }

    public int areaOf(int subAreaId) {
        return areas.getOrDefault(subAreaId, -1);
    }

    /** La zone à conquérir dont dépend cette sous-zone : elle-même, ou le village dont elle fait partie. */
    public Optional<Integer> territoryOf(int subAreaId) {
        if (neighbours.containsKey(subAreaId)) {
            return Optional.of(subAreaId);
        }
        Integer area = areas.get(subAreaId);
        return area == null ? Optional.empty() : villages.keySet().stream()
                .filter(village -> area.equals(areas.get(village))).findFirst();
    }

    /** Les sous-zones qui suivent le camp de cette zone, elle comprise. */
    public List<Integer> governedBy(int territory) {
        return areas.keySet().stream().sorted()
                .filter(subArea -> territoryOf(subArea).filter(found -> found == territory).isPresent()).toList();
    }

    /** Le camp que cette sous-zone a pour toujours : celui de sa cité. */
    public Optional<Alignment> cityOf(int subAreaId) {
        return switch (areaOf(subAreaId)) {
            case BONTA_AREA -> Optional.of(Alignment.BONTA);
            case BRAKMAR_AREA -> Optional.of(Alignment.BRAKMAR);
            default -> Optional.empty();
        };
    }

    /** Les sous-zones qui ont un camp, neutre compris : celles des cités, et celles qui se conquièrent. */
    public List<Integer> alignedSubAreas() {
        return areas.keySet().stream().filter(subArea -> cityOf(subArea).isPresent()
                || territoryOf(subArea).isPresent()).sorted().toList();
    }

    /** Un gardien de village, ou son cœur. */
    public boolean isGuard(int monsterId) {
        return guards.containsKey(monsterId) || guards.containsValue(monsterId);
    }

    /** Le même gardien, au service de ce camp ; le même monstre s'il ne garde aucun village, ou sans camp. */
    public int guardOf(int monsterId, Alignment owner) {
        return switch (owner) {
            case BRAKMAR -> guards.getOrDefault(monsterId, monsterId);
            case BONTA -> guards.entrySet().stream().filter(pair -> pair.getValue() == monsterId)
                    .map(Map.Entry::getKey).findFirst().orElse(monsterId);
            case NEUTRAL, MERCENARY -> monsterId;
        };
    }
}
