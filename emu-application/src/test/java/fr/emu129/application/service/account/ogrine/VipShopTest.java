package fr.emu129.application.service.account.ogrine;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryOgrineLedger;
import fr.emu129.application.fake.InMemoryVipMemberships;
import fr.emu129.application.port.in.account.ogrine.OgrineAccount;
import fr.emu129.application.port.in.account.ogrine.VipOffer;
import fr.emu129.application.port.in.account.ogrine.VipPurchase;
import fr.emu129.application.service.account.VipMemberships;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.account.ogrine.VipPlan;

class VipShopTest {

    private static final Instant NOW = Instant.parse("2026-12-31T00:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private final InMemoryOgrineLedger ledger = new InMemoryOgrineLedger();
    private final InMemoryVipMemberships subscriptions = new InMemoryVipMemberships();
    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final OgrineAccounts ogrines = new OgrineAccounts(ledger);
    private final VipShop shop = new VipShop(ledger, subscriptions, new VipMemberships(subscriptions, accounts, CLOCK),
            Runnable::run, Map.of(VipPlan.MONTH, 1000L, VipPlan.WEEK, 300L, VipPlan.YEAR, 0L), CLOCK);

    private AccountId account(String name, int gameMasterLevel, long ogrines) {
        AccountId id = accounts.add(new AccountDraft(new Username(name), new PasswordHash("x"), name,
                new SecretChallenge("Q ?", "A"), gameMasterLevel)).id();
        ledger.record(id, new OgrineMovement(NOW, ogrines, OgrineReason.VIP, "start"));
        return id;
    }

    @Test
    void sellsOnlyThePlansThatHaveAPrice() {
        assertThat(shop.offers()).containsExactly(new VipOffer(VipPlan.WEEK, 300), new VipOffer(VipPlan.MONTH, 1000));

        AccountId rich = account("rich", 0, 50_000);
        assertThat(shop.buy(rich, VipPlan.YEAR)).isEqualTo(new VipPurchase.NotForSale());
        assertThat(shop.buy(rich, VipPlan.QUARTER)).isEqualTo(new VipPurchase.NotForSale());
        assertThat(ledger.balance(rich)).isEqualTo(50_000);
    }

    @Test
    void aSecondPurchaseExtendsTheSubscription() {
        AccountId player = account("player", 0, 1300);

        assertThat(shop.buy(player, VipPlan.MONTH))
                .isEqualTo(new VipPurchase.Bought(300, NOW.plus(Duration.ofDays(30))));
        assertThat(shop.buy(player, VipPlan.WEEK)).as("the exact price is enough")
                .isEqualTo(new VipPurchase.Bought(0, NOW.plus(Duration.ofDays(37))));

        OgrineAccount account = ogrines.accountOf(player);
        assertThat(account.balance()).isZero();
        assertThat(account.movements()).startsWith(new OgrineMovement(NOW, -300, OgrineReason.VIP, "1 semaine"),
                new OgrineMovement(NOW, -1000, OgrineReason.VIP, "1 mois"));
    }

    @Test
    void withoutEnoughOgrinesNothingChanges() {
        AccountId poor = account("poor", 0, 299);

        assertThat(shop.buy(poor, VipPlan.WEEK)).isEqualTo(new VipPurchase.NotEnoughOgrines());

        assertThat(ledger.balance(poor)).isEqualTo(299);
        assertThat(subscriptions.findExpiry(poor)).isEmpty();
    }

    @Test
    void aGameMasterKeepsItsOgrines() {
        AccountId admin = account("admin", 1, 5000);

        assertThat(shop.buy(admin, VipPlan.WEEK)).isEqualTo(new VipPurchase.AlreadyUnlimited());

        assertThat(ledger.balance(admin)).isEqualTo(5000);
    }
}
