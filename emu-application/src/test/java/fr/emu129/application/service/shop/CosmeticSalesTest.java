package fr.emu129.application.service.shop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryOgrineLedger;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;

class CosmeticSalesTest {

    private static final int SELLER = 2012;
    private static final AccountId PLAYER = new AccountId(1);

    private final InMemoryOgrineLedger ledger = new InMemoryOgrineLedger();
    private final CosmeticSales sales = new CosmeticSales(new OgrineTill(ledger, Runnable::run, new TestClock()),
            Set.of(SELLER), new CosmeticSales.Prices(200, 500, 1500, Map.of(7, 900)));

    private static ItemTemplate hat(int id, int kamas) {
        return new ItemTemplate(id, "Chapeau", 16, ItemSuperType.HAT, 1, 1, kamas, List.of());
    }

    @Test
    void thePriceInKamasGivesTheRange() {
        assertThat(sales.priceOf(SELLER, hat(1, 0))).hasValue(200);
        assertThat(sales.priceOf(SELLER, hat(1, 9))).hasValue(200);
        assertThat(sales.priceOf(SELLER, hat(1, 10))).hasValue(500);
        assertThat(sales.priceOf(SELLER, hat(1, 999))).hasValue(500);
        assertThat(sales.priceOf(SELLER, hat(1, 1000))).hasValue(1500);
        assertThat(sales.priceOf(SELLER, hat(7, 1000))).as("its own price").hasValue(900);
        assertThat(sales.priceOf(100, hat(1, 0))).as("another merchant").isEmpty();
    }

    @Test
    void nothingIsFree() {
        assertThatIllegalArgumentException().isThrownBy(() -> new CosmeticSales.Prices(0, 1, 1, Map.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> new CosmeticSales.Prices(1, 0, 1, Map.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> new CosmeticSales.Prices(1, 1, 0, Map.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> new CosmeticSales.Prices(1, 1, 1, Map.of(7, 0)));
    }

    @Test
    void theAccountPaysAndItsHistorySaysForWhat() {
        ledger.record(PLAYER, new OgrineMovement(Instant.EPOCH, 300, OgrineReason.WHEEL, ""));
        List<String> delivered = new ArrayList<>();

        assertThat(sales.pay(PLAYER, 200, "x".repeat(150), () -> delivered.add("hat"))).isTrue();
        assertThat(sales.pay(PLAYER, 200, "Chapeau", () -> delivered.add("hat"))).isFalse();

        assertThat(delivered).containsExactly("hat");
        assertThat(sales.balance(PLAYER)).isEqualTo(100);
        assertThat(ledger.latest(PLAYER, 1).getFirst()).satisfies(paid -> {
            assertThat(paid.reason()).isEqualTo(OgrineReason.COSMETIC);
            assertThat(paid.detail()).hasSize(OgrineMovement.MAX_DETAIL_LENGTH);
        });
    }
}
