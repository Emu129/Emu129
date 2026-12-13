package fr.emu129.server.web;

import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import fr.emu129.server.config.EmuProperties;

/**
 * Sert les fichiers de langue au client, comme le faisait un WAMP local :
 * http://127.0.0.1:8080/dofus/lang/versions_fr.txt → {emu.lang.directory}/lang/versions_fr.txt
 */
@Configuration(proxyBeanMethods = false)
public class LangWebConfiguration implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(LangWebConfiguration.class);

    private final Path directory;

    public LangWebConfiguration(EmuProperties props) {
        this.directory = Path.of(props.lang().directory()).toAbsolutePath().normalize();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (!Files.isDirectory(directory)) {
            log.warn("Dossier lang introuvable : {} (le client ne pourra pas charger ses textes)", directory);
        }
        registry.addResourceHandler("/dofus/**")
                .addResourceLocations(directory.toUri().toString());
    }
}
