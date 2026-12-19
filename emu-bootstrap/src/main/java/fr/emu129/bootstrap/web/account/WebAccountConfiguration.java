package fr.emu129.bootstrap.web.account;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Comptes sur le site : sessions et frein aux essais de mots de passe. */
@Configuration(proxyBeanMethods = false)
class WebAccountConfiguration {

    @Bean
    WebSessions webSessions() {
        return new WebSessions(Clock.systemUTC());
    }

    @Bean
    LoginThrottle loginThrottle() {
        return new LoginThrottle(Clock.systemUTC());
    }
}
