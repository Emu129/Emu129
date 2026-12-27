package fr.emu129.domain.mount;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * Les races qui naissent du croisement de deux autres. Chaque parent transmet une race, la sienne ou celle d'un de
 * ses ancêtres ; le petit est du croisement des deux, ou d'une des deux quand elles ne se croisent pas.
 */
public final class MountCrossings {

    public static final MountCrossings NONE = new MountCrossings(List.of());

    /** Poids de la race du parent lui-même, face à celles de ses ancêtres ; le double pour un prédisposé génétique. */
    private static final int OWN_WEIGHT = 33;
    /** Les petits des dragodindes sauvages (Amande, Rousse, Dorée) naissent apprivoisés. */
    private static final Map<Integer, Integer> TAMED = Map.of(1, 20, 6, 10, 74, 18);

    private final Map<Long, Integer> children = new HashMap<>();

    public MountCrossings(List<Crossing> crossings) {
        crossings.forEach(crossing -> children.put(key(crossing.first(), crossing.second()), crossing.child()));
    }

    private static long key(int first, int second) {
        return ((long) Math.min(first, second) << Integer.SIZE) | Math.max(first, second);
    }

    /** Race d'un petit de ces deux parents. */
    public int drawChild(MountParent father, MountParent mother, RandomGenerator random) {
        int first = drawInherited(father, random);
        int second = drawInherited(mother, random);
        if (first == second) {
            return first;
        }
        Integer child = children.get(key(first, second));
        if (child != null) {
            return child;
        }
        return random.nextBoolean() ? first : second;
    }

    private static int drawInherited(MountParent parent, RandomGenerator random) {
        List<Integer> ancestors = parent.ancestry().races();
        int ownWeight = parent.has(MountAbility.GENETIC) ? 2 * OWN_WEIGHT : OWN_WEIGHT;
        int total = ownWeight;
        for (int i = 0; i < ancestors.size(); i++) {
            total += ancestors.get(i) > 0 ? Ancestry.weightOf(i) : 0;
        }
        int drawn = random.nextInt(total) - ownWeight;
        int inherited = parent.race();
        for (int i = 0; i < ancestors.size() && drawn >= 0; i++) {
            if (ancestors.get(i) > 0) {
                inherited = ancestors.get(i);
                drawn -= Ancestry.weightOf(i);
            }
        }
        return TAMED.getOrDefault(inherited, inherited);
    }

    public record Crossing(int first, int second, int child) {
    }
}
