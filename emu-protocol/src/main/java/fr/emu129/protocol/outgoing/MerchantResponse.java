package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Mode marchand : son propre magasin et l'étal des autres. */
public sealed interface MerchantResponse extends ServerMessage {

    /** ECK6| : le joueur peut garnir son magasin. */
    record ShopOpened() implements MerchantResponse {
        @Override
        public String encode() {
            return "ECK6|";
        }
    }

    /** ECK4|marchand : l'étal d'un marchand s'ouvre. */
    record StandOpened(long merchantId) implements MerchantResponse {
        @Override
        public String encode() {
            return "ECK4|" + merchantId;
        }
    }

    /** Un objet d'un magasin, avec le prix d'un exemplaire. */
    record ShopItemView(ItemView item, long unitPrice) {

        public ShopItemView {
            Objects.requireNonNull(item, "item");
        }

        private String encode(char separator) {
            return "" + item.id() + separator + item.quantity() + separator + item.templateId() + separator
                    + ItemView.encodeEffects(item.effects()) + separator + unitPrice;
        }
    }

    /**
     * EL objet;quantité;modèle;effets;prix|… : tout ce que contient le magasin. Le client lit toujours au moins un
     * objet : un magasin vide envoie l'objet {@link #EMPTY_SHOP_ITEM_ID}, à retirer ensuite avec EiK-.
     */
    record ShopContent(List<ShopItemView> items) implements MerchantResponse {

        public static final long EMPTY_SHOP_ITEM_ID = 0;

        public ShopContent {
            items = List.copyOf(items);
        }

        @Override
        public String encode() {
            if (items.isEmpty()) {
                return "EL" + EMPTY_SHOP_ITEM_ID + ";0;0;;0";
            }
            return "EL" + items.stream().map(item -> item.encode(';')).collect(Collectors.joining("|"));
        }
    }

    /** EiK+objet|quantité|modèle|effets|prix : un objet du magasin apparaît ou change. */
    record ShopItemChanged(ShopItemView item) implements MerchantResponse {

        public ShopItemChanged {
            Objects.requireNonNull(item, "item");
        }

        @Override
        public String encode() {
            return "EiK+" + item.encode('|');
        }
    }

    /** EiK-objet : un objet quitte le magasin. */
    record ShopItemRemoved(long itemId) implements MerchantResponse {
        @Override
        public String encode() {
            return "EiK-" + itemId;
        }
    }

    /** Eq valeur|taxe en millièmes|à payer : le client demande confirmation avant le mode marchand. */
    record StandQuote(long value, int taxPerThousand, long tax) implements MerchantResponse {
        @Override
        public String encode() {
            return "Eq" + value + '|' + taxPerThousand + '|' + tax;
        }
    }
}
