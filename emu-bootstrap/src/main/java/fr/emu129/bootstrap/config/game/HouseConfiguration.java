package fr.emu129.bootstrap.config.game;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.HouseChestRepository;
import fr.emu129.application.port.out.HouseRepository;
import fr.emu129.application.port.out.InteractiveObjectRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OwnedHouseRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.exchange.HouseChests;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.guild.GuildService;
import fr.emu129.application.service.guild.GuildTravel;
import fr.emu129.application.service.house.GuildHouseService;
import fr.emu129.application.service.house.HouseService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.world.Scenery;

/** Les maisons. */
@Configuration(proxyBeanMethods = false)
class HouseConfiguration {

    @Bean
    HouseService houseService(PresenceRegistry presence, AccountRepository accounts, HouseRepository houses,
                              OwnedHouseRepository ownedHouses, HouseChestRepository chests, MapRepository maps,
                              InteractiveObjectRepository objects, ExchangeService exchanges, Inventories inventories,
                              TeleportService teleport, GuildDirectory guilds) {
        return new HouseService(presence, accounts, houses, ownedHouses, chests,
                new HouseChests(exchanges, chests, inventories), new Scenery(maps, objects), teleport, guilds);
    }

    /** Les maisons partagées suivent la vie de leur guilde. */
    @Bean
    GuildHouseService guildHouseService(HouseService service, HouseRepository houses, OwnedHouseRepository ownedHouses,
                                        GuildDirectory directory, GuildTravel travel, MapRepository maps,
                                        InteractiveObjectRepository objects, GuildService guilds) {
        GuildHouseService created = new GuildHouseService(service, houses, ownedHouses, directory, travel, maps,
                new Scenery(maps, objects));
        guilds.onDisbanded(created::release);
        guilds.onDeparture((guild, member) -> created.leaveGuild(guild));
        return created;
    }
}
