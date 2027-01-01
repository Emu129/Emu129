package fr.emu129.domain.fight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import fr.emu129.domain.world.MapLayout;

/** Cellules où chaque équipe peut se placer avant le début du combat. */
public record FightPlaces(List<Integer> challengers, List<Integer> defenders) {

    public FightPlaces {
        challengers = List.copyOf(challengers);
        defenders = List.copyOf(defenders);
        Set<Integer> shared = new HashSet<>(challengers);
        shared.retainAll(defenders);
        if (!shared.isEmpty()) {
            throw new IllegalArgumentException("A placement cell belongs to both teams: " + shared);
        }
    }

    public List<Integer> of(FightTeam team) {
        return Objects.requireNonNull(team, "team") == FightTeam.CHALLENGERS ? challengers : defenders;
    }

    /**
     * Les mêmes, sans celles où un combattant ne peut pas se tenir. Celles d'où l'on ne rejoint pas l'autre camp sont
     * remplacées par les plus proches d'où on le rejoint : sans cela, deux combattants au corps à corps ne se touchent
     * jamais et le combat ne finit pas. Quand aucun passage ne relie les camps, la carte est faite ainsi : rien ne change.
     */
    public FightPlaces standableOn(MapLayout layout) {
        MapLayout ground = layout.forFights();
        FightPlaces standable = new FightPlaces(challengers.stream().filter(ground::isWalkable).toList(),
                defenders.stream().filter(ground::isWalkable).toList());
        FightGrid grid = new FightGrid(ground);
        return standable.sharedZone(grid).map(zone -> standable.within(zone, grid)).orElse(standable);
    }

    /** La zone d'un seul tenant où les deux camps ont le plus de cellules. */
    private Optional<Set<Integer>> sharedZone(FightGrid grid) {
        Set<Set<Integer>> zones = new LinkedHashSet<>();
        for (int cell : challengers) {
            if (zones.stream().noneMatch(zone -> zone.contains(cell))) {
                zones.add(grid.zoneOf(cell));
            }
        }
        return zones.stream().filter(zone -> defenders.stream().anyMatch(zone::contains))
                .max(Comparator.comparingLong((Set<Integer> zone) -> Math.min(countIn(zone, challengers),
                        countIn(zone, defenders))).thenComparingLong(zone -> countIn(zone, challengers)
                        + countIn(zone, defenders)));
    }

    private static long countIn(Set<Integer> zone, List<Integer> cells) {
        return cells.stream().filter(zone::contains).count();
    }

    private FightPlaces within(Set<Integer> zone, FightGrid grid) {
        Set<Integer> free = new TreeSet<>(zone);
        challengers.forEach(free::remove);
        defenders.forEach(free::remove);
        return new FightPlaces(movedInto(zone, free, challengers, grid), movedInto(zone, free, defenders, grid));
    }

    /** @param free cellules encore libres de la zone ; celles qui servent en sont retirées */
    private static List<Integer> movedInto(Set<Integer> zone, Set<Integer> free, List<Integer> cells, FightGrid grid) {
        List<Integer> moved = new ArrayList<>();
        for (int cell : cells) {
            if (zone.contains(cell)) {
                moved.add(cell);
            } else {
                free.stream().min(Comparator.comparingInt(other -> grid.distance(cell, other))).ifPresent(nearest -> {
                    free.remove(nearest);
                    moved.add(nearest);
                });
            }
        }
        return moved;
    }

    /** Assez de cellules pour que chacun ait la sienne. */
    public boolean fits(int challengerCount, int defenderCount) {
        return challengers.size() >= challengerCount && defenders.size() >= defenderCount;
    }
}
