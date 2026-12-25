package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.in.exchange.MerchantUseCase.OfferOutcome;
import fr.emu129.application.port.in.exchange.MerchantUseCase.StandOutcome;
import fr.emu129.application.port.in.exchange.MerchantUseCase.StandRefusal;
import fr.emu129.application.port.in.exchange.MerchantUseCase.WithdrawalOutcome;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.merchant.Shop;
import fr.emu129.domain.merchant.ShopItem;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.incoming.GameRequest;

class MerchantHandlerTest {

    private static final ShopItem BREAD = new ShopItem(new Item(new ItemId(7),
            new ItemTemplate(468, "Pain", 33, ItemSuperType.FOOD, 1, 1, 10, List.of()), 5, Optional.empty(),
            List.of()), 30);

    private final RecordingSink sink = new RecordingSink();
    private final FakeMerchants merchants = new FakeMerchants();
    private final MerchantHandler handler = new MerchantHandler(sink, merchants, new CharacterId(9));

    @Test
    void opensShops() {
        assertThat(handler.organize()).isFalse();
        assertThat(handler.visit(4)).isFalse();
        assertThat(sink.sent()).isEmpty();
        merchants.shop = Optional.of(new Shop(List.of(BREAD)));
        assertThat(handler.organize()).isTrue();
        assertThat(handler.visit(4)).isTrue();
        assertThat(sink.sent()).containsExactly("ECK6|", "EL7;5;468;;30", "ECK4|4", "EL7;5;468;;30");
    }

    @Test
    void anEmptyShopIsReallyEmptyForTheClient() {
        merchants.shop = Optional.of(new Shop(List.of()));
        assertThat(handler.organize()).isTrue();
        assertThat(sink.sent()).containsExactly("ECK6|", "EL0;0;0;;0", "EiK-0");
    }

    @Test
    void showsEveryChangeOfTheShop() {
        GameRequest.PricedItemOffer request = new GameRequest.PricedItemOffer(1, 5, 30);
        handler.offer(request);
        merchants.offer = new OfferOutcome.Full();
        handler.offer(request);
        merchants.offer = new OfferOutcome.Placed(BREAD);
        handler.offer(request);
        assertThat(handler.withdraw(7, 1)).isFalse();
        merchants.withdrawal = new WithdrawalOutcome.UnknownItem();
        assertThat(handler.withdraw(7, 1)).isTrue();
        merchants.withdrawal = new WithdrawalOutcome.Withdrawn(Optional.of(BREAD));
        handler.withdraw(7, 1);
        merchants.withdrawal = new WithdrawalOutcome.Withdrawn(Optional.empty());
        handler.withdraw(7, 1);
        assertThat(sink.sent()).containsExactly("Im166", "EiK+7|5|468||30", "EiK+7|5|468||30", "EiK-7");
    }

    @Test
    void explainsWhyMerchantModeIsRefused() {
        for (StandRefusal reason : StandRefusal.values()) {
            merchants.stand = new StandOutcome.Refused(reason);
            handler.quote(false);
        }
        assertThat(handler.start(false)).isFalse();
        handler.quote(true);
        assertThat(handler.start(true)).isFalse();
        assertThat(sink.sent()).containsExactly("Im123", "Im124", "Im125;5", "Im176", "Im176", "Im1219", "Im1219");
    }

    @Test
    void asksForTheTax() {
        merchants.stand = new StandOutcome.Accepted(2_000, 2);
        handler.quote(false);
        assertThat(sink.sent()).containsExactly("Eq2000|1|2");
        assertThat(handler.start(false)).isTrue();
    }
}
