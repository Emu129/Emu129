package fr.emu129.application.port.out;

import java.util.Objects;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.merchant.Shop;

/** Les échanges : entre joueurs, avec la banque, un marchand ou l'hôtel des ventes. */
public sealed interface ExchangeNotification extends GameNotification {

    /** Un joueur propose un échange à un autre ; les deux le voient. */
    record TradeRequested(CharacterId initiator, CharacterId target) implements ExchangeNotification {
        public TradeRequested {
            Objects.requireNonNull(initiator, "initiator");
            Objects.requireNonNull(target, "target");
        }
    }

    /** La demande est acceptée : la table d'échange s'ouvre. */
    record TradeOpened() implements ExchangeNotification {
    }

    /**
     * Des exemplaires d'un objet sont posés sur la table, ou repris (quantité 0).
     *
     * @param own      objet du joueur lui-même ; sinon de l'autre joueur, qui doit le voir en entier
     * @param quantity exemplaires désormais sur la table
     */
    record TradeItemChanged(boolean own, Item item, int quantity) implements ExchangeNotification {
        public TradeItemChanged {
            Objects.requireNonNull(item, "item");
        }
    }

    /** Kamas posés sur la table par le joueur lui-même ou par l'autre. */
    record TradeKamasChanged(boolean own, long kamas) implements ExchangeNotification {
    }

    /** Un des deux joueurs valide ou dévalide l'échange. */
    record TradeReadinessChanged(CharacterId characterId, boolean ready) implements ExchangeNotification {
        public TradeReadinessChanged {
            Objects.requireNonNull(characterId, "characterId");
        }
    }

    /** Fin du commerce (étal ou échange) ; completed si l'échange a eu lieu. */
    record ExchangeClosed(boolean completed) implements ExchangeNotification {
    }

    /** Un objet du coffre en banque apparaît ou change de quantité : son état complet. */
    record BankItemChanged(Item item) implements ExchangeNotification {
        public BankItemChanged {
            Objects.requireNonNull(item, "item");
        }
    }

    /** Un objet quitte le coffre en banque. */
    record BankItemRemoved(ItemId itemId) implements ExchangeNotification {
        public BankItemRemoved {
            Objects.requireNonNull(itemId, "itemId");
        }
    }

    /** Kamas désormais dans le coffre en banque. */
    record BankKamasChanged(long kamas) implements ExchangeNotification {
    }

    /** Les ogrines de son compte, qu'un vendeur lui demande. */
    record OgrinesChanged(long balance) implements ExchangeNotification {
    }

    /** Ce qu'il reste à l'étal que le joueur consulte. */
    record MerchantShopChanged(Shop shop) implements ExchangeNotification {
        public MerchantShopChanged {
            Objects.requireNonNull(shop, "shop");
        }
    }

    /** Hôtels de vente : voir {@link AuctionEvent}. */
    record AuctionChanged(AuctionEvent event) implements ExchangeNotification {
        public AuctionChanged {
            Objects.requireNonNull(event, "event");
        }
    }

    /** La table de troc de ce PNJ s'ouvre. */
    record BarterOpened(int npcActorId) implements ExchangeNotification {
    }

    /** Le PNJ accepte ce que le joueur a posé sur la table, ou ne l'accepte plus. */
    record BarterReadinessChanged(int npcActorId, boolean ready) implements ExchangeNotification {
    }
}
