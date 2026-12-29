package fr.emu129.domain.calendar;

import java.util.List;
import java.util.Objects;

/**
 * Des œufs semés pendant un événement : quand le dernier est détruit, ce qui dormait dessous s'éveille.
 *
 * @param eggId    l'espèce des œufs
 * @param clutches où ils apparaissent, et combien
 * @param sleepers les espèces qui s'éveillent, ensemble dans le même groupe
 * @param lairs    les cartes où elles peuvent s'éveiller
 */
public record EggHunt(int eggId, List<Clutch> clutches, List<Integer> sleepers, List<Integer> lairs) {

    public EggHunt {
        clutches = List.copyOf(clutches);
        sleepers = List.copyOf(sleepers);
        lairs = List.copyOf(lairs);
        if (clutches.isEmpty() || sleepers.isEmpty() || lairs.isEmpty()) {
            throw new IllegalArgumentException("An egg hunt needs eggs, sleepers and lairs: " + eggId);
        }
    }

    /** Une sous-zone et le nombre d'œufs qu'on y sème, un au plus par carte. */
    public record Clutch(List<Integer> maps, int eggs) {

        public Clutch {
            maps = List.copyOf(Objects.requireNonNull(maps, "maps"));
            if (eggs <= 0) {
                throw new IllegalArgumentException("A clutch needs eggs: " + eggs);
            }
        }
    }
}
