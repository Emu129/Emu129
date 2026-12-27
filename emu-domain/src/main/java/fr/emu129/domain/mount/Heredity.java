package fr.emu129.domain.mount;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

/** Le hasard des naissances : nombre de petits et capacités. Leur race vient des {@link MountCrossings}. */
public final class Heredity {

    /** Sur 17 portées, une compte deux petits de plus et six un de plus. */
    private static final int LITTER_DRAWS = 17;
    private static final int TWINS_DRAWS = 6;
    /** Un petit sur 21 naît avec une capacité que ses parents n'ont pas forcément. */
    private static final int NEW_ABILITY_ONE_IN = 21;
    /** Un petit sur 11 reçoit une capacité de ses parents ; deux avec un parent prédisposé génétique. */
    private static final int INHERITED_ABILITY_ONE_IN = 11;

    private Heredity() {
    }

    /** De un à trois petits ; un de plus avec un parent reproducteur, et le double de cela avec deux. */
    public static int drawLitter(MountParent father, MountParent mother, RandomGenerator random) {
        int drawn = random.nextInt(LITTER_DRAWS);
        int size = 1;
        if (drawn == 0) {
            size = 3;
        } else if (drawn <= TWINS_DRAWS) {
            size = 2;
        }
        boolean prolificFather = father.has(MountAbility.PROLIFIC);
        boolean prolificMother = mother.has(MountAbility.PROLIFIC);
        if (prolificFather && prolificMother) {
            return (size + 1) * 2;
        }
        return prolificFather || prolificMother ? size + 1 : size;
    }

    /** Capacités d'un petit. « Caméléone » ne s'obtient pas par hasard, seulement d'un parent. */
    public static Set<MountAbility> drawAbilities(MountParent father, MountParent mother, RandomGenerator random) {
        Set<MountAbility> abilities = EnumSet.noneOf(MountAbility.class);
        if (random.nextInt(NEW_ABILITY_ONE_IN) == 0) {
            abilities.add(MountAbility.values()[random.nextInt(MountAbility.CHAMELEON.ordinal())]);
        }
        List<MountAbility> inheritable = Stream.concat(father.abilities().stream(), mother.abilities().stream())
                .sorted().toList();
        int chances = father.has(MountAbility.GENETIC) || mother.has(MountAbility.GENETIC) ? 2 : 1;
        if (!inheritable.isEmpty() && random.nextInt(INHERITED_ABILITY_ONE_IN) < chances) {
            abilities.add(inheritable.get(random.nextInt(inheritable.size())));
        }
        return abilities;
    }
}
