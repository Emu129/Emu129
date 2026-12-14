package fr.emu129.bootstrap.config;

import java.nio.file.Path;
import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.infrastructure.event.InMemoryEventBus;
import fr.emu129.infrastructure.persistence.JdbcAccountRepository;
import fr.emu129.bootstrap.config.WorldDatabaseConfiguration.WorldDatabase;
import fr.emu129.infrastructure.persistence.JdbcCharacterRepository;
import fr.emu129.infrastructure.persistence.JdbcExperienceRepository;
import fr.emu129.infrastructure.client.SwfClientMapLibrary;
import fr.emu129.infrastructure.lang.LangFiles;
import fr.emu129.infrastructure.lang.ServerIdentity;
import fr.emu129.infrastructure.persistence.JdbcMapRepository;
import fr.emu129.infrastructure.persistence.JdbcMonsterRepository;
import fr.emu129.infrastructure.persistence.JdbcNpcRepository;
import fr.emu129.infrastructure.persistence.JdbcTeleporterRepository;
import fr.emu129.infrastructure.persistence.JdbcZaapRepository;
import fr.emu129.infrastructure.presence.InMemoryPresenceRegistry;
import fr.emu129.infrastructure.security.BcryptPasswordHasher;
import fr.emu129.infrastructure.ticket.InMemoryGameTicketStore;
import fr.emu129.infrastructure.world.MysqlDumpWorldArchive;

/** Câblage des adaptateurs de sortie. La source de données et Flyway viennent de Spring Boot. */
@Configuration(proxyBeanMethods = false)
class InfrastructureConfiguration {

    @Bean
    JdbcAccountRepository accountRepository(JdbcClient jdbc) {
        return new JdbcAccountRepository(jdbc);
    }

    @Bean
    JdbcCharacterRepository characterRepository(JdbcClient jdbc) {
        return new JdbcCharacterRepository(jdbc);
    }

    @Bean
    BcryptPasswordHasher passwordHasher() {
        return new BcryptPasswordHasher();
    }

    @Bean
    InMemoryGameTicketStore gameTicketStore(EmuProperties properties) {
        return new InMemoryGameTicketStore(Clock.systemUTC(), properties.network().ticketTimeToLive());
    }

    @Bean
    InMemoryEventBus eventBus() {
        return new InMemoryEventBus();
    }

    @Bean
    JdbcMapRepository mapRepository(WorldDatabase world) {
        return new JdbcMapRepository(world.jdbc(), world.transaction());
    }

    @Bean
    JdbcExperienceRepository experienceRepository(WorldDatabase world) {
        return new JdbcExperienceRepository(world.jdbc(), world.transaction());
    }

    @Bean
    JdbcTeleporterRepository teleporterRepository(WorldDatabase world) {
        return new JdbcTeleporterRepository(world.jdbc(), world.transaction());
    }

    @Bean
    JdbcNpcRepository npcRepository(WorldDatabase world) {
        return new JdbcNpcRepository(world.jdbc(), world.transaction());
    }

    @Bean
    JdbcZaapRepository zaapRepository(WorldDatabase world) {
        return new JdbcZaapRepository(world.jdbc(), world.transaction());
    }

    @Bean
    JdbcMonsterRepository monsterRepository(WorldDatabase world) {
        return new JdbcMonsterRepository(world.jdbc(), world.transaction());
    }

    @Bean
    MysqlDumpWorldArchive worldArchive(EmuProperties properties) {
        return new MysqlDumpWorldArchive(Path.of(properties.world().archive()));
    }

    @Bean
    SwfClientMapLibrary clientMapLibrary(EmuProperties properties) {
        return SwfClientMapLibrary.configured(properties.world().clientMaps());
    }

    @Bean
    LangFiles langFiles(EmuProperties properties) {
        return new LangFiles(Path.of(properties.lang().directory()).toAbsolutePath().normalize(),
                new ServerIdentity(properties.login().serverId(), properties.server().name(),
                        properties.server().description()));
    }

    @Bean
    InMemoryPresenceRegistry presenceRegistry() {
        return new InMemoryPresenceRegistry();
    }
}
