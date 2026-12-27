package fr.emu129.domain.guild;

import java.util.Arrays;

/** Les droits d'un membre, dans le format du client : une somme de bits, 1 pour le meneur. */
public record GuildRights(int mask) {

    private static final int LEADER_BIT = 1;
    private static final int KNOWN = Arrays.stream(GuildRight.values()).mapToInt(GuildRight::bit).sum();

    public static final GuildRights NONE = new GuildRights(0);
    public static final GuildRights LEADER = new GuildRights(LEADER_BIT);
    /** Tous les droits, sans être meneur : ceux d'un meneur qui a laissé sa place. */
    public static final GuildRights EVERYTHING = new GuildRights(KNOWN);

    /** Les droits demandés par un client, sans celui de meneur ni bit inconnu. */
    public static GuildRights granted(int mask) {
        return new GuildRights(mask & KNOWN);
    }

    public boolean allows(GuildRight right) {
        return mask == LEADER_BIT || (mask & right.bit()) != 0;
    }
}
