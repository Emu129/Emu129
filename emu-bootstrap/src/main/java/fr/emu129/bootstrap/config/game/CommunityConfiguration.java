package fr.emu129.bootstrap.config.game;

import java.time.Clock;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.AchievementCatalog;
import fr.emu129.application.port.out.CommunitySource;
import fr.emu129.application.port.out.EncyclopediaTexts;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.JobCatalog;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.bot.BotRoster;
import fr.emu129.application.service.bot.BotSettingsStore;
import fr.emu129.application.service.community.CharacterProfileService;
import fr.emu129.application.service.community.Community;
import fr.emu129.application.service.community.CountPlayersService;
import fr.emu129.application.service.community.GuildSheetService;
import fr.emu129.application.service.community.LadderService;
import fr.emu129.bootstrap.config.EmuProperties;

/** Les joueurs vus par le site : classements, pages des personnages et des guildes. */
@Configuration(proxyBeanMethods = false)
class CommunityConfiguration {

    @Bean
    Community community(CommunitySource source, AccountRepository accounts, BotRoster bots,
                        BotSettingsStore botSettings, Clock clock, EmuProperties properties) {
        return new Community(source, accounts, () -> botSettings.current().enabled() ? bots.all() : List.of(), clock,
                properties.community().showGameMasters());
    }

    @Bean
    CountPlayersService countPlayersService(PresenceRegistry presence, BotSettingsStore bots) {
        return new CountPlayersService(presence, () -> bots.current().countedOnline());
    }

    @Bean
    LadderService ladderService(Community community, ExperienceRepository experience, JobCatalog jobs,
                                AchievementCatalog achievements) {
        return new LadderService(community, experience, jobs, achievements);
    }

    @Bean
    GuildSheetService guildSheetService(Community community, ExperienceRepository experience) {
        return new GuildSheetService(community, experience);
    }

    @Bean
    CharacterProfileService characterProfileService(Community community, ItemTemplateRepository items,
                                                    EncyclopediaTexts texts, JobCatalog jobs,
                                                    AchievementCatalog achievements, Clock clock) {
        return new CharacterProfileService(community, items, texts, jobs, achievements, clock.getZone());
    }
}
