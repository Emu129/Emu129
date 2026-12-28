package fr.emu129.domain.merchant;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;

class ShopTest {

    private static final ItemTemplate WHEAT = new ItemTemplate(289, "Blé", 34, ItemSuperType.RESOURCE, 1, 1, 1,
            List.of());
    private static final ItemTemplate RING = new ItemTemplate(100, "Anneau", 9, ItemSuperType.RING, 1, 1, 1, List.of());
    private static final List<ItemEffect> STRENGTH = List.of(ItemEffect.fixed(118, 7));
    private static final ShopItem WHEAT_STACK = new ShopItem(
            new Item(new ItemId(1), WHEAT, 100, Optional.empty(), List.of()), 15);
    private static final ShopItem STRONG_RING = new ShopItem(
            new Item(new ItemId(2), RING, 1, Optional.empty(), STRENGTH), 2500);
    private static final Shop SHOP = new Shop(List.of(WHEAT_STACK, STRONG_RING));

    @Test
    void anItemIsFoundByItsIdentifier() {
        assertThat(SHOP.find(new ItemId(2))).contains(STRONG_RING);
        assertThat(SHOP.find(new ItemId(3))).isEmpty();
    }

    @Test
    void theSameItemWithTheSameEffectsGoesOnTheSameStack() {
        assertThat(SHOP.stackFor(RING, STRENGTH)).contains(STRONG_RING);
        assertThat(SHOP.stackFor(RING, List.of())).isEmpty();
        assertThat(SHOP.stackFor(WHEAT, List.of())).contains(WHEAT_STACK);
    }

    @Test
    void theShopIsWorthThePriceOfEverythingOnSale() {
        assertThat(SHOP.value()).isEqualTo(100 * 15 + 2500);
        assertThat(new Shop(List.of()).value()).isZero();
    }

    @Test
    void theTaxIsOneThousandthOfTheValueRoundedAndAtLeastOneKama() {
        assertThat(SHOP.tax()).isEqualTo(4);
        assertThat(new Shop(List.of(WHEAT_STACK)).tax()).isEqualTo(2);
        assertThat(new Shop(List.of(new ShopItem(WHEAT_STACK.item(), 14))).tax()).isEqualTo(1);
        assertThat(new Shop(List.of(new ShopItem(WHEAT_STACK.item(), 1))).tax()).isEqualTo(1);
        assertThat(new Shop(List.of()).tax()).isEqualTo(1);
    }
}
