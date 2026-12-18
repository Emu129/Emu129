package fr.emu129.domain.mount;

/** Identifiant d'une dragodinde, celui que porte son certificat (effet 995). */
public record MountId(long value) {

    public MountId {
        if (value <= 0) {
            throw new IllegalArgumentException("Mount id must be positive: " + value);
        }
    }
}
