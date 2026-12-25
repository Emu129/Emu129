package fr.emu129.domain.auction;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;

import fr.emu129.domain.item.ItemTemplate;

/**
 * Un hôtel de vente : le marché d'une carte, tenu par un vendeur.
 *
 * @param npcTemplateId modèle du vendeur
 * @param itemTypes     types d'objets acceptés
 * @param taxPercent    part du prix demandé payée à la mise en vente, jamais remboursée
 * @param maxItemLevel  niveau maximal des objets
 * @param maxListings   ventes simultanées d'un compte dans cet hôtel
 * @param listingTime   au-delà, un lot invendu retourne à la banque de son vendeur
 */
public record AuctionHouse(int mapId, int npcTemplateId, Set<Integer> itemTypes, int taxPercent, int maxItemLevel,
                           int maxListings, Duration listingTime) {

    private static final double PERCENT = 100.0;

    public AuctionHouse {
        itemTypes = Set.copyOf(itemTypes);
        Objects.requireNonNull(listingTime, "listingTime");
        if (taxPercent < 0 || maxListings <= 0 || listingTime.isNegative()) {
            throw new IllegalArgumentException("Invalid auction house on map " + mapId);
        }
    }

    /** Taxe de mise en vente, calculée comme le client l'affiche : arrondie, au moins un kama. */
    public long taxOn(long price) {
        return taxPercent == 0 ? 0 : Math.max(1, Math.round(price * taxPercent / PERCENT));
    }

    public boolean acceptsType(ItemTemplate template) {
        return itemTypes.contains(template.typeId());
    }

    public boolean acceptsLevel(ItemTemplate template) {
        return template.level() <= maxItemLevel;
    }
}
