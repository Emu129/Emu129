package fr.emu129.bootstrap.config.game;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.AuctionRepository;
import fr.emu129.application.port.out.BankRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.LaidObjectRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MountBagRepository;
import fr.emu129.application.port.out.MountCatalog;
import fr.emu129.application.port.out.MountRepository;
import fr.emu129.application.port.out.OwnedParkRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.exchange.EstatePayments;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.game.MoveService;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.guild.GuildService;
import fr.emu129.application.service.guild.GuildTravel;
import fr.emu129.application.service.inventory.Incarnations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.mount.GuildParkService;
import fr.emu129.application.service.mount.MountService;
import fr.emu129.application.service.mount.Paddocks;
import fr.emu129.application.service.mount.ParkAccess;
import fr.emu129.bootstrap.config.RandomSource;

/** Les dragodindes et leurs enclos. */
@Configuration(proxyBeanMethods = false)
class MountConfiguration {

    private final RandomSource randoms;

    MountConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    Paddocks paddocks(PresenceRegistry presence, MapRepository maps, CharacterRepository characters,
                      MountRepository mounts, MountCatalog catalog, LaidObjectRepository laidObjects, Clock clock) {
        return new Paddocks(presence, maps, characters, mounts, catalog, laidObjects,
                randoms.forUser(Paddocks.class), clock);
    }

    @Bean
    MountService mountService(PresenceRegistry presence, MountRepository mounts, MountCatalog catalog,
                              ItemTemplateRepository itemTemplates, Inventories inventories, BankRepository bank,
                              AuctionRepository auctions, MountBagRepository mountBags, Paddocks paddocks,
                              MoveService move, OwnedParkRepository ownedParks, GuildDirectory guilds,
                              Incarnations incarnations, Clock clock) {
        MountService service = new MountService(presence, mounts, catalog, itemTemplates, inventories, bank, auctions, mountBags,
                randoms.forUser(MountService.class), paddocks, new ParkAccess(ownedParks, guilds), clock);
        move.onMapChanged(service::rideToAnotherMap);
        incarnations.dismountWith(service::dismount);
        return service;
    }

    /** Les enclos suivent la vie de leur guilde. */
    @Bean
    GuildParkService guildParkService(PresenceRegistry presence, MountCatalog catalog, OwnedParkRepository ownedParks,
                                      GuildDirectory directory, MountService mounts, ExchangeService exchanges,
                                      Inventories inventories, GuildTravel travel, GuildService guilds) {
        GuildParkService created = new GuildParkService(presence, catalog, ownedParks, directory, mounts,
                new EstatePayments(exchanges, inventories), travel);
        guilds.onDisbanded(created::release);
        guilds.onDeparture((guild, member) -> created.leaveGuild(member));
        return created;
    }
}
