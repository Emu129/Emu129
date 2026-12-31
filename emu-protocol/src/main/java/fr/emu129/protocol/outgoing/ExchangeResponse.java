package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/** Les échanges : entre joueurs, boutiques, banque et coffres. */
public sealed interface ExchangeResponse extends ServerMessage {

    /** ERK initiateur|invité|1 : un échange est proposé (montré aux deux joueurs). */
    record TradeRequested(long initiatorId, long targetId) implements ExchangeResponse {
        @Override
        public String encode() {
            return "ERK" + initiatorId + '|' + targetId + "|1";
        }
    }

    /** ERE raison : demande d'échange impossible ; E (joueur introuvable), O (occupé). */
    record ExchangeRequestRefused(char reason) implements ExchangeResponse {
        @Override
        public String encode() {
            return "ERE" + reason;
        }
    }

    /** ECK0|PNJ : l'étal d'un PNJ s'ouvre. */
    record ShopOpened(int npcActorId) implements ExchangeResponse {
        @Override
        public String encode() {
            return "ECK0|" + npcActorId;
        }
    }

    /** ECK1 : la table d'échange entre joueurs s'ouvre. */
    record TradeOpened() implements ExchangeResponse {
        @Override
        public String encode() {
            return "ECK1";
        }
    }

    /** ECK2|PNJ : la table de troc d'un PNJ s'ouvre. */
    record BarterOpened(int npcActorId) implements ExchangeResponse {
        @Override
        public String encode() {
            return "ECK2|" + npcActorId;
        }
    }

    /** ECK9|PNJ : la table où un PNJ garde ou ressuscite un familier s'ouvre. */
    record PetTableOpened(int npcActorId) implements ExchangeResponse {
        @Override
        public String encode() {
            return "ECK9|" + npcActorId;
        }
    }

    /** EL modèle;fourchettes|… : ce que vend le PNJ. Contre des jetons, ;jeton;prix en plus (0 : des ogrines). */
    record ShopItems(List<ShopItem> items) implements ExchangeResponse {

        public ShopItems {
            items = List.copyOf(items);
        }

        @Override
        public String encode() {
            StringBuilder text = new StringBuilder("EL");
            for (int i = 0; i < items.size(); i++) {
                if (i > 0) {
                    text.append('|');
                }
                text.append(items.get(i).templateId()).append(';')
                        .append(ItemView.encodeEffects(items.get(i).effects()));
                if (items.get(i).token().isPresent()) {
                    text.append(';').append(items.get(i).token().getAsInt()).append(';').append(items.get(i).price());
                }
            }
            return text.toString();
        }

        /**
         * Un objet de l'étal, avec les fourchettes de ses effets.
         *
         * @param token objet qui sert de monnaie ; vide pour des kamas, dont le client connaît déjà le prix
         */
        public record ShopItem(int templateId, List<ItemView.Effect> effects, OptionalInt token, int price) {
            public ShopItem {
                effects = List.copyOf(effects);
                Objects.requireNonNull(token, "token");
            }
        }
    }

    /** EO montant : les ogrines du compte, avant l'étal d'un vendeur qui en demande et après chaque achat (ajout d'Emu129). */
    record OgrineBalance(long ogrines) implements ExchangeResponse {
        @Override
        public String encode() {
            return "EO" + ogrines;
        }
    }

    /** EBK : achat réussi ; EBE : achat refusé. */
    record ShopBought(boolean done) implements ExchangeResponse {
        @Override
        public String encode() {
            return done ? "EBK" : "EBE";
        }
    }

    /** ESK : vente réussie ; ESE : vente refusée. */
    record ShopSold(boolean done) implements ExchangeResponse {
        @Override
        public String encode() {
            return done ? "ESK" : "ESE";
        }
    }

    /**
     * EMKO+objet|quantité (le sien) ou EmKO+objet|quantité|modèle|effets (celui de l'autre joueur) ; EMKO-objet
     * ou EmKO-objet quand il quitte la table.
     */
    record TradeItemChanged(boolean own, ItemView item, int quantity) implements ExchangeResponse {
        public TradeItemChanged {
            Objects.requireNonNull(item, "item");
        }

        @Override
        public String encode() {
            String prefix = own ? "EMKO" : "EmKO";
            if (quantity <= 0) {
                return prefix + '-' + item.id();
            }
            return prefix + '+' + item.id() + '|' + quantity
                    + (own ? "" : "|" + item.templateId() + '|' + ItemView.encodeEffects(item.effects()));
        }
    }

    /** EMKG montant (les siens) ou EmKG montant (ceux de l'autre joueur) : kamas sur la table. */
    record TradeKamasChanged(boolean own, long kamas) implements ExchangeResponse {
        @Override
        public String encode() {
            return (own ? "EMKG" : "EmKG") + kamas;
        }
    }

    /** EK1joueur ou EK0joueur : un joueur valide ou dévalide l'échange. */
    record TradeReadinessChanged(long characterId, boolean ready) implements ExchangeResponse {
        @Override
        public String encode() {
            return "EK" + (ready ? '1' : '0') + characterId;
        }
    }

    /** EVa : échange conclu ; EV : étal fermé, échange refusé ou annulé. */
    record ExchangeClosed(boolean completed) implements ExchangeResponse {
        @Override
        public String encode() {
            return completed ? "EVa" : "EV";
        }
    }

    /** ECK5 : le coffre en banque s'ouvre. */
    record BankOpened() implements ExchangeResponse {
        @Override
        public String encode() {
            return "ECK5";
        }
    }

    /** ECK8|percepteur : la fenêtre de sa récolte s'ouvre. */
    record TaxCollectorChestOpened(long actorId) implements ExchangeResponse {
        @Override
        public String encode() {
            return "ECK8|" + actorId;
        }
    }

    /** EL Oobjet;…;Gkamas : contenu du coffre (objets au format de l'inventaire, kamas s'il y en a). */
    record StorageContent(List<ItemView> items, long kamas) implements ExchangeResponse {

        public StorageContent {
            items = List.copyOf(items);
        }

        @Override
        public String encode() {
            StringBuilder text = new StringBuilder("EL");
            items.forEach(item -> text.append('O').append(item.encode()).append(';'));
            if (kamas != 0) {
                text.append('G').append(kamas);
            }
            return text.toString();
        }
    }

    /** EsKO+objet|quantité|modèle|effets : un objet du coffre apparaît ou change de quantité. */
    record StorageItemChanged(ItemView item) implements ExchangeResponse {
        public StorageItemChanged {
            Objects.requireNonNull(item, "item");
        }

        @Override
        public String encode() {
            return "EsKO+" + item.id() + '|' + item.quantity() + '|' + item.templateId() + '|'
                    + ItemView.encodeEffects(item.effects());
        }
    }

    /** EsKO-objet : un objet quitte le coffre. */
    record StorageItemRemoved(long itemId) implements ExchangeResponse {
        @Override
        public String encode() {
            return "EsKO-" + itemId;
        }
    }

    /** EsKG montant : kamas dans le coffre. */
    record StorageKamas(long kamas) implements ExchangeResponse {
        @Override
        public String encode() {
            return "EsKG" + kamas;
        }
    }
}
