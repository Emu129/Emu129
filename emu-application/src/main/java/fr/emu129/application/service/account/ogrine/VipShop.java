package fr.emu129.application.service.account.ogrine;

import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import fr.emu129.application.port.in.account.VipMembershipUseCase;
import fr.emu129.application.port.in.account.ogrine.VipOffer;
import fr.emu129.application.port.in.account.ogrine.VipPurchase;
import fr.emu129.application.port.in.account.ogrine.VipShopUseCase;
import fr.emu129.application.port.out.OgrineLedger;
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.application.port.out.VipMembershipStore;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.VipMembership;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.account.ogrine.VipPlan;

/** Vend l'abonnement VIP. Tout est dans la base des comptes : les serveurs de jeu peuvent être arrêtés. */
public final class VipShop implements VipShopUseCase {

    private final OgrineLedger ledger;
    private final VipMembershipStore subscriptions;
    private final VipMembershipUseCase memberships;
    private final UnitOfWork accounts;
    private final Map<VipPlan, Long> prices;
    private final Clock clock;

    /**
     * @param accounts écritures dans la base des comptes, où sont les ogrines et les abonnements
     * @param prices   prix de chaque durée en ogrines ; 0 ou absente : pas en vente
     */
    public VipShop(OgrineLedger ledger, VipMembershipStore subscriptions, VipMembershipUseCase memberships,
                   UnitOfWork accounts, Map<VipPlan, Long> prices, Clock clock) {
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.subscriptions = Objects.requireNonNull(subscriptions, "subscriptions");
        this.memberships = Objects.requireNonNull(memberships, "memberships");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.prices = Map.copyOf(prices);
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public List<VipOffer> offers() {
        return Arrays.stream(VipPlan.values()).filter(plan -> priceOf(plan) > 0)
                .map(plan -> new VipOffer(plan, priceOf(plan))).toList();
    }

    @Override
    public VipPurchase buy(AccountId accountId, VipPlan plan) {
        long price = priceOf(plan);
        if (price <= 0) {
            return new VipPurchase.NotForSale();
        }
        if (memberships.membershipOf(accountId).equals(VipMembership.UNLIMITED)) {
            return new VipPurchase.AlreadyUnlimited();
        }
        AtomicReference<VipPurchase> outcome = new AtomicReference<>(new VipPurchase.NotEnoughOgrines());
        accounts.run(() -> {
            Instant now = clock.instant();
            if (ledger.record(accountId, new OgrineMovement(now, -price, OgrineReason.VIP, plan.label()))) {
                Instant expiry = subscriptions.extend(accountId, now, plan.duration());
                outcome.set(new VipPurchase.Bought(ledger.balance(accountId), expiry));
            }
        });
        return outcome.get();
    }

    private long priceOf(VipPlan plan) {
        return prices.getOrDefault(plan, 0L);
    }
}
