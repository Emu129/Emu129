package fr.emu129.server.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import fr.emu129.core.character.CharacterRepository;
import fr.emu129.core.character.CharacterService;
import fr.emu129.core.character.StartSettings;
import fr.emu129.core.event.EventBus;

/** Branche le cœur (Java pur) dans Spring. */
@Configuration(proxyBeanMethods = false)
public class CoreConfiguration {

    @Bean
    EventBus eventBus() {
        return new EventBus();
    }

    @Bean
    StartSettings startSettings(EmuProperties props) {
        EmuProperties.Start s = props.start();
        return new StartSettings(s.mapId(), s.cellId(), s.level(), s.kamas(), s.maxCharactersPerAccount());
    }

    @Bean
    CharacterService characterService(CharacterRepository characters, EventBus events, StartSettings start) {
        return new CharacterService(characters, events, start);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
