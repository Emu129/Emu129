package fr.emu129.application.service.shop;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryOgrineLedger;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.shop.CharacterSlotsUseCase.Offer;
import fr.emu129.application.port.in.shop.ShopReceipt;
import fr.emu129.application.port.in.shop.ShopReceipt.Outcome;
import fr.emu129.application.port.out.CharacterSlotStore;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;

class CharacterSlotsTest {

    private static final AccountId PLAYER = new AccountId(1);

    private final InMemoryOgrineLedger ledger = new InMemoryOgrineLedger();
    private final Map<AccountId, Integer> bought = new HashMap<>();
    private final CharacterSlotStore store = new CharacterSlotStore() {
        @Override
        public int boughtBy(AccountId accountId) {
            return bought.getOrDefault(accountId, 0);
        }

        @Override
        public void addOne(AccountId accountId) {
            bought.merge(accountId, 1, Integer::sum);
        }
    };

    private CharacterSlots selling(long price, int most) {
        return new CharacterSlots(store, new OgrineTill(ledger, Runnable::run, new TestClock()), 5, price, most);
    }

    private void earn(long amount) {
        ledger.record(PLAYER, new OgrineMovement(Instant.EPOCH, amount, OgrineReason.WHEEL, ""));
    }

    @Test
    void anAccountBuysSlotsUpToTheLimit() {
        CharacterSlots slots = selling(1000, 2);
        earn(3500);
        assertThat(slots.of(PLAYER)).isEqualTo(5);

        assertThat(slots.buy(PLAYER)).isEqualTo(new ShopReceipt(Outcome.DONE, 2500));
        assertThat(slots.offerTo(PLAYER)).hasValue(new Offer(1000, 6, 1, 2));
        assertThat(ledger.latest(PLAYER, 1).getFirst().detail()).isEqualTo("Emplacement de personnage");
        slots.buy(PLAYER);

        assertThat(slots.buy(PLAYER)).isEqualTo(new ShopReceipt(Outcome.NO_MORE_SLOTS, 1500));
        assertThat(slots.of(PLAYER)).isEqualTo(7);
        assertThat(slots.of(new AccountId(2))).as("another account").isEqualTo(5);
    }

    @Test
    void withoutEnoughOgrinesNothingChanges() {
        earn(999);

        assertThat(selling(1000, 2).buy(PLAYER)).isEqualTo(new ShopReceipt(Outcome.NOT_ENOUGH_OGRINES, 999));
        assertThat(bought).isEmpty();
    }

    @Test
    void aServerMaySellNoneAndKeepsWhatIsBought() {
        bought.put(PLAYER, 1);
        earn(5000);

        for (CharacterSlots closed : new CharacterSlots[] {selling(0, 5), selling(1000, 0)}) {
            assertThat(closed.offerTo(PLAYER)).isEmpty();
            assertThat(closed.buy(PLAYER)).isEqualTo(new ShopReceipt(Outcome.NOT_FOR_SALE, 5000));
            assertThat(closed.of(PLAYER)).isEqualTo(6);
        }
    }
}
