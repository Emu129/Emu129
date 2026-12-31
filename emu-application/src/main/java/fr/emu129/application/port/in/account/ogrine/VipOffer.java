package fr.emu129.application.port.in.account.ogrine;

import fr.emu129.domain.account.ogrine.VipPlan;

/** @param price en ogrines */
public record VipOffer(VipPlan plan, long price) {
}
