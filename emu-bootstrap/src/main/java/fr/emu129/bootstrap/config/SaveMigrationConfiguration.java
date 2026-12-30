package fr.emu129.bootstrap.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Chacun met à jour ses propres tables : la connexion n'a pas à savoir où sont les personnages, et un serveur de jeu
 * n'attend que les comptes.
 */
@Configuration(proxyBeanMethods = false)
class SaveMigrationConfiguration {

    @Bean(destroyMethod = "close")
    SaveLock saveLock() {
        return new SaveLock();
    }

    @Bean
    FlywayMigrationStrategy saveMigration(EmuProperties properties, DeclaredServers declared, Environment environment,
                                          SaveLock lock) {
        SaveLocation save = SaveLocation.main(environment);
        SaveLocation accounts = SaveLocation.accounts(properties.login().database(), save);
        SaveLocation common = accounts.common(properties.login().database().schema());
        ServerRole role = properties.role();
        return flyway -> {
            SaveUpdate update = new SaveUpdate(flyway);
            if (role.migrates()) {
                update.updateCommon(common, accounts, properties.gameServersToStop());
            } else {
                update.awaitCommon(common);
            }
            if (role.hasGame()) {
                if (role == ServerRole.GAME) {
                    lock.acquire(save);
                }
                int serverId = properties.login().serverId();
                update.updateServer(serverId, save, declared.formerSaveOf(serverId), common);
            }
            writePlan(properties.launchPlan(), declared);
        };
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
