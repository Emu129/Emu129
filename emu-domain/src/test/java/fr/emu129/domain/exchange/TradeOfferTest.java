package fr.emu129.domain.exchange;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;

class TradeOfferTest {

    private static final ItemTemplate BREAD = new ItemTemplate(468, "Pain", 33, ItemSuperType.FOOD, 1, 1, 15,
            List.of());
    private static final ItemTemplate HAT = new ItemTemplate(8243, "Coiffe", 16, ItemSuperType.HAT, 1, 5, 1000,
            List.of());
    private static final ItemId BREADS = new ItemId(1);
    private static final ItemId WORN_HAT = new ItemId(2);
    private static final Inventory INVENTORY = new Inventory(List.of(
            new Item(BREADS, BREAD, 10, Optional.empty(), List.of()),
            new Item(WORN_HAT, HAT, 1, Optional.of(EquipmentSlot.HAT), List.of())));

    @Test
    void neverOffersMoreThanOwnedAndForgetsWithdrawnItems() {
        TradeOffer offer = TradeOffer.EMPTY.adding(BREADS, 4, 10).adding(BREADS, 40, 10);
        assertThat(offer.quantityOf(BREADS)).isEqualTo(10);

        offer = offer.removing(BREADS, 3);
        assertThat(offer.quantityOf(BREADS)).isEqualTo(7);
        assertThat(offer.removing(BREADS, 50).items()).isEmpty();
        assertThat(offer.adding(BREADS, -2, 10)).isEqualTo(offer);
        assertThat(offer.withKamas(-5).kamas()).isZero();
    }

    @Test
    void anOfferMustStillBeInTheBagWhenTheTradeHappens() {
        TradeOffer offer = TradeOffer.EMPTY.adding(BREADS, 10, 10).withKamas(100);

        assertThat(offer.isCoveredBy(INVENTORY, new Kamas(100))).isTrue();
        assertThat(offer.isCoveredBy(INVENTORY, new Kamas(99))).isFalse();
        assertThat(offer.isCoveredBy(Inventory.EMPTY, new Kamas(100))).isFalse();
        assertThat(TradeOffer.EMPTY.adding(WORN_HAT, 1, 1).isCoveredBy(INVENTORY, Kamas.ZERO)).isFalse();
    }

    @Test
    void merchantsBuyBackForATenthOfThePrice() {
        assertThat(HAT.resalePrice(1)).isEqualTo(100);
        assertThat(BREAD.resalePrice(1)).isEqualTo(1);
        assertThat(BREAD.resalePrice(7)).isEqualTo(10);
    }
}
