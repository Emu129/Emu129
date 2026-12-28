package fr.emu129.bootstrap.startup.login;

import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import fr.emu129.bootstrap.config.AnnouncedServer;
import fr.emu129.bootstrap.config.AnnouncedServers;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.infrastructure.lang.ServerArtwork;

/** Copie l'illustration choisie (emu.server.image) dans le client, avant l'ouverture des serveurs. */
@Component
class ServerArtworkInstaller implements SmartInitializingSingleton {

    private static final Logger LOGGER = LoggerFactory.getLogger(ServerArtworkInstaller.class);

    private final EmuProperties properties;
    private final AnnouncedServers announced;

    ServerArtworkInstaller(EmuProperties properties, AnnouncedServers announced) {
        this.properties = properties;
        this.announced = announced;
    }

    @Override
    public void afterSingletonsInstantiated() {
        announced.servers().stream().filter(server -> !server.image().isBlank()).forEach(this::install);
    }

    private void install(AnnouncedServer server) {
        if (properties.client().directory().isBlank()) {
            LOGGER.warn("Server {} has an image but emu.client.directory is empty: the image cannot be installed",
                    server.id());
            return;
        }
        try {
            Path installed = new ServerArtwork(Path.of(properties.client().directory()))
                    .install(server.id(), server.image());
            LOGGER.info("Server image {} installed as {}", server.image(), installed);
        } catch (RuntimeException exception) {
            LOGGER.warn("Server image not installed: {}", exception.getMessage());
        }
    }
}
