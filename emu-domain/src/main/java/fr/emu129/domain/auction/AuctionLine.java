package fr.emu129.domain.auction;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemTemplate;

/**
 * Une ligne de la fenêtre d'achat : des exemplaires identiques, et le lot le moins cher de chaque taille.
 *
 * @param id     numéro de la ligne, que le client renvoie pour acheter
 * @param prices prix du lot le moins cher ; une taille absente n'est pas en vente
 */
public record AuctionLine(int id, ItemTemplate template, List<ItemEffect> effects, Map<LotSize, Long> prices) {

    public AuctionLine {
        Objects.requireNonNull(template, "template");
        effects = List.copyOf(effects);
        prices = Map.copyOf(prices);
    }

    public Optional<Long> priceOf(LotSize lot) {
        return Optional.ofNullable(prices.get(lot));
    }
}
