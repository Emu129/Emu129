package fr.emu129.domain.alignment;

/** Ce que le déshonneur interdit, à partir de combien de points, comme l'annonce le client. */
public enum Sanction {
    BANK(1),
    ALIGNMENT_CHANNEL(1),
    PRISM(1),
    ZAAPI(2),
    ZAAP(3),
    MERCHANT(4),
    AUCTION_HOUSE(5),
    MOUNT_PARK(5);

    private final int disgrace;

    Sanction(int disgrace) {
        this.disgrace = disgrace;
    }

    public boolean appliesTo(Allegiance allegiance) {
        return allegiance.disgrace() >= disgrace;
    }
}
