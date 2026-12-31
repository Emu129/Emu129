package fr.emu129.application.service.shop;

import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;

import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.application.service.exchange.OgrineSales;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.item.ItemTemplate;

/** Les vendeurs d'objets d'apparat, payés en ogrines. */
public final class CosmeticSales implements OgrineSales {

    private final OgrineTill till;
    private final Set<Integer> sellers;
    private final Prices prices;

    /** @param sellers modèles des PNJ concernés */
    public CosmeticSales(OgrineTill till, Set<Integer> sellers, Prices prices) {
        this.till = Objects.requireNonNull(till, "till");
        this.sellers = Set.copyOf(sellers);
        this.prices = Objects.requireNonNull(prices, "prices");
    }

    /**
     * Un objet a son propre prix, ou celui de sa gamme : son ancien prix en kamas la donne, seule trace de sa rareté dans le jeu.
     *
     * @param simple    objet donné, ou vendu quelques kamas
     * @param sought    objet vendu à partir de {@value #SOUGHT_KAMAS} kamas
     * @param rarest    objet vendu à partir de {@value #RAREST_KAMAS} kamas
     * @param perItem   prix propre à un objet, par numéro de modèle
     */
    public record Prices(int simple, int sought, int rarest, Map<Integer, Integer> perItem) {

        static final int SOUGHT_KAMAS = 10;
        static final int RAREST_KAMAS = 1_000;

        public Prices {
            perItem = Map.copyOf(perItem);
            if (simple <= 0 || sought <= 0 || rarest <= 0 || perItem.values().stream().anyMatch(price -> price <= 0)) {
                throw new IllegalArgumentException("A cosmetic item is never free");
            }
        }

        int of(ItemTemplate item) {
            int byRange = item.price() >= RAREST_KAMAS ? rarest : item.price() >= SOUGHT_KAMAS ? sought : simple;
            return perItem.getOrDefault(item.id(), byRange);
        }
    }

    @Override
    public OptionalInt priceOf(int npcTemplateId, ItemTemplate item) {
        return sellers.contains(npcTemplateId) ? OptionalInt.of(prices.of(item)) : OptionalInt.empty();
    }

    @Override
    public long balance(AccountId accountId) {
        return till.balance(accountId);
    }

    @Override
    public boolean pay(AccountId accountId, long price, String detail, Runnable delivery) {
        String shown = detail.substring(0, Math.min(detail.length(), OgrineMovement.MAX_DETAIL_LENGTH));
        return till.sell(accountId, price, OgrineReason.COSMETIC, shown, delivery);
    }
}
