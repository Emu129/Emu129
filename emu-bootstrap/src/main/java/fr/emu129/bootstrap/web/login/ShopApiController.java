package fr.emu129.bootstrap.web.login;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.account.VipMembershipUseCase;
import fr.emu129.application.port.in.account.ogrine.OgrineAccount;
import fr.emu129.application.port.in.account.ogrine.OgrineAccountUseCase;
import fr.emu129.application.port.in.account.ogrine.VipOffer;
import fr.emu129.application.port.in.account.ogrine.VipPurchase;
import fr.emu129.application.port.in.account.ogrine.VipShopUseCase;
import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.VipMembership;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.VipPlan;

import jakarta.servlet.http.HttpServletRequest;

/** La boutique du site et les ogrines du compte connecté. */
@RestController
@RequestMapping("/api")
class ShopApiController {

    private final OgrineAccountUseCase ogrines;
    private final VipShopUseCase vipShop;
    private final VipMembershipUseCase memberships;
    private final CurrentAccount currentAccount;

    ShopApiController(OgrineAccountUseCase ogrines, VipShopUseCase vipShop, VipMembershipUseCase memberships,
                      CurrentAccount currentAccount) {
        this.ogrines = ogrines;
        this.vipShop = vipShop;
        this.memberships = memberships;
        this.currentAccount = currentAccount;
    }

    record VipOfferView(String id, String label, long price) {

        static VipOfferView of(VipOffer offer) {
            return new VipOfferView(offer.plan().id(), offer.plan().label(), offer.price());
        }
    }

    record ShopView(List<VipOfferView> vip) {
    }

    /** @param reason code que le site traduit ; {@code detail} se montre tel quel */
    record MovementView(Instant at, long amount, String reason, String detail) {

        static MovementView of(OgrineMovement movement) {
            return new MovementView(movement.at(), movement.amount(), movement.reason().name(), movement.detail());
        }
    }

    /** @param remainingMillis temps restant ; -1 sans limite, 0 sans abonnement */
    record VipView(boolean active, long remainingMillis) {

        static VipView of(VipMembership membership) {
            return new VipView(membership.isActive(), membership.remainingMillis());
        }
    }

    record OgrinesView(long balance, VipView vip, List<MovementView> movements) {
    }

    record VipReceipt(long balance, Instant expiresAt) {
    }

    @GetMapping("/shop")
    ShopView shop() {
        return new ShopView(vipShop.offers().stream().map(VipOfferView::of).toList());
    }

    @GetMapping("/account/ogrines")
    ResponseEntity<Object> ogrines(HttpServletRequest request) {
        return currentAccount.resolve(request)
                .<ResponseEntity<Object>>map(account -> ResponseEntity.ok(ogrinesOf(account.id())))
                .orElseGet(ApiErrors::unauthorized);
    }

    private OgrinesView ogrinesOf(AccountId accountId) {
        OgrineAccount account = ogrines.accountOf(accountId);
        return new OgrinesView(account.balance(), VipView.of(memberships.membershipOf(accountId)),
                account.movements().stream().map(MovementView::of).toList());
    }

    @PostMapping("/shop/vip/{plan}")
    ResponseEntity<Object> buyVip(@PathVariable String plan, HttpServletRequest request) {
        return currentAccount.resolve(request)
                .map(account -> receipt(VipPlan.of(plan).map(wanted -> vipShop.buy(account.id(), wanted))
                        .orElseGet(VipPurchase.NotForSale::new)))
                .orElseGet(ApiErrors::unauthorized);
    }

    private static ResponseEntity<Object> receipt(VipPurchase purchase) {
        return switch (purchase) {
            case VipPurchase.Bought bought -> ResponseEntity.ok(new VipReceipt(bought.balance(), bought.expiresAt()));
            case VipPurchase.NotForSale missing -> ApiErrors.error(HttpStatus.NOT_FOUND, "not_for_sale");
            case VipPurchase.NotEnoughOgrines poor -> ApiErrors.error(HttpStatus.CONFLICT, "not_enough_ogrines");
            case VipPurchase.AlreadyUnlimited unlimited -> ApiErrors.error(HttpStatus.CONFLICT, "already_unlimited");
        };
    }
}
