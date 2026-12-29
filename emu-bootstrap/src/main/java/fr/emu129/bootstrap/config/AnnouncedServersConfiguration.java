package fr.emu129.bootstrap.config;

import java.util.List;
import java.util.Set;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.infrastructure.lang.ServerType;

@Configuration(proxyBeanMethods = false)
class AnnouncedServersConfiguration {

    /** Seul un serveur de connexion à part les propose tous : dans un seul processus, il n'y a qu'un jeu. */
    @Bean
    AnnouncedServers announcedServers(EmuProperties properties, DeclaredServers declared) {
        if (properties.role() != ServerRole.LOGIN || declared.servers().isEmpty()) {
            EmuProperties.Server server = properties.server();
            return new AnnouncedServers(List.of(new AnnouncedServer(properties.login().serverId(), server.name(),
                    server.description(), ServerType.CLASSIC, server.image(),
                    Set.copyOf(properties.plugins().enabled()))));
        }
        return new AnnouncedServers(declared.servers().stream().map(server -> new AnnouncedServer(server.id(),
                server.name(), server.description(), server.type(), server.image(), server.plugins())).toList());
    }
}
