package fr.emu129.domain.merchant;

import java.util.Objects;

import fr.emu129.domain.item.Item;

/**
 * Des exemplaires identiques dans le magasin d'un personnage.
 *
 * @param unitPrice prix d'un exemplaire
 */
public record ShopItem(Item item, long unitPrice) {

    public static final long MAX_UNIT_PRICE = 1_000_000_000L;

    public ShopItem {
        Objects.requireNonNull(item, "item");
        if (unitPrice <= 0 || unitPrice > MAX_UNIT_PRICE) {
            throw new IllegalArgumentException("Invalid price " + unitPrice);
        }
    }

    public long priceOf(int quantity) {
        return Math.multiplyExact(unitPrice, quantity);
    }
}
