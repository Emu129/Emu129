package fr.emu129.domain.auction;

import java.util.Objects;

/**
 * Ce qu'est devenu un lot pendant que son vendeur était hors jeu.
 *
 * @param price kamas versés à sa banque ; 0 si le lot a expiré
 */
public record AuctionNotice(Kind kind, int templateId, int quantity, long price) {

    public enum Kind { SOLD, EXPIRED }

    public AuctionNotice {
        Objects.requireNonNull(kind, "kind");
    }

    public static AuctionNotice sold(AuctionListing listing) {
        return new AuctionNotice(Kind.SOLD, listing.template().id(), listing.lot().quantity(), listing.price());
    }

    public static AuctionNotice expired(AuctionListing listing) {
        return new AuctionNotice(Kind.EXPIRED, listing.template().id(), listing.lot().quantity(), 0);
    }
}
