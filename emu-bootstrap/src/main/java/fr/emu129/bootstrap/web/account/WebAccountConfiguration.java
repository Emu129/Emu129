package fr.emu129.bootstrap.web.account;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.bootstrap.config.EmuProperties;

import tools.jackson.databind.json.JsonMapper;

/** Comptes sur le site : sessions, frein aux essais de mots de passe et connexion par Authelia (OpenID Connect). */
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

    @Bean
    OidcLogin oidcLogin(EmuProperties properties) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        return new OidcLogin(properties.web().oidc(), http, JsonMapper.builder().build(), Clock.systemUTC());
    }
}
