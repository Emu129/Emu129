package fr.emu129.bootstrap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.ConfigurableApplicationContext;

import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.ServerRole;
import fr.emu129.bootstrap.launcher.ServerLauncher;

/**
 * Point d'entrée unique du jar : un serveur, dont {@code emu.role} choisit les paquets chargés (paquet
 * {@code role}), ou le lanceur qui démarre un processus par serveur.
 */
@SpringBootApplication(scanBasePackages = "fr.emu129.bootstrap.role")
@ConfigurationPropertiesScan
public class Emu129Application {

    /** Premier argument qui demande le lanceur ; les suivants vont à chaque serveur. */
    private static final String LAUNCH = "launch";

    public static void main(String[] args) throws IOException, InterruptedException {
        // SQLite crée le fichier de base mais pas les dossiers : on prépare data/ et logs/.
        Files.createDirectories(Path.of("data"));
        Files.createDirectories(Path.of("logs"));
        if (args.length > 0 && args[0].equals(LAUNCH)) {
            System.exit(ServerLauncher.launch(Arrays.asList(args).subList(1, args.length)));
        }
        ConfigurableApplicationContext application = SpringApplication.run(Emu129Application.class, args);
        if (application.getBean(EmuProperties.class).role() == ServerRole.MIGRATION) {
            System.exit(SpringApplication.exit(application));
        }
    }
}
