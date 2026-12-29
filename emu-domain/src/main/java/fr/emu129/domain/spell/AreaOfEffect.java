package fr.emu129.domain.spell;

/**
 * Zone touchée par un effet, comme le client 1.29.1 la décrit.
 *
 * @param shape forme du client : P point, C cercle, L ligne, X croix, T ligne perpendiculaire, O anneau, D damier…
 * @param size  taille en cases, 0 pour la seule case visée
 */
public record AreaOfEffect(char shape, int size) {

    public static final AreaOfEffect SINGLE_CELL = new AreaOfEffect('P', 0);

    public AreaOfEffect {
        if (size < 0) {
            throw new IllegalArgumentException("Negative area size " + size);
        }
    }

    /** « C2 », comme on l'écrit couramment. */
    @Override
    public String toString() {
        return String.valueOf(shape) + size;
    }
}
