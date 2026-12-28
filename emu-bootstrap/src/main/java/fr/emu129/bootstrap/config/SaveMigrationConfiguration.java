package fr.emu129.bootstrap.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/** Les sauvegardes ne sont mises à jour que par le processus qui en est chargé. */
@Configuration(proxyBeanMethods = false)
class SaveMigrationConfiguration {

    @Bean
    FlywayMigrationStrategy saveMigration(EmuProperties properties, DeclaredServers declared, Environment environment) {
        SaveLocation own = SaveLocation.main(environment);
        EmuProperties.LoginDatabase accounts = properties.login().database();
        if (!properties.role().migrates()) {
            return flyway -> {
                SchemaUpdate.awaitDone(flyway);
                if (!accounts.url().isBlank()) {
                    SchemaUpdate.awaitDone(forSave(flyway, SaveLocation.of(accounts)));
                }
            };
        }
        List<GameAddress> gameServers = properties.gameServersToStop();
        return flyway -> {
            SchemaUpdate.apply(flyway, gameServers);
            otherSaves(own, accounts, declared)
                    .forEach(save -> SchemaUpdate.apply(forSave(flyway, save), gameServers));
            writePlan(properties.launchPlan(), declared);
        };
    }

    /** La base des comptes si elle est à part, puis celles des autres serveurs. */
    private static List<SaveLocation> otherSaves(SaveLocation own, EmuProperties.LoginDatabase accounts,
                                                 DeclaredServers declared) {
        List<SaveLocation> saves = new ArrayList<>();
        if (!accounts.url().isBlank()) {
            saves.add(SaveLocation.of(accounts));
        }
        declared.servers().stream().map(declared::saveOf)
                .filter(save -> !save.isSameAs(own) && saves.stream().noneMatch(save::isSameAs))
                .forEach(saves::add);
        return saves;
    }

    private static Flyway forSave(Flyway main, SaveLocation save) {
        FluentConfiguration configuration = Flyway.configure().configuration(main.getConfiguration())
                .dataSource(save.url(), save.username(), save.password())
                .locations("classpath:db/save/" + (save.isPostgreSql() ? "postgresql" : "sqlite"));
        return (save.schema().isEmpty() ? configuration : configuration.schemas(save.schema())).load();
    }

    /** Le lanceur ne lit pas les réglages : il apprend ici quels serveurs démarrer. */
    private static void writePlan(String file, DeclaredServers declared) {
        if (file.isEmpty()) {
            return;
        }
        try {
            Files.write(Path.of(file), declared.servers().stream().map(server -> String.valueOf(server.id())).toList());
        } catch (IOException failure) {
            throw new UncheckedIOException("Cannot tell the launcher which servers to start", failure);
        }
    }
}
