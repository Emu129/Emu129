package fr.emu129.domain.exchange;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;

/**
 * Ce qu'un joueur met sur la table d'un échange : des exemplaires de ses objets rangés dans le sac, et des
 * kamas. Rien ne quitte son inventaire avant que les deux joueurs aient validé.
 *
 * @param items exemplaires proposés par objet, dans l'ordre où ils ont été posés
 */
public record TradeOffer(Map<ItemId, Integer> items, long kamas) {

    public static final TradeOffer EMPTY = new TradeOffer(Map.of(), 0);

    public TradeOffer {
        Objects.requireNonNull(items, "items");
        items.forEach((id, quantity) -> {
            Objects.requireNonNull(id, "item id");
            if (quantity == null || quantity <= 0) {
                throw new IllegalArgumentException("Offered quantity must be positive: " + quantity);
            }
        });
        items = Collections.unmodifiableMap(new LinkedHashMap<>(items));
        if (kamas < 0) {
            throw new IllegalArgumentException("Offered kamas cannot be negative: " + kamas);
        }
    }

    public int quantityOf(ItemId id) {
        return items.getOrDefault(id, 0);
    }

    /**
     * Pose des exemplaires en plus, sans jamais dépasser ce que le joueur possède.
     *
     * @param available exemplaires de l'objet dans le sac du joueur
     */
    public TradeOffer adding(ItemId id, int quantity, int available) {
        if (quantity <= 0) {
            return this;
        }
        int total = (int) Math.min((long) quantityOf(id) + quantity, available);
        return withQuantity(id, total);
    }

    /** Reprend des exemplaires ; l'objet quitte la table s'il n'en reste plus. */
    public TradeOffer removing(ItemId id, int quantity) {
        if (quantity <= 0) {
            return this;
        }
        return withQuantity(id, Math.max(0, quantityOf(id) - quantity));
    }

    public TradeOffer withKamas(long amount) {
        return new TradeOffer(items, Math.max(0, amount));
    }

    /** Le joueur a-t-il toujours tout ce qu'il propose, dans son sac ? */
    public boolean isCoveredBy(Inventory inventory, Kamas owned) {
        if (owned.amount() < kamas) {
            return false;
        }
        return items.entrySet().stream().allMatch(offered -> inventory.find(offered.getKey())
                .filter(item -> !item.isEquipped())
                .map(Item::quantity)
                .filter(quantity -> quantity >= offered.getValue())
                .isPresent());
    }

    private TradeOffer withQuantity(ItemId id, int quantity) {
        Map<ItemId, Integer> updated = new LinkedHashMap<>(items);
        if (quantity <= 0) {
            updated.remove(id);
        } else {
            updated.put(id, quantity);
        }
        return new TradeOffer(updated, kamas);
    }
}
