package fr.emu129.protocol.outgoing;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.stream.Collectors;

/** Hôtels de vente. */
public sealed interface AuctionResponse extends ServerMessage {

    /**
     * ECK10 (vente) ou ECK11 (achat)|tailles de lot;types d'objets;taxe %;niveau maximal;ventes par compte;PNJ;durée
     * d'une vente en heures. Le client rend le numéro du PNJ pour passer d'une fenêtre à l'autre.
     */
    record Opened(boolean selling, List<Integer> lotSizes, Collection<Integer> itemTypes, int taxPercent,
                  int maxItemLevel, int maxListings, int npcActorId, long listingHours) implements AuctionResponse {

        public Opened {
            lotSizes = List.copyOf(lotSizes);
            itemTypes = itemTypes.stream().sorted().toList();
        }

        @Override
        public String encode() {
            return "ECK" + (selling ? "10" : "11") + '|' + join(lotSizes) + ';' + join(itemTypes) + ';' + taxPercent
                    + ';' + maxItemLevel + ';' + maxListings + ';' + npcActorId + ';' + listingHours;
        }

        private static String join(Collection<Integer> numbers) {
            return numbers.stream().map(String::valueOf).collect(Collectors.joining(","));
        }
    }

    /**
     * Un lot de la liste des ventes du joueur.
     *
     * @param item           exemplaires du lot, numérotés comme lui
     * @param remainingHours temps de vente restant
     */
    record ListingView(ItemView item, long price, long remainingHours) {

        public ListingView {
            Objects.requireNonNull(item, "item");
        }

        private String encode(char separator) {
            return "" + item.id() + separator + item.quantity() + separator + item.templateId() + separator
                    + ItemView.encodeEffects(item.effects()) + separator + price + separator + remainingHours;
        }
    }

    /** EL lot;quantité;modèle;effets;prix;heures|… : les lots du joueur dans cet hôtel. */
    record Listings(List<ListingView> listings) implements AuctionResponse {

        public Listings {
            listings = List.copyOf(listings);
        }

        @Override
        public String encode() {
            return "EL" + listings.stream().map(listing -> listing.encode(';')).collect(Collectors.joining("|"));
        }
    }

    /** EmK+lot|quantité|modèle|effets|prix|heures : un lot rejoint la liste des ventes du joueur. */
    record ListingAdded(ListingView listing) implements AuctionResponse {

        public ListingAdded {
            Objects.requireNonNull(listing, "listing");
        }

        @Override
        public String encode() {
            return "EmK+" + listing.encode('|');
        }
    }

    /** EmK-lot : un lot quitte la liste des ventes du joueur. */
    record ListingRemoved(long listingId) implements AuctionResponse {
        @Override
        public String encode() {
            return "EmK-" + listingId;
        }
    }

    /** EHL type|modèle;modèle… : modèles de ce type en vente. */
    record TemplateList(int itemTypeId, List<Integer> templateIds) implements AuctionResponse {

        public TemplateList {
            templateIds = List.copyOf(templateIds);
        }

        @Override
        public String encode() {
            return "EHL" + itemTypeId + '|'
                    + templateIds.stream().map(String::valueOf).collect(Collectors.joining(";"));
        }
    }

    /** EHM+modèle ou EHM-modèle : un modèle apparaît dans la liste, ou n'est plus en vente. */
    record TemplateChanged(boolean onSale, int templateId) implements AuctionResponse {
        @Override
        public String encode() {
            return "EHM" + (onSale ? '+' : '-') + templateId;
        }
    }

    /**
     * Des exemplaires identiques, et le prix du lot le moins cher de chaque taille.
     *
     * @param prices dans l'ordre des tailles ; vide pour une taille qui n'est pas en vente
     */
    record LineView(int id, List<ItemView.Effect> effects, List<PriceView> prices) {

        public LineView {
            effects = List.copyOf(effects);
            prices = List.copyOf(prices);
        }

        private String encodePrices(String separator) {
            return prices.stream().map(PriceView::encode).collect(Collectors.joining(separator));
        }
    }

    /** Un prix, suivi de « ,1 » si le lot est au joueur qui regarde. */
    record PriceView(OptionalLong price, boolean own) {

        public static final PriceView NONE = new PriceView(OptionalLong.empty(), false);

        private String encode() {
            return price.isEmpty() ? "" : price.getAsLong() + (own ? ",1" : "");
        }
    }

    /** EHl modèle|ligne;effets;prix par 1;prix par 10;prix par 100|… : tout ce qui est en vente d'un modèle. */
    record LineList(int templateId, List<LineView> lines) implements AuctionResponse {

        public LineList {
            lines = List.copyOf(lines);
        }

        @Override
        public String encode() {
            StringBuilder text = new StringBuilder("EHl").append(templateId);
            lines.forEach(line -> text.append('|').append(line.id()).append(';')
                    .append(ItemView.encodeEffects(line.effects())).append(';').append(line.encodePrices(";")));
            return text.toString();
        }
    }

    /** EHm+ligne|modèle|effets|prix|prix|prix : une ligne apparaît ou ses prix changent. */
    record LineChanged(int templateId, LineView line) implements AuctionResponse {

        public LineChanged {
            Objects.requireNonNull(line, "line");
        }

        @Override
        public String encode() {
            return "EHm+" + line.id() + '|' + templateId + '|' + ItemView.encodeEffects(line.effects()) + '|'
                    + line.encodePrices("|");
        }
    }

    /** EHm-ligne : une ligne n'a plus rien en vente. */
    record LineRemoved(int lineId) implements AuctionResponse {
        @Override
        public String encode() {
            return "EHm-" + lineId;
        }
    }

    /** EHP modèle|prix : prix moyen d'un exemplaire dans cet hôtel ; {@link #NEVER_SOLD} sans vente récente. */
    record AveragePrice(int templateId, long price) implements AuctionResponse {

        public static final long NEVER_SOLD = -1;

        @Override
        public String encode() {
            return "EHP" + templateId + '|' + price;
        }
    }

    /** EHSK : l'objet cherché est en vente ; EHSE : il ne l'est pas. */
    record SearchResult(boolean found) implements AuctionResponse {
        @Override
        public String encode() {
            return found ? "EHSK" : "EHSE";
        }
    }
}
