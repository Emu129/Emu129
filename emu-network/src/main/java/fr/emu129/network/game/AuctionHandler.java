package fr.emu129.network.game;

import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.exchange.AuctionOpening;
import fr.emu129.application.port.in.exchange.AuctionUseCase;
import fr.emu129.domain.auction.AuctionHouse;
import fr.emu129.domain.auction.AuctionListing;
import fr.emu129.domain.auction.AuctionNotice;
import fr.emu129.domain.auction.LotSize;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.AuctionResponse;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.ExchangeResponse;

/** Les messages des hôtels de vente, pour le personnage en jeu. */
final class AuctionHandler {

    /** « Lot acheté. » */
    static final String BOUGHT_MESSAGE_ID = "068";
    /** « Votre compte en banque a été crédité de %1 kamas… lorsque vous étiez hors jeu. » */
    static final String SOLD_WHILE_AWAY_MESSAGE_ID = "073";
    /** « Un de vos objets n'a pas été vendu dans le temps limite. Vous le retrouverez à votre banque. » */
    static final String EXPIRED_MESSAGE_ID = "067";
    private static final String NOT_ACCEPTED_MESSAGE_ID = "164";
    private static final String TAX_TOO_HIGH_MESSAGE_ID = "165";
    private static final String TOO_MANY_LISTINGS_MESSAGE_ID = "166";
    private static final String NOT_ENOUGH_KAMAS_MESSAGE_ID = "171";
    private static final String NO_LONGER_AVAILABLE_MESSAGE_ID = "172";
    private static final Logger LOGGER = LoggerFactory.getLogger(AuctionHandler.class);

    private final MessageSink sink;
    private final AuctionUseCase auctions;
    private final CharacterId characterId;
    private final Clock clock;

    AuctionHandler(MessageSink sink, AuctionUseCase auctions, CharacterId characterId, Clock clock) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.auctions = Objects.requireNonNull(auctions, "auctions");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** En arrivant en jeu : ce que ses lots sont devenus en son absence, une ligne par modèle d'objet. */
    void tellNotices() {
        Map<Integer, AuctionNotice> sold = new LinkedHashMap<>();
        for (AuctionNotice notice : auctions.takeNotices(characterId)) {
            if (notice.kind() == AuctionNotice.Kind.EXPIRED) {
                sink.send(new ChatResponse.InfoMessage(EXPIRED_MESSAGE_ID, ""));
            } else {
                sold.merge(notice.templateId(), notice, (first, second) -> new AuctionNotice(first.kind(),
                        first.templateId(), first.quantity() + second.quantity(), first.price() + second.price()));
            }
        }
        sold.values().forEach(notice -> sink.send(
                new ChatResponse.InfoMessage(SOLD_WHILE_AWAY_MESSAGE_ID, saleParameters(notice))));
    }

    /** Paramètres des messages 065 et 073 : prix, modèle, nom (que le client remplace), quantité. */
    static String saleParameters(AuctionNotice notice) {
        return notice.price() + "~" + notice.templateId() + '~' + notice.templateId() + '~' + notice.quantity();
    }

    /** ER10 (« Vendre ») ou ER11 (« Acheter ») ; faux si aucun hôtel ne s'ouvre. */
    boolean open(int npcActorId, boolean selling) {
        switch (auctions.open(characterId, npcActorId, selling)) {
            case AuctionOpening.Opened opened -> {
                if (opened.switched()) {
                    sink.send(new ExchangeResponse.ExchangeClosed(false));
                }
                AuctionHouse house = opened.house();
                sink.send(new AuctionResponse.Opened(selling,
                        Arrays.stream(LotSize.values()).map(LotSize::quantity).toList(), house.itemTypes(),
                        house.taxPercent(), house.maxItemLevel(), house.maxListings(), npcActorId,
                        house.listingTime().toHours()));
                if (selling) {
                    sink.send(new AuctionResponse.Listings(opened.listings().stream().map(this::toView).toList()));
                }
                return true;
            }
            case AuctionOpening.Refused refused -> {
                LOGGER.debug("Auction house refused to {}: {}", characterId.value(), refused.reason());
                return false;
            }
        }
    }

    void sell(GameRequest.PricedItemOffer offer) {
        switch (auctions.sell(characterId, offer.itemId(), offer.quantity(), offer.price())) {
            case AuctionUseCase.SaleOutcome.Listed listed ->
                    sink.send(new AuctionResponse.ListingAdded(toView(listed.listing())));
            case AuctionUseCase.SaleOutcome.Refused refused -> {
                LOGGER.debug("Auction listing refused to {}: {}", characterId.value(), refused.reason());
                messageFor(refused.reason()).ifPresent(this::inform);
            }
        }
    }

    /** Vide pour une demande que le client ne laisse pas faire. */
    private static Optional<String> messageFor(AuctionUseCase.SaleRefusal reason) {
        return switch (reason) {
            case NOT_ACCEPTED -> Optional.of(NOT_ACCEPTED_MESSAGE_ID);
            case TOO_MANY_LISTINGS -> Optional.of(TOO_MANY_LISTINGS_MESSAGE_ID);
            case TAX_TOO_HIGH -> Optional.of(TAX_TOO_HIGH_MESSAGE_ID);
            case NOT_SELLING, INVALID -> Optional.empty();
        };
    }

    /** Reprend un lot ; faux si le joueur n'est pas dans la fenêtre de vente d'un hôtel. */
    boolean withdraw(long listingId) {
        return switch (auctions.withdraw(characterId, listingId)) {
            case NOT_SELLING -> false;
            case UNKNOWN_LISTING -> true;
            case WITHDRAWN -> {
                sink.send(new AuctionResponse.ListingRemoved(listingId));
                yield true;
            }
        };
    }

    void handle(GameRequest.AuctionRequest request) {
        switch (request) {
            case GameRequest.AuctionRequest.BrowseType browse -> auctions.browseType(characterId, browse.itemTypeId())
                    .ifPresent(templates -> sink.send(
                            new AuctionResponse.TemplateList(browse.itemTypeId(), templates)));
            case GameRequest.AuctionRequest.BrowseTemplate browse -> showLines(browse.templateId());
            case GameRequest.AuctionRequest.AveragePrice average -> auctions
                    .averagePrice(characterId, average.templateId())
                    .ifPresentOrElse(price -> sink.send(new AuctionResponse.AveragePrice(average.templateId(), price)),
                            () -> sink.send(new AuctionResponse.AveragePrice(average.templateId(),
                                    AuctionResponse.AveragePrice.NEVER_SOLD)));
            case GameRequest.AuctionRequest.Search search -> search(search);
            case GameRequest.AuctionRequest.Purchase purchase -> inform(switch (auctions.buy(characterId,
                    purchase.lineId(), purchase.lotRank(), purchase.price())) {
                case BOUGHT -> BOUGHT_MESSAGE_ID;
                case NOT_ENOUGH_KAMAS -> NOT_ENOUGH_KAMAS_MESSAGE_ID;
                case NO_LONGER_AVAILABLE, NOT_BUYING -> NO_LONGER_AVAILABLE_MESSAGE_ID;
            });
        }
    }

    /** Trouvé, le client attend ensuite la liste de son type puis ses lignes. */
    private void search(GameRequest.AuctionRequest.Search search) {
        Optional<List<Integer>> templates = auctions.browseType(characterId, search.itemTypeId())
                .filter(onSale -> onSale.contains(search.templateId()));
        sink.send(new AuctionResponse.SearchResult(templates.isPresent()));
        templates.ifPresent(onSale -> {
            sink.send(new AuctionResponse.TemplateList(search.itemTypeId(), onSale));
            showLines(search.templateId());
        });
    }

    private void showLines(int templateId) {
        auctions.browseTemplate(characterId, templateId).ifPresent(lines -> sink.send(new AuctionResponse.LineList(
                templateId, lines.stream().map(InGameMapper::toLineView).toList())));
    }

    private void inform(String messageId) {
        sink.send(new ChatResponse.InfoMessage(messageId, ""));
    }

    private AuctionResponse.ListingView toView(AuctionListing listing) {
        return new AuctionResponse.ListingView(InGameMapper.toItem(listing), listing.price(),
                Math.max(0, Duration.between(clock.instant(), listing.expiresAt()).toHours()));
    }
}
