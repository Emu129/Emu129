package fr.emu129.domain.world;

/**
 * Image d'un objet interactif qui s'épuise (un puits), numérotée comme dans les dessins du client.
 * Un objet plein n'a pas besoin d'être annoncé : c'est l'image par défaut de la carte.
 */
public enum InteractiveObjectFrame {

    /** Plein, prêt à servir. */
    FULL(1),
    /** En train de se vider (animation pendant qu'on s'en sert). */
    EMPTYING(2),
    /** Vide, en attendant de se remplir. */
    EMPTY(3),
    /** En train de se remplir (animation qui se termine sur l'image pleine). */
    REFILLING(5);

    private final int frame;

    InteractiveObjectFrame(int frame) {
        this.frame = frame;
    }

    public int frame() {
        return frame;
    }

    /** Le joueur peut cliquer dessus : il est plein, ou le redevient. */
    public boolean usable() {
        return this == FULL || this == REFILLING;
    }
}
