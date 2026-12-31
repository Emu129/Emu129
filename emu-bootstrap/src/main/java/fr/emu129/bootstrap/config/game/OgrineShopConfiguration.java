package fr.emu129.bootstrap.config.game;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.in.guild.AdministerGuildsUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.CharacterSlotStore;
import fr.emu129.application.port.out.CharacterTransferStore;
import fr.emu129.application.port.out.OgrineLedger;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.application.service.character.CharacterCounts;
import fr.emu129.application.service.character.DeletedCharacters;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.application.service.shop.CharacterRestoration;
import fr.emu129.application.service.shop.CharacterServices;
import fr.emu129.application.service.shop.CharacterSlots;
import fr.emu129.application.service.shop.CharacterTransfers;
import fr.emu129.application.service.shop.CosmeticSales;
import fr.emu129.application.service.shop.GuildRenaming;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.LoginDatabase;
import fr.emu129.infrastructure.persistence.JdbcCharacterSlotStore;
import fr.emu129.infrastructure.persistence.JdbcCharacterTransferStore;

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
    JdbcCharacterSlotStore characterSlotStore(JdbcClient jdbc) {
        return new JdbcCharacterSlotStore(jdbc);
    }

    @Bean
    CharacterSlots characterSlots(CharacterSlotStore store, OgrineTill till, ServerRules rules, EmuProperties properties) {
        EmuProperties.ServicePrices prices = properties.ogrines().services();
        return new CharacterSlots(store, till, rules.characters().maxCharactersPerAccount(), prices.slot(),
                prices.mostSlots());
    }

    @Bean
    GuildRenaming guildRenaming(CharacterRepository characters, AdministerGuildsUseCase guilds, OgrineTill till,
                                EmuProperties properties) {
        return new GuildRenaming(characters, guilds, till, properties.ogrines().services().guildName());
    }

    @Bean
    CharacterRestoration characterRestoration(CharacterRepository characters, DeletedCharacters deleted,
                                              CharacterSlots slots, CharacterCounts counts, OgrineTill till,
                                              EmuProperties properties) {
        return new CharacterRestoration(characters, deleted, slots, counts, till,
                properties.ogrines().services().restore());
    }

    @Bean
    JdbcCharacterTransferStore characterTransferStore(JdbcClient jdbc) {
        return new JdbcCharacterTransferStore(jdbc);
    }

    @Bean
    CharacterTransfers characterTransfers(CharacterRepository characters, CharacterTransferStore store,
                                          AccountRepository accounts, PresenceRegistry presence, CharacterSlots slots,
                                          CharacterCounts counts, OgrineTill till, UnitOfWork unitOfWork,
                                          EmuProperties properties) {
        return new CharacterTransfers(characters, store, accounts, presence, slots, counts, till, unitOfWork,
                properties.ogrines().services().transfer());
    }

    @Bean
    CharacterServices characterServices(CharacterRepository characters, PresenceRegistry presence, OgrineTill till,
                                        EmuProperties properties, Progressions progressions, UnitOfWork unitOfWork) {
        return new CharacterServices(characters, presence, till, properties.ogrines().services().byService(),
                (id, breed) -> unitOfWork.run(() -> progressions.changeBreed(id, breed)));
    }
}
