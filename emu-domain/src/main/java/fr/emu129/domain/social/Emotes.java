package fr.emu129.domain.social;

import java.util.Collection;

/**
 * Attitudes connues d'un personnage : le bit {@code n - 1} correspond à l'attitude {@code n}
 * (1 s'asseoir, 2 saluer, 3 applaudir…), dont le nom est dans le fichier lang « emotes » du client.
 */
public record Emotes(long mask) {

    /** Celle d'un nouveau personnage : s'asseoir. Les autres s'apprennent en jeu. */
    public static final Emotes STARTING = new Emotes(1L);

    /** L'aura de puissance, que tous ont à partir du niveau 100. */
    public static final int POWER_AURA = 22;
    public static final int POWER_AURA_LEVEL = 100;

    /** Dernière attitude du client 1.29.1 : l'aura vampyrique. */
    public static final int LAST_OF_CLIENT = 23;

    private static final int MAX_EMOTE = 64;

    public static boolean exists(int emoteId) {
        return emoteId >= 1 && emoteId <= MAX_EMOTE;
    }

    public boolean knows(int emoteId) {
        return exists(emoteId) && (mask >> (emoteId - 1) & 1L) == 1L;
    }

    /** Ces attitudes, et celles-ci en plus. */
    public Emotes with(Collection<Integer> emoteIds) {
        long all = mask;
        for (int emoteId : emoteIds) {
            if (!exists(emoteId)) {
                throw new IllegalArgumentException("Invalid emote: " + emoteId);
            }
            all |= 1L << (emoteId - 1);
        }
        return new Emotes(all);
    }
}
