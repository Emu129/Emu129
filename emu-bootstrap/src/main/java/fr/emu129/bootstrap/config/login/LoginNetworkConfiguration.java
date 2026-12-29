package fr.emu129.bootstrap.config.login;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.in.account.AuthenticateAccountUseCase;
import fr.emu129.application.port.in.account.LoginTokenUseCase;
import fr.emu129.application.port.in.account.VipMembershipUseCase;
import fr.emu129.application.port.out.CharacterCountStore;
import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.application.port.out.GameServers;
import fr.emu129.bootstrap.config.AnnouncedServers;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.LoginServer;
import fr.emu129.network.login.ClientVersionPolicy;
import fr.emu129.network.login.LoginConnections;
import fr.emu129.network.login.LoginSession;
import fr.emu129.network.login.LoginSettings;
import fr.emu129.network.login.LoginUseCases;
import fr.emu129.network.login.ServerStatusWatch;
import fr.emu129.network.transport.TcpServer;

/** Le serveur de connexion : son port TCP et le chemin vers les serveurs de jeu. */
@Configuration(proxyBeanMethods = false)
class LoginNetworkConfiguration {

    private static final Duration STATUS_PERIOD = Duration.ofSeconds(2);

    /** Les serveurs de jeu des autres processus ; aucun quand le jeu est dans celui-ci. */
    @Bean(destroyMethod = "close")
    RemoteGameServers remoteGameServers(EmuProperties properties, AnnouncedServers announced, Clock clock) {
        return RemoteGameServers.connect(announced.servers(), properties.login().gameAddresses(),
                properties.network().linkSecret(), clock, !properties.role().hasGame());
    }

    @Bean
    GameServers gameServers(RemoteGameServers remote, AnnouncedServers announced,
                            ObjectProvider<GameServerLink> local) {
        return remote.links().isEmpty()
                ? GameServers.only(announced.servers().getFirst().id(), local.getObject())
                : new GameServers(remote.links());
    }

    @Bean
    LoginConnections loginConnections(GameServers gameServers) {
        return new LoginConnections(gameServers);
    }

    @Bean(destroyMethod = "close")
    ServerStatusWatch serverStatusWatch(GameServers gameServers, LoginConnections loginConnections,
                                        RemoteGameServers remote) {
        ServerStatusWatch watch = new ServerStatusWatch(gameServers, loginConnections);
        // Dans un seul processus, le jeu s'arrête avec la connexion : rien à surveiller.
        if (!remote.links().isEmpty()) {
            watch.start(STATUS_PERIOD);
        }
        return watch;
    }

    @Bean
    LoginServer loginServer(EmuProperties properties, GameServers gameServers, LoginConnections loginConnections,
                            AuthenticateAccountUseCase authenticateAccount,
                            LoginTokenUseCase loginTokens, CharacterCountStore characterCounts,
                            VipMembershipUseCase vipMemberships) {
        EmuProperties.Login login = properties.login();
        LoginSettings settings = new LoginSettings(
                new ClientVersionPolicy(login.clientVersion(), login.requiredClientVersion()), login.subscriptionMillis(),
                properties.network().publicAddress(), login.encryptedAddress());
        LoginUseCases useCases = new LoginUseCases(authenticateAccount, loginTokens, characterCounts,
                vipMemberships);
        SecureRandom random = new SecureRandom();
        return new LoginServer(new TcpServer(properties.network().listener("login", login.port()),
                sink -> new LoginSession(sink, settings, useCases, gameServers, random, loginConnections)));
    }
}
