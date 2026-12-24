package fr.emu129.bootstrap.config;

import java.util.SplittableRandom;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Le vrai hasard : un générateur par service. */
@Configuration(proxyBeanMethods = false)
class RandomConfiguration {

    @Bean
    RandomSource randomSource() {
        return user -> new SplittableRandom();
    }
}
