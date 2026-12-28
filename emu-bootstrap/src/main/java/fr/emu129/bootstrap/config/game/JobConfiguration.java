package fr.emu129.bootstrap.config.game;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.CharacterJobRepository;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.InteractiveObjectRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.JobCatalog;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.exchange.JointCraftService;
import fr.emu129.application.service.exchange.JointForgeService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.SharedCraftPositions;
import fr.emu129.application.service.job.Workshops;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.RandomSource;

/** Les métiers, les ateliers et le travail à deux. */
@Configuration(proxyBeanMethods = false)
class JobConfiguration {

    private final RandomSource randoms;

    JobConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    Jobs jobs(JobCatalog catalog, CharacterJobRepository jobs, PresenceRegistry presence, Inventories inventories,
              EmuProperties properties) {
        return new Jobs(catalog, jobs, presence, inventories, properties.jobs().experienceRate());
    }

    @Bean
    Workshops workshops(Jobs jobs, Inventories inventories, ItemTemplateRepository itemTemplates,
                        EmuProperties properties) {
        return new Workshops(jobs, inventories, itemTemplates, randoms.forUser(Workshops.class),
                properties.jobs().forgemagicRate());
    }

    @Bean
    JointCraftService jointCraftService(ExchangeService exchanges, PresenceRegistry presence, Inventories inventories,
                                        Jobs jobs, Workshops workshops, MapRepository maps,
                                        InteractiveObjectRepository objects, FightScheduler scheduler,
                                        SharedCraftPositions craftPositions) {
        JointCraftService created = new JointCraftService(exchanges, presence, inventories, jobs, workshops, maps, objects,
                scheduler);
        created.sharePositionsWith(craftPositions);
        return created;
    }

    /** Partagées entre les runes de métier et la liste des artisans. */
    @Bean
    SharedCraftPositions sharedCraftPositions() {
        return new SharedCraftPositions();
    }

    @Bean
    JointForgeService jointForgeService(ExchangeService exchanges, PresenceRegistry presence, Inventories inventories,
                                        Workshops workshops, FightScheduler scheduler) {
        return new JointForgeService(exchanges, presence, inventories, workshops, scheduler);
    }
}
