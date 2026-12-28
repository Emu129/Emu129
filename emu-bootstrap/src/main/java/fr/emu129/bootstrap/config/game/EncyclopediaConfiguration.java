package fr.emu129.bootstrap.config.game;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.EncyclopediaSource;
import fr.emu129.application.port.out.EncyclopediaTexts;
import fr.emu129.application.service.encyclopedia.EncyclopediaService;

/** Les encyclopédies du site et du client. */
@Configuration(proxyBeanMethods = false)
class EncyclopediaConfiguration {

    @Bean
    EncyclopediaService encyclopediaService(EncyclopediaSource source, EncyclopediaTexts texts) {
        return new EncyclopediaService(source, texts);
    }
}
