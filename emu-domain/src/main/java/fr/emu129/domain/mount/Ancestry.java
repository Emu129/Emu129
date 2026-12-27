package fr.emu129.domain.mount;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Les races des quatorze ancêtres d'une dragodinde, dans l'ordre où le client les montre : père et mère, puis leurs
 * parents (ceux du père d'abord), puis leurs grands-parents. Zéro pour un ancêtre inconnu.
 */
public record Ancestry(List<Integer> races) {

    public static final int SIZE = 14;
    public static final Ancestry UNKNOWN = new Ancestry(Collections.nCopies(SIZE, 0));

    private static final int PARENTS = 2;
    private static final int GRANDPARENTS = 4;
    /** Poids d'un ancêtre dans l'hérédité, selon son éloignement. */
    private static final int PARENT_WEIGHT = 25;
    private static final int GRANDPARENT_WEIGHT = 10;
    private static final int DISTANT_WEIGHT = 1;

    public Ancestry {
        races = List.copyOf(races);
        if (races.size() != SIZE) {
            throw new IllegalArgumentException("Expected " + SIZE + " ancestors: " + races);
        }
    }

    /** Les ancêtres d'un petit de ces deux parents. */
    public static Ancestry ofChild(int father, Ancestry fatherAncestry, int mother, Ancestry motherAncestry) {
        List<Integer> ancestors = new ArrayList<>(SIZE);
        ancestors.add(father);
        ancestors.add(mother);
        ancestors.addAll(fatherAncestry.races().subList(0, PARENTS));
        ancestors.addAll(motherAncestry.races().subList(0, PARENTS));
        ancestors.addAll(fatherAncestry.races().subList(PARENTS, PARENTS + GRANDPARENTS));
        ancestors.addAll(motherAncestry.races().subList(PARENTS, PARENTS + GRANDPARENTS));
        return new Ancestry(ancestors);
    }

    static int weightOf(int position) {
        if (position < PARENTS) {
            return PARENT_WEIGHT;
        }
        return position < PARENTS + GRANDPARENTS ? GRANDPARENT_WEIGHT : DISTANT_WEIGHT;
    }
}
