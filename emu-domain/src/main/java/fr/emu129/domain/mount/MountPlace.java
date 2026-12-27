package fr.emu129.domain.mount;

/** Où se trouve une dragodinde. */
public enum MountPlace {
    /** Équipée par son propriétaire, qui peut la chevaucher. */
    EQUIPPED,
    /** À l'étable d'un enclos. */
    STABLE,
    /** En liberté dans un enclos, où tout le monde la voit. */
    PARK,
    /** Rangée dans un certificat, un objet qui peut s'échanger. */
    CERTIFICATE
}
