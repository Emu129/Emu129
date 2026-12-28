package fr.emu129.bootstrap.config;

import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** La sauvegarde n'est mise à jour que par le processus qui en est chargé. */
@Configuration(proxyBeanMethods = false)
class SaveMigrationConfiguration {

    @Bean
    FlywayMigrationStrategy saveMigration(EmuProperties properties) {
        return properties.role().migrates() ? Flyway::migrate : untouched -> { };
    }
}
