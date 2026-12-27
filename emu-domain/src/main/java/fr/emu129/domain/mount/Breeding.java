package fr.emu129.domain.mount;

import java.util.Objects;
import java.util.Optional;

/**
 * Ce qu'il faut savoir d'une dragodinde pour la faire se reproduire.
 *
 * @param reproductions portées qu'elle a mises bas, ou saillies d'un mâle
 */
public record Breeding(boolean castrated, int reproductions, Ancestry ancestry, Optional<Pregnancy> pregnancy) {

    public static final int MAX_REPRODUCTIONS = 20;
    /** Ni ancêtres connus, ni passé. */
    public static final Breeding NONE = new Breeding(false, 0, Ancestry.UNKNOWN, Optional.empty());

    public Breeding {
        Objects.requireNonNull(ancestry, "ancestry");
        Objects.requireNonNull(pregnancy, "pregnancy");
        reproductions = Math.clamp(reproductions, 0, MAX_REPRODUCTIONS);
    }

    /** Un petit qui vient de naître. */
    public static Breeding newborn(Ancestry ancestry) {
        return new Breeding(false, 0, ancestry, Optional.empty());
    }

    boolean possible() {
        return !castrated && reproductions < MAX_REPRODUCTIONS && pregnancy.isEmpty();
    }

    Breeding castrate() {
        return new Breeding(true, reproductions, ancestry, pregnancy);
    }

    Breeding expecting(Pregnancy newPregnancy) {
        return new Breeding(castrated, reproductions, ancestry, Optional.of(newPregnancy));
    }

    /** Une reproduction de plus, et plus de gestation. */
    Breeding onceMore() {
        return new Breeding(castrated, reproductions + 1, ancestry, Optional.empty());
    }
}
