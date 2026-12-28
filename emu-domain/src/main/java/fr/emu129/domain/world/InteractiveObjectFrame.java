package fr.emu129.domain.world;

/**
 * Image d'un objet du décor (un puits qui s'épuise, une porte…), numérotée comme dans les dessins du client.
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
    REFILLING(5),
    /** Une porte s'ouvre, puis reste ouverte. */
    OPENING(2),
    OPEN(3),
    /** Une porte se referme (animation qui se termine sur l'image fermée). */
    CLOSING(4),
    /** Un levier actionné : ceux du labyrinthe, puis ceux qui s'abaissent. */
    PULLED(2),
    PULLED_DOWN(7),
    /** La cloche de la machine de force monte, puis redescend. */
    STRUCK(3);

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
