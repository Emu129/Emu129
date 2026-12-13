package fr.emu129.bootstrap.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.infrastructure.event.InMemoryEventBus;
import fr.emu129.infrastructure.persistence.JdbcAccountRepository;
import fr.emu129.infrastructure.persistence.JdbcCharacterRepository;
import fr.emu129.infrastructure.security.BcryptPasswordHasher;
import fr.emu129.infrastructure.ticket.InMemoryGameTicketStore;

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
}
