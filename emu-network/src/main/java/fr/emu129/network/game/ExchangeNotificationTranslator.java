package fr.emu129.network.game;

import java.util.Objects;

import fr.emu129.application.port.out.AuctionEvent;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.AuctionResponse;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.ExchangeResponse;

/** Traduit pour le client : les échanges : entre joueurs, avec la banque, un marchand ou l'hôtel des ventes. */
final class ExchangeNotificationTranslator {

    /** « Votre compte en banque a été crédité de %1 kamas suite à la vente de '%3'. » */
    private static final String AUCTION_SOLD_MESSAGE_ID = "065";

    private final MessageSink sink;

    ExchangeNotificationTranslator(MessageSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    void translate(ExchangeNotification notification) {
        switch (notification) {
            case ExchangeNotification.TradeRequested requested -> sink.send(new ExchangeResponse.TradeRequested(
                    requested.initiator().value(), requested.target().value()));
            case ExchangeNotification.BarterOpened opened ->
                    sink.send(new ExchangeResponse.BarterOpened(opened.npcActorId()));
            case ExchangeNotification.BarterReadinessChanged changed ->
                    sink.send(new ExchangeResponse.TradeReadinessChanged(changed.npcActorId(), changed.ready()));
            case ExchangeNotification.MerchantShopChanged changed -> sink.send(InGameMapper.toShopContent(changed.shop()));
            case ExchangeNotification.AuctionChanged changed -> auctionChanged(changed.event());
            case ExchangeNotification.TradeOpened opened -> sink.send(new ExchangeResponse.TradeOpened());
            case ExchangeNotification.TradeItemChanged changed -> sink.send(new ExchangeResponse.TradeItemChanged(
                    changed.own(), InGameMapper.toItem(changed.item()), changed.quantity()));
            case ExchangeNotification.TradeKamasChanged changed ->
                    sink.send(new ExchangeResponse.TradeKamasChanged(changed.own(), changed.kamas()));
            case ExchangeNotification.TradeReadinessChanged changed -> sink.send(new ExchangeResponse.TradeReadinessChanged(
                    changed.characterId().value(), changed.ready()));
            case ExchangeNotification.ExchangeClosed closed ->
                    sink.send(new ExchangeResponse.ExchangeClosed(closed.completed()));
            case ExchangeNotification.BankItemChanged changed ->
                    sink.send(new ExchangeResponse.StorageItemChanged(InGameMapper.toItem(changed.item())));
            case ExchangeNotification.BankItemRemoved removed ->
                    sink.send(new ExchangeResponse.StorageItemRemoved(removed.itemId().value()));
            case ExchangeNotification.OgrinesChanged changed ->
                    sink.send(new ExchangeResponse.OgrineBalance(changed.balance()));
            case ExchangeNotification.BankKamasChanged changed ->
                    sink.send(new ExchangeResponse.StorageKamas(changed.kamas()));
        }
    }

    private void auctionChanged(AuctionEvent event) {
        sink.send(switch (event) {
            case AuctionEvent.TemplateAppeared appeared ->
                    new AuctionResponse.TemplateChanged(true, appeared.templateId());
            case AuctionEvent.TemplateDisappeared disappeared ->
                    new AuctionResponse.TemplateChanged(false, disappeared.templateId());
            case AuctionEvent.LineChanged changed -> new AuctionResponse.LineChanged(changed.line().template().id(),
                    InGameMapper.toLineView(changed.line()));
            case AuctionEvent.LineRemoved removed -> new AuctionResponse.LineRemoved(removed.lineId());
            case AuctionEvent.ListingRemoved removed -> new AuctionResponse.ListingRemoved(removed.listingId());
            case AuctionEvent.ListingEnded ended -> switch (ended.notice().kind()) {
                case SOLD -> new ChatResponse.InfoMessage(AUCTION_SOLD_MESSAGE_ID,
                        AuctionHandler.saleParameters(ended.notice()));
                case EXPIRED -> new ChatResponse.InfoMessage(AuctionHandler.EXPIRED_MESSAGE_ID, "");
            };
        });
    }
}
