package fr.emu129.domain.mount;

import java.util.Optional;

/** Capacités d'une dragodinde, dans l'ordre du client (fichier rides, RIA, à partir de 1). */
public enum MountAbility {
    /** Deux fois plus d'énergie, regagnée deux fois plus vite. */
    TIRELESS("Infatigable"),
    /** Porte plus d'objets à chaque niveau. */
    CARRIER("Porteuse"),
    /** A des portées plus nombreuses. */
    PROLIFIC("Reproductrice"),
    /** Gagne deux fois plus d'expérience. */
    WISE("Sage"),
    /** Gagne deux fois plus vite de l'endurance. */
    ENDURING("Endurante"),
    /** Gagne deux fois plus vite de l'amour. */
    LOVING("Amoureuse"),
    /** Grandit deux fois plus vite. */
    PRECOCIOUS("Précoce"),
    /** Transmet plus souvent sa propre race et ses capacités. */
    GENETIC("Prédisposée génétique"),
    /** Prend les couleurs de son cavalier. */
    CHAMELEON("Caméléone");

    private final String label;

    MountAbility(String label) {
        this.label = label;
    }

    public int id() {
        return ordinal() + 1;
    }

    public String label() {
        return label;
    }

    public static Optional<MountAbility> fromId(int id) {
        return id >= 1 && id <= values().length ? Optional.of(values()[id - 1]) : Optional.empty();
    }
}
