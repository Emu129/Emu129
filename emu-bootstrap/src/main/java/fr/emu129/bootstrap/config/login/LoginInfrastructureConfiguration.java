package fr.emu129.bootstrap.config.login;

import java.net.URI;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.function.SingletonSupplier;

import fr.emu129.application.port.out.LoginScreenRepository;
import fr.emu129.bootstrap.config.AnnouncedServers;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.LoginDatabase;
import fr.emu129.bootstrap.config.TemporisLang;
import fr.emu129.bootstrap.config.WorldDatabase;
import fr.emu129.infrastructure.client.RssLoginNewsFeed;
import fr.emu129.infrastructure.lang.LangFiles;
import fr.emu129.infrastructure.lang.ServerIdentity;
import fr.emu129.infrastructure.lang.ServerType;
import fr.emu129.infrastructure.persistence.JdbcBestiaryText;
import fr.emu129.infrastructure.persistence.JdbcItemTemplateRepository;
import fr.emu129.infrastructure.persistence.JdbcLoginScreenRepository;
import fr.emu129.infrastructure.persistence.JdbcRememberedLoginStore;
import fr.emu129.infrastructure.persistence.JdbcWebSessionStore;
import fr.emu129.infrastructure.security.BcryptPasswordHasher;
import fr.emu129.infrastructure.ticket.InMemoryLoginTokenStore;
import fr.emu129.network.game.ItemStatisticsText;
import fr.emu129.plugin.api.GamePlugin;

/** Adaptateurs de sortie du serveur de connexion et du site. */
@Configuration(proxyBeanMethods = false)
class LoginInfrastructureConfiguration {

    @Bean
    JdbcRememberedLoginStore rememberedLoginStore(LoginDatabase login) {
        return new JdbcRememberedLoginStore(login.jdbc());
    }

    @Bean
    JdbcWebSessionStore webSessionStore(LoginDatabase login) {
        return new JdbcWebSessionStore(login.jdbc());
    }

    // Les news viennent du flux du site quand emu.server.news-feed est réglé, sinon de la table login_news.
    @Bean
    LoginScreenRepository loginScreenRepository(LoginDatabase login, EmuProperties properties, Clock clock) {
        JdbcLoginScreenRepository database = new JdbcLoginScreenRepository(login.jdbc());
        String feed = properties.server().newsFeed();
        return feed.isBlank() ? database : RssLoginNewsFeed.fromUrl(database, URI.create(feed), clock);
    }

    @Bean
    BcryptPasswordHasher passwordHasher() {
        return new BcryptPasswordHasher();
    }

    @Bean
    InMemoryLoginTokenStore loginTokenStore(EmuProperties properties, Clock clock) {
        return new InMemoryLoginTokenStore(clock, properties.network().loginTokenTimeToLive());
    }

    @Bean
    LangFiles langFiles(EmuProperties properties, AnnouncedServers announced, JdbcItemTemplateRepository templates,
                        WorldDatabase world) {
        return new LangFiles(Path.of(properties.lang().directory()).toAbsolutePath().normalize(),
                properties.server().name(),
                announced.servers().stream().map(server -> new ServerIdentity(server.id(), server.name(),
                        server.description(), server.type(), properties.server().website())).toList(),
                Map.of(ItemStatisticsText.FILE, SingletonSupplier.of(
                        () -> ItemStatisticsText.write(templates.findAll())),
                        JdbcBestiaryText.FILE, SingletonSupplier.of(
                                new JdbcBestiaryText(world.jdbc())::write)));
    }

    // Une banque pour tous les serveurs Temporis : le client n'en connaît qu'une. Chaque saison a ses identifiants.
    @Bean
    TemporisLang temporisLang(LangFiles lang, AnnouncedServers announced) {
        Set<String> enabled = announced.servers().stream().filter(server -> server.type() == ServerType.TEMPORIS)
                .flatMap(server -> server.plugins().stream()).collect(Collectors.toSet());
        List<GamePlugin> seasons = ServiceLoader.load(GamePlugin.class).stream().map(ServiceLoader.Provider::get)
                .filter(plugin -> enabled.contains(plugin.id())).sorted(Comparator.comparing(GamePlugin::id)).toList();
        // Livrés avec les plugins, ces textes ne changent pas tant que le serveur tourne : ils ne sont lus qu'une fois
        Map<List<String>, String> texts = new ConcurrentHashMap<>();
        return new TemporisLang(lang.completedWith((file, language) -> texts.computeIfAbsent(List.of(file, language),
                key -> seasons.stream().map(season -> season.texts(file, language)).collect(Collectors.joining()))));
    }
}
