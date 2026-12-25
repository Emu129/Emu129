package fr.emu129.application.port.out;

import java.util.Objects;

import fr.emu129.domain.auction.AuctionLine;
import fr.emu129.domain.auction.AuctionNotice;

/** Ce qui change dans un hôtel de vente pour un joueur qui le consulte, ou pour le vendeur d'un lot. */
public sealed interface AuctionEvent {

    /** Un premier lot de ce modèle est en vente. */
    record TemplateAppeared(int templateId) implements AuctionEvent {
    }

    /** Le dernier lot de ce modèle est parti. */
    record TemplateDisappeared(int templateId) implements AuctionEvent {
    }

    /** Une ligne apparaît, ou ses prix changent. */
    record LineChanged(AuctionLine line) implements AuctionEvent {
        public LineChanged {
            Objects.requireNonNull(line, "line");
        }
    }

    record LineRemoved(int lineId) implements AuctionEvent {
    }

    /** Un lot quitte la liste des ventes du joueur. */
    record ListingRemoved(long listingId) implements AuctionEvent {
    }

    /** Un lot du joueur est vendu, ou a expiré, pendant qu'il est en jeu. */
    record ListingEnded(AuctionNotice notice) implements AuctionEvent {
        public ListingEnded {
            Objects.requireNonNull(notice, "notice");
        }
    }
}
