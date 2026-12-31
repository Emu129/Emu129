package fr.emu129.bootstrap.config.login;

import java.security.SecureRandom;
import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.OgrineLedger;
import fr.emu129.application.port.out.VipMembershipStore;
import fr.emu129.application.service.account.VipMemberships;
import fr.emu129.application.service.account.ogrine.OgrineAccounts;
import fr.emu129.application.service.account.ogrine.OgrineWheelSpinner;
import fr.emu129.application.service.account.ogrine.VipShop;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.LoginDatabase;
import fr.emu129.infrastructure.persistence.JdbcOgrineWheelSpins;

/** Les ogrines et la boutique du site. */
@Configuration(proxyBeanMethods = false)
class ShopConfiguration {

    @Bean
    OgrineAccounts ogrineAccounts(OgrineLedger ledger) {
        return new OgrineAccounts(ledger);
    }

    @Bean
    VipShop vipShop(OgrineLedger ledger, VipMembershipStore subscriptions, VipMemberships memberships,
                    LoginDatabase login, EmuProperties properties, Clock clock) {
        return new VipShop(ledger, subscriptions, memberships, login.unitOfWork(),
                properties.ogrines().vip().byPlan(), clock);
    }

    @Bean
    OgrineWheelSpinner ogrineWheelSpinner(OgrineLedger ledger, LoginDatabase login, EmuProperties properties,
                                          Clock clock) {
        return new OgrineWheelSpinner(properties.ogrines().wheel(), new JdbcOgrineWheelSpins(login.jdbc()), ledger,
                login.unitOfWork(), new SecureRandom(), clock);
    }
}
