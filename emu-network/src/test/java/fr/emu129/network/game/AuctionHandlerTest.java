package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.in.exchange.AuctionOpening;
import fr.emu129.application.port.in.exchange.AuctionUseCase.PurchaseOutcome;
import fr.emu129.application.port.in.exchange.AuctionUseCase.SaleOutcome;
import fr.emu129.application.port.in.exchange.AuctionUseCase.SaleRefusal;
import fr.emu129.application.port.in.exchange.AuctionUseCase.WithdrawalOutcome;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.auction.AuctionHouse;
import fr.emu129.domain.auction.AuctionLine;
import fr.emu129.domain.auction.AuctionListing;
import fr.emu129.domain.auction.AuctionNotice;
import fr.emu129.domain.auction.LotSize;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.incoming.GameRequest;

class AuctionHandlerTest {

    private static final Instant NOW = Instant.parse("2026-12-26T12:00:00Z");
    private static final ItemTemplate BREAD = new ItemTemplate(468, "Pain", 33, ItemSuperType.FOOD, 1, 1, 10,
            List.of());
    private static final AuctionListing LISTING = new AuctionListing(7, 2221, new AccountId(1), BREAD, List.of(),
            LotSize.TEN, 1500, NOW.plus(Duration.ofMinutes(119)));
    private static final AuctionHouse HOUSE = new AuctionHouse(2221, 575, Set.of(33), 1, 1000, 20,
            Duration.ofHours(320));

    private final RecordingSink sink = new RecordingSink();
    private final FakeAuctions auctions = new FakeAuctions();
    private final AuctionHandler handler = new AuctionHandler(sink, auctions, new CharacterId(9),
            Clock.fixed(NOW, ZoneOffset.UTC));
    private int alreadyRead;

    /** Les messages envoyés depuis le dernier appel. */
    private List<String> newMessages() {
        List<String> messages = sink.sent().subList(alreadyRead, sink.sent().size());
        alreadyRead += messages.size();
        return messages;
    }

    @Test
    void opensTheSellingWindowWithTheListingsOfThePlayer() {
        assertThat(handler.open(-2, true)).isFalse();
        assertThat(newMessages()).isEmpty();

        auctions.opening = new AuctionOpening.Opened(HOUSE, true, List.of(LISTING));
        assertThat(handler.open(-2, true)).isTrue();
        assertThat(newMessages()).as("the other window closes first").containsExactly("EV",
                "ECK10|1,10,100;33;1;1000;20;-2;320", "EL7;10;468;;1500;1");
    }

    @Test
    void tellsWhyALotIsRefused() {
        for (SaleRefusal reason : SaleRefusal.values()) {
            auctions.sale = new SaleOutcome.Refused(reason);
            handler.sell(new GameRequest.PricedItemOffer(1, 1, 1));
        }
        assertThat(newMessages()).containsExactly("Im164", "Im166", "Im165");
        auctions.sale = new SaleOutcome.Listed(LISTING);
        handler.sell(new GameRequest.PricedItemOffer(1, 1, 1));
        assertThat(newMessages()).containsExactly("EmK+7|10|468||1500|1");
    }

    @Test
    void leavesOtherWithdrawalsToTheOtherTrades() {
        assertThat(handler.withdraw(7)).isFalse();
        auctions.withdrawal = WithdrawalOutcome.UNKNOWN_LISTING;
        assertThat(handler.withdraw(7)).isTrue();
        assertThat(newMessages()).isEmpty();
        auctions.withdrawal = WithdrawalOutcome.WITHDRAWN;
        assertThat(handler.withdraw(7)).isTrue();
        assertThat(newMessages()).containsExactly("EmK-7");
    }

    @Test
    void answersEveryPurchase() {
        for (PurchaseOutcome outcome : PurchaseOutcome.values()) {
            auctions.purchase = outcome;
            handler.handle(new GameRequest.AuctionRequest.Purchase(1, 1, 1));
        }
        assertThat(newMessages()).containsExactly("Im068", "Im172", "Im172", "Im171");
    }

    @Test
    void searchesAnItem() {
        handler.handle(new GameRequest.AuctionRequest.Search(33, 468));
        auctions.templates = Optional.of(List.of(469));
        handler.handle(new GameRequest.AuctionRequest.Search(33, 468));
        assertThat(newMessages()).containsExactly("EHSE", "EHSE");

        auctions.templates = Optional.of(List.of(468, 469));
        auctions.lines = Optional.of(List.of(new AuctionLine(4, BREAD, List.of(), Map.of(LotSize.TEN, 1500L),
                Set.of(LotSize.TEN))));
        handler.handle(new GameRequest.AuctionRequest.Search(33, 468));
        handler.handle(new GameRequest.AuctionRequest.AveragePrice(468));
        assertThat(newMessages()).containsExactly("EHSK", "EHL33|468;469", "EHl468|4;;;1500,1;", "EHP468|-1");
    }

    @Test
    void sumsUpTheSalesMadeWhileAway() {
        auctions.notices.addAll(List.of(new AuctionNotice(AuctionNotice.Kind.SOLD, 468, 10, 500),
                new AuctionNotice(AuctionNotice.Kind.EXPIRED, 468, 1, 0),
                new AuctionNotice(AuctionNotice.Kind.SOLD, 2411, 1, 90),
                new AuctionNotice(AuctionNotice.Kind.SOLD, 468, 1, 60)));
        handler.tellNotices();
        assertThat(newMessages()).containsExactly("Im067", "Im073;560~468~468~11", "Im073;90~2411~2411~1");
    }
}
