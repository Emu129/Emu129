package fr.emu129.application.service.bot;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import fr.emu129.application.port.out.AuctionRepository;
import fr.emu129.domain.auction.AuctionHouse;
import fr.emu129.domain.item.ItemTemplate;

/**
 * Ce que vaut un objet aux yeux d'un bot : le prix moyen des dernières ventes, tant qu'il reste crédible pour un objet de ce
 * niveau. Deux comptes complices ne peuvent donc pas fixer un prix absurde.
 */
final class BotPrices {

    private static final Duration PERIOD = Duration.ofDays(30);
    private static final int CHEAPEST_PART = 3;
    private static final int DEAREST_TIMES = 30;
    private static final double LEVEL_POWER = 1.5;
    private static final int RESOURCE_FACTOR = 2;
    private static final int EQUIPMENT_FACTOR = 10;
    private static final int MIN_PRICE = 5;

    private final AuctionRepository auctions;

    BotPrices(AuctionRepository auctions) {
        this.auctions = Objects.requireNonNull(auctions, "auctions");
    }

    /** Le prix d'un exemplaire. */
    long fairPrice(AuctionHouse house, ItemTemplate template, Instant now) {
        long usual = usualPrice(template);
        return auctions.averageUnitPrice(house.mapId(), template.id(), now.minus(PERIOD)).stream()
                .map(average -> Math.clamp(average, Math.max(1, usual / CHEAPEST_PART), usual * DEAREST_TIMES))
                .findFirst().orElse(usual);
    }

    /** Sans vente connue. Le prix des marchands ne suffit pas : presque toutes les ressources y valent un kama. */
    static long usualPrice(ItemTemplate template) {
        int factor = template.superType().isEquipment() ? EQUIPMENT_FACTOR : RESOURCE_FACTOR;
        return Math.max(template.price(), MIN_PRICE + Math.round(factor * Math.pow(template.level(), LEVEL_POWER)));
    }
}
