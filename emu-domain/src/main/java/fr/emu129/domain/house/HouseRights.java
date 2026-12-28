package fr.emu129.domain.house;

import java.util.Arrays;

/** Les droits d'une maison de guilde, dans le format du client : une somme de bits. */
public record HouseRights(int mask) {

    public static final HouseRights NONE = new HouseRights(0);
    private static final int KNOWN = Arrays.stream(HouseRight.values()).mapToInt(HouseRight::bit).sum();

    /** Les droits demandés par un client, sans bit inconnu. */
    public static HouseRights granted(int mask) {
        return new HouseRights(mask & KNOWN);
    }

    public boolean allows(HouseRight right) {
        return (mask & right.bit()) != 0;
    }
}
