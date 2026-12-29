package fr.emu129.bootstrap.config.game;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.AchievementCatalog;
import fr.emu129.application.port.out.CommunitySource;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.JobCatalog;
import fr.emu129.application.service.community.Community;
import fr.emu129.application.service.community.LadderService;

/** Les joueurs vus par le site : classements. */
@Configuration(proxyBeanMethods = false)
class CommunityConfiguration {

    @Bean
    Community community(CommunitySource source, AccountRepository accounts, Clock clock) {
        return new Community(source, accounts, clock);
    }

    @Bean
    LadderService ladderService(Community community, ExperienceRepository experience, JobCatalog jobs,
                                AchievementCatalog achievements) {
        return new LadderService(community, experience, jobs, achievements);
    }
}
