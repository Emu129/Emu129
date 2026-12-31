package fr.emu129.application.service.exchange;

import java.util.OptionalInt;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.item.ItemTemplate;

/** Ce que des PNJ vendent contre les ogrines du compte, au lieu de kamas. */
public interface OgrineSales {

    /** Aucun PNJ n'en demande. */
    OgrineSales NONE = new OgrineSales() {
        @Override
        public OptionalInt priceOf(int npcTemplateId, ItemTemplate item) {
            return OptionalInt.empty();
        }

        @Override
        public long balance(AccountId accountId) {
            return 0;
        }

        @Override
        public boolean pay(AccountId accountId, long price, String detail, Runnable delivery) {
            return false;
        }
    };

    /** @return le prix en ogrines ; vide si ce PNJ vend cet objet en kamas */
    OptionalInt priceOf(int npcTemplateId, ItemTemplate item);

    long balance(AccountId accountId);

    /** @return faux si le compte n'a pas assez d'ogrines : rien n'est débité ni livré */
    boolean pay(AccountId accountId, long price, String detail, Runnable delivery);
}
