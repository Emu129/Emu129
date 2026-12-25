package fr.emu129.application.port.in.exchange;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import fr.emu129.domain.auction.AuctionLine;
import fr.emu129.domain.auction.AuctionListing;
import fr.emu129.domain.auction.AuctionNotice;
import fr.emu129.domain.character.CharacterId;

/** Hôtels de vente : consulter, mettre en vente, acheter. */
public interface AuctionUseCase {

    /** Ouvre la fenêtre d'achat ou de vente ; un joueur qui a déjà l'une des deux passe à l'autre. */
    AuctionOpening open(CharacterId characterId, int npcActorId, boolean selling);

    /**
     * Met un lot en vente, contre la taxe.
     *
     * @param lotRank taille du lot, numérotée par le client de 1 à 3
     * @param price   prix du lot entier
     */
    SaleOutcome sell(CharacterId characterId, long itemId, int lotRank, long price);

    /** Reprend un de ses lots dans son sac ; la taxe n'est pas rendue. */
    WithdrawalOutcome withdraw(CharacterId characterId, long listingId);

    /** Modèles de ce type en vente ; vide hors de la fenêtre d'achat ou si l'hôtel ne prend pas ce type. */
    Optional<List<Integer>> browseType(CharacterId characterId, int itemTypeId);

    /** Lignes de ce modèle ; vide hors de la fenêtre d'achat ou si l'hôtel ne prend pas son type. */
    Optional<List<AuctionLine>> browseTemplate(CharacterId characterId, int templateId);

    /** Prix moyen d'un exemplaire dans l'hôtel ; vide sans vente récente. */
    OptionalLong averagePrice(CharacterId characterId, int templateId);

    /** Achète le lot le moins cher d'une ligne, au prix que le joueur a vu et accepté. */
    PurchaseOutcome buy(CharacterId characterId, int lineId, int lotRank, long price);

    /** Ce que ses lots sont devenus pendant que le joueur était hors jeu ; ne le dit qu'une fois. */
    List<AuctionNotice> takeNotices(CharacterId characterId);

    /** Rend à la banque de leur vendeur les lots restés invendus trop longtemps ; renvoie leur nombre. */
    int returnExpiredListings();

    sealed interface SaleOutcome {

        record Listed(AuctionListing listing) implements SaleOutcome {
            public Listed {
                Objects.requireNonNull(listing, "listing");
            }
        }

        record Refused(SaleRefusal reason) implements SaleOutcome {
            public Refused {
                Objects.requireNonNull(reason, "reason");
            }
        }
    }

    enum SaleRefusal {
        /** Le joueur n'est pas dans la fenêtre de vente. */
        NOT_SELLING,
        /** Objet absent du sac ou en trop petit nombre, lot ou prix impossible. */
        INVALID,
        /** L'hôtel ne prend pas ce type d'objet, ou l'objet est de trop haut niveau. */
        NOT_ACCEPTED,
        TOO_MANY_LISTINGS,
        TAX_TOO_HIGH
    }

    enum WithdrawalOutcome { NOT_SELLING, WITHDRAWN, UNKNOWN_LISTING }

    enum PurchaseOutcome { BOUGHT, NOT_BUYING, NO_LONGER_AVAILABLE, NOT_ENOUGH_KAMAS }
}
