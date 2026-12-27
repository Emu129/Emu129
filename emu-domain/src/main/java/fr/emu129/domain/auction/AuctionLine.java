package fr.emu129.domain.auction;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemTemplate;

/**
 * Une ligne de la fenêtre d'achat : des exemplaires identiques, et le lot le moins cher de chaque taille.
 *
 * @param id      numéro de la ligne, que le client renvoie pour acheter
 * @param prices  prix du lot le moins cher ; une taille absente n'est pas en vente
 * @param ownLots tailles dont le meilleur prix est celui d'un lot du joueur qui regarde
 */
public record AuctionLine(int id, ItemTemplate template, List<ItemEffect> effects, Map<LotSize, Long> prices,
                          Set<LotSize> ownLots) {

    public AuctionLine {
        Objects.requireNonNull(template, "template");
        effects = List.copyOf(effects);
        prices = Map.copyOf(prices);
        ownLots = Set.copyOf(ownLots);
    }

    public Optional<Long> priceOf(LotSize lot) {
        return Optional.ofNullable(prices.get(lot));
    }
}
