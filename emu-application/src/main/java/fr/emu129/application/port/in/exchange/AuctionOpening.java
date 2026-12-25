package fr.emu129.application.port.in.exchange;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.auction.AuctionHouse;
import fr.emu129.domain.auction.AuctionListing;

/** Ouverture d'un hôtel de vente, demandée à son vendeur. */
public sealed interface AuctionOpening {

    /**
     * @param switched vrai si le joueur passe d'une fenêtre de l'hôtel à l'autre : la première doit être fermée
     * @param listings en mode vente, les lots que ce compte a déjà dans l'hôtel
     */
    record Opened(AuctionHouse house, boolean switched, List<AuctionListing> listings) implements AuctionOpening {
        public Opened {
            Objects.requireNonNull(house, "house");
            listings = List.copyOf(listings);
        }
    }

    /** Joueur absent ou occupé, ou aucun hôtel tenu par ce PNJ. */
    record Refused(String reason) implements AuctionOpening {
        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
