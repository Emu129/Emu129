package fr.emu129.application.port.in.account;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.VipMembership;

/** L'abonnement VIP d'un compte. */
public interface VipMembershipUseCase {

    VipMembership membershipOf(AccountId accountId);
}
