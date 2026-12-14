package fr.emu129.domain.social;

/**
 * Attitudes connues d'un personnage : le bit {@code n - 1} correspond à l'attitude {@code n}
 * (1 s'asseoir, 2 saluer, 3 applaudir…), dont le nom est dans le fichier lang « emotes » du client.
 */
public record Emotes(long mask) {

    /** Celles d'un nouveau personnage en 1.29.1. */
    public static final Emotes STARTING = new Emotes(7_667_711L);

    private static final int MAX_EMOTE = 64;

    public boolean knows(int emoteId) {
        return emoteId >= 1 && emoteId <= MAX_EMOTE && (mask >> (emoteId - 1) & 1L) == 1L;
    }
}
