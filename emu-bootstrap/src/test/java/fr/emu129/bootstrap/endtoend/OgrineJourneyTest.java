package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import fr.emu129.application.port.in.account.ogrine.OgrineAccountUseCase;
import fr.emu129.application.port.in.account.ogrine.OgrineWheelUseCase;
import fr.emu129.application.port.in.account.ogrine.VipPurchase;
import fr.emu129.application.port.in.account.ogrine.VipShopUseCase;
import fr.emu129.application.port.in.account.ogrine.WheelSpin;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.OgrineLedger;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.account.ogrine.VipPlan;

/** EMU129-349, EMU129-361 : les ogrines d'un compte, sur la vraie base. */
class OgrineJourneyTest extends EndToEndTest {

    private static final int CLICKS = 4;

    @Autowired
    private AccountRepository allAccounts;

    @Autowired
    private OgrineLedger ledger;

    @Autowired
    private OgrineAccountUseCase ogrines;

    @Autowired
    private VipShopUseCase vipShop;

    @Autowired
    private OgrineWheelUseCase wheel;

    private AccountId accountWith(String username, long balance) {
        createAccount(username, 0);
        AccountId account = allAccounts.findByUsername(new Username(username)).orElseThrow().id();
        ledger.record(account, new OgrineMovement(Instant.now(), balance, OgrineReason.VIP, "Départ"));
        return account;
    }

    /** Lance la même action {@value #CLICKS} fois au même instant. */
    private static <T> List<T> together(Callable<T> action) throws Exception {
        CyclicBarrier start = new CyclicBarrier(CLICKS);
        List<Future<T>> answers = new ArrayList<>();
        try (ExecutorService clicks = Executors.newFixedThreadPool(CLICKS)) {
            for (int click = 0; click < CLICKS; click++) {
                answers.add(clicks.submit(() -> {
                    start.await();
                    return action.call();
                }));
            }
        }
        List<T> results = new ArrayList<>();
        for (Future<T> answer : answers) {
            results.add(answer.get());
        }
        return results;
    }

    @Test
    void purchasesAtTheSameTimeNeverSpendTheSameOgrinesTwice() throws Exception {
        AccountId buyer = accountWith("clientevip", 700);

        List<VipPurchase> purchases = together(() -> vipShop.buy(buyer, VipPlan.WEEK));

        assertThat(purchases).filteredOn(VipPurchase.Bought.class::isInstance).hasSize(2);
        assertThat(purchases).filteredOn(new VipPurchase.NotEnoughOgrines()::equals).hasSize(CLICKS - 2);
        assertThat(ogrines.accountOf(buyer).balance()).isEqualTo(100);
        assertThat(ogrines.accountOf(buyer).movements()).extracting(OgrineMovement::amount)
                .containsExactly(-300L, -300L, 700L);
        Instant expiry = purchases.stream().filter(VipPurchase.Bought.class::isInstance)
                .map(VipPurchase.Bought.class::cast).map(VipPurchase.Bought::expiresAt).max(Instant::compareTo)
                .orElseThrow();
        assertThat(expiry).isAfter(Instant.now().plus(VipPlan.WEEK.duration()).plus(VipPlan.WEEK.duration())
                .minusSeconds(60));
    }

    @Test
    void clicksAtTheSameTimeSpinTheWheelOnce() throws Exception {
        AccountId player = accountWith("tourneuse", 5);

        List<WheelSpin> spins = together(() -> wheel.spin(player));

        assertThat(spins).filteredOn(WheelSpin.AlreadySpun.class::isInstance).hasSize(CLICKS - 1);
        assertThat(spins).filteredOn(WheelSpin.Won.class::isInstance).singleElement()
                .satisfies(won -> assertThat(ogrines.accountOf(player).balance())
                        .isEqualTo(5 + ((WheelSpin.Won) won).prize().ogrines()));
        assertThat(ogrines.accountOf(player).movements()).extracting(OgrineMovement::reason)
                .containsExactly(OgrineReason.WHEEL, OgrineReason.VIP);
        assertThat(wheel.nextSpinOf(player)).isPresent();
    }
}
