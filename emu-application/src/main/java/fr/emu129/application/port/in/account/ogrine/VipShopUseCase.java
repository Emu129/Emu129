package fr.emu129.application.port.in.account.ogrine;

import java.util.List;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.VipPlan;

/** L'abonnement VIP vendu à la boutique, contre des ogrines. */
public interface VipShopUseCase {

    /** Les durées en vente, de la plus courte à la plus longue. */
    List<VipOffer> offers();

    /** Un achat pendant un abonnement en cours en repousse la fin. */
    VipPurchase buy(AccountId accountId, VipPlan plan);
}
