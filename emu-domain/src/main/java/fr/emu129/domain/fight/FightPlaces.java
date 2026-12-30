package fr.emu129.domain.fight;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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

    /** Les mêmes, sans celles où un combattant ne peut pas se tenir. */
    public FightPlaces standableOn(MapLayout layout) {
        MapLayout ground = layout.forFights();
        return new FightPlaces(challengers.stream().filter(ground::isWalkable).toList(),
                defenders.stream().filter(ground::isWalkable).toList());
    }

    /** Assez de cellules pour que chacun ait la sienne. */
    public boolean fits(int challengerCount, int defenderCount) {
        return challengers.size() >= challengerCount && defenders.size() >= defenderCount;
    }
}
