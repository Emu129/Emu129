package fr.emu129.bootstrap.web.login;

import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import fr.emu129.bootstrap.config.EmuProperties;

/**
 * Sert les fichiers de langue au client, comme le faisait un WAMP local :
 * http://127.0.0.1:8080/dofus/lang/versions_fr.txt → {emu.lang.directory}/lang/versions_fr.txt
 */
@Configuration(proxyBeanMethods = false)
class LangResourceConfiguration implements WebMvcConfigurer {

    private static final Logger LOGGER = LoggerFactory.getLogger(LangResourceConfiguration.class);

    private final Path directory;

    LangResourceConfiguration(EmuProperties properties) {
        this.directory = Path.of(properties.lang().directory()).toAbsolutePath().normalize();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (!Files.isDirectory(directory)) {
            LOGGER.warn("Lang directory not found: {} (the client will not load its texts)", directory);
        }
        registry.addResourceHandler("/dofus/**").addResourceLocations(directory.toUri().toString());
    }
}
