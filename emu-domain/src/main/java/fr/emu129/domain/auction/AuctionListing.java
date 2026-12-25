package fr.emu129.domain.auction;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemTemplate;

/**
 * Un lot en vente : 1, 10 ou 100 exemplaires identiques, pour un prix unique.
 *
 * @param houseMapId carte de l'hôtel de vente
 * @param price      prix du lot entier
 */
public record AuctionListing(long id, int houseMapId, AccountId seller, ItemTemplate template,
                             List<ItemEffect> effects, LotSize lot, long price, Instant expiresAt) {

    public AuctionListing {
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(template, "template");
        effects = List.copyOf(effects);
        Objects.requireNonNull(lot, "lot");
        Objects.requireNonNull(expiresAt, "expiresAt");
        if (price <= 0) {
            throw new IllegalArgumentException("Invalid price " + price);
        }
    }

    /** Le même lot, avec l'identifiant que lui donne la sauvegarde. */
    public AuctionListing withId(long newId) {
        return new AuctionListing(newId, houseMapId, seller, template, effects, lot, price, expiresAt);
    }
}
