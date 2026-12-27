package fr.emu129.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.auction.AuctionListing;
import fr.emu129.domain.auction.AuctionNotice;
import fr.emu129.domain.item.ItemTemplate;

/** Lots en vente dans les hôtels, dans la sauvegarde. Un lot au modèle disparu est ignoré. */
public interface AuctionRepository {

    /** Lots de ce modèle dans l'hôtel, du moins cher au plus cher. */
    List<AuctionListing> findByTemplate(int houseMapId, int templateId);

    /** Lots d'un compte dans l'hôtel, du plus ancien au plus récent. */
    List<AuctionListing> findBySeller(int houseMapId, AccountId seller);

    /** Lots d'un compte dans tous les hôtels. */
    List<AuctionListing> findBySeller(AccountId seller);

    Optional<AuctionListing> findById(long listingId);

    /** Modèles dont au moins un lot est en vente dans l'hôtel. */
    List<ItemTemplate> findTemplatesOnSale(int houseMapId);

    /** Lots de tous les hôtels dont le temps de vente est écoulé. */
    List<AuctionListing> findExpired(Instant now);

    /** Enregistre un nouveau lot ; son identifiant est ignoré et remplacé. */
    AuctionListing add(AuctionListing listing);

    void delete(long listingId);

    /** Retient une vente conclue, pour le prix moyen. */
    void recordSale(AuctionListing listing, Instant soldAt);

    /** Prix moyen d'un exemplaire dans les ventes conclues depuis cette date ; vide sans vente. */
    OptionalLong averageUnitPrice(int houseMapId, int templateId, Instant since);

    void addNotice(AccountId seller, AuctionNotice notice);

    /** Ce que ce compte n'a pas encore appris ; ne le rend qu'une fois. */
    List<AuctionNotice> takeNotices(AccountId seller);
}
