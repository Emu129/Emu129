package fr.emu129.bootstrap.config.game;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.GuildRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.TaxCollectorRepository;
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.application.service.achievement.Achievements;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.exchange.MerchantService;
import fr.emu129.application.service.exchange.TaxCollectorChests;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.guild.GuildAdministration;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.guild.GuildService;
import fr.emu129.application.service.guild.GuildTravel;
import fr.emu129.application.service.guild.TaxCollectorService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.RandomSource;
import fr.emu129.domain.guild.Guild;

/** Les guildes et leurs percepteurs. */
@Configuration(proxyBeanMethods = false)
class GuildConfiguration {

    private final RandomSource randoms;

    GuildConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    GuildDirectory guildDirectory(GuildRepository guilds, CharacterRepository characters,
                                  ExperienceRepository experience, EmuProperties properties) {
        return new GuildDirectory(guilds, characters, experience, properties.guilds().minMembers());
    }

    @Bean
    GuildTravel guildTravel(PresenceRegistry presence, MapRepository maps, Inventories inventories,
                            TeleportService teleport) {
        return new GuildTravel(presence, maps, inventories, teleport);
    }

    /** Les guildes prennent leur part de l'expérience des combats, et leur blason suit les marchands. */
    @Bean
    GuildService guildService(PresenceRegistry presence, GuildRepository guilds, CharacterRepository characters,
                              Inventories inventories, MapRepository maps, ExperienceRepository experience,
                              Achievements achievements, UnitOfWork unitOfWork, FightService fights,
                              MerchantService merchants, EmuProperties properties, GuildDirectory directory,
                              Clock clock) {
        GuildService created = new GuildService(presence, guilds, characters, inventories, maps, experience,
                achievements::scoreOf, unitOfWork, clock, properties.guilds().minMembers());
        fights.shareExperienceWith(created);
        // Sans le verrou des guildes : les marchands le demandent sous celui des échanges.
        merchants.showGuildsWith(owner -> directory.guildOf(owner).flatMap(directory::find).map(Guild::identity));
        return created;
    }

    /** Les percepteurs récoltent sur les combats de leur carte, et disparaissent avec leur guilde. */
    @Bean
    TaxCollectorService taxCollectorService(PresenceRegistry presence, GuildRepository guilds,
                                            TaxCollectorRepository collectors, MapRepository maps,
                                            GuildDirectory directory, ExchangeService exchanges,
                                            ItemTemplateRepository templates, Inventories inventories,
                                            FightService fights, GuildService guildService, Clock clock) {
        TaxCollectorChests chests = new TaxCollectorChests(exchanges, presence, collectors, templates, inventories,
                randoms.forUser(TaxCollectorChests.class));
        TaxCollectorService created = new TaxCollectorService(presence, guilds, collectors, maps, directory, chests,
                fights.sieges(), guildService, clock, randoms.forUser(TaxCollectorService.class));
        fights.sieges().reportTo(created);
        guildService.onDisbanded(created::dismissAll);
        return created;
    }

    @Bean
    GuildAdministration guildAdministration(GuildService service, GuildRepository guilds,
                                            CharacterRepository characters, UnitOfWork unitOfWork) {
        return new GuildAdministration(service, guilds, characters, unitOfWork);
    }
}
