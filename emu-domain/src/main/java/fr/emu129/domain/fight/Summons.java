package fr.emu129.domain.fight;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Qui a invoqué qui dans un combat, et quelles invocations ne jouent pas. */
final class Summons {

    /** Invoqués, avec qui les a invoqués. */
    private final Map<Long, Long> summoners = new HashMap<>();
    /** Invocations statiques : elles ne jouent pas. */
    private final Set<Long> staticSummons = new HashSet<>();

    void add(long summonId, long summonerId, boolean playing) {
        summoners.put(summonId, summonerId);
        if (!playing) {
            staticSummons.add(summonId);
        }
    }

    boolean contains(long fighterId) {
        return summoners.containsKey(fighterId);
    }

    /** Il a été invoqué et ne joue pas. */
    boolean isStatic(long fighterId) {
        return staticSummons.contains(fighterId);
    }

    Optional<Long> summonerOf(long fighterId) {
        return Optional.ofNullable(summoners.get(fighterId));
    }

    /** Toutes ses invocations, même tombées. */
    List<Long> of(long summonerId) {
        return summoners.entrySet().stream().filter(entry -> entry.getValue() == summonerId)
                .map(Map.Entry::getKey).toList();
    }
}
