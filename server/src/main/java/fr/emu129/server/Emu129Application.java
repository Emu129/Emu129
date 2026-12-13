package fr.emu129.server;

import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication(scanBasePackages = "fr.emu129")
@ConfigurationPropertiesScan
public class Emu129Application {

    public static void main(String[] args) throws Exception {
        // SQLite crée le fichier de base, pas les dossiers : on prépare data/ et logs/ avant tout.
        Files.createDirectories(Path.of("data"));
        Files.createDirectories(Path.of("logs"));
        SpringApplication.run(Emu129Application.class, args);
    }
}
