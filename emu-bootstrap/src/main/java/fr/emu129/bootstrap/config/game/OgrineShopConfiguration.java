package fr.emu129.bootstrap.config.game;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.OgrineLedger;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.application.service.shop.CharacterServices;
import fr.emu129.application.service.shop.CosmeticSales;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.LoginDatabase;

/** Ce qu'un serveur de jeu vend contre des ogrines. */
@Configuration(proxyBeanMethods = false)
class OgrineShopConfiguration {

    @Bean
    OgrineTill ogrineTill(OgrineLedger ledger, LoginDatabase login, Clock clock) {
        return new OgrineTill(ledger, login.unitOfWork(), clock);
    }

    @Bean
    CosmeticSales cosmeticSales(OgrineTill till, EmuProperties properties) {
        EmuProperties.Cosmetics cosmetics = properties.ogrines().cosmetics();
        return new CosmeticSales(till, cosmetics.sellers(), cosmetics.prices());
    }

    @Bean
    CharacterServices characterServices(CharacterRepository characters, PresenceRegistry presence, OgrineTill till,
                                        EmuProperties properties) {
        return new CharacterServices(characters, presence, till, properties.ogrines().services().byService());
    }
}
