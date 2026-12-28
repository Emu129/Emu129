package fr.emu129.bootstrap.startup.login;

import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.infrastructure.lang.ServerArtwork;

/** Copie l'illustration choisie (emu.server.image) dans le client, avant l'ouverture des serveurs. */
@Component
class ServerArtworkInstaller implements SmartInitializingSingleton {

    private static final Logger LOGGER = LoggerFactory.getLogger(ServerArtworkInstaller.class);

    private final EmuProperties properties;

    ServerArtworkInstaller(EmuProperties properties) {
        this.properties = properties;
    }

    @Override
    public void afterSingletonsInstantiated() {
        String image = properties.server().image();
        if (image.isBlank()) {
            return;
        }
        if (properties.client().directory().isBlank()) {
            LOGGER.warn("emu.server.image is set but emu.client.directory is empty: the image cannot be installed");
            return;
        }
        try {
            Path installed = new ServerArtwork(Path.of(properties.client().directory()))
                    .install(properties.login().serverId(), image);
            LOGGER.info("Server image {} installed as {}", image, installed);
        } catch (RuntimeException exception) {
            LOGGER.warn("Server image not installed: {}", exception.getMessage());
        }
    }
}
