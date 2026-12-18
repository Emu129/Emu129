package fr.emu129.bootstrap.startup;

import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.infrastructure.client.AdminMenuFile;

/** Installe le panel admin (emu.client.admin-menu) dans le client, avant l'ouverture des serveurs. */
@Component
class AdminMenuInstaller implements SmartInitializingSingleton {

    private static final Logger LOGGER = LoggerFactory.getLogger(AdminMenuInstaller.class);
    private static final String DISABLED = "none";

    private final EmuProperties properties;

    AdminMenuInstaller(EmuProperties properties) {
        this.properties = properties;
    }

    @Override
    public void afterSingletonsInstantiated() {
        String adminMenu = properties.client().adminMenu();
        if (adminMenu.equalsIgnoreCase(DISABLED) || properties.client().directory().isBlank()) {
            return;
        }
        try {
            Path installed = new AdminMenuFile(Path.of(properties.client().directory())).install(adminMenu);
            LOGGER.info("Admin menu installed as {}", installed);
        } catch (RuntimeException exception) {
            LOGGER.warn("Admin menu not installed: {}", exception.getMessage());
        }
    }
}
