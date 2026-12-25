package fr.emu129.domain.merchant;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;

/** Le magasin d'un personnage : ce qu'il vend quand il passe en mode marchand. */
public record Shop(List<ShopItem> items) {

    /** Sortes d'objets différentes qu'un magasin peut contenir. */
    public static final int MAX_ITEMS = 20;
    /** Taxe du mode marchand, en millièmes de la valeur du magasin. */
    public static final int TAX_PER_THOUSAND = 1;
    private static final double THOUSAND = 1000.0;

    public Shop {
        items = List.copyOf(items);
    }

    public Optional<ShopItem> find(ItemId id) {
        return items.stream().filter(found -> found.item().id().equals(id)).findFirst();
    }

    /** Ce qui s'empile avec ces exemplaires, s'il y en a déjà. */
    public Optional<ShopItem> stackFor(ItemTemplate template, List<ItemEffect> effects) {
        return items.stream().filter(found -> found.item().stacksWith(template, effects)).findFirst();
    }

    /** Somme des prix de tout ce qui est en vente. */
    public long value() {
        return items.stream().mapToLong(found -> found.priceOf(found.item().quantity())).sum();
    }

    /** Taxe payée pour passer en mode marchand : arrondie, au moins un kama. */
    public long tax() {
        return Math.max(1, Math.round(value() * TAX_PER_THOUSAND / THOUSAND));
    }
}
