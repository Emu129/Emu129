package fr.emu129.bootstrap.web.login;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.WebSessionStore;
import fr.emu129.bootstrap.config.EmuProperties;

import tools.jackson.databind.json.JsonMapper;

/** Comptes sur le site : sessions, frein aux essais de mots de passe et connexion par Authelia (OpenID Connect). */
@Configuration(proxyBeanMethods = false)
class WebAccountConfiguration {

    @Bean
    WebSessions webSessions(WebSessionStore store, Clock clock) {
        return new WebSessions(store, clock);
    }

    @Bean
    LoginThrottle loginThrottle(Clock clock) {
        return new LoginThrottle(clock);
    }

    @Bean
    OidcLogin oidcLogin(EmuProperties properties, Clock clock) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        return new OidcLogin(properties.web().oidc(), http, JsonMapper.builder().build(), clock);
    }
}
