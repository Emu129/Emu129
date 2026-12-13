package fr.emu129.bootstrap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class Emu129Application {

    public static void main(String[] args) throws IOException {
        // SQLite crée le fichier de base mais pas les dossiers : on prépare data/ et logs/.
        Files.createDirectories(Path.of("data"));
        Files.createDirectories(Path.of("logs"));
        SpringApplication.run(Emu129Application.class, args);
    }
}
